package dungeonzero.ai.enemies;

import dungeonzero.ai.control.AIController;
import dungeonzero.ai.control.AIWorld;
import dungeonzero.ai.core.AIState;
import dungeonzero.ai.core.Personality;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.AIContext;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.caverns.CrystalSentinel;

import java.awt.geom.Point2D;

/**
 * Crystal Sentinel — proteção. Fica entre o jogador e o aliado mais frágil (bloqueando o caminho), protege os
 * aliados próximos com cristal a cada {@link CrystalSentinel#WARD_COOLDOWN} s e golpeia devagar com um impacto
 * em área ao redor de si. Depois do impacto, a recuperação deixa a frente aberta. Vira-se devagar: rodeá-lo é
 * o caminho.
 */
public final class SentinelAI extends BaseBehavior {

    private static final Strategy[] STRATEGIES = {
            Strategy.CHASE, Strategy.SLAM, Strategy.REPOSITION, Strategy.WAIT, Strategy.AVOID_AREA
    };
    private static final Personality BIAS = new Personality(0.4, 0.9, 0.7, 0.2, 0.9, 0.3, 0.5);

    private double wardCooldown = 1.5;
    private boolean slamPending;
    private int wards;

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
            case SLAM -> c.playerVisible() && c.canAttack() && c.distance() < CrystalSentinel.SLAM_RADIUS + 20;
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
            case CHASE -> c.alliesNear() > 0 ? 0.3 : 0.55;
            case REPOSITION -> 0.5; // guarda o aliado
            case WAIT -> 0.1;
            case AVOID_AREA -> 0.7;
            default -> 0;
        };
    }

    @Override
    public double adaptiveUtility(Strategy s, AIContext c) {
        return 0;
    }

    @Override
    public double windupSeconds(Strategy s, AIController ctl) {
        return 0.75;
    }

    @Override
    public double recoverySeconds(Strategy s) {
        return 1.2;
    }

    @Override
    public double turnRateDegrees() {
        return 90;
    }

    @Override
    public boolean startSpecial(Strategy s, AIController ctl, AIWorld w) {
        if (s != Strategy.SLAM) {
            return false;
        }
        Enemy sentinel = ctl.getEnemy();
        if (!w.reservations().tryReserve(sentinel)) {
            return false;
        }
        sentinel.setSlamRadius(CrystalSentinel.SLAM_RADIUS);
        if (!sentinel.beginWindup(Enemy.StrikeKind.SLAM, windupSeconds(s, ctl))) {
            w.reservations().release(sentinel);
            return false;
        }
        slamPending = true;
        ctl.setState(AIState.WINDUP);
        ctl.setStrikeStrategy(s);
        return true;
    }

    @Override
    public boolean updateSpecial(AIController ctl, AIWorld w, double dt) {
        CrystalSentinel sentinel = (CrystalSentinel) ctl.getEnemy();
        wardCooldown = Math.max(0, wardCooldown - dt);
        if (slamPending && !sentinel.isWindingUp()) {
            slamPending = false;
            sentinel.startRecovery(recoverySeconds(Strategy.SLAM)); // frente aberta depois do impacto
        }
        if (wardCooldown <= 0 && ctl.isAware() && sentinel.isAlive() && !sentinel.isStunned()) {
            int warded = 0;
            for (Enemy ally : w.room().getEnemies()) {
                if (ally != sentinel && ally.isAlive() && Math.hypot(ally.getCenterX() - sentinel.getCenterX(),
                        ally.getCenterY() - sentinel.getCenterY()) <= CrystalSentinel.WARD_RADIUS) {
                    ally.ward(CrystalSentinel.WARD_SECONDS);
                    warded++;
                }
            }
            if (warded > 0) {
                wards++;
                sentinel.playSpecialAnimation();
                wardCooldown = CrystalSentinel.WARD_COOLDOWN;
            }
        }
        return false;
    }

    /** Entre o jogador e o aliado mais ferido por perto (bloqueia o caminho até ele). */
    @Override
    public Point2D.Double repositionTarget(AIController ctl, AIWorld w) {
        Enemy sentinel = ctl.getEnemy();
        Enemy protege = null;
        double best = Double.MAX_VALUE;
        for (Enemy ally : w.room().getEnemies()) {
            if (ally == sentinel || !ally.isAlive()) {
                continue;
            }
            double d = Math.hypot(ally.getCenterX() - sentinel.getCenterX(), ally.getCenterY() - sentinel.getCenterY());
            double score = d * 0.01 + ally.getHpRatio() + (ally.isRanged() ? -0.5 : 0);
            if (d < 260 && score < best) {
                best = score;
                protege = ally;
            }
        }
        if (protege == null) {
            return null;
        }
        Player p = w.player();
        double t = 0.4; // 40% do caminho entre o protegido e o jogador
        return new Point2D.Double(protege.getCenterX() + (p.getCenterX() - protege.getCenterX()) * t,
                protege.getCenterY() + (p.getCenterY() - protege.getCenterY()) * t);
    }

    public int getWards() {
        return wards;
    }
}
