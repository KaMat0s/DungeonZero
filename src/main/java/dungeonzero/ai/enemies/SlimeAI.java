package dungeonzero.ai.enemies;

import dungeonzero.ai.behavior.PlayerBehaviorProfile;
import dungeonzero.ai.control.AIController;
import dungeonzero.ai.core.Personality;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.AIContext;

/**
 * Slime — inteligência instintiva. Persegue e salta; adapta-se de forma simples:
 * varia o tempo do salto quando o jogador esquiva sempre no aviso, recua ou rodeia depois de
 * apanhar várias vezes seguidas de frente e espera a esquiva do jogador terminar.
 */
public final class SlimeAI extends BaseBehavior {

    private static final Strategy[] STRATEGIES = {
            Strategy.CHASE, Strategy.ATTACK, Strategy.FLANK, Strategy.RETREAT, Strategy.WAIT,
            Strategy.REPOSITION, Strategy.AVOID_AREA
    };
    private static final Personality BIAS = new Personality(0.65, 0.6, 0.3, 0.35, 0.2, 0.35, 0.4);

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
        // Instinto: só reage ao que sente diretamente (pancadas seguidas, saltos esquivados).
        return switch (strategy) {
            case RETREAT -> value + Math.min(0.5, c.frontalPressure() * 0.18);
            case FLANK -> value * 0.6 + Math.min(0.4, c.frontalPressure() * 0.12);
            case WAIT -> value + Math.min(0.4, c.dodgedByPlayer() * 0.12) * (c.playerRecovering() ? -1 : 1);
            case ATTACK -> value + (c.playerRecovering() ? conf * 0.3 : 0);
            default -> value;
        };
    }

    @Override
    public double windupSeconds(Strategy strategy, AIController controller) {
        return variedWindup(controller, 0.32, 0.75);
    }

    @Override
    public double recoverySeconds(Strategy strategy) {
        return 0.45;
    }

    @Override
    public double turnRateDegrees() {
        return 300;
    }

    @Override
    public PlayerBehaviorProfile combineProfile(PlayerBehaviorProfile prior, PlayerBehaviorProfile witnessed) {
        // Pouca memória coletiva: confia quase só no que viu.
        if (prior.confidence() <= 0) {
            return witnessed;
        }
        return prior.blend(witnessed, Math.max(0.75, witnessed.confidence()));
    }
}
