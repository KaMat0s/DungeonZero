package dungeonzero.ai.enemies;

import dungeonzero.ai.control.AIController;
import dungeonzero.ai.control.AIWorld;
import dungeonzero.ai.core.AIState;
import dungeonzero.ai.core.Personality;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.AIContext;
import dungeonzero.dungeon.Hazard;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.caverns.CavernBoss;
import dungeonzero.entities.caverns.DesecratedKnight;
import dungeonzero.utils.GameConfig;

import java.util.Random;

/**
 * Cavaleiro Profanado — posturas de combate e os quatro ataques da folha oficial, liberados por fase.
 * <p>Posturas ({@link DesecratedKnight.Stance}), trocadas com aviso de 0,7 s (guarda aberta durante a troca):</p>
 * <ul>
 *   <li>Vanguarda: golpes rápidos (preparação 0,4 s) e investidas; sem escudo. Assume quando o jogador mantém
 *       distância ou depois de muito tempo no Baluarte;</li>
 *   <li>Baluarte: escudo à frente (35% do dano passa), lento, contra-ataca quem insiste de frente
 *       (preparação 0,35 s); aberto pelos lados e às costas. Assume quando o jogador está agressivo;</li>
 *   <li>Ruína (fase 3, fixa): golpes pesados lentos e cristais; postura exposta depois de cada combinação.</li>
 * </ul>
 * Ataques por fase:
 * <ul>
 *   <li>Fase 1 (100–70%): ataque horizontal e ataque pesado (golpes de espada anunciados);</li>
 *   <li>Fase 2 (70–35%): investida e ataque de corrupção (linha de cristais que brotam do chão na direção do
 *       jogador); o ataque pesado abre rachaduras de cristal à frente; a arena ganha regiões contaminadas;</li>
 *   <li>Fase 3 (abaixo de 35%): anel de cristais em volta de si, três linhas de corrupção em leque e o combo
 *       investida + golpe pesado. Depois do anel e do combo a postura fica exposta (janela de quebra).</li>
 * </ul>
 * 1.4.1 — duelista:
 * <ul>
 *   <li>Mudança de ritmo: na Vanguarda, a cada {@link #DELAYED_EVERY} golpes rápidos um sai retardado
 *       ({@link #DELAYED_WINDUP} s) — quem esquiva no tempo do golpe rápido erra a esquiva;</li>
 *   <li>Exploração de erros: golpe do jogador no vazio a menos de {@link #PUNISH_RANGE} px vira uma estocada curta
 *       anunciada ({@link #PUNISH_WINDUP} s). Reage ao golpe já executado, nunca ao comando antes dele;</li>
 *   <li>Resposta defensiva/ofensiva (fase 2+): três golpes sofridos em {@link #DISENGAGE_WINDOW} s na Vanguarda
 *       fazem o cavaleiro recuar e emendar uma investida anunciada.</li>
 * </ul>
 */
public final class DesecratedKnightAI extends BossBehavior {

    private static final int T = GameConfig.TILE_SIZE;
    private static final Strategy[] STRATEGIES = {
            Strategy.CHASE, Strategy.ATTACK, Strategy.HEAVY_ATTACK, Strategy.CHARGE, Strategy.VOID_ZONE,
            Strategy.SLAM, Strategy.WAIT, Strategy.REPOSITION, Strategy.AVOID_AREA
    };
    private static final Personality BIAS = new Personality(0.65, 0.95, 0.55, 0.3, 0.5, 0.6, 0.75);

    /** Tempo mínimo numa postura antes de uma troca motivada pelo jogador (sem reagir a uma única ação). */
    public static final double MIN_STANCE_SECONDS = 3.5;
    public static final double COUNTER_WINDUP = 0.35;
    public static final double COUNTER_COOLDOWN = 1.6;
    public static final int DELAYED_EVERY = 3;
    public static final double DELAYED_WINDUP = 0.8;
    public static final double PUNISH_RANGE = 140;
    public static final double PUNISH_WINDUP = 0.45;
    public static final double PUNISH_COOLDOWN = 4.5;
    public static final int DISENGAGE_HITS = 3;
    public static final double DISENGAGE_WINDOW = 2.0;
    public static final double DISENGAGE_SECONDS = 0.3;
    public static final double DISENGAGE_SPEED = 230;
    public static final double DISENGAGE_COOLDOWN = 9.0;
    public static final double DISENGAGE_LUNGE_WINDUP = 0.55;
    /** Dano das respostas (fração do ataque): a punição fere menos que a investida cheia (1,3). */
    public static final double PUNISH_DAMAGE = 0.8;
    public static final double LUNGE_DAMAGE = 1.0;

