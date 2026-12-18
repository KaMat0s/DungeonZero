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
import dungeonzero.entities.caverns.DesecratedKnight;
import dungeonzero.utils.GameConfig;

import java.util.Random;

/**
 * Cavaleiro Profanado — os quatro ataques da folha oficial, liberados por fase:
 * <ul>
 *   <li>Fase 1 (100–70%): ataque horizontal e ataque pesado (golpes de espada anunciados);</li>
 *   <li>Fase 2 (70–35%): investida e ataque de corrupção (linha de cristais que brotam do chão na direção do
 *       jogador); o ataque pesado abre rachaduras de cristal à frente; a arena ganha regiões contaminadas;</li>
 *   <li>Fase 3 (abaixo de 35%): anel de cristais em volta de si, três linhas de corrupção em leque e o combo
 *       investida + golpe pesado. Depois do anel e do combo a postura fica exposta (janela de quebra).</li>
 * </ul>
 */
public final class DesecratedKnightAI extends BossBehavior {

    private static final int T = GameConfig.TILE_SIZE;
    private static final Strategy[] STRATEGIES = {
            Strategy.CHASE, Strategy.ATTACK, Strategy.HEAVY_ATTACK, Strategy.CHARGE, Strategy.VOID_ZONE,
            Strategy.SLAM, Strategy.WAIT, Strategy.REPOSITION, Strategy.AVOID_AREA
    };
    private static final Personality BIAS = new Personality(0.65, 0.95, 0.55, 0.3, 0.5, 0.6, 0.75);

    private boolean heavyWinding;
    private int spikeLines;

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
            case CHARGE -> phase >= 2 && ready(s) && c.playerVisible() && c.canAttack() && c.distance() > 100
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
            case HEAVY_ATTACK -> super.baseUtility(s, c) + 0.15;
            default -> super.baseUtility(s, c);
        };
    }

    @Override
    public double windupSeconds(Strategy s, AIController ctl) {
        boolean late = phaseOf(ctl) >= 3;
        return switch (s) {
            case HEAVY_ATTACK -> late ? 0.65 : 0.8;
            default -> late ? 0.42 : 0.5;
        };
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

    @Override
    protected void onPhase(AIController ctl, AIWorld w, int phase) {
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

    public int getSpikeLines() {
        return spikeLines;
    }

    /** Entidade controlada (para os testes e a interface). */
    public static boolean controls(Enemy e) {
        return e instanceof DesecratedKnight;
    }
}
