package dungeonzero.ai.control;

import dungeonzero.ai.behavior.PlayerBehaviorProfile;
import dungeonzero.ai.core.Personality;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.UtilityEvaluator;

import java.awt.geom.Point2D;

/**
 * Comportamento de uma espécie: pontuação das estratégias (Utility AI) e execução das estratégias próprias.
 * Cada inimigo recebe a sua instância (pode guardar estado de execução).
 */
public interface EnemyBehavior extends UtilityEvaluator.Scorer {

    /** Tendência de personalidade da espécie. */
    Personality speciesBias();

    /** Preparação do golpe para a estratégia (nunca abaixo do mínimo de reação do jogo). */
    double windupSeconds(Strategy strategy, AIController controller);

    /** Janela de vulnerabilidade após o ataque. */
    double recoverySeconds(Strategy strategy);

    /** Velocidade de giro (graus por segundo): limita mudanças de direção. */
    double turnRateDegrees();

    /**
     * Inicia uma estratégia própria da espécie (disparo, ataques do chefe).
     *
     * @return verdadeiro se a estratégia é própria e foi iniciada
     */
    default boolean startSpecial(Strategy strategy, AIController controller, AIWorld world) {
        return false;
    }

    /**
     * Executa uma estratégia própria a cada quadro.
     *
     * @return verdadeiro enquanto ela estiver em andamento (decisões ficam bloqueadas)
     */
    default boolean updateSpecial(AIController controller, AIWorld world, double deltaSeconds) {
        return false;
    }

    /** Combina a predisposição coletiva com o que o inimigo presenciou. */
    default PlayerBehaviorProfile combineProfile(PlayerBehaviorProfile prior, PlayerBehaviorProfile witnessed) {
        if (prior.confidence() <= 0) {
            return witnessed;
        }
        return prior.blend(witnessed, Math.max(0.5, witnessed.confidence()));
    }

    /** Multiplicador da influência de adaptação (o chefe aumenta por fase). */
    default double adaptationMultiplier(AIController controller) {
        return 1.0;
    }

    /** Multiplicador do intervalo entre decisões. */
    default double decisionIntervalFactor(AIController controller) {
        return 1.0;
    }

    /** Destino de reposicionamento próprio da espécie, ou null para o padrão (espalhar-se). */
    default Point2D.Double repositionTarget(AIController controller, AIWorld world) {
        return null;
    }

    /** Fase atual (chefe) ou 1. */
    default int phase(AIController controller) {
        return 1;
    }
}
