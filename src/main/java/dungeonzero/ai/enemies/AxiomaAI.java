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
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.Projectile;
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
 * 1.4.1 — o confronto mais marcante:
 * <ul>
 *   <li>Recalibração (entrada nas fases 2 e 3): uma varredura de ecos cruza a arena coluna por coluna, partindo do
 *       lado mais longe do jogador, com uma faixa livre de três linhas perto dele; Axioma não ataca durante a
 *       varredura e o núcleo fica exposto ao fim ({@link #RECALIBRATION_EXPOSE} s);</li>
 *   <li>Síntese (fase 3): a cada {@link #SYNTH_INTERVAL} s, Axioma reproduz em sequência um padrão de cada chefe da
 *       campanha — onda do Guardião, linha de cristais do Cavaleiro, cogumelos do Mantenedor, leque de Malakar e
 *       prensas de Varkos —, um por vez, com {@link #SYNTH_STEP} s entre eles e aviso em cada um; no fim o núcleo
 *       superaquece ({@link #SYNTH_EXPOSE} s exposto);</li>
 *   <li>Reação às frequências: uma habilidade de Ressonância que atinge os anéis fechados os faz ressoar e abrir
 *       por {@link #RESONANCE_OPEN} s (vale também no modo defensivo).</li>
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
    public static final double RECALIBRATION_WARNING = 1.3;
    public static final double RECALIBRATION_STEP = 0.08;
    public static final double RECALIBRATION_EXPOSE = 2.5;
    public static final int RECALIBRATION_GAP = 3;
    /**
     * Raio de cada eco da varredura: colunas a cada dois blocos, centradas na junção deles; com 40 px a parede não
     * deixa frestas entre colunas nem entre linhas (verificado nos testes) e a faixa livre mantém ~70 px de altura.
     */
    public static final double SWEEP_RADIUS = 40;
    public static final double SYNTH_INTERVAL = 24.0;
    public static final double SYNTH_FIRST = 6.0;
    public static final double SYNTH_STEP = 1.2;
    public static final double SYNTH_EXPOSE = 3.5;
    public static final double RESONANCE_OPEN = 2.5;
    /** Nomes dos padrões da Síntese, na ordem em que saem (um de cada chefe anterior). */
    public static final String[] SYNTH_MEMORIES = {"Guardião", "Cavaleiro", "Mantenedor",
            "Malakar", "Varkos"};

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
    private double recalibration;
    private int recalibrations;
    private int sweepHazards;
    private double synthTimer = SYNTH_FIRST;
    private int synthStep = -1;
    private double synthDelay;
    private int syntheses;
    private int synthSteps;
    private double resonanceOpen;
    private int resonanceOpenings;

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

    /** Recalibrando ou sintetizando: nenhum outro ataque se sobrepõe (1.4.1). */
    public boolean isSequenceRunning() {
        return recalibration > 0 || synthStep >= 0;
    }

    @Override
    public boolean isAvailable(Strategy s, AIContext c) {
        if (isSequenceRunning() && s != Strategy.WAIT && s != Strategy.CHASE) {
            return false;
        }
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
        if (boss.consumeRingsResonated()) {
            resonanceOpen = RESONANCE_OPEN;
            resonanceOpenings++;
            w.events().onBossMechanic(ctl, "a frequência faz os anéis ressoarem — eles se abrem");
        }
        resonanceOpen = Math.max(0, resonanceOpen - dt);
        boss.setRingsClosed(resonanceOpen <= 0
                && (defensive || (ringsClosed && !(phase >= 3 && boss.isOffensiveMode()))));
        sequences(ctl, w, boss, dt);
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
            synthTimer = SYNTH_FIRST + RECALIBRATION_WARNING + 2.0;
        }
        recalibrate(ctl, w, boss);
    }

    /**
     * Recalibração: varredura de ecos coluna por coluna, do lado mais longe do jogador para o outro, com uma faixa
     * livre de {@link #RECALIBRATION_GAP} linhas a no máximo seis linhas do jogador.
     */
    private void recalibrate(AIController ctl, AIWorld w, Axioma boss) {
        Room room = w.room();
        Player p = w.player();
        cancelCast(ctl); // nada pendente se sobrepõe à varredura
        secondLineTimer = 0;
        defensiveWaveTimer = 0;
        int cols = room.getCols();
        int rows = room.getRows();
        int pc = (int) Math.floor(p.getCenterX() / T);
        int pr = (int) Math.floor(p.getCenterY() / T);
        boolean fromLeft = pc >= cols / 2;
        int lo = Math.max(2, pr - 6);
        int hi = Math.min(rows - 2 - RECALIBRATION_GAP, pr + 4);
        int gap = lo + ctl.getRandom().nextInt(Math.max(1, hi - lo + 1));
        int damage = Math.max(1, (int) Math.round(boss.getAttack() * 0.6));
        int step = 0;
        for (int i = 0; i < cols - 2; i += 2) {
            int c = fromLeft ? 1 + i : cols - 3 - i; // a coluna c cobre os blocos c e c + 1
            double warning = RECALIBRATION_WARNING + step * RECALIBRATION_STEP;
            for (int r = 2; r < rows - 1; r++) {
                if (r >= gap && r < gap + RECALIBRATION_GAP || room.isSolid(c, r) && room.isSolid(c + 1, r)) {
                    continue;
                }
                room.getHazards().add(Hazard.echo(c * T + T, r * T + T / 2.0, SWEEP_RADIUS, warning, damage).markSweep());
                sweepHazards++;
            }
            step++;
        }
        recalibration = RECALIBRATION_WARNING + step * RECALIBRATION_STEP + 0.4;
        recalibrations++;
        lastGap = gap;
        boss.setAttackCooldown(Math.max(boss.getAttackCooldown(), recalibration));
        w.events().onBossMechanic(ctl, "recalibração: procure a faixa livre");
    }

    private int lastGap = -1;

    /** Recalibração e Síntese em andamento (chamado a cada quadro). */
    private void sequences(AIController ctl, AIWorld w, Axioma boss, double dt) {
        if (recalibration > 0) {
            recalibration -= dt;
            boss.setAttackCooldown(Math.max(boss.getAttackCooldown(), 0.3));
            if (recalibration <= 0 && boss.isAlive()) {
                boss.exposeCore(RECALIBRATION_EXPOSE);
            }
            return;
        }
        if (boss.getPhase() < 3 || !boss.isAlive()) {
            synthStep = -1;
            return;
        }
        if (synthStep < 0) {
            synthTimer -= dt;
            if (synthTimer <= 0 && !isCasting() && !boss.isWindingUp() && !boss.isStunned()) {
                synthStep = 0;
                synthDelay = SYNTH_STEP;
                syntheses++;
                boss.signalSynthesis();
                boss.playSpecialAnimation();
                w.events().onBossMechanic(ctl, "síntese: " + String.join(" → ", SYNTH_MEMORIES));
            }
            return;
        }
        boss.setAttackCooldown(Math.max(boss.getAttackCooldown(), 0.3));
        if (boss.isStunned()) {
            return; // atordoado: a sequência espera
        }
        synthDelay -= dt;
        if (synthDelay > 0) {
            return;
        }
        synthesize(w, boss, ctl, synthStep);
        synthSteps++;
        synthStep++;
        synthDelay = SYNTH_STEP;
        if (synthStep >= SYNTH_MEMORIES.length) {
            synthStep = -1;
            synthTimer = SYNTH_INTERVAL;
            boss.exposeCore(SYNTH_EXPOSE);
            w.events().onBossMechanic(ctl, "o núcleo superaquece depois da síntese");
        }
    }

    /** Um padrão de cada chefe anterior, sempre anunciado. */
    private void synthesize(AIWorld w, Axioma boss, AIController ctl, int step) {
        Room room = w.room();
        Player p = w.player();
        int damage = Math.max(1, (int) Math.round(boss.getAttack() * 0.6));
        double bx = boss.getCenterX();
        double by = boss.getCenterY() + 8;
        double aim = Math.atan2(p.getCenterY() - by, p.getCenterX() - bx);
        boss.playSpecialAnimation(); // um aviso só, no começo, com a ordem completa (sem uma faixa por padrão)
        switch (step) {
            case 0 -> room.getHazards().add(Hazard.shockwave(bx, by, 30, 200, 1.4, damage)); // esquive através
            case 1 -> { // linha de cristais na direção do jogador: saia de lado
                for (int i = 1; i <= 9; i++) {
                    double x = bx + Math.cos(aim) * (30 + i * 30);
                    double y = by + Math.sin(aim) * (30 + i * 30);
                    if (room.isSolid((int) Math.floor(x / T), (int) Math.floor(y / T))) {
                        break;
                    }
                    room.getHazards().add(Hazard.spike(x, y, 19, 0.5 + i * 0.07, damage));
                }
            }
            case 2 -> { // cogumelos: saia dos círculos
                double[][] at = {{0, 6}, {-70, -30}, {70, -30}};
                for (double[] o : at) {
                    double x = p.getCenterX() + o[0];
                    double y = p.getCenterY() + o[1];
                    if (!room.isSolid((int) Math.floor(x / T), (int) Math.floor(y / T))) {
                        room.getHazards().add(Hazard.blast(x, y, 40, 0.9, damage));
                    }
                }
            }
            case 3 -> { // leque de cristais: bloqueie ou esquive
                for (int i = 0; i < 5; i++) {
                    double a = aim + (i - 2) * 0.22;
                    room.getProjectiles().add(new Projectile(bx, by - 14, bx + Math.cos(a) * 100,
                            by - 14 + Math.sin(a) * 100, 200, damage, Enemy.nextAttackId(), boss).markCrystal());
                }
            }
            default -> { // prensas em volta do jogador: uma fica livre
                double[][] offsets = {{-50, -36}, {50, -36}, {-50, 36}, {50, 36}};
                int skip = ctl.getRandom().nextInt(offsets.length);
                for (int i = 0; i < offsets.length; i++) {
                    double x = p.getCenterX() + offsets[i][0];
                    double y = p.getCenterY() + offsets[i][1];
                    if (i != skip && !room.isSolid((int) Math.floor(x / T), (int) Math.floor(y / T))) {
                        room.getHazards().add(Hazard.press(x, y, 30, 1.0, damage));
                    }
                }
            }
        }
    }

    public int getRecalibrations() {
        return recalibrations;
    }

    public int getSweepHazards() {
        return sweepHazards;
    }

    public int getLastGap() {
        return lastGap;
    }

    public int getSyntheses() {
        return syntheses;
    }

    public int getSynthSteps() {
        return synthSteps;
    }

    public int getResonanceOpenings() {
        return resonanceOpenings;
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
