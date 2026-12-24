package dungeonzero.ai.enemies;

import dungeonzero.ai.control.AIController;
import dungeonzero.ai.control.AIWorld;
import dungeonzero.ai.core.Personality;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.AIContext;
import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.ResonanceCircuit;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.foundry.Varkos;
import dungeonzero.utils.GameConfig;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

/**
 * Varkos — miniboss do 25º andar (ver {@link Varkos}). Pistão (golpes normais e pesados), investida direcional,
 * onda curta de impacto (com janela de recuperação na fase 1) e, na Sobrecarga, sequências de ondas, prensas da
 * arena em padrões alternados — metade das prensas por vez, nunca todas — e falhas na armadura depois de cada padrão.
 * Com o relé defensivo da arena ativo (circuito estabilizado), os padrões de prensas não disparam.
 * <p>1.4.1 — pressão industrial: o manômetro sobe {@link #PRESSURE_PER_SECOND}/s (o dobro na Sobrecarga), mais
 * {@link #PRESSURE_PER_WAVE} por onda e {@link #PRESSURE_PER_PATTERN} por padrão de prensas. Cheio, Varkos para,
 * anuncia a descarga ({@link #VENT_WARNING} s) e solta jatos de vapor em cruz — alternando cruz reta e diagonal, na
 * ordem fixa — e fica {@link #VENT_GAP} s com a armadura aberta. Com o relé defensivo ativo, a válvula alivia sem
 * jatos e a janela é ainda maior.</p>
 */
public final class VarkosAI extends BossBehavior {

    private static final int T = GameConfig.TILE_SIZE;
    private static final Strategy[] STRATEGIES = {
            Strategy.CHASE, Strategy.ATTACK, Strategy.HEAVY_ATTACK, Strategy.SLAM, Strategy.CHARGE,
            Strategy.VOID_ZONE, Strategy.WAIT, Strategy.AVOID_AREA
    };
    private static final Personality BIAS = new Personality(0.75, 1.0, 0.5, 0.3, 0.3, 0.5, 0.7);
    public static final double PRESS_WARNING = 1.1;
    public static final double WAVE_SPEED = 190;
    public static final double WAVE_SECONDS = 0.55;
    public static final double GAP_SECONDS = 2.6;
    public static final double PRESSURE_PER_SECOND = 0.012;
    public static final double PRESSURE_PER_WAVE = 0.08;
    public static final double PRESSURE_PER_PATTERN = 0.18;
    public static final double VENT_WARNING = 1.1;
    public static final double VENT_GAP = 3.0;
    public static final double VENT_JET_WARNING = 0.5;
    private boolean venting;
    private int vents;
    private int safeVents;

    private int pattern;
    private int patterns;
    private int blockedPatterns;
    private int comboLeft;
    private double comboTimer;
    private int waves;

    public VarkosAI() {
        cooldown(Strategy.SLAM, 2.5);
        cooldown(Strategy.CHARGE, 4.5);
        cooldown(Strategy.VOID_ZONE, 3.0);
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
        return super.isEmergency(s, c) || (s == Strategy.SLAM || s == Strategy.CHARGE || s == Strategy.VOID_ZONE)
                && isAvailable(s, c);
    }

    @Override
    public boolean isAvailable(Strategy s, AIContext c) {
        return switch (s) {
            case SLAM -> ready(s) && c.playerVisible() && c.canAttack() && c.distance() < 150;
            case CHARGE -> ready(s) && c.playerVisible() && c.canAttack() && c.distance() > 110 && c.distance() < 360;
            case VOID_ZONE -> c.phase() >= 2 && ready(s) && c.playerVisible() && c.canAttack();
            case FEINT, COUNTER, DEFEND, FLANK, RETREAT, REPOSITION -> false;
            default -> super.isAvailable(s, c);
        };
    }

    @Override
    public double baseUtility(Strategy s, AIContext c) {
        return switch (s) {
            case SLAM -> c.distance() < 100 ? 0.8 : 0.5;
            case CHARGE -> c.distance() > 170 ? 0.65 : 0.25;
            case VOID_ZONE -> 0.78;
            case HEAVY_ATTACK -> super.baseUtility(s, c) + 0.15;
            default -> super.baseUtility(s, c);
        };
    }