    private boolean heavyWinding;
    private int spikeLines;
    private double stanceTime;
    private double counterCooldown;
    private int counters;
    private boolean wasShifting;
    private DesecratedKnight.Stance currentStance = DesecratedKnight.Stance.VANGUARD;
    private int normalStrikes;
    private int delayedStrikes;
    private boolean prevWinding;
    private boolean wasPlayerSwinging;
    private int swingStartHp;
    private boolean swingNear;
    private double punishCooldown;
    private int punishes;
    private final double[] hitTimes = {-99, -99, -99};
    private int hitIndex;
    private int lastHp = -1;
    private double clock;
    private double disengageCooldown;
    private int disengages;
    private boolean lungePending;

    @Override
    public Strategy[] strategies() {
        return STRATEGIES;
    }

    @Override
    public Personality speciesBias() {
        return BIAS;
    }

    public DesecratedKnightAI() {
        cooldown(Strategy.CHARGE, 2.0);
        cooldown(Strategy.VOID_ZONE, 3.5);
        cooldown(Strategy.SLAM, 2.5);
    }

    /** Ataques especiais prontos têm prioridade (ritmo do chefe definido pelas recargas). */
    @Override
    public boolean isEmergency(Strategy s, AIContext c) {
        return super.isEmergency(s, c) || (s == Strategy.VOID_ZONE || s == Strategy.SLAM
                || s == Strategy.CHARGE && c.distance() > 150) && isAvailable(s, c);
    }

    @Override
    public boolean isAvailable(Strategy s, AIContext c) {
        int phase = c.phase();
        return switch (s) {
            case CHARGE -> phase >= 2 && ready(s) && stanceOf(c) == DesecratedKnight.Stance.VANGUARD && c.playerVisible() && c.canAttack() && c.distance() > 100
                    && c.distance() < 340;
            case VOID_ZONE -> phase >= 2 && ready(s) && c.playerVisible() && c.canAttack() && c.distance() < 380;
            case SLAM -> phase >= 3 && ready(s) && c.playerVisible() && c.canAttack() && c.distance() < 110;
            case FEINT, COUNTER, DEFEND, FLANK, RETREAT -> false;
            default -> super.isAvailable(s, c);
        };
    }

    @Override
    public double baseUtility(Strategy s, AIContext c) {
        return switch (s) {
            case CHARGE -> c.distance() > 140 ? 0.72 : 0.3;
            case VOID_ZONE -> c.distance() > 90 ? 0.66 : 0.4;
            case SLAM -> 0.82;
            case HEAVY_ATTACK -> super.baseUtility(s, c) + (stanceOf(c) == DesecratedKnight.Stance.RUIN ? 0.3 : 0.15);
            default -> super.baseUtility(s, c);
        };
    }

    /** Tempos de preparação diferentes por postura: a leitura do golpe muda junto com a postura. */
    @Override
    public double windupSeconds(Strategy s, AIController ctl) {
        DesecratedKnight.Stance stance = ((DesecratedKnight) ctl.getEnemy()).getStance();
        return switch (stance) {
            case VANGUARD -> s == Strategy.HEAVY_ATTACK ? 0.7 : nextNormalDelayed() ? DELAYED_WINDUP : 0.4;
            case BULWARK -> s == Strategy.HEAVY_ATTACK ? 0.85 : 0.55;
            case RUIN -> s == Strategy.HEAVY_ATTACK ? 0.8 : 0.5;
        };
    }

    /** O próximo golpe rápido da Vanguarda sai retardado (ritmo fixo e aprendível, não sorteado). */
    private boolean nextNormalDelayed() {
        return normalStrikes % DELAYED_EVERY == DELAYED_EVERY - 1;
    }

    /** Postura vista na última atualização (o contexto da decisão não carrega a entidade). */
    private DesecratedKnight.Stance stanceOf(AIContext c) {
        return currentStance;
    }

