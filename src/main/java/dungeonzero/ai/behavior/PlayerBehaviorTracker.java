package dungeonzero.ai.behavior;

import dungeonzero.ai.core.AIConfig;
import dungeonzero.combat.ResonanceCombination;
import dungeonzero.combat.ResonanceType;
import dungeonzero.entities.Direction;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Observa o jogador a partir de eventos reais do combate e de amostras de movimento.
 * <ul>
 *   <li>Totais da partida (estatísticas e relatório final).</li>
 *   <li>Acumuladores com decaimento exponencial (meia-vida configurável): comportamentos antigos perdem
 *       influência, o que permite ao jogador mudar de estilo e enganar a masmorra.</li>
 *   <li>Memória imediata de ações para detectar padrões.</li>
 * </ul>
 * Eventos repetidos (mesmo tipo e id) são descartados. A mesma classe é usada pela masmorra (visão global)
 * e por cada inimigo (somente o que ele presenciou).
 */
public class PlayerBehaviorTracker {

    /** Intervalo entre amostras de movimento. */
    public static final double SAMPLE_INTERVAL = 0.25;
    /** Lado das regiões usadas para detectar permanência num mesmo lugar. */
    public static final double ZONE_SIZE = 96;
    /** Tempo observado mínimo (com decaimento) antes de concluir que o jogador se fixou numa região. */
    public static final double CAMPING_MIN_SECONDS = 4.0;
    /** Fração do tempo observado numa só região para contar como permanência. */
    public static final double CAMPING_SHARE = 0.6;
    private static final double CLOSE = 70;
    private static final double FAR = 150;
    private static final double RETREAT_CHECK = 0.8;
    private static final double COUNTER_WINDOW = 0.6;
    private static final int REMEMBERED_IDS = 256;

    private final AIConfig config;
    private final PatternDetector patterns;
    /** Ids de golpes já contados (só na sessão: evita contar o mesmo golpe duas vezes; não vai ao disco). */
    private final transient Map<BehaviorEvent.Type, Set<Long>> seenIds = new EnumMap<>(BehaviorEvent.Type.class);
    private final Deque<Long> idOrder = new ArrayDeque<>();
    private final Deque<BehaviorEvent.Type> idTypes = new ArrayDeque<>();

    // ---------- totais da partida ----------
    private int attacks;
    private int attacksLanded;
    private int frontalHits;
    private int backHits;
    private int dodges;
    private int perfectDodges;
    private int blocks;
    private int blockSuccesses;
    private double blockTimeTotal;
    private int specials;
    private int combinations;
    private int potions;
    private int counterAttacks;
    private int retreatsAfterAttack;
    private int flees;
    private int damageEvents;
    private int maxConsecutiveAttacks;
    private int consecutiveAttacks;
    private double attackIntervalSum;
    private int attackIntervalCount;
    private double attackDistanceSum;
    private int attackDistanceCount;
    private double distanceSum;
    private int distanceSamples;
    private int samples;
    private int circularSamples;
    private int coverSamples;
    private int wallSamples;
    private int multiEngageSamples;
    private int isolateSamples;
    private final Map<Direction, Integer> dodgeDirections = new EnumMap<>(Direction.class);
    private final Map<Direction, Integer> attackDirections = new EnumMap<>(Direction.class);
    private final Map<ResonanceType, Integer> frequencies = new EnumMap<>(ResonanceType.class);
    private final Map<ResonanceCombination, Integer> specialUses = new EnumMap<>(ResonanceCombination.class);
    private final Map<String, Integer> patternCounts = new LinkedHashMap<>();
    private String lastPattern;

    // ---------- acumuladores com decaimento ----------
    private double observed;
    private double dAttacks;
    private double dDodges;
    private double dPerfect;
    private double dBlockTime;
    private double dBlockSuccess;
    private double dRed;
    private double dBlue;
    private double dGray;
    private double dPotions;
    private double dTime;
    private double dClose;
    private double dFar;
    private double dCover;
    private double dMoving;
    private double dRetreats;
    private double dRetreatChecks;
    private double dLowHp;
    private double dLowHpRetreat;
    private final Map<Direction, Double> dDodgeDirections = new EnumMap<>(Direction.class);
    /** Tempo (com decaimento) em cada região de {@link #ZONE_SIZE} px da sala, chave "coluna,linha". */
    private final Map<String, Double> zoneTime = new java.util.HashMap<>();
    private double lastPotionTime = -100;

