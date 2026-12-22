package dungeonzero.ai.enemies;

import dungeonzero.ai.behavior.PlayerBehaviorProfile;
import dungeonzero.ai.control.AIController;
import dungeonzero.ai.control.EnemyBehavior;
import dungeonzero.ai.core.CombatRole;
import dungeonzero.ai.core.Personality;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.AIContext;
import dungeonzero.entities.Enemy;

/**
 * Pontuação comum às espécies corpo a corpo. As subclasses ajustam as utilidades da sua espécie.
 * <p>
 * A utilidade base descreve a situação (distância, vida, permissão de ataque, papel no grupo).
 * O termo adaptativo usa apenas o que foi observado do jogador (perfil e padrões presenciados) e
 * reações às habilidades de Ressonância já vistas; ele é multiplicado pela influência máxima do andar.
 */
public abstract class BaseBehavior implements EnemyBehavior {

    @Override
    public boolean isAvailable(Strategy strategy, AIContext c) {
        return switch (strategy) {
            case CHASE -> c.playerVisible() || c.hasLastKnown();
            case ATTACK, HEAVY_ATTACK -> c.playerVisible() && c.canAttack() && c.attackPermission()
                    && c.distance() < 140;
            case FEINT -> c.playerVisible() && c.canAttack() && c.attackPermission() && c.distance() < 90;
            case COUNTER -> c.counterReady() && c.canAttack() && c.attackPermission();
            case DEFEND -> c.canGuard() && c.playerVisible() && c.distance() < 110;
            case FLANK -> c.playerVisible() && c.distance() < 220 && c.distance() > 18;
            case RETREAT -> c.playerVisible() && !c.noEscape();
            case REPOSITION -> c.playerVisible();
            case WAIT -> c.playerVisible();
            case AVOID_AREA -> c.insideSlowArea();
            default -> false;
        };
    }

    @Override
    public double baseUtility(Strategy strategy, AIContext c) {
        return switch (strategy) {
            case CHASE -> !c.playerVisible() ? 0.6 : c.inStrikeRange() ? 0.1 : (c.attackPermission() ? 0.55 : 0.25);
            case ATTACK -> (c.inStrikeRange() ? 0.85 : c.distance() < 90 ? 0.62 : 0.4)
                    + (c.playerRecovering() ? 0.15 : 0);
            case HEAVY_ATTACK -> (c.inStrikeRange() ? 0.45 : 0.25) + (c.playerRecovering() ? 0.2 : 0);
            case FEINT -> 0.12;
            case COUNTER -> 0.95;
            case DEFEND -> c.playerAttackingTowardMe() ? 0.5 : 0.12;
            case FLANK -> c.role() == CombatRole.FLANKER ? 0.62 : 0.18;
            case RETREAT -> (c.hpRatio() < 0.3 ? 0.55 : 0.05) + Math.min(0.3, c.recentDamage());
            case REPOSITION -> 0.12 + (c.sawCollapse() && c.clustered() ? 0.15 : 0)
                    + (c.sawRupture() && c.alignedWithAlly() ? 0.15 : 0);
            case WAIT -> c.role() == CombatRole.PROTECTOR && !c.inStrikeRange() ? 0.75
                    : !c.attackPermission() || c.role() == CombatRole.WAITING ? 0.6 : 0.08;
            case AVOID_AREA -> 0.9;
            default -> 0;
        };
    }

    @Override
    public double adaptiveUtility(Strategy strategy, AIContext c) {
        PlayerBehaviorProfile p = c.profile();
        double conf = Math.min(1, p.confidence());
        return switch (strategy) {
            // Contra quem bloqueia de frente: rodear em vez de bater no escudo.
            case FLANK -> conf * (p.defense() * 0.9 + p.caution() * 0.3) + (c.playerBlockingTowardMe() ? 0.5 : 0)
                    + Math.min(0.4, c.frontalPressure() * 0.15);
            // Contra quem esquiva sempre no aviso: esperar a esquiva passar e atacar na recuperação.
            case WAIT -> conf * p.evasion() * (c.playerRecovering() ? -0.6 : 0.5);
            case ATTACK -> conf * (c.playerRecovering() ? p.evasion() * 0.6 : 0)
                    - (c.playerBlockingTowardMe() ? 0.6 : 0) - Math.min(0.5, c.dodgedByPlayer() * 0.15);
            case RETREAT -> conf * p.aggression() * 0.4 - conf * p.caution() * 0.3;
            case REPOSITION -> (c.sawCollapse() && c.clustered() ? 0.8 : 0)
                    + (c.sawRupture() && c.alignedWithAlly() ? 0.8 : 0);
            case CHASE -> -conf * p.caution() * 0.2;
            default -> 0;
        };
    }

    @Override
    public double personalityBias(Strategy strategy, Personality t) {
        return switch (strategy) {
            case ATTACK, HEAVY_ATTACK, CHASE -> (t.aggression() - 0.5) * 2;
            case RETREAT -> (0.5 - t.courage()) * 2;
            case WAIT -> (t.patience() - 0.5) * 2;
            case FLANK -> (t.flanking() - 0.5) * 2;
            case DEFEND, COUNTER -> (t.defensiveness() - 0.5) * 2;
            case FEINT -> (t.precision() - 0.5) * 2;
            default -> 0;
        };
    }

    @Override
    public boolean isEmergency(Strategy strategy, AIContext c) {
        return strategy == Strategy.AVOID_AREA && c.insideSlowArea()
                || strategy == Strategy.RETREAT && c.hpRatio() < 0.2 && c.recentDamage() > 0.15;
    }

    @Override
    public double recoverySeconds(Strategy strategy) {
        return switch (strategy) {
            case HEAVY_ATTACK -> 0.65;
            case FEINT -> 0.3;
            case COUNTER -> 0.35;
            default -> 0.4;
        };
    }

    /**
     * Varia o ritmo da preparação em torno do valor padrão. A variação cresce com a adaptação aplicada
     * e com o quanto o jogador vem esquivando no aviso; nunca fica abaixo do mínimo de reação do jogo.
     */
    protected static double variedWindup(AIController ctl, double min, double max) {
        Enemy enemy = ctl.getEnemy();
        double base = enemy.getDefaultWindup();
        double pressure = Math.min(1, ctl.getMemory().getRecentDodgedByPlayer() / 3.0);
        double spread = ctl.getAppliedAdaptation() * (0.4 + 0.6 * pressure);
        double offset = (ctl.getRandom().nextDouble() * 2 - 1) * spread;
        double value = offset >= 0 ? base + offset * (max - base) : base + offset * (base - min);
        return Math.max(Enemy.MIN_WINDUP_SECONDS, Math.max(min, Math.min(max, value)));
    }
}
