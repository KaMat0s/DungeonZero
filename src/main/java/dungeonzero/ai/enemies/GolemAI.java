package dungeonzero.ai.enemies;

import dungeonzero.ai.control.AIController;
import dungeonzero.ai.control.AIWorld;
import dungeonzero.ai.core.AIState;
import dungeonzero.ai.core.Personality;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.AIContext;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.caverns.CorruptedGolem;

import java.awt.geom.Point2D;

/**
 * Corrupted Golem — força bruta lenta. Avança e golpeia com impacto em área (aviso longo). Procura ficar perto de
 * outros golems: em grupo, cada vizinho aumenta o dano do impacto (até dois).
 */
public final class GolemAI extends BaseBehavior {

    private static final Strategy[] STRATEGIES = {
            Strategy.CHASE, Strategy.SLAM, Strategy.REPOSITION, Strategy.WAIT, Strategy.AVOID_AREA
    };
    private static final Personality BIAS = new Personality(0.65, 1.0, 0.6, 0.15, 0.3, 0.2, 0.4);

    @Override
    public Strategy[] strategies() {
        return STRATEGIES;
    }

    @Override
    public Personality speciesBias() {
        return BIAS;
    }

    @Override
    public boolean isAvailable(Strategy s, AIContext c) {
        return switch (s) {
            case SLAM -> c.playerVisible() && c.canAttack() && c.attackPermission()
                    && c.distance() < CorruptedGolem.SLAM_RADIUS + 14;
            case CHASE -> c.playerVisible() || c.hasLastKnown();
            case REPOSITION -> c.playerVisible() && c.alliesNear() > 0;
            case WAIT -> c.playerVisible();
            case AVOID_AREA -> c.insideSlowArea();
            default -> false;
        };
    }

    @Override
    public double baseUtility(Strategy s, AIContext c) {
        return switch (s) {
            case SLAM -> 0.85;
            case CHASE -> c.inStrikeRange() ? 0.1 : 0.6;
            case REPOSITION -> 0.18;
            case WAIT -> c.attackPermission() ? 0.05 : 0.5;
            case AVOID_AREA -> 0.75;
            default -> 0;
        };
    }

    @Override
    public double adaptiveUtility(Strategy s, AIContext c) {
        return 0;
    }

    @Override
    public double windupSeconds(Strategy s, AIController ctl) {
        return Math.max(0.65, variedWindup(ctl, 0.6, 0.9));
    }

    @Override
    public double recoverySeconds(Strategy s) {
        return 0.9;
    }

    @Override
    public double turnRateDegrees() {
        return 120;
    }

    @Override
    public boolean startSpecial(Strategy s, AIController ctl, AIWorld w) {
        if (s != Strategy.SLAM) {
            return false;
        }
        Enemy golem = ctl.getEnemy();
        if (!w.reservations().tryReserve(golem)) {
            return false;
        }
        golem.setSlamRadius(golem instanceof CorruptedGolem g ? g.slamRadius() : CorruptedGolem.SLAM_RADIUS);
        if (!golem.beginWindup(Enemy.StrikeKind.SLAM, windupSeconds(s, ctl))) {
            w.reservations().release(golem);
            return false;
        }
        ctl.setState(AIState.WINDUP);
        ctl.setStrikeStrategy(s);
        return true;
    }

    @Override
    public boolean updateSpecial(AIController ctl, AIWorld w, double dt) {
        CorruptedGolem golem = (CorruptedGolem) ctl.getEnemy();
        int mates = 0;
        for (Enemy e : w.room().getEnemies()) {
            if (e != golem && e instanceof CorruptedGolem && e.isAlive() && Math.hypot(e.getCenterX()
                    - golem.getCenterX(), e.getCenterY() - golem.getCenterY()) <= CorruptedGolem.PACK_RADIUS) {
                mates++;
            }
        }
        if (mates > golem.getPackMates()) {
            golem.playSpecialAnimation(); // pisão: anuncia o bônus de grupo
        }
        golem.setPackMates(mates);
        return false;
    }

    /** Reposiciona perto do golem mais próximo (formação). */
    @Override
    public Point2D.Double repositionTarget(AIController ctl, AIWorld w) {
        Enemy golem = ctl.getEnemy();
        Enemy nearest = null;
        double best = Double.MAX_VALUE;
        for (Enemy e : w.room().getEnemies()) {
            if (e != golem && e instanceof CorruptedGolem && e.isAlive()) {
                double d = Math.hypot(e.getCenterX() - golem.getCenterX(), e.getCenterY() - golem.getCenterY());
                if (d < best) {
                    best = d;
                    nearest = e;
                }
            }
        }
        if (nearest == null || best < CorruptedGolem.PACK_RADIUS * 0.6) {
            return null;
        }
        return new Point2D.Double(nearest.getCenterX() + 30, nearest.getCenterY());
    }
}