    // ---------- estado de observação ----------
    private double time;
    private double lastAttackTime = -100;
    private double lastDefenseSuccess = -100;
    private double blockStartTime = -1;
    private double pendingRetreatTime = -1;
    private double pendingRetreatDistance;
    private double lastSampleDistance = -1;
    private double sampleTimer;
    private double lastMovementTokenTime = -100;

    public PlayerBehaviorTracker(AIConfig config) {
        this.config = config;
        this.patterns = new PatternDetector(config.historyLimit(), config.immediateMemorySeconds());
    }

    /** Avança o tempo: aplica o decaimento dos acumuladores e expira a memória imediata. */
    public void update(double deltaSeconds, double now) {
        time = now;
        double k = Math.exp(-deltaSeconds * Math.log(2) / config.profileHalfLife());
        observed *= k;
        dAttacks *= k;
        dDodges *= k;
        dPerfect *= k;
        dBlockTime *= k;
        dBlockSuccess *= k;
        dRed *= k;
        dBlue *= k;
        dGray *= k;
        dPotions *= k;
        dTime *= k;
        dClose *= k;
        dFar *= k;
        dCover *= k;
        dMoving *= k;
        dRetreats *= k;
        dRetreatChecks *= k;
        dLowHp *= k;
        dLowHpRetreat *= k;
        dDodgeDirections.replaceAll((d, v) -> v * k);
        zoneTime.replaceAll((z, v) -> v * k);
        zoneTime.values().removeIf(v -> v < 0.01);
        patterns.expire(now);
    }

    /**
     * Registra um evento real. Eventos repetidos (mesmo tipo e id) são ignorados.
     *
     * @return verdadeiro se o evento foi contabilizado
     */
    public boolean record(BehaviorEvent event) {
        if (!rememberId(event.type(), event.id())) {
            return false;
        }
        time = Math.max(time, event.time());
        switch (event.type()) {
            case ATTACK -> onAttack(event);
            case ATTACK_HIT -> {
                attacksLanded++;
                if (event.flag()) {
                    backHits++;
                } else {
                    frontalHits++;
                }
            }
            case DODGE -> onDodge(event);
            case PERFECT_DODGE -> {
                perfectDodges++;
                dPerfect++;
                observed++;
                lastDefenseSuccess = event.time();
            }
            case BLOCK_START -> {
                blocks++;
                observed++;
                blockStartTime = event.time();
                patterns.record(ActionToken.BLOCK, event.time());
            }
            case BLOCK_END -> {
                if (blockStartTime >= 0) {
                    double duration = Math.max(0, event.time() - blockStartTime);
                    blockTimeTotal += duration;
                    dBlockTime += duration;
                    blockStartTime = -1;
                }
            }
            case BLOCK_SUCCESS -> {
                blockSuccesses++;
                dBlockSuccess++;
                lastDefenseSuccess = event.time();
            }
            case DAMAGE_TAKEN -> {
                damageEvents++;
                consecutiveAttacks = 0;
            }
            case SPECIAL_USED -> {
                specials++;
                observed++;
                specialUses.merge(event.combination(), 1, Integer::sum);
                patterns.record(ActionToken.SPECIAL, event.time());
            }
            case FREQUENCY -> {
                frequencies.merge(event.frequency(), 1, Integer::sum);
                switch (event.frequency()) {
                    case RED -> dRed++;
                    case BLUE -> dBlue++;
                    case GRAY -> dGray++;
                }
            }
            case COMBINATION -> combinations++;
            case POTION_USED -> {
                potions++;
                lastPotionTime = event.time();
                dPotions++;
                observed++;
            }
        }
        return true;
    }

