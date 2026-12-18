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
 */
public final class FungalKeeperAI extends BossBehavior {

    private static final int T = GameConfig.TILE_SIZE;
    public static final double MUSHROOM_WARNING = 1.3;
    private static final Strategy[] STRATEGIES = {
            Strategy.CHASE, Strategy.ATTACK, Strategy.BOLTS, Strategy.VOID_ZONE, Strategy.SLAM, Strategy.RETREAT,
            Strategy.REPOSITION, Strategy.WAIT, Strategy.AVOID_AREA
    };
    private static final Personality BIAS = new Personality(0.5, 0.8, 0.65, 0.5, 0.4, 0.45, 0.7);

    private int mushrooms;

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
            }
            default -> {
            }
        }
    }

    private void mushroom(AIWorld w, double x, double y, int damage) {
        if (w.room().isSolid((int) Math.floor(x / T), (int) Math.floor(y / T))) {
            return;
        }
        mushrooms++;
        w.room().getHazards().add(Hazard.blast(x, y, 44, MUSHROOM_WARNING, damage));
    }

    public int getMushrooms() {
        return mushrooms;
    }
}
