package dungeonzero.ai.enemies;

import dungeonzero.ai.control.AIController;
import dungeonzero.ai.control.AIWorld;
import dungeonzero.ai.core.Personality;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.AIContext;
import dungeonzero.dungeon.Hazard;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.Projectile;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.caverns.CavernBoss;
import dungeonzero.entities.caverns.CorruptedSlime;
import dungeonzero.entities.caverns.FungalKeeper;
import dungeonzero.entities.caverns.SporePod;
import dungeonzero.utils.GameConfig;

/**
 * Mantenedor Fúngico — controle de área e dano contínuo (folha oficial: Lançar Esporos, Cogumelo Explosivo,
 * Infestação). Mantém distância média, recua quando o jogador encosta e golpeia com as garras se for preciso.
 * <ul>
 *   <li>Fase 1 (100–50%): esporos em leque de três, três cogumelos explosivos perto do jogador e poças de
 *       infestação;</li>
 *   <li>Fase 2 (abaixo de 50%): leque de cinco, anel de cogumelos em volta do jogador e infestação maior.</li>
 * </ul>
 * Os cogumelos aparecem no chão e só explodem depois do aviso: a resposta é sair do círculo.
 * <p>Controle territorial: o chefe defende o território em volta de onde nasceu. Esporângios (alvos secundários)
 * brotam na borda do território; enquanto houver algum vivo, o chefe regenera dentro do território se ficar
 * {@link #REGEN_DELAY} s sem levar dano. Quebrar um esporângio rompe o elo e o atordoa por um instante.
 * Invoca slimes corrompidos com aviso (no máximo {@link #MAX_SUMMONS} vivos). Para manter a reação justa, os
 * cogumelos não passam de {@link #MAX_BLASTS} avisos simultâneos.</p>
 * <p>1.4.1 — controle territorial mais legível:</p>
 * <ul>
 *   <li>Crescimento de fungos: cada esporângio vivo estende um rastro de micélio (poças temporárias que corrompem)
 *       em direção ao jogador, um passo a cada {@link #MYCELIUM_INTERVAL} s (até {@link #MYCELIUM_STEPS} passos).
 *       Quebrar o esporângio seca o rastro dele na hora — interação direta com o cenário;</li>
 *   <li>Janela sinalizada: depois da Infestação o chefe fica esgotado ({@link #EXHAUST_SECONDS} s de postura
 *       exposta, com o aviso "GUARDA ABERTA" na barra).</li>
 * </ul>
 */
public final class FungalKeeperAI extends BossBehavior {

    private static final int T = GameConfig.TILE_SIZE;
    public static final double MUSHROOM_WARNING = 1.3;
    private static final Strategy[] STRATEGIES = {
            Strategy.CHASE, Strategy.ATTACK, Strategy.BOLTS, Strategy.VOID_ZONE, Strategy.SLAM, Strategy.RETREAT,
            Strategy.REPOSITION, Strategy.WAIT, Strategy.AVOID_AREA
    };
    private static final Personality BIAS = new Personality(0.5, 0.8, 0.65, 0.5, 0.4, 0.45, 0.7);

    public static final double TERRITORY_RADIUS = 170;
    public static final double REGEN_DELAY = 2.5;
    /** Regeneração por segundo (fração da vida máxima) com o elo ativo. */
    public static final double REGEN_PER_SECOND = 0.012;
    public static final int MAX_PODS = 3;
    public static final double POD_INTERVAL = 16;
    public static final double POD_BREAK_STUN = 1.0;
    public static final int MAX_SUMMONS = 2;
    public static final double SUMMON_INTERVAL = 14;
    public static final double SUMMON_WARNING = 0.9;
    public static final int MAX_BLASTS = 9;
    public static final double MYCELIUM_INTERVAL = 4.0;
    public static final int MYCELIUM_STEPS = 4;
    public static final double MYCELIUM_STEP = 34;
    public static final double MYCELIUM_RADIUS = 20;
    public static final double MYCELIUM_SECONDS = 10;
    public static final double EXHAUST_SECONDS = 1.8;