    @Override
    public double recoverySeconds(Strategy s) {
        return switch (s) {
            case HEAVY_ATTACK, SLAM -> 0.9;
            case CHARGE -> 0.8;
            default -> 0.45;
        };
    }

    @Override
    public double turnRateDegrees() {
        return 200;
    }

    @Override
    public boolean startSpecial(Strategy s, AIController ctl, AIWorld w) {
        boolean late = phaseOf(ctl) >= 3;
        return switch (s) {
            case CHARGE -> {
                cooldown(s, late ? 4.5 : 6.0);
                yield startCharge(ctl, w, late ? 0.55 : 0.7, 340, 0.6);
            }
            case VOID_ZONE -> {
                cooldown(s, late ? 5.0 : 7.0);
                yield startCast(s, ctl, w, 0.6);
            }
            case SLAM -> {
                cooldown(s, 8.0);
                yield startCast(s, ctl, w, 0.75);
            }
            default -> false;
        };
    }

    @Override
    protected void release(Strategy s, AIController ctl, AIWorld w) {
        Enemy boss = ctl.getEnemy();
        int damage = (int) Math.round(boss.getAttack() * 0.8);
        Player p = w.player();
        if (s == Strategy.RETREAT) {
            lungePending = true; // recuo terminado: a investida vem em seguida, com o aviso dela
            return;
        }
        if (s == Strategy.VOID_ZONE) {
            double base = Math.atan2(p.getCenterY() - boss.getCenterY(), p.getCenterX() - boss.getCenterX());
            double[] angles = phaseOf(ctl) >= 3 ? new double[]{base - 0.45, base, base + 0.45} : new double[]{base};
            for (double a : angles) {
                spikeLine(w, boss, a, damage);
            }
        } else if (s == Strategy.SLAM) {
            for (int i = 0; i < 10; i++) {
                double a = Math.PI * 2 * i / 10;
                w.room().getHazards().add(Hazard.spike(boss.getCenterX() + Math.cos(a) * 62,
                        boss.getCenterY() + 6 + Math.sin(a) * 46, 22, 0.4, damage));
            }
            boss.exposePosture(1.6); // depois do anel, a guarda fica aberta
        }
    }

    /** Linha de cristais que brotam um depois do outro, partindo do cavaleiro. */
    private void spikeLine(AIWorld w, Enemy boss, double angle, int damage) {
        spikeLines++;
        for (int i = 1; i <= 7; i++) {
            double d = 30 + i * 34;
            double x = boss.getCenterX() + Math.cos(angle) * d;
            double y = boss.getCenterY() + 6 + Math.sin(angle) * d;
            if (w.room().isSolid((int) Math.floor(x / T), (int) Math.floor(y / T))) {
                break;
            }
            w.room().getHazards().add(Hazard.spike(x, y, 20, 0.35 + i * 0.09, damage));
        }
    }

    @Override
    protected boolean afterCharge(AIController ctl, AIWorld w) {
        if (phaseOf(ctl) < 3) {
            return false;
        }
        Enemy boss = ctl.getEnemy();
        boss.faceToward(w.player().getCenterX(), w.player().getCenterY());
        if (!boss.beginWindup(Enemy.StrikeKind.HEAVY, 0.55)) {
            return false;
        }
        boss.exposePosture(0.55 + 1.3); // combo: comprometido até o fim do golpe
        ctl.setState(AIState.WINDUP);
        ctl.setStrikeStrategy(Strategy.HEAVY_ATTACK);
        return true;
    }

    @Override
    protected void tick(AIController ctl, AIWorld w, double dt) {
        updateStance(ctl, w, dt);
        duel(ctl, w, dt);
        Enemy boss = ctl.getEnemy();
        if (boss.isWindingUp() && boss.getWindupKind() == Enemy.StrikeKind.HEAVY) {
            heavyWinding = true;
        } else if (heavyWinding && !boss.isWindingUp()) {
            heavyWinding = false;
            if (phaseOf(ctl) >= 2 && boss.isAlive()) {
                // Impacto do golpe pesado: rachadura de cristal à frente (como na folha).
                double a = Math.atan2(boss.getFacingY(), boss.getFacingX());
                int damage = (int) Math.round(boss.getAttack() * 0.6);
                for (int i = 1; i <= 3; i++) {
                    w.room().getHazards().add(Hazard.spike(boss.getCenterX() + Math.cos(a) * (30 + i * 26),
                            boss.getCenterY() + 6 + Math.sin(a) * (30 + i * 26), 18, 0.15 + i * 0.08, damage));
                }
            }
        }
    }

