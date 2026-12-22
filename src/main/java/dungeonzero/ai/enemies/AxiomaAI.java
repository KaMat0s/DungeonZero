package dungeonzero.ai.enemies;

import dungeonzero.ai.control.AIController;
import dungeonzero.ai.control.AIWorld;
import dungeonzero.ai.core.Personality;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.AIContext;
import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.ResonanceCircuit;
import dungeonzero.dungeon.ResonanceRelay;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.Player;
import dungeonzero.entities.foundry.Axioma;
import dungeonzero.utils.GameConfig;

import java.awt.Point;

/**
 * Axioma — chefe principal do 30º andar (ver {@link Axioma}). Quase parado no centro da arena; ataca com os braços
 * (linhas de impacto direcionais que nascem de cada braço, anunciadas ponto a ponto), ondas circulares, golpe pesado
 * de perto, ecos de combate (mesmo {@code CombatEchoSystem} do Espelho de Mercúrio) e mecanismos da arena.
 * <ul>
 *   <li>Anéis: alternam fechados/abertos em ciclos que mudam por fase (danificados na fase 3).</li>
 *   <li>Núcleo exposto: relé usado, placa de pressão, quebra de postura e recuperação depois de cada eco.</li>
 *   <li>Fase 2: relés trocam de frequência em rodízio anunciado.</li>
 *   <li>Fase 3: alterna modo ofensivo (anéis abertos, ataques mais frequentes) e defensivo (anéis fechados, ondas de
 *       ressonância); a arena aquece um quadrante por vez (três sempre livres); sobrecarga dos dutos.</li>
 * </ul>
 */
public final class AxiomaAI extends BossBehavior {

    private static final int T = GameConfig.TILE_SIZE;
    private static final Strategy[] STRATEGIES = {
            Strategy.ATTACK, Strategy.HEAVY_ATTACK, Strategy.SLAM, Strategy.BOLTS, Strategy.VOID_ZONE,
            Strategy.ECHO, Strategy.CHASE, Strategy.WAIT
    };
    private static final Personality BIAS = new Personality(0.6, 1.0, 0.7, 0.4, 0.5, 0.0, 0.9);
    /** Ciclo dos anéis por fase: segundos fechados e abertos. */
    static final double[][] RING_CYCLE = {{4.0, 3.0}, {3.5, 3.5}, {2.5, 3.5}};
    public static final double RELAY_EXPOSE = 3.0;
    public static final double PLATE_EXPOSE = 3.5;
    public static final double BREAK_EXPOSE = 2.5;
    public static final double ECHO_EXPOSE = 2.2;
    public static final double RETUNE_SECONDS = 10.0;
    public static final double MODE_SECONDS = 7.0;
    public static final double QUADRANT_SECONDS = 9.0;

    private double ringTimer = RING_CYCLE[0][1];
    private boolean ringsClosed;
    private int seenRelayUses = -1;
    private double lastPlateCooldown;
    private boolean wasBroken;
    private double retuneTimer = RETUNE_SECONDS;
    private double modeTimer = MODE_SECONDS;
    private double quadrantTimer = 3.0;
    private int quadrant;
    private double defensiveWaveTimer;
    private double secondLineTimer;
    private double lineAngle;
    private int echoes;
    private int retunes;
    private int quadrants;

    public AxiomaAI() {
        cooldown(Strategy.SLAM, 3.0);
        cooldown(Strategy.BOLTS, 2.0);
        cooldown(Strategy.VOID_ZONE, 6.0);
        cooldown(Strategy.ECHO, 5.0);
    }

    @Override
    public Strategy[] strategies() {
        return STRATEGIES;
    }

    @Override
    public Personality speciesBias() {
        return BIAS;
    }

    @Override
    public boolean isEmergency(Strategy s, AIContext c) {
        return super.isEmergency(s, c) || (s == Strategy.SLAM || s == Strategy.BOLTS || s == Strategy.VOID_ZONE
                || s == Strategy.ECHO) && isAvailable(s, c);
    }

