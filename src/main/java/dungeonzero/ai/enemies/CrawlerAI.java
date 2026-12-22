package dungeonzero.ai.enemies;

import dungeonzero.ai.behavior.PlayerBehaviorProfile;
import dungeonzero.ai.control.AIController;
import dungeonzero.ai.control.AIWorld;
import dungeonzero.ai.core.AIState;
import dungeonzero.ai.core.Personality;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.AIContext;
import dungeonzero.combat.AttackOutcome;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.caverns.CrystalCrawler;

/**
 * Crystal Crawler — perseguição. Investida curta anunciada (direção travada no aviso, não persegue), mirando
 * à frente do jogador quando ele corre (interceptação limitada pela adaptação), troca de ângulo entre investidas
 * e fica exposta na recuperação. Também golpeia de perto.
 */
public final class CrawlerAI extends BaseBehavior {

    public static final double CHARGE_COOLDOWN = 2.6;
    public static final double CHARGE_WINDUP = 0.45;
    public static final double MAX_LEAD = 70;

    private static final Strategy[] STRATEGIES = {
            Strategy.CHASE, Strategy.ATTACK, Strategy.CHARGE, Strategy.FLANK, Strategy.RETREAT, Strategy.REPOSITION,
            Strategy.WAIT, Strategy.AVOID_AREA
    };
    private static final Personality BIAS = new Personality(0.7, 0.65, 0.35, 0.65, 0.25, 0.45, 0.6);

    private double chargeCooldown = 0.4;
    private boolean charging;
    private double castTimer;
    private double dashTimer;
    private double dirX;
    private double dirY;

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
        if (s == Strategy.CHARGE) {
            return chargeCooldown <= 0 && c.playerVisible() && c.canAttack() && c.distance() > 60
                    && c.distance() < 260;
        }
        return super.isAvailable(s, c);
    }

    @Override
    public double baseUtility(Strategy s, AIContext c) {
        if (s == Strategy.CHARGE) {
            return c.distance() > 90 ? 0.75 : 0.35;
        }
        double v = super.baseUtility(s, c);
        return s == Strategy.FLANK ? v + 0.12 : v;
    }

    @Override
    public double adaptiveUtility(Strategy s, AIContext c) {
        PlayerBehaviorProfile p = c.profile();
        double conf = Math.min(1, p.confidence());
        if (s == Strategy.CHARGE) {
            // Contra quem foge e mantém distância: mais investidas.
            return conf * (p.caution() * 0.6 + p.evasion() * 0.3);
        }
        return super.adaptiveUtility(s, c);
    }

    @Override
    public double windupSeconds(Strategy s, AIController ctl) {
        return s == Strategy.CHARGE ? CHARGE_WINDUP : variedWindup(ctl, 0.32, 0.6);
    }

    @Override
    public double recoverySeconds(Strategy s) {
        return s == Strategy.CHARGE ? 0.8 : 0.4;
    }

    @Override
    public double turnRateDegrees() {
        return 360;
    }

    @Override
    public boolean startSpecial(Strategy s, AIController ctl, AIWorld w) {
        if (s != Strategy.CHARGE) {
            return false;
        }
        Enemy crawler = ctl.getEnemy();
        Player player = w.player();
        double tx = player.getCenterX();
        double ty = player.getCenterY();
        // Interceptação: mira à frente do jogador, proporcional à adaptação e limitada.
        double factor = Math.min(1, ctl.getAppliedAdaptation() / 0.7) * 0.5;
        double ox = player.getVelocityX() * 0.45 * factor;
        double oy = player.getVelocityY() * 0.45 * factor;
        double len = Math.hypot(ox, oy);
        if (len > MAX_LEAD) {
            ox = ox / len * MAX_LEAD;
            oy = oy / len * MAX_LEAD;
        }
        double dx = tx + ox - crawler.getCenterX();
        double dy = ty + oy - crawler.getCenterY();
        double d = Math.hypot(dx, dy);
        if (d < 1) {
            return false;
        }
        dirX = dx / d;
        dirY = dy / d;
        charging = true;
        castTimer = CHARGE_WINDUP;
        dashTimer = 0;
        crawler.faceToward(tx, ty);
        crawler.playSpecialAnimation(); // agacha antes da investida
        crawler.resetAttackCooldown();
        chargeCooldown = CHARGE_COOLDOWN;
        ctl.setState(AIState.WINDUP);
        ctl.setStrikeStrategy(s);
        return true;
    }

    @Override
    public boolean updateSpecial(AIController ctl, AIWorld w, double dt) {
        chargeCooldown = Math.max(0, chargeCooldown - dt);
        if (!charging) {
            return false;
        }
        Enemy crawler = ctl.getEnemy();
        if (crawler.isStunned() || !crawler.isAlive()) {
            crawler.endContactAttack();
            charging = false;
            ctl.enterRecovery(Strategy.CHARGE, w);
            return false;
        }
        if (castTimer > 0) {
            castTimer -= dt;
            if (castTimer > 0) {
                return true;
            }
            dashTimer = CrystalCrawler.DASH_SECONDS;
            crawler.startContactAttack(1.0);
        }
        dashTimer -= dt;
        boolean blocked = w.collision().move(crawler, dirX * CrystalCrawler.DASH_SPEED * dt,
                dirY * CrystalCrawler.DASH_SPEED * dt, w.room());
        if (dashTimer > 0 && !blocked && !crawler.isContactAttackResolved()) {
            return true;
        }
        boolean resolved = crawler.isContactAttackResolved();
        crawler.endContactAttack();
        charging = false;
        if (!resolved) {
            ctl.onAttackOutcome(AttackOutcome.MISSED, w);
        }
        ctl.enterRecovery(Strategy.CHARGE, w);
        return false;
    }

    /** Aviso da investida em andamento (para o desenho da linha). */
    public boolean isTelegraphing() {
        return charging && castTimer > 0;
    }

    public double getDirX() {
        return dirX;
    }

    public double getDirY() {
        return dirY;
    }
}
