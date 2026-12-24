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
import dungeonzero.entities.caverns.CorruptionCrystal;
import dungeonzero.entities.caverns.Malakar;
import dungeonzero.utils.GameConfig;

/**
 * Malakar — chefe final (andar 20). Três fases (documento da expansão):
 * <ul>
 *   <li>O Despertar (100–70%): esmagamentos (golpes normais e pesados), ondas de choque (anel que se expande —
 *       esquive através dele), projéteis cristalinos em leque e investidas;</li>
 *   <li>A Corrupção (70–35%): quatro cristais destrutíveis surgem na arena e o fortalecem (metade do dano) até
 *       serem quebrados — quebrar todos expõe o núcleo e o faz cambalear; a arena se contamina; a investida
 *       termina em onda de choque (ataque combinado);</li>
 *   <li>O Colapso (abaixo de 35%): núcleo instável — ondas de corrupção (linhas de cristais em várias direções),
 *       ondas de choque duplas e, depois de cada combinação, o núcleo fica exposto (dano extra).</li>
 * </ul>
 * Todo ataque é anunciado; a dificuldade vem das combinações e do controle de espaço, não da vida.
 * <p>1.4.1 — identidade da corrupção:</p>
 * <ul>
 *   <li>Pulsos dos cristais (fase 2): um cristal vivo por vez, em rodízio a cada {@link #PULSE_INTERVAL} s, ergue um
 *       anel de lascas anunciado ({@link #PULSE_WARNING} s) e deixa uma poça de corrupção — chegar perto dos cristais
 *       exige ler o pulso;</li>
 *   <li>Transição para o Colapso: os cristais que sobraram implodem (explosões anunciadas, {@link #IMPLODE_WARNING} s)
 *       e quatro rachaduras de cristal partem do núcleo em cruz;</li>
 *   <li>Ressonância no Colapso: com o núcleo exposto, uma habilidade de Ressonância o desestabiliza — o núcleo fica
 *       exposto mais {@link Malakar#RESONANCE_EXTENSION} s (uma vez por exposição).</li>
 * </ul>
 */
public final class MalakarAI extends BossBehavior {

    private static final int T = GameConfig.TILE_SIZE;
    private static final Strategy[] STRATEGIES = {
            Strategy.CHASE, Strategy.ATTACK, Strategy.HEAVY_ATTACK, Strategy.SLAM, Strategy.BOLTS, Strategy.CHARGE,
            Strategy.VOID_ZONE, Strategy.WAIT, Strategy.AVOID_AREA
    };
    private static final Personality BIAS = new Personality(0.7, 1.0, 0.55, 0.2, 0.4, 0.65, 0.85);
    /** Posições dos cristais (tiles) na arena padrão dos chefes. */
    private static final int[][] CRYSTAL_TILES = {{9, 4}, {20, 4}, {9, 15}, {20, 15}};

    public static final double PULSE_INTERVAL = 5.5;
    public static final double PULSE_WARNING = 0.8;
    public static final double PULSE_RADIUS = 46;
    public static final double IMPLODE_WARNING = 1.0;
    private boolean crystalsSpawned;
    private double pulseTimer = PULSE_INTERVAL;
    private int pulseIndex;
    private int pulses;
    private int implosions;
    private int cracks;
    private boolean crystalsSeen;
    private int lastCrystals;
    private int waves;
    private double secondWaveTimer;

    @Override
    public Strategy[] strategies() {
        return STRATEGIES;
    }

    @Override
    public Personality speciesBias() {
        return BIAS;
    }

    public MalakarAI() {
        cooldown(Strategy.SLAM, 2.0);
        cooldown(Strategy.BOLTS, 3.5);
        cooldown(Strategy.CHARGE, 5.0);
        cooldown(Strategy.VOID_ZONE, 1.5);
    }

    /** Ataques especiais prontos têm prioridade (ritmo do chefe definido pelas recargas). */
    @Override
    public boolean isEmergency(Strategy s, AIContext c) {
        return super.isEmergency(s, c) || (s == Strategy.SLAM || s == Strategy.BOLTS || s == Strategy.CHARGE
                || s == Strategy.VOID_ZONE) && isAvailable(s, c);
    }

    @Override
    public boolean isAvailable(Strategy s, AIContext c) {
        int phase = c.phase();
        return switch (s) {
            case SLAM -> ready(s) && c.playerVisible() && c.canAttack() && c.distance() < 200;
            case BOLTS -> ready(s) && c.playerVisible() && c.canAttack() && c.distance() > 110;
            case CHARGE -> ready(s) && c.playerVisible() && c.canAttack() && c.distance() > 120
                    && c.distance() < 380;
            case VOID_ZONE -> phase >= 3 && ready(s) && c.playerVisible() && c.canAttack();
            case FEINT, COUNTER, DEFEND, FLANK, RETREAT, REPOSITION -> false;
            default -> super.isAvailable(s, c);
        };
    }