    @Override
    public boolean isAvailable(Strategy s, AIContext c) {
        return switch (s) {
            case SLAM -> ready(s) && c.playerVisible() && c.canAttack() && c.distance() < 240;
            case BOLTS -> ready(s) && c.playerVisible() && c.canAttack();
            case VOID_ZONE -> c.phase() >= 2 && ready(s) && c.canAttack();
            case ECHO -> c.phase() >= 2 && ready(s) && c.canAttack() && echoReady;
            case ATTACK, HEAVY_ATTACK -> c.playerVisible() && c.canAttack() && c.distance() < 110;
            case CHASE -> c.distance() > 200;
            case WAIT -> true;
            default -> false;
        };
    }

    private boolean echoReady;

    @Override
    public double baseUtility(Strategy s, AIContext c) {
        return switch (s) {
            case SLAM -> c.distance() < 140 ? 0.8 : 0.45;
            case BOLTS -> c.distance() > 120 ? 0.7 : 0.35;
            case VOID_ZONE -> 0.72;
            case ECHO -> 0.85;
            case HEAVY_ATTACK -> 0.6;
            case ATTACK -> 0.5;
            case CHASE -> 0.2;
            case WAIT -> 0.15;
            default -> 0;
        };
    }

    @Override
    public double windupSeconds(Strategy s, AIController ctl) {
        return s == Strategy.HEAVY_ATTACK ? 0.95 : 0.7;
    }

    @Override
    public double recoverySeconds(Strategy s) {
        return s == Strategy.HEAVY_ATTACK ? 1.1 : 0.7;
    }

    @Override
    public double turnRateDegrees() {
        return 90;
    }

    private double cadence(AIController ctl) {
        Axioma boss = (Axioma) ctl.getEnemy();
        return boss.getPhase() >= 3 && boss.isOffensiveMode() ? 0.7 : 1.0;
    }

    @Override
    public boolean startSpecial(Strategy s, AIController ctl, AIWorld w) {
        int phase = phaseOf(ctl);
        double k = cadence(ctl);
        boolean started = switch (s) {
            case SLAM -> {
                cooldown(s, (phase >= 3 ? 5.5 : 6.5) * k);
                yield startCast(s, ctl, w, 0.85);
            }
            case BOLTS -> {
                cooldown(s, (phase >= 2 ? 4.5 : 5.5) * k);
                Player p = w.player();
                lineAngle = Math.atan2(p.getCenterY() - ctl.getEnemy().getCenterY(),
                        p.getCenterX() - ctl.getEnemy().getCenterX());
                yield startCast(s, ctl, w, 0.6);
            }
            case VOID_ZONE -> {
                cooldown(s, 9.0 * k);
                yield startCast(s, ctl, w, 0.8);
            }
            case ECHO -> {
                cooldown(s, 7.5);
                yield w.echoes() != null && w.echoes().canEcho(w.time()) && startCast(s, ctl, w, 0.6);
            }
            default -> false;
        };
        if (started) {
            ctl.getEnemy().playSpecialAnimation();
        }
        return started;
    }

    @Override
    protected void release(Strategy s, AIController ctl, AIWorld w) {
        Axioma boss = (Axioma) ctl.getEnemy();
        int phase = phaseOf(ctl);
        switch (s) {
            case SLAM -> {
                ring(w, boss, 230);
                if (phase >= 3) {
                    defensiveWaveTimer = 0.7; // ondas de ressonância: a segunda vem logo atrás
                }
            }
            case BOLTS -> {
                armLine(w, boss, -1, lineAngle, 0);
                if (phase >= 2) {
                    secondLineTimer = 0.45; // sequência sinalizada: o outro braço repete com atraso
                } else {
                    armLine(w, boss, 1, lineAngle, 0);
                }
            }
            case VOID_ZONE -> overload(w, boss, ctl);
            case ECHO -> {
                int damage = Math.max(1, (int) Math.round(boss.getAttack() * 0.7));
                if (w.echoes().replay(w.room(), w.time(), damage, 0.9) > 0) {
                    echoes++;
                    w.events().onBossMechanic(ctl, "reproduz seus movimentos — o núcleo se abre depois");
                }
                boss.exposeCore(ECHO_EXPOSE + 1.2);
            }
            default -> {
            }
        }
    }