    private int mushrooms;
    private double homeX = Double.NaN;
    private double homeY = Double.NaN;
    private double sinceHurt;
    private int lastHp = -1;
    private double regenBank;
    private double podTimer = 5;
    private int lastPods;
    private double summonTimer = 9;
    private double summonWarning;
    private int podsBroken;
    private int summons;
    private double regenerated;
    private final java.util.Map<Enemy, java.util.List<Hazard>> mycelium = new java.util.IdentityHashMap<>();
    private double myceliumTimer = MYCELIUM_INTERVAL;
    private int myceliumGrown;
    private int myceliumDried;
    private int exhaustions;

    @Override
    public Strategy[] strategies() {
        return STRATEGIES;
    }

    @Override
    public Personality speciesBias() {
        return BIAS;
    }

    public FungalKeeperAI() {
        cooldown(Strategy.BOLTS, 1.5);
        cooldown(Strategy.VOID_ZONE, 3.0);
        cooldown(Strategy.SLAM, 5.0);
    }

    /** Feitiços prontos têm prioridade: o controle de área é o jeito de lutar deste chefe. */
    @Override
    public boolean isEmergency(Strategy s, AIContext c) {
        return super.isEmergency(s, c) || (s == Strategy.BOLTS || s == Strategy.VOID_ZONE || s == Strategy.SLAM)
                && isAvailable(s, c);
    }

    @Override
    public boolean isAvailable(Strategy s, AIContext c) {
        return switch (s) {
            case BOLTS -> ready(s) && c.playerVisible() && c.canAttack() && c.distance() > 70;
            case VOID_ZONE, SLAM -> ready(s) && c.playerVisible() && c.canAttack() && c.distance() < 420;
            case FEINT, COUNTER, DEFEND, FLANK, HEAVY_ATTACK -> false;
            default -> super.isAvailable(s, c);
        };
    }

    @Override
    public double baseUtility(Strategy s, AIContext c) {
        return switch (s) {
            case BOLTS -> c.distance() > 120 ? 0.7 : 0.35;
            case VOID_ZONE -> 0.68;
            case SLAM -> 0.6;
            case RETREAT -> c.distance() < 70 ? 0.45 : 0.05;
            case ATTACK -> c.inStrikeRange() ? 0.55 : 0.1;
            case CHASE -> c.distance() > 260 ? 0.55 : 0.1;
            default -> super.baseUtility(s, c);
        };
    }

    @Override
    public double windupSeconds(Strategy s, AIController ctl) {
        return 0.5;
    }

    @Override
    public double recoverySeconds(Strategy s) {
        return s == Strategy.ATTACK ? 0.5 : 0.6;
    }

    @Override
    public double turnRateDegrees() {
        return 240;
    }

    @Override
    public boolean startSpecial(Strategy s, AIController ctl, AIWorld w) {
        boolean fury = phaseOf(ctl) >= 2;
        return switch (s) {
            case BOLTS -> {
                cooldown(s, fury ? 2.6 : 3.4);
                yield startCast(s, ctl, w, 0.5);
            }
            case VOID_ZONE -> {
                cooldown(s, fury ? 6.0 : 7.5);
                yield startCast(s, ctl, w, 0.65);
            }
            case SLAM -> {
                cooldown(s, fury ? 10.0 : 12.0);
                yield startCast(s, ctl, w, 0.7);
            }
            default -> false;
        };
    }