    @Override
    public double baseUtility(Strategy s, AIContext c) {
        return switch (s) {
            case SLAM -> c.distance() < 120 ? 0.8 : 0.5;
            case BOLTS -> c.distance() > 160 ? 0.66 : 0.3;
            case CHARGE -> c.distance() > 180 ? 0.62 : 0.25;
            case VOID_ZONE -> 0.75;
            case HEAVY_ATTACK -> super.baseUtility(s, c) + 0.15;
            default -> super.baseUtility(s, c);
        };
    }

    @Override
    public double windupSeconds(Strategy s, AIController ctl) {
        boolean late = phaseOf(ctl) >= 3;
        return s == Strategy.HEAVY_ATTACK ? (late ? 0.75 : 0.9) : (late ? 0.5 : 0.6);
    }

    @Override
    public double recoverySeconds(Strategy s) {
        return s == Strategy.HEAVY_ATTACK || s == Strategy.SLAM ? 1.0 : 0.6;
    }

    @Override
    public double turnRateDegrees() {
        return 150;
    }

    @Override
    public boolean startSpecial(Strategy s, AIController ctl, AIWorld w) {
        int phase = phaseOf(ctl);
        return switch (s) {
            case SLAM -> {
                cooldown(s, phase >= 3 ? 5.0 : 6.5);
                yield startCast(s, ctl, w, 0.85);
            }
            case BOLTS -> {
                cooldown(s, phase >= 2 ? 4.0 : 5.0);
                yield startCast(s, ctl, w, 0.6);
            }
            case CHARGE -> {
                cooldown(s, 7.0);
                yield startCharge(ctl, w, 0.8, 360, 0.7);
            }
            case VOID_ZONE -> {
                cooldown(s, 7.5);
                yield startCast(s, ctl, w, 0.9);
            }
            default -> false;
        };
    }

    @Override
    protected void release(Strategy s, AIController ctl, AIWorld w) {
        Enemy boss = ctl.getEnemy();
        Player p = w.player();
        int phase = phaseOf(ctl);
        switch (s) {
            case SLAM -> {
                shockwave(w, boss);
                if (phase >= 3) {
                    secondWaveTimer = 0.6; // onda dupla no colapso
                }
            }
            case BOLTS -> {
                int count = phase >= 2 ? 7 : 5;
                double base = Math.atan2(p.getCenterY() - boss.getCenterY(), p.getCenterX() - boss.getCenterX());
                int damage = Math.max(1, (int) Math.round(boss.getAttack() * 0.5));
                for (int i = 0; i < count; i++) {
                    double a = base + (i - (count - 1) / 2.0) * 0.18;
                    w.room().getProjectiles().add(new Projectile(boss.getCenterX(), boss.getCenterY() - 30,
                            boss.getCenterX() + Math.cos(a) * 100, boss.getCenterY() - 30 + Math.sin(a) * 100,
                            215, damage, Enemy.nextAttackId(), boss).markCrystal());
                }
            }
            case VOID_ZONE -> {
                // Ondas de corrupção: linhas de cristais em oito direções; o núcleo fica exposto logo depois.
                int damage = (int) Math.round(boss.getAttack() * 0.75);
                for (int dir = 0; dir < 8; dir++) {
                    double a = Math.PI * 2 * dir / 8 + (waves % 2) * Math.PI / 8;
                    for (int i = 1; i <= 8; i++) {
                        double d = 40 + i * 34;
                        double x = boss.getCenterX() + Math.cos(a) * d;
                        double y = boss.getCenterY() + 8 + Math.sin(a) * d * 0.8;
                        if (w.room().isSolid((int) Math.floor(x / T), (int) Math.floor(y / T))) {
                            break;
                        }
                        w.room().getHazards().add(Hazard.spike(x, y, 18, 0.45 + i * 0.08, damage));
                    }
                }
                waves++;
                ((Malakar) boss).exposeCore(2.5);
            }
            default -> {
            }
        }
    }

    private void shockwave(AIWorld w, Enemy boss) {
        w.room().getHazards().add(Hazard.shockwave(boss.getCenterX(), boss.getCenterY() + 8, 20, 230, 1.6,
                (int) Math.round(boss.getAttack() * 0.9)));
    }

    @Override
    protected boolean afterCharge(AIController ctl, AIWorld w) {
        if (phaseOf(ctl) < 2) {
            return false;
        }
        // Ataque combinado: a investida termina numa onda de choque.
        cooldown(Strategy.SLAM, 0);
        boolean started = startCast(Strategy.SLAM, ctl, w, 0.45);
        if (started && phaseOf(ctl) >= 3) {
            ((Malakar) ctl.getEnemy()).exposeCore(0.45 + 2.0);
        }
        return started;
    }