    private void onAttack(BehaviorEvent e) {
        attacks++;
        dAttacks++;
        observed++;
        if (e.time() - lastAttackTime <= 2.0) {
            consecutiveAttacks++;
            attackIntervalSum += e.time() - lastAttackTime;
            attackIntervalCount++;
        } else {
            consecutiveAttacks = 1;
        }
        maxConsecutiveAttacks = Math.max(maxConsecutiveAttacks, consecutiveAttacks);
        if (e.time() - lastDefenseSuccess <= COUNTER_WINDOW) {
            counterAttacks++;
            lastDefenseSuccess = -100;
        }
        lastAttackTime = e.time();
        attackDirections.merge(Direction.fromInput(e.dirX(), e.dirY(), Direction.DOWN), 1, Integer::sum);
        if (e.value() >= 0) {
            attackDistanceSum += e.value();
            attackDistanceCount++;
            pendingRetreatTime = e.time();
            pendingRetreatDistance = e.value();
        }
        patterns.record(ActionToken.ATTACK, e.time());
    }

    private void onDodge(BehaviorEvent e) {
        dodges++;
        dDodges++;
        observed++;
        Direction dir = Direction.fromInput(e.dirX(), e.dirY(), Direction.DOWN);
        dodgeDirections.merge(dir, 1, Integer::sum);
        dDodgeDirections.merge(dir, 1.0, Double::sum);
        patterns.record(ActionToken.dodgeFor(e.dirX(), e.dirY()), e.time());
    }

    /** Recebe o tempo decorrido e registra uma amostra a cada {@link #SAMPLE_INTERVAL}. */
    public boolean tick(double deltaSeconds, PlayerSample sample) {
        sampleTimer -= deltaSeconds;
        if (sampleTimer > 0) {
            return false;
        }
        sampleTimer = SAMPLE_INTERVAL;
        sample(sample);
        return true;
    }

    /** Registra uma amostra de movimento e posicionamento. */
    public void sample(PlayerSample s) {
        if (!s.hasEnemy()) {
            lastSampleDistance = -1;
            return;
        }
        samples++;
        dTime += SAMPLE_INTERVAL;
        zoneTime.merge((int) Math.floor(s.x() / ZONE_SIZE) + "," + (int) Math.floor(s.y() / ZONE_SIZE),
                SAMPLE_INTERVAL, Double::sum);
        distanceSum += s.nearestDistance();
        distanceSamples++;
        double weight = SAMPLE_INTERVAL;
        if (s.nearestDistance() < CLOSE) {
            dClose += weight;
        } else if (s.nearestDistance() > FAR) {
            dFar += weight;
        }
        if (s.behindCover()) {
            dCover += weight;
            coverSamples++;
        }
        if (s.nearWall()) {
            wallSamples++;
        }
        boolean moving = s.speed() > 60;
        if (moving && s.nearestDistance() >= CLOSE) {
            dMoving += weight;
        }
        if (s.enemiesNear() >= 2) {
            multiEngageSamples++;
        } else if (s.enemiesNear() == 1 && s.enemiesInRoom() >= 2) {
            isolateSamples++;
        }
        if (moving) {
            double toX = s.nearestX() - s.x();
            double toY = s.nearestY() - s.y();
            double len = Math.hypot(toX, toY);
            if (len > 1e-6) {
                double radial = Math.abs((s.vx() * toX + s.vy() * toY) / len);
                if (radial < 0.35 * s.speed() && s.nearestDistance() < 200) {
                    circularSamples++;
                }
            }
        }
        if (s.hpRatio() < 0.4) {
            dLowHp += weight;
            if (lastSampleDistance >= 0 && s.nearestDistance() > lastSampleDistance + 8) {
                dLowHpRetreat += weight;
                flees++;
            }
        }
        checkRetreatAfterAttack(s);
        recordMovementToken(s);
        lastSampleDistance = s.nearestDistance();
    }

    private void checkRetreatAfterAttack(PlayerSample s) {
        if (pendingRetreatTime < 0 || time - pendingRetreatTime < RETREAT_CHECK) {
            return;
        }
        dRetreatChecks++;
        if (s.nearestDistance() > pendingRetreatDistance + 30) {
            dRetreats++;
            retreatsAfterAttack++;
            patterns.record(ActionToken.RETREAT, time);
        }
        pendingRetreatTime = -1;
    }