    @Override
    protected void release(Strategy s, AIController ctl, AIWorld w) {
        Enemy boss = ctl.getEnemy();
        Player p = w.player();
        boolean fury = phaseOf(ctl) >= 2;
        switch (s) {
            case BOLTS -> {
                int count = fury ? 5 : 3;
                double base = Math.atan2(p.getCenterY() - boss.getCenterY(), p.getCenterX() - boss.getCenterX());
                int damage = Math.max(1, (int) Math.round(boss.getAttack() * 0.55));
                for (int i = 0; i < count; i++) {
                    double a = base + (i - (count - 1) / 2.0) * 0.24;
                    w.room().getProjectiles().add(new Projectile(boss.getCenterX(), boss.getCenterY() - 12,
                            boss.getCenterX() + Math.cos(a) * 100, boss.getCenterY() - 12 + Math.sin(a) * 100,
                            170, damage, Enemy.nextAttackId(), boss).markCrystal());
                }
            }
            case VOID_ZONE -> {
                int damage = boss.getAttack();
                if (fury) {
                    for (int i = 0; i < 6; i++) {
                        double a = Math.PI * 2 * i / 6;
                        mushroom(w, p.getCenterX() + Math.cos(a) * 70, p.getCenterY() + Math.sin(a) * 52, damage);
                    }
                    mushroom(w, p.getCenterX(), p.getCenterY() + 6, damage);
                } else {
                    mushroom(w, p.getCenterX(), p.getCenterY() + 6, damage);
                    for (int i = 0; i < 2; i++) {
                        double a = ctl.getRandom().nextDouble() * Math.PI * 2;
                        mushroom(w, p.getCenterX() + Math.cos(a) * 80, p.getCenterY() + Math.sin(a) * 60, damage);
                    }
                }
            }
            case SLAM -> {
                int pools = fury ? 5 : 3;
                double r = fury ? 42 : 34;
                for (int i = 0; i < pools; i++) {
                    double a = Math.PI * 2 * i / pools + ctl.getRandom().nextDouble();
                    double d = i == 0 ? 0 : 70;
                    double x = p.getCenterX() + Math.cos(a) * d;
                    double y = p.getCenterY() + 8 + Math.sin(a) * d * 0.75;
                    if (!w.room().isSolid((int) (x / T), (int) (y / T))) {
                        w.room().getHazards().add(Hazard.pool(x, y, r, fury ? 6 : 5));
                    }
                }
                boss.exposePosture(EXHAUST_SECONDS); // esgotado depois da infestação: janela clara
                exhaustions++;
                if (exhaustions == 1) {
                    w.events().onBossMechanic(ctl, "esgotado depois da infestação — guarda aberta");
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void tick(AIController ctl, AIWorld w, double dt) {
        FungalKeeper boss = (FungalKeeper) ctl.getEnemy();
        if (Double.isNaN(homeX)) {
            homeX = boss.getCenterX();
            homeY = boss.getCenterY();
        }
        if (!boss.isAlive()) {
            boss.setRegeneration(false, 0);
            return;
        }
        int pods = 0;
        int slimes = 0;
        for (Enemy e : w.room().getEnemies()) {
            if (e.isAlive() && e instanceof SporePod) {
                pods++;
            } else if (e.isAlive() && e instanceof CorruptedSlime) {
                slimes++;
            }
        }
        if (pods < lastPods) { // esporângio quebrado: o elo se rompe
            podsBroken += lastPods - pods;
            boss.stun(POD_BREAK_STUN);
            w.events().onBossMechanic(ctl, "o elo com o esporângio se rompeu");
        }
        lastPods = pods;
        growMycelium(ctl, w, dt);
        // Regeneração condicionada: elo ativo, dentro do território e sem dano recente.
        if (lastHp >= 0 && boss.getHp() < lastHp) {
            sinceHurt = 0;
        } else {
            sinceHurt += dt;
        }
        boolean inside = Math.hypot(boss.getCenterX() - homeX, boss.getCenterY() - homeY) <= TERRITORY_RADIUS;
        boolean regen = pods > 0 && inside && sinceHurt >= REGEN_DELAY && boss.getHp() < boss.getMaxHp()
                && !boss.isStunned();
        if (regen) {
            regenBank += boss.getMaxHp() * REGEN_PER_SECOND * dt;
            int heal = (int) regenBank;
            if (heal > 0) {
                regenBank -= heal;
                regenerated += heal;
                boss.restoreHp(boss.getHp() + heal);
            }
        }
        lastHp = boss.getHp();
        boss.setRegeneration(regen, pods);
        // Novos esporângios na borda do território (no máximo MAX_PODS).
        podTimer -= dt;
        if (podTimer <= 0) {
            podTimer = POD_INTERVAL;
            int wanted = phaseOf(ctl) >= 2 ? MAX_PODS : 2;
            for (int i = pods; i < wanted; i++) {
                double a = ctl.getRandom().nextDouble() * Math.PI * 2;
                double x = homeX + Math.cos(a) * TERRITORY_RADIUS * 0.85;
                double y = homeY + Math.sin(a) * TERRITORY_RADIUS * 0.65;
                if (!w.room().isSolid((int) Math.floor(x / T), (int) Math.floor(y / T))) {
                    w.room().queueSpawn(new SporePod(x - 8, y - 6));
                }
            }
            if (pods < wanted) {
                w.events().onBossMechanic(ctl, "esporângios brotam no território");
            }
        }
        // Invocação anunciada de slimes (aviso com a pose de conjuração).
        if (summonWarning > 0) {
            summonWarning -= dt;
            boss.setPose(CavernBoss.Pose.CAST, 1 - summonWarning / SUMMON_WARNING);
            if (summonWarning <= 0) {
                boss.setPose(CavernBoss.Pose.NONE, 0);
                Difficulty d = Difficulty.NORMAL;
                for (int i = slimes; i < MAX_SUMMONS; i++) {
                    double a = Math.PI * (0.5 + i);
                    double x = boss.getCenterX() + Math.cos(a) * 44;
                    double y = boss.getCenterY() + Math.sin(a) * 30;
                    if (!w.room().isSolid((int) Math.floor(x / T), (int) Math.floor(y / T))) {
                        w.room().queueSpawn(new CorruptedSlime(x - 10, y - 8, d));
                        summons++;
                    }
                }
            }
        } else {
            summonTimer -= dt;
            if (summonTimer <= 0 && slimes < MAX_SUMMONS && !isCasting() && !boss.isWindingUp()) {
                summonTimer = phaseOf(ctl) >= 2 ? SUMMON_INTERVAL * 0.8 : SUMMON_INTERVAL;
                summonWarning = SUMMON_WARNING;
                w.events().onBossMechanic(ctl, "invoca criaturas da infestação");
            }
        }
    }

    /**
     * Micélio: cada esporângio vivo estende o próprio rastro em direção ao jogador; esporângio quebrado seca o rastro.
     */
    private void growMycelium(AIController ctl, AIWorld w, double dt) {
        java.util.Iterator<java.util.Map.Entry<Enemy, java.util.List<Hazard>>> it = mycelium.entrySet().iterator();
        while (it.hasNext()) {
            java.util.Map.Entry<Enemy, java.util.List<Hazard>> e = it.next();
            if (!e.getKey().isAlive()) {
                for (Hazard h : e.getValue()) {
                    if (!h.isExpired()) {
                        h.extinguish();
                        myceliumDried++;
                    }
                }
                it.remove();
            }
        }
        myceliumTimer -= dt;
        if (myceliumTimer > 0) {
            return;
        }
        myceliumTimer = phaseOf(ctl) >= 2 ? MYCELIUM_INTERVAL * 0.75 : MYCELIUM_INTERVAL;
        Player p = w.player();
        for (Enemy e : w.room().getEnemies()) {
            if (!(e instanceof SporePod) || !e.isAlive()) {
                continue;
            }
            java.util.List<Hazard> trail = mycelium.computeIfAbsent(e, k -> new java.util.ArrayList<>());
            trail.removeIf(Hazard::isExpired);
            if (trail.size() >= MYCELIUM_STEPS) {
                continue;
            }
            double dx = p.getCenterX() - e.getCenterX();
            double dy = p.getCenterY() - e.getCenterY();
            double len = Math.max(1, Math.hypot(dx, dy));
            double d = MYCELIUM_STEP * (trail.size() + 1);
            if (d > len) {
                continue;
            }
            double x = e.getCenterX() + dx / len * d;
            double y = e.getCenterY() + dy / len * d;
            if (w.room().isSolid((int) Math.floor(x / T), (int) Math.floor(y / T))) {
                continue;
            }
            Hazard h = Hazard.pool(x, y, MYCELIUM_RADIUS, MYCELIUM_SECONDS).markMycelium();
            w.room().getHazards().add(h);
            trail.add(h);
            myceliumGrown++;
        }
    }

    public int getMyceliumGrown() {
        return myceliumGrown;
    }

    public int getMyceliumDried() {
        return myceliumDried;
    }

    public int getExhaustions() {
        return exhaustions;
    }

    private static int activeBlasts(AIWorld w) {
        int n = 0;
        for (Hazard h : w.room().getHazards()) {
            if (h.getKind() == Hazard.Kind.BLAST) {
                n++;
            }
        }
        return n;
    }

    public int getPodsBroken() {
        return podsBroken;
    }

    public int getSummons() {
        return summons;
    }

    public double getRegenerated() {
        return regenerated;
    }

    private void mushroom(AIWorld w, double x, double y, int damage) {
        if (w.room().isSolid((int) Math.floor(x / T), (int) Math.floor(y / T)) || activeBlasts(w) >= MAX_BLASTS) {
            return;
        }
        mushrooms++;
        w.room().getHazards().add(Hazard.blast(x, y, 44, MUSHROOM_WARNING, damage));
    }

    public int getMushrooms() {
        return mushrooms;
    }
}
