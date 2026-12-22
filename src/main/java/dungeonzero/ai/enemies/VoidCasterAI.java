package dungeonzero.ai.enemies;

import dungeonzero.ai.behavior.PlayerBehaviorTracker;
import dungeonzero.ai.control.AIController;
import dungeonzero.ai.control.AIWorld;
import dungeonzero.ai.core.AIState;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.AIContext;
import dungeonzero.dungeon.Hazard;
import dungeonzero.entities.Player;
import dungeonzero.entities.caverns.VoidCaster;

import java.awt.geom.Point2D;

/**
 * Void Caster — controle de espaço. Mantém distância e dispara estilhaços de cristal como o arqueiro (mesma mira
 * com previsão limitada) e, a cada {@link VoidCaster#ZONE_COOLDOWN} s, conjura uma área do vazio onde o jogador
 * está: o círculo aparece no chão {@link VoidCaster#ZONE_WARNING} s antes de ferir. Contra quem fica parado ou
 * bloqueando, a área é mais provável; depois de conjurar, troca de posição.
 */
public class VoidCasterAI extends GoblinArcherAI {

    public static final double CAST_SECONDS = 0.55;
    /** Recarga da área quando o jogador permanece numa mesma região (40% mais rápida). */
    public static final double CAMPING_COOLDOWN_RATE = 1.4;

    private static final Strategy[] STRATEGIES = {
            Strategy.SHOOT, Strategy.LEAD_SHOT, Strategy.VOID_ZONE, Strategy.CHASE, Strategy.RETREAT,
            Strategy.REPOSITION, Strategy.WAIT, Strategy.AVOID_AREA
    };

    private double zoneCooldown = 2.5;
    private double castTimer;
    private boolean casting;
    private int zones;
    /** Áreas lançadas na região onde o jogador vinha permanecendo (negação de área adaptativa). */
    private int campDenials;
    private double campX = Double.NaN;
    private double campY = Double.NaN;

    @Override
    public Strategy[] strategies() {
        return STRATEGIES;
    }

    @Override
    public boolean isAvailable(Strategy s, AIContext c) {
        if (s == Strategy.VOID_ZONE) {
            return zoneCooldown <= 0 && c.playerVisible() && c.canAttack() && c.distance() < 340;
        }
        return super.isAvailable(s, c);
    }

    @Override
    public double baseUtility(Strategy s, AIContext c) {
        if (s == Strategy.VOID_ZONE) {
            return 0.8;
        }
        return super.baseUtility(s, c);
    }

    @Override
    public double adaptiveUtility(Strategy s, AIContext c) {
        if (s == Strategy.VOID_ZONE) {
            double conf = Math.min(1, c.profile().confidence());
            return conf * (c.profile().defense() * 0.6 + c.profile().caution() * 0.4)
                    + (c.playerBlockingTowardMe() ? 0.3 : 0);
        }
        return super.adaptiveUtility(s, c);
    }

    @Override
    public boolean startSpecial(Strategy s, AIController ctl, AIWorld w) {
        if (s != Strategy.VOID_ZONE) {
            return super.startSpecial(s, ctl, w);
        }
        VoidCaster caster = (VoidCaster) ctl.getEnemy();
        casting = true;
        castTimer = CAST_SECONDS;
        caster.faceToward(w.player().getCenterX(), w.player().getCenterY());
        caster.resetAttackCooldown();
        caster.playSpecialAnimation();
        zoneCooldown = caster.zoneCooldown();
        ctl.setState(AIState.WINDUP);
        ctl.setStrikeStrategy(s);
        return true;
    }

    @Override
    public boolean updateSpecial(AIController ctl, AIWorld w, double dt) {
        PlayerBehaviorTracker.CampingSpot camp = ctl.getWitness().campingSpot();
        campX = camp == null ? Double.NaN : camp.x();
        campY = camp == null ? Double.NaN : camp.y();
        // Jogador fixo numa região: a área recarrega mais rápido para tirá-lo de lá.
        zoneCooldown = Math.max(0, zoneCooldown - dt * (camp == null ? 1 : CAMPING_COOLDOWN_RATE));
        if (!casting) {
            return super.updateSpecial(ctl, w, dt);
        }
        VoidCaster caster = (VoidCaster) ctl.getEnemy();
        if (caster.isStunned() || !caster.isAlive()) {
            casting = false;
            ctl.enterRecovery(Strategy.VOID_ZONE, w);
            return false;
        }
        castTimer -= dt;
        if (castTimer > 0) {
            return true;
        }
        Player p = w.player();
        int damage = Math.max(1, (int) Math.round(caster.getRangedAttack() * 0.45));
        double zx = p.getCenterX();
        double zy = p.getCenterY() + 4;
        if (!Double.isNaN(campX) && Math.hypot(campX - p.getCenterX(), campY - p.getCenterY()) < 80) {
            zx = campX; // nega a região inteira, não só o ponto onde o jogador está
            zy = campY;
            campDenials++;
        }
        Point2D.Double spot = zoneTarget(w, zx, zy);
        w.room().getHazards().add(zoneHazard(caster, spot.x, spot.y, damage));
        zones++;
        casting = false;
        ctl.enterRecovery(Strategy.VOID_ZONE, w);
        return false;
    }

    /** Conjurando uma área (pose de conjuração). */
    public boolean isCasting() {
        return casting;
    }

    public int getCampDenials() {
        return campDenials;
    }

    public int getZones() {
        return zones;
    }

    /** Área conjurada (Tecelão de Correntes troca por correntes). */
    protected Hazard zoneHazard(VoidCaster caster, double x, double y, int damage) {
        return Hazard.voidZone(x, y, caster.zoneRadius(), caster.zoneWarning(), caster.zoneSeconds(), damage);
    }

    /** Ponto da área (padrão: onde o jogador está ou a região onde vinha permanecendo). */
    protected Point2D.Double zoneTarget(AIWorld w, double x, double y) {
        return new Point2D.Double(x, y);
    }
}