    /** Livre para começar uma resposta: nada em andamento. */
    private boolean free(DesecratedKnight knight, AIController ctl) {
        return knight.isAlive() && !knight.isStunned() && !knight.isShiftingStance() && !knight.isWindingUp()
                && !isCasting() && !isCharging() && !isTelegraphingCharge() && ctl.getState() != AIState.WINDUP;
    }

    /** Ritmo, exploração de erros e recuo do duelista (1.4.1). */
    private void duel(AIController ctl, AIWorld w, double dt) {
        DesecratedKnight knight = (DesecratedKnight) ctl.getEnemy();
        Player p = w.player();
        clock += dt;
        punishCooldown = Math.max(0, punishCooldown - dt);
        disengageCooldown = Math.max(0, disengageCooldown - dt);
        // Ritmo: conta os golpes rápidos da Vanguarda quando a preparação começa.
        boolean winding = knight.isWindingUp();
        if (winding && !prevWinding && knight.getWindupKind() == Enemy.StrikeKind.NORMAL
                && knight.getStance() == DesecratedKnight.Stance.VANGUARD && ctl.getStrikeStrategy() == Strategy.ATTACK) {
            if (nextNormalDelayed()) {
                delayedStrikes++;
                if (delayedStrikes == 1) {
                    w.events().onBossMechanic(ctl, "golpe retardado: espere a lâmina descer");
                }
            }
            normalStrikes++;
        }
        prevWinding = winding;
        if (!knight.isAlive() || knight.isStunned()) {
            lungePending = false;
            wasPlayerSwinging = p.isSwinging();
            return;
        }
        // Recuo em andamento: afasta-se do jogador durante a conjuração.
        if (castingStrategy() == Strategy.RETREAT) {
            double dx = knight.getCenterX() - p.getCenterX();
            double dy = knight.getCenterY() - p.getCenterY();
            double len = Math.max(1, Math.hypot(dx, dy));
            w.collision().move(knight, dx / len * DISENGAGE_SPEED * dt, dy / len * DISENGAGE_SPEED * dt, w.room());
        }
        if (lungePending && !isCasting() && !isCharging() && !knight.isWindingUp()) {
            lungePending = false;
            startCharge(ctl, w, DISENGAGE_LUNGE_WINDUP, 340, 0.55, LUNGE_DAMAGE);
        }
        // Golpe sofrido: guarda os instantes para o recuo.
        if (lastHp >= 0 && knight.getHp() < lastHp) {
            hitTimes[hitIndex] = clock;
            hitIndex = (hitIndex + 1) % hitTimes.length;
        }
        lastHp = knight.getHp();
        // Golpe do jogador no vazio, perto: estocada curta anunciada.
        double distance = Math.hypot(p.getCenterX() - knight.getCenterX(), p.getCenterY() - knight.getCenterY());
        boolean swinging = p.isSwinging();
        if (swinging && !wasPlayerSwinging) {
            swingStartHp = knight.getHp();
            swingNear = distance < PUNISH_RANGE;
        } else if (!swinging && wasPlayerSwinging && swingNear && knight.getHp() == swingStartHp
                && punishCooldown <= 0 && free(knight, ctl)) {
            punishCooldown = PUNISH_COOLDOWN;
            punishes++;
            if (startCharge(ctl, w, PUNISH_WINDUP, 300, 0.32, PUNISH_DAMAGE) && punishes == 1) {
                w.events().onBossMechanic(ctl, "pune o golpe no vazio");
            }
        }
        wasPlayerSwinging = swinging;
        // Pressionado de perto na Vanguarda (fase 2+): recua e prepara a investida.
        double oldest = Double.MAX_VALUE;
        for (double t : hitTimes) {
            oldest = Math.min(oldest, t);
        }
        if (phaseOf(ctl) >= 2 && knight.getStance() == DesecratedKnight.Stance.VANGUARD && disengageCooldown <= 0
                && clock - oldest <= DISENGAGE_WINDOW && distance < 110 && free(knight, ctl)) {
            disengageCooldown = DISENGAGE_COOLDOWN;
            disengages++;
            java.util.Arrays.fill(hitTimes, -99);
            startCast(Strategy.RETREAT, ctl, w, DISENGAGE_SECONDS);
            w.events().onBossMechanic(ctl, "recua e prepara a investida");
        }
    }