    @Override
    public double windupSeconds(Strategy s, AIController ctl) {
        boolean late = phaseOf(ctl) >= 2;
        return s == Strategy.HEAVY_ATTACK ? (late ? 0.8 : 0.9) : (late ? 0.55 : 0.6);
    }

    @Override
    public double recoverySeconds(Strategy s) {
        return s == Strategy.HEAVY_ATTACK || s == Strategy.SLAM ? 1.0 : 0.6;
    }

    @Override
    public double turnRateDegrees() {
        return 140;
    }

    @Override
    public boolean startSpecial(Strategy s, AIController ctl, AIWorld w) {
        int phase = phaseOf(ctl);
        boolean started = switch (s) {
            case SLAM -> {
                cooldown(s, phase >= 2 ? 5.0 : 6.0);
                yield startCast(s, ctl, w, 0.8);
            }
            case CHARGE -> {
                cooldown(s, 6.5);
                yield startCharge(ctl, w, 0.75, 340, 0.55);
            }
            case VOID_ZONE -> {
                cooldown(s, 7.0);
                yield startCast(s, ctl, w, 0.7);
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
        Varkos boss = (Varkos) ctl.getEnemy();
        int phase = phaseOf(ctl);
        if (venting) {
            vent(ctl, w, boss);
            return;
        }
        switch (s) {
            case SLAM -> {
                wave(w, boss);
                if (phase >= 2) {
                    comboLeft = 2; // sequência de golpes: mais duas ondas anunciadas
                    comboTimer = 0.55;
                } else {
                    boss.exposePosture(1.2); // janela de recuperação
                }
            }
            case VOID_ZONE -> {
                ResonanceCircuit circuit = w.room().getCircuit();
                if (circuit != null && circuit.getStabilizedTimer() > 0) {
                    blockedPatterns++;
                    w.events().onBossMechanic(ctl, "o relé defensivo travou as prensas");
                    boss.openArmorGap(GAP_SECONDS);
                    break;
                }
                int made = pressPattern(w.room(), pattern, (int) Math.round(boss.getAttack() * 0.9));
                pattern = (pattern + 1) % 4;
                if (made > 0) {
                    patterns++;
                    boss.addPressure(PRESSURE_PER_PATTERN);
                }
                heat(w, boss, ctl);
                boss.openArmorGap(GAP_SECONDS); // falha temporária na armadura depois do esforço
            }
            default -> {
            }
        }
    }

    /**
     * Padrões de prensas (sempre metade ou menos, com caminho livre): 0 esquerda, 1 direita, 2 linhas externas,
     * 3 linhas internas.
     *
     * @return prensas disparadas
     */
    public static int pressPattern(Room room, int pattern, int damage) {
        List<Point> marks = room.getMarkers('p');
        if (marks.isEmpty()) {
            return 0;
        }
        int minRow = Integer.MAX_VALUE;
        int maxRow = Integer.MIN_VALUE;
        for (Point p : marks) {
            minRow = Math.min(minRow, p.y);
            maxRow = Math.max(maxRow, p.y);
        }
        int midCol = room.getCols() / 2;
        List<Point> chosen = new ArrayList<>();
        for (Point p : marks) {
            boolean outer = p.y == minRow || p.y == maxRow;
            boolean pick = switch (pattern % 4) {
                case 0 -> p.x < midCol;
                case 1 -> p.x >= midCol;
                case 2 -> outer;
                default -> !outer;
            };
            if (pick) {
                chosen.add(p);
            }
        }
        if (chosen.size() == marks.size()) { // nunca todas: sobra sempre um caminho
            chosen.remove(chosen.size() - 1);
        }
        for (Point p : chosen) {
            room.getHazards().add(Hazard.press(p.x * T + T / 2.0, p.y * T + T / 2.0, 30, PRESS_WARNING, damage));
        }
        return chosen.size();
    }

    private void heat(AIWorld w, Varkos boss, AIController ctl) {
        int damage = Math.max(1, (int) Math.round(boss.getAttack() * 0.15));
        for (int i = 0; i < 2; i++) {
            int col = 3 + ctl.getRandom().nextInt(w.room().getCols() - 6);
            int row = 4 + ctl.getRandom().nextInt(w.room().getRows() - 8);
            if (!w.room().isSolid(col, row)) {
                w.room().getHazards().add(Hazard.heat(col * T + T / 2.0, row * T + T / 2.0, 30, 0.9, 4.0, damage));
            }
        }
    }

    private void wave(AIWorld w, Varkos boss) {
        waves++;
        boss.addPressure(PRESSURE_PER_WAVE);
        w.room().getHazards().add(Hazard.shockwave(boss.getCenterX(), boss.getCenterY() + 8, 16, WAVE_SPEED,
                WAVE_SECONDS, (int) Math.round(boss.getAttack() * 0.8)));
    }

    @Override
    protected boolean afterCharge(AIController ctl, AIWorld w) {
        if (phaseOf(ctl) < 2) {
            ((Varkos) ctl.getEnemy()).exposePosture(1.0); // pistão cravado: recuperação
            return false;
        }
        cooldown(Strategy.SLAM, 0);
        return startCast(Strategy.SLAM, ctl, w, 0.5);
    }

    /** Descarga de vapor: jatos em cruz (reta e diagonal alternadas) e armadura aberta. */
    private void vent(AIController ctl, AIWorld w, Varkos boss) {
        venting = false;
        boss.releasePressure();
        ResonanceCircuit circuit = w.room().getCircuit();
        if (circuit != null && circuit.getStabilizedTimer() > 0) {
            safeVents++;
            w.events().onBossMechanic(ctl, "o relé alivia a pressão — armadura aberta");
            boss.openArmorGap(VENT_GAP + 1.0);
            return;
        }
        int damage = Math.max(1, (int) Math.round(boss.getAttack() * 0.22));
        double offset = vents % 2 == 0 ? 0 : Math.PI / 4;
        for (int k = 0; k < 4; k++) {
            double a = offset + k * Math.PI / 2;
            for (int i = 1; i <= 6; i++) {
                double x = boss.getCenterX() + Math.cos(a) * (24 + i * 30);
                double y = boss.getCenterY() + 8 + Math.sin(a) * (24 + i * 30);
                if (w.room().isSolid((int) Math.floor(x / T), (int) Math.floor(y / T))) {
                    break;
                }
                w.room().getHazards().add(Hazard.heat(x, y, 18, VENT_JET_WARNING, 1.2, damage));
            }
        }
        vents++;
        boss.openArmorGap(VENT_GAP);
    }

    @Override
    protected void tick(AIController ctl, AIWorld w, double dt) {
        Varkos v = (Varkos) ctl.getEnemy();
        if (v.isAlive() && !v.isStunned() && !venting) {
            v.addPressure(PRESSURE_PER_SECOND * (phaseOf(ctl) >= 2 ? 2 : 1) * dt);
            if (v.getPressure() >= 1 && !isCasting() && !isCharging() && !isTelegraphingCharge() && !v.isWindingUp()
                    && comboLeft == 0) {
                venting = true;
                startCast(Strategy.WAIT, ctl, w, VENT_WARNING);
                v.playSpecialAnimation();
                w.events().onBossMechanic(ctl, vents % 2 == 0 ? "pressão máxima: descarga em cruz"
                        : "pressão máxima: descarga em diagonal");
            }
        }
        if (venting && !isCasting()) {
            venting = false; // a conjuração foi interrompida (atordoado): a pressão fica para a próxima
        }
        if (comboLeft > 0) {
            comboTimer -= dt;
            Varkos boss = (Varkos) ctl.getEnemy();
            if (comboTimer <= 0 && boss.isAlive() && !boss.isStunned()) {
                wave(w, boss);
                comboLeft--;
                comboTimer = 0.6;
                if (comboLeft == 0) {
                    boss.openArmorGap(1.6); // o fim da sequência abre a armadura
                }
            }
        }
    }

    @Override
    protected void onPhase(AIController ctl, AIWorld w, int phase) {
        ctl.getEnemy().playClipAnimation("phase");
        if (phase == 2) {
            w.events().onBossMechanic(ctl, "sobrecarga: as prensas seguem padrões — o relé defensivo as trava");
            cooldown(Strategy.VOID_ZONE, 1.0);
        }
    }

    public int getPatterns() {
        return patterns;
    }

    public int getBlockedPatterns() {
        return blockedPatterns;
    }

    public int getWaves() {
        return waves;
    }

    public int getVents() {
        return vents;
    }

    public int getSafeVents() {
        return safeVents;
    }
}