    @Override
    protected void tick(AIController ctl, AIWorld w, double dt) {
        Malakar boss = (Malakar) ctl.getEnemy();
        if (secondWaveTimer > 0) {
            secondWaveTimer -= dt;
            if (secondWaveTimer <= 0 && boss.isAlive()) {
                shockwave(w, boss);
            }
        }
        int alive = 0;
        for (Enemy e : w.room().getEnemies()) {
            if (e instanceof CorruptionCrystal && e.isAlive()) {
                alive++;
            }
        }
        if (crystalsSeen && lastCrystals > 0 && alive == 0) {
            boss.exposeCore(4.0); // quebrou os cristais: núcleo exposto e o chefe cambaleia
            boss.stun(1.2);
        }
        crystalsSeen |= alive > 0;
        lastCrystals = alive;
        boss.setEmpoweringCrystals(alive);
        // Pulsos dos cristais: um por vez, em rodízio, sempre anunciados.
        if (alive > 0 && boss.isAlive() && boss.getPhase() == 2) {
            pulseTimer -= dt;
            if (pulseTimer <= 0) {
                pulseTimer = PULSE_INTERVAL;
                java.util.List<Enemy> living = new java.util.ArrayList<>();
                for (Enemy e : w.room().getEnemies()) {
                    if (e instanceof CorruptionCrystal && e.isAlive()) {
                        living.add(e);
                    }
                }
                Enemy c = living.get(pulseIndex++ % living.size());
                int damage = Math.max(1, (int) Math.round(boss.getAttack() * 0.45));
                for (int i = 0; i < 6; i++) {
                    double a = Math.PI * 2 * i / 6;
                    double x = c.getCenterX() + Math.cos(a) * PULSE_RADIUS;
                    double y = c.getCenterY() + Math.sin(a) * PULSE_RADIUS * 0.75;
                    if (!w.room().isSolid((int) Math.floor(x / T), (int) Math.floor(y / T))) {
                        w.room().getHazards().add(Hazard.spike(x, y, 16, PULSE_WARNING, damage));
                    }
                }
                w.room().getHazards().add(Hazard.pool(c.getCenterX(), c.getCenterY() + 6, 30, 4.0));
                pulses++;
            }
        }
        if (boss.consumeResonanceDisruption()) {
            w.events().onBossMechanic(ctl, "a ressonância desestabiliza o núcleo");
        }
    }

    /** Transição para o Colapso: cristais restantes implodem e o núcleo racha em cruz. */
    private void collapse(AIController ctl, AIWorld w) {
        Malakar boss = (Malakar) ctl.getEnemy();
        int damage = Math.max(1, (int) Math.round(boss.getAttack() * 0.7));
        for (Enemy e : w.room().getEnemies()) {
            if (e instanceof CorruptionCrystal && e.isAlive()) {
                w.room().getHazards().add(Hazard.blast(e.getCenterX(), e.getCenterY(), 54, IMPLODE_WARNING, damage)
                        .markCrystal());
                e.takeDamage(e.getHp()); // implode: não conta como quebra do jogador
                implosions++;
            }
        }
        crystalsSeen = false; // sem o cambalear de "todos quebrados": a implosão é dele
        lastCrystals = 0;
        for (int k = 0; k < 4; k++) {
            double a = Math.PI / 4 + k * Math.PI / 2;
            for (int i = 1; i <= 6; i++) {
                double d = 40 + i * 32;
                double x = boss.getCenterX() + Math.cos(a) * d;
                double y = boss.getCenterY() + 6 + Math.sin(a) * d * 0.8;
                if (w.room().isSolid((int) Math.floor(x / T), (int) Math.floor(y / T))) {
                    break;
                }
                w.room().getHazards().add(Hazard.spike(x, y, 18, 0.9 + i * 0.1, damage));
            }
            cracks++;
        }
        w.events().onBossMechanic(ctl, "o colapso: os cristais implodem e o núcleo racha");
    }

    public int getPulses() {
        return pulses;
    }

    public int getImplosions() {
        return implosions;
    }

    public int getCracks() {
        return cracks;
    }

    @Override
    protected void onPhase(AIController ctl, AIWorld w, int phase) {
        if (phase == 2 && !crystalsSpawned) {
            crystalsSpawned = true;
            for (int[] t : CRYSTAL_TILES) {
                if (!w.room().isSolid(t[0], t[1])) {
                    w.room().queueSpawn(new CorruptionCrystal(t[0] * T + 7, t[1] * T + 9));
                }
            }
            w.events().onBossMechanic(ctl, "os cristais resistem à lâmina e cedem às ressonâncias");
            for (int i = 0; i < 4; i++) { // arena contaminada
                double x = (6 + ctl.getRandom().nextInt(18)) * T;
                double y = (3 + ctl.getRandom().nextInt(14)) * T;
                if (!w.room().isSolid((int) (x / T), (int) (y / T))) {
                    w.room().getHazards().add(Hazard.patch(x, y, 44));
                }
            }
        } else if (phase == 3) {
            collapse(ctl, w);
            ((Malakar) ctl.getEnemy()).exposeCore(3.0); // a instabilidade começa com o núcleo à mostra
        }
    }

    public int getWaves() {
        return waves;
    }

    public boolean areCrystalsSpawned() {
        return crystalsSpawned;
    }
}