    public int getDelayedStrikes() {
        return delayedStrikes;
    }

    public int getNormalStrikes() {
        return normalStrikes;
    }

    public int getPunishes() {
        return punishes;
    }

    public int getDisengages() {
        return disengages;
    }

    /**
     * Troca de postura pelo comportamento observado (histórico, não uma ação isolada) e contra-ataque do Baluarte.
     */
    private void updateStance(AIController ctl, AIWorld w, double dt) {
        DesecratedKnight knight = (DesecratedKnight) ctl.getEnemy();
        counterCooldown = Math.max(0, counterCooldown - dt);
        currentStance = knight.getStance();
        if (knight.isShiftingStance()) {
            knight.setAttackCooldown(Math.max(knight.getAttackCooldown(), 0.25)); // não ataca durante a troca
            knight.setPose(CavernBoss.Pose.CAST, 0.5); // ergue a lâmina: aviso visível da troca
            wasShifting = true;
            return;
        }
        if (wasShifting) {
            wasShifting = false;
            if (!isCasting()) {
                knight.setPose(CavernBoss.Pose.NONE, 0);
            }
        }
        stanceTime += dt;
        if (!knight.isAlive() || knight.isStunned() || isCasting() || isCharging() || isTelegraphingCharge()
                || knight.isWindingUp()) {
            return;
        }
        DesecratedKnight.Stance current = knight.getStance();
        if (current == DesecratedKnight.Stance.BULWARK && knight.consumeFrontalBlocks() > 0 && counterCooldown <= 0) {
            knight.faceToward(w.player().getCenterX(), w.player().getCenterY());
            knight.setAttackCooldown(0);
            if (knight.beginWindup(Enemy.StrikeKind.NORMAL, COUNTER_WINDUP)) {
                counters++;
                counterCooldown = COUNTER_COOLDOWN;
                ctl.setState(AIState.WINDUP);
                ctl.setStrikeStrategy(Strategy.COUNTER);
                return;
            }
        }
        if (current == DesecratedKnight.Stance.RUIN || stanceTime < MIN_STANCE_SECONDS) {
            return;
        }
        double aggression = ctl.getWitness().profile().aggression();
        double distance = ctl.getWitness().getAverageDistance();
        DesecratedKnight.Stance next = null;
        if (current == DesecratedKnight.Stance.VANGUARD && (stanceTime > 10 || aggression > 0.55)) {
            next = DesecratedKnight.Stance.BULWARK;
        } else if (current == DesecratedKnight.Stance.BULWARK && (stanceTime > 8 || distance > 160)) {
            next = DesecratedKnight.Stance.VANGUARD;
        }
        if (next != null) {
            shift(ctl, w, next);
        }
    }

    private void shift(AIController ctl, AIWorld w, DesecratedKnight.Stance next) {
        DesecratedKnight knight = (DesecratedKnight) ctl.getEnemy();
        if (knight.beginStanceShift(next)) {
            stanceTime = 0;
            w.events().onBossMechanic(ctl, "postura de " + next.getDisplayName());
        }
    }

    @Override
    protected void onPhase(AIController ctl, AIWorld w, int phase) {
        if (phase == 3) {
            shift(ctl, w, DesecratedKnight.Stance.RUIN);
        }
        if (phase == 2) {
            // A profanação se espalha: regiões contaminadas na arena.
            Random r = ctl.getRandom();
            for (int i = 0; i < 3; i++) {
                double x = (5 + r.nextInt(20)) * T;
                double y = (4 + r.nextInt(12)) * T;
                if (!w.room().isSolid((int) (x / T), (int) (y / T))) {
                    w.room().getHazards().add(Hazard.patch(x, y, 40));
                }
            }
        }
    }

    public int getCounters() {
        return counters;
    }

    public int getSpikeLines() {
        return spikeLines;
    }

    /** Entidade controlada (para os testes e a interface). */
    public static boolean controls(Enemy e) {
        return e instanceof DesecratedKnight;
    }
}
