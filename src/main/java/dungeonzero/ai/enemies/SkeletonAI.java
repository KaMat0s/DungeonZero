package dungeonzero.ai.enemies;

import dungeonzero.ai.behavior.ActionToken;
import dungeonzero.ai.behavior.PlayerBehaviorProfile;
import dungeonzero.ai.control.AIController;
import dungeonzero.ai.core.Personality;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.AIContext;

/**
 * Skeleton — inteligência tática. Guarda frontal limitada (com recarga) contra pressão frontal, contra-ataque
 * após defender, golpe pesado e flanco contra quem bloqueia, finta contra quem esquiva no aviso e
 * variação de ritmo. A guarda só protege a frente: ataques pelos lados continuam passando.
 */
public final class SkeletonAI extends BaseBehavior {

    private static final Strategy[] STRATEGIES = {
            Strategy.CHASE, Strategy.ATTACK, Strategy.HEAVY_ATTACK, Strategy.FEINT, Strategy.COUNTER,
            Strategy.DEFEND, Strategy.FLANK, Strategy.RETREAT, Strategy.WAIT, Strategy.REPOSITION,
            Strategy.AVOID_AREA
    };
    private static final Personality BIAS = new Personality(0.5, 0.6, 0.55, 0.6, 0.55, 0.55, 0.6);

    @Override
    public Strategy[] strategies() {
        return STRATEGIES;
    }

    @Override
    public Personality speciesBias() {
        return BIAS;
    }

    @Override
    public double adaptiveUtility(Strategy strategy, AIContext c) {
        double value = super.adaptiveUtility(strategy, c);
        PlayerBehaviorProfile p = c.profile();
        double conf = Math.min(1, p.confidence());
        boolean predictsAttack = c.pattern() != null && c.pattern().confidence() >= 0.5
                && c.pattern().tokens().get(c.pattern().tokens().size() - 1) == ActionToken.ATTACK;
        return switch (strategy) {
            // Jogador agressivo e golpes frontais seguidos: guarda. Se já apanhou pelos lados, a guarda perde valor.
            case DEFEND -> conf * p.aggression() * 0.8 + Math.min(0.5, c.frontalPressure() * 0.2)
                    + (predictsAttack ? 0.3 : 0) - Math.min(0.6, c.flankHits() * 0.25);
            case COUNTER -> conf * p.aggression() * 0.4;
            // Jogador que bloqueia muito: golpe pesado (mais dano residual no bloqueio) e flanco.
            case HEAVY_ATTACK -> conf * p.defense() * 0.9 + (c.playerBlockingTowardMe() ? 0.4 : 0);
            // Jogador que esquiva no aviso: finta para provocar a esquiva antes do golpe real.
            case FEINT -> conf * p.evasion() * 0.9 + Math.min(0.5, c.dodgedByPlayer() * 0.15);
            default -> value;
        };
    }

    @Override
    public double windupSeconds(Strategy strategy, AIController controller) {
        return switch (strategy) {
            case HEAVY_ATTACK -> Math.max(0.6, variedWindup(controller, 0.5, 0.85) + 0.15);
            case FEINT -> 0.28;
            case COUNTER -> 0.32;
            default -> variedWindup(controller, 0.35, 0.8);
        };
    }

    @Override
    public double turnRateDegrees() {
        return 240;
    }
}