    /** Linha de impactos que nasce do braço (side -1 esquerdo, 1 direito) na direção do ângulo dado. */
    private void armLine(AIWorld w, Axioma boss, int side, double angle, double delay) {
        double ox = boss.getCenterX() + side * 90;
        double oy = boss.getCenterY() + 6;
        int damage = (int) Math.round(boss.getAttack() * 0.7);
        for (int i = 0; i < 8; i++) {
            double d = 30 + i * 30;
            double x = ox + Math.cos(angle) * d;
            double y = oy + Math.sin(angle) * d;
            if (w.room().isSolid((int) Math.floor(x / T), (int) Math.floor(y / T))) {
                break;
            }
            w.room().getHazards().add(Hazard.spike(x, y, 17, 0.55 + delay + i * 0.07, damage));
        }
    }

    private void ring(AIWorld w, Axioma boss, double speed) {
        w.room().getHazards().add(Hazard.shockwave(boss.getCenterX(), boss.getCenterY() + 8, 30, speed, 1.4,
                (int) Math.round(boss.getAttack() * 0.75)));
    }

    /** Combinação de mecanismos: dutos expelem calor e prensas caem em quatro pontos anunciados perto do jogador. */
    private void overload(AIWorld w, Axioma boss, AIController ctl) {
        Room room = w.room();
        int heat = Math.max(1, (int) Math.round(boss.getAttack() * 0.15));
        for (Point v : room.getMarkers('v')) {
            room.getHazards().add(Hazard.heat(v.x * T + T / 2.0, v.y * T + T / 2.0, 48, 0.8, 3.5, heat));
        }
        Player p = w.player();
        int damage = (int) Math.round(boss.getAttack() * 0.85);
        double[][] offsets = {{-56, -40}, {56, -40}, {-56, 40}, {56, 40}};
        int skip = ctl.getRandom().nextInt(offsets.length); // um dos quatro fica sempre livre
        for (int i = 0; i < offsets.length; i++) {
            if (i == skip) {
                continue;
            }
            double x = p.getCenterX() + offsets[i][0];
            double y = p.getCenterY() + offsets[i][1];
            if (!room.isSolid((int) Math.floor(x / T), (int) Math.floor(y / T))) {
                room.getHazards().add(Hazard.press(x, y, 30, 1.0, damage));
            }
        }
    }