    private void recordMovementToken(PlayerSample s) {
        if (lastSampleDistance < 0 || time - lastMovementTokenTime < 0.75) {
            return;
        }
        double change = s.nearestDistance() - lastSampleDistance;
        if (change < -18 && s.nearestDistance() < 160) {
            patterns.record(ActionToken.APPROACH, time);
            lastMovementTokenTime = time;
        }
    }

    // ---------- perfil ----------

    /** Perfil atual: pontuações independentes, multiplicadas pela confiança (observações / mínimo). */
    public PlayerBehaviorProfile profile() {
        double confidence = Math.min(1, observed / config.minObservations());
        double seconds = Math.max(dTime, 4);
        double closeRatio = dClose / seconds;
        double farRatio = dFar / seconds;
        double coverRatio = dCover / seconds;
        double movingRatio = dMoving / seconds;
        double retreatRatio = dRetreatChecks < 1 ? 0 : dRetreats / dRetreatChecks;
        double blockRatio = dBlockTime / seconds;
        double lowHpRetreat = dLowHp < 0.5 ? 0 : dLowHpRetreat / dLowHp;

        double aggression = 0.40 * cap(dAttacks / seconds / 0.9) + 0.30 * cap(closeRatio / 0.6)
                + 0.15 * (dRetreatChecks < 1 ? 0.5 : 1 - retreatRatio) + 0.15 * cap(dRed / seconds / 0.05);
        double defense = 0.50 * cap(blockRatio / 0.35) + 0.30 * cap(dBlockSuccess / seconds / 0.2)
                + 0.20 * cap(dGray / seconds / 0.04);
        double evasion = 0.50 * cap(dDodges / seconds / 0.4) + 0.20 * cap(dPerfect / seconds / 0.12)
                + 0.30 * cap(movingRatio / 0.6);
        double caution = 0.40 * cap(farRatio / 0.6) + 0.35 * retreatRatio + 0.25 * cap(coverRatio / 0.3);
        double healing = 0.6 * cap(dPotions / seconds / 0.04) + 0.4 * lowHpRetreat;
        return new PlayerBehaviorProfile(cap(aggression) * confidence, cap(defense) * confidence,
                cap(evasion) * confidence, cap(caution) * confidence, cap(healing) * confidence, confidence);
    }

    /** Padrão mais forte da memória imediata (e o registra nas estatísticas quando novo). */
    public BehaviorPattern currentPattern() {
        BehaviorPattern pattern = patterns.strongestPattern();
        if (pattern != null && pattern.confidence() >= 0.4) {
            String name = pattern.describe();
            if (!name.equals(lastPattern)) {
                patternCounts.merge(name, 1, Integer::sum);
                lastPattern = name;
            }
        }
        return pattern;
    }

    /**
     * Direção de esquiva recorrente (decaída), com a fração das esquivas nessa direção.
     *
     * @return null com menos de 3 esquivas recentes ou sem direção predominante (menos de 50%)
     */
    public DirectionTendency dodgeTendency() {
        double total = 0;
        Direction best = null;
        double bestValue = 0;
        for (Map.Entry<Direction, Double> e : dDodgeDirections.entrySet()) {
            total += e.getValue();
            if (e.getValue() > bestValue) {
                best = e.getKey();
                bestValue = e.getValue();
            }
        }
        if (total < 2.5 || best == null || bestValue / total < 0.5) {
            return null;
        }
        return new DirectionTendency(best, bestValue / total);
    }

    /** Direção predominante e fração observada. */
    public record DirectionTendency(Direction direction, double share) {
    }

    private boolean rememberId(BehaviorEvent.Type type, long id) {
        Set<Long> ids = seenIds.computeIfAbsent(type, t -> new HashSet<>());
        if (!ids.add(id)) {
            return false;
        }
        idOrder.addLast(id);
        idTypes.addLast(type);
        if (idOrder.size() > REMEMBERED_IDS) {
            long oldId = idOrder.removeFirst();
            seenIds.get(idTypes.removeFirst()).remove(oldId);
        }
        return true;
    }

    private static double cap(double v) {
        return Math.max(0, Math.min(1, v));
    }

    // ---------- consultas ----------

    /** Região onde o jogador vem permanecendo (centro em px e fração do tempo), ou null. */
    public record CampingSpot(double x, double y, double share) {
    }

