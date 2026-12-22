package dungeonzero.ai.enemies;

import dungeonzero.ai.control.AIController;
import dungeonzero.ai.control.AIWorld;
import dungeonzero.ai.core.AIState;
import dungeonzero.ai.core.Personality;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.AIContext;
import dungeonzero.dungeon.Hazard;
import dungeonzero.entities.foundry.SlagBellows;

/**
 * Fole de Escória — controle territorial. Aproxima-se devagar e expele escória num cone: as três áreas do cone e as
 * duas poças de calor aparecem no chão já no início da preparação (aviso de {@link SlagBellows#CONE_WINDUP} s, de
 * dentro para fora), com a direção travada. Depois fica parado na recuperação, com os lados abertos.
 */
public final class BellowsAI extends BaseBehavior {

    private static final Strategy[] STRATEGIES = {
            Strategy.CHASE, Strategy.CONE, Strategy.REPOSITION, Strategy.WAIT, Strategy.AVOID_AREA
    };
    private static final Personality BIAS = new Personality(0.55, 0.9, 0.7, 0.4, 0.3, 0.1, 0.4);
    /** Distância e raio das três áreas do cone (de dentro para fora). */
    static final double[] CONE_DIST = {34, 70, 106};
    static final double[] CONE_RADIUS = {20, 28, 36};

    private double ventTimer;
    private boolean venting;
    private int cones;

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
            case CONE -> c.playerVisible() && c.canAttack() && c.attackPermission()
                    && c.distance() < SlagBellows.CONE_REACH;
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
            case CONE -> 0.85;
            case CHASE -> c.distance() < SlagBellows.CONE_REACH * 0.7 ? 0.1 : 0.6;
            case REPOSITION -> 0.15;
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
        return SlagBellows.CONE_WINDUP;
    }

    @Override
    public double recoverySeconds(Strategy s) {
        return 1.1;
    }

    @Override
    public double turnRateDegrees() {
        return 90;
    }

    @Override
    public boolean startSpecial(Strategy s, AIController ctl, AIWorld w) {
        if (s != Strategy.CONE) {
            return false;
        }
        SlagBellows bellows = (SlagBellows) ctl.getEnemy();
        if (!w.reservations().tryReserve(bellows)) {
            return false;
        }
        bellows.beginVent(w.player().getCenterX() - bellows.getCenterX(),
                w.player().getCenterY() - bellows.getCenterY());
        bellows.resetAttackCooldown();
        bellows.playSpecialAnimation();
        int damage = bellows.getRangedAttack();
        int heat = Math.max(1, (int) Math.round(damage * 0.3));
        double dx = bellows.getConeDirX();
        double dy = bellows.getConeDirY();
        double cx = bellows.getCenterX();
        double cy = bellows.getCenterY() + 4;
        for (int i = 0; i < CONE_DIST.length; i++) {
            double warn = SlagBellows.CONE_WINDUP + i * 0.08;
            w.room().getHazards().add(Hazard.blast(cx + dx * CONE_DIST[i], cy + dy * CONE_DIST[i], CONE_RADIUS[i],
                    warn, damage).markSlag());
        }
        for (int i = 1; i < CONE_DIST.length; i++) {
            w.room().getHazards().add(Hazard.heat(cx + dx * CONE_DIST[i], cy + dy * CONE_DIST[i],
                    CONE_RADIUS[i] * 0.7, SlagBellows.CONE_WINDUP + 0.3, SlagBellows.HEAT_SECONDS, heat));
        }
        venting = true;
        ventTimer = SlagBellows.CONE_WINDUP + 0.25;
        cones++;
        ctl.setState(AIState.WINDUP);
        ctl.setStrikeStrategy(s);
        return true;
    }

    @Override
    public boolean updateSpecial(AIController ctl, AIWorld w, double dt) {
        if (!venting) {
            return false;
        }
        SlagBellows bellows = (SlagBellows) ctl.getEnemy();
        ventTimer -= dt;
        if (ventTimer > 0 && bellows.isAlive()) {
            return true;
        }
        venting = false;
        bellows.endVent();
        ctl.enterRecovery(Strategy.CONE, w);
        return false;
    }

    public int getCones() {
        return cones;
    }
}