    @Override
    protected void tick(AIController ctl, AIWorld w, double dt) {
        Axioma boss = (Axioma) ctl.getEnemy();
        int phase = boss.getPhase();
        echoReady = w.echoes() != null && w.echoes().canEcho(w.time());
        // Anéis
        boolean defensive = phase >= 3 && !boss.isOffensiveMode();
        ringTimer -= dt;
        if (ringTimer <= 0) {
            ringsClosed = !ringsClosed;
            double[] cycle = RING_CYCLE[Math.min(2, phase - 1)];
            ringTimer = ringsClosed ? cycle[0] : cycle[1];
        }
        boss.setRingsClosed(defensive || (ringsClosed && !(phase >= 3 && boss.isOffensiveMode())));
        // Vulnerabilidades
        ResonanceCircuit circuit = w.room().getCircuit();
        if (circuit != null) {
            int uses = 0;
            for (ResonanceRelay r : circuit.getRelays()) {
                uses += r.getUses();
            }
            if (seenRelayUses >= 0 && uses > seenRelayUses) {
                boss.exposeCore(RELAY_EXPOSE);
            }
            seenRelayUses = uses;
            if (circuit.getPlateCooldown() > lastPlateCooldown + 1) {
                boss.exposeCore(PLATE_EXPOSE);
            }
            lastPlateCooldown = circuit.getPlateCooldown();
            if (phase >= 2) {
                retuneTimer -= dt;
                if (retuneTimer <= 0) {
                    retuneTimer = RETUNE_SECONDS;
                    for (ResonanceRelay r : circuit.getRelays()) {
                        ResonanceRelay.Frequency[] f = ResonanceRelay.Frequency.values();
                        r.retune(f[(r.getFrequency().ordinal() + 1) % f.length]);
                    }
                    retunes++;
                    w.events().onBossMechanic(ctl, "os relés mudaram de frequência");
                }
            }
        }
        boolean broken = boss.isPostureBroken();
        if (broken && !wasBroken) {
            boss.exposeCore(BREAK_EXPOSE);
        }
        wasBroken = broken;
        // Sequências pendentes
        if (secondLineTimer > 0) {
            secondLineTimer -= dt;
            if (secondLineTimer <= 0 && boss.isAlive()) {
                armLine(w, boss, 1, lineAngle, 0);
            }
        }
        if (defensiveWaveTimer > 0) {
            defensiveWaveTimer -= dt;
            if (defensiveWaveTimer <= 0 && boss.isAlive()) {
                ring(w, boss, 200);
            }
        }
        if (phase >= 3) {
            modeTimer -= dt;
            if (modeTimer <= 0) {
                modeTimer = MODE_SECONDS;
                boss.setOffensiveMode(!boss.isOffensiveMode());
                w.events().onBossMechanic(ctl, boss.isOffensiveMode() ? "modo ofensivo: anéis abertos"
                        : "modo defensivo: anéis fechados e ondas");
                if (!boss.isOffensiveMode()) {
                    defensiveWaveTimer = 0.9;
                }
            }
            quadrantTimer -= dt;
            if (quadrantTimer <= 0) {
                quadrantTimer = QUADRANT_SECONDS;
                heatQuadrant(w.room(), quadrant, Math.max(1, (int) Math.round(boss.getAttack() * 0.12)));
                quadrant = (quadrant + 1) % 4;
                quadrants++;
            }
        }
    }

    /** Aquece um quadrante da arena (borda), com aviso; os outros três ficam livres. */
    static void heatQuadrant(Room room, int quadrant, int damage) {
        int cols = room.getCols();
        int rows = room.getRows();
        int c0 = quadrant % 2 == 0 ? 2 : cols / 2 + 2;
        int r0 = quadrant < 2 ? 3 : rows / 2 + 1;
        for (int c = c0; c < c0 + cols / 2 - 4; c += 2) {
            for (int r = r0; r < r0 + rows / 2 - 4; r += 2) {
                boolean edge = c == c0 || r == r0 || c + 2 >= c0 + cols / 2 - 4 || r + 2 >= r0 + rows / 2 - 4;
                if (edge && !room.isSolid(c, r)) {
                    room.getHazards().add(Hazard.heat(c * T + T / 2.0, r * T + T / 2.0, 26, 1.2, 5.0, damage));
                }
            }
        }
    }

    @Override
    protected void onPhase(AIController ctl, AIWorld w, int phase) {
        Axioma boss = (Axioma) ctl.getEnemy();
        boss.playClipAnimation("phase");
        if (phase == 2) {
            w.events().onBossMechanic(ctl, "reprodução: seus ecos voltam contra você");
            cooldown(Strategy.ECHO, 1.5);
        } else if (phase == 3) {
            w.events().onBossMechanic(ctl, "colapso: os anéis racharam");
            boss.exposeCore(3.0);
        }
    }

    public int getEchoes() {
        return echoes;
    }

    public int getRetunes() {
        return retunes;
    }

    public int getQuadrants() {
        return quadrants;
    }
}