    /**
     * Região em que o jogador vem permanecendo: exige histórico ({@link #CAMPING_MIN_SECONDS}) e predominância
     * ({@link #CAMPING_SHARE}); uma passagem rápida não conta.
     */
    public CampingSpot campingSpot() {
        double total = 0;
        String best = null;
        double bestTime = 0;
        for (Map.Entry<String, Double> e : zoneTime.entrySet()) {
            total += e.getValue();
            if (e.getValue() > bestTime) {
                bestTime = e.getValue();
                best = e.getKey();
            }
        }
        if (best == null || total < CAMPING_MIN_SECONDS || bestTime / total < CAMPING_SHARE) {
            return null;
        }
        String[] cr = best.split(",");
        return new CampingSpot((Integer.parseInt(cr[0]) + 0.5) * ZONE_SIZE, (Integer.parseInt(cr[1]) + 0.5) * ZONE_SIZE,
                bestTime / total);
    }

    /** Segundos desde a última poção vista (grande se nunca viu). */
    public double secondsSincePotion() {
        return time - lastPotionTime;
    }

    public PatternDetector getPatterns() {
        return patterns;
    }

    public int getAttacks() {
        return attacks;
    }

    public int getAttacksLanded() {
        return attacksLanded;
    }

    public int getFrontalHits() {
        return frontalHits;
    }

    public int getBackHits() {
        return backHits;
    }

    public int getDodges() {
        return dodges;
    }

    public int getPerfectDodges() {
        return perfectDodges;
    }

    public int getBlocks() {
        return blocks;
    }

    public int getBlockSuccesses() {
        return blockSuccesses;
    }

    public double getAverageBlockTime() {
        return blocks == 0 ? 0 : blockTimeTotal / blocks;
    }

    public int getSpecials() {
        return specials;
    }

    public int getCombinations() {
        return combinations;
    }

    public int getPotions() {
        return potions;
    }

    public int getCounterAttacks() {
        return counterAttacks;
    }

    public int getRetreatsAfterAttack() {
        return retreatsAfterAttack;
    }

    public int getFlees() {
        return flees;
    }

    public int getMaxConsecutiveAttacks() {
        return maxConsecutiveAttacks;
    }

    public double getAverageAttackInterval() {
        return attackIntervalCount == 0 ? 0 : attackIntervalSum / attackIntervalCount;
    }

    public double getAverageAttackDistance() {
        return attackDistanceCount == 0 ? 0 : attackDistanceSum / attackDistanceCount;
    }

    public double getAverageDistance() {
        return distanceSamples == 0 ? 0 : distanceSum / distanceSamples;
    }

    public int getSamples() {
        return samples;
    }

    public int getCircularSamples() {
        return circularSamples;
    }

    public int getCoverSamples() {
        return coverSamples;
    }

    public int getWallSamples() {
        return wallSamples;
    }

    public int getMultiEngageSamples() {
        return multiEngageSamples;
    }

    public int getIsolateSamples() {
        return isolateSamples;
    }

    public int getDamageEvents() {
        return damageEvents;
    }

    public Map<Direction, Integer> getDodgeDirections() {
        return new EnumMap<>(dodgeDirections);
    }

    public Map<Direction, Integer> getAttackDirections() {
        return new EnumMap<>(attackDirections);
    }

    public int getFrequencies(ResonanceType type) {
        return frequencies.getOrDefault(type, 0);
    }

    public int getSpecialUses(ResonanceCombination combination) {
        return specialUses.getOrDefault(combination, 0);
    }

    /** Padrões identificados durante a partida e quantas vezes cada um voltou a ser o mais forte. */
    public Map<String, Integer> getPatternCounts() {
        return new LinkedHashMap<>(patternCounts);
    }

    /** Padrão mais vezes identificado, ou null. */
    public String getMostObservedPattern() {
        String best = null;
        int bestCount = 0;
        for (Map.Entry<String, Integer> e : patternCounts.entrySet()) {
            if (e.getValue() > bestCount) {
                best = e.getKey();
                bestCount = e.getValue();
            }
        }
        return best;
    }

    public double getTime() {
        return time;
    }
}
