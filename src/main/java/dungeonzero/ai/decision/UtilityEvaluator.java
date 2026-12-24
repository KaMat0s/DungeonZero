package dungeonzero.ai.decision;

import dungeonzero.ai.behavior.PlayStyle;
import dungeonzero.ai.core.AIConfig;
import dungeonzero.ai.core.Personality;
import dungeonzero.ai.core.Strategy;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

/**
 * Utility AI: pontua cada estratégia disponível e escolhe a maior.
 * <pre>
 * utilidade = base(contexto)
 *           + adaptação × (termoAdaptativo + 1,5 × (peso − 1))
 *           + 0,15 × personalidade
 *           − penalidade de troca (se não for a estratégia atual)
 *           + ruído controlado
 *           + 1 (se emergencial e válida)
 * </pre>
 * "adaptação" é a influência máxima permitida no andar; estratégias indisponíveis nunca são escolhidas.
 */
public class UtilityEvaluator {

    /** Pontuação de uma espécie de inimigo. */
    public interface Scorer {
        /** Estratégias que a espécie possui. */
        Strategy[] strategies();

        /** Condições reais de execução (recarga, permissão, habilidade). */
        boolean isAvailable(Strategy strategy, AIContext context);

        /** Utilidade situacional (0 a 1). */
        double baseUtility(Strategy strategy, AIContext context);

        /** Termo adaptativo (-1 a 1) baseado no que foi observado do jogador. */
        double adaptiveUtility(Strategy strategy, AIContext context);

        /** Tendência pessoal (-1 a 1). */
        double personalityBias(Strategy strategy, Personality personality);

        /** Ação emergencial válida (ex.: sair de área perigosa, fugir com pouca vida). */
        boolean isEmergency(Strategy strategy, AIContext context);
    }

    private final AIConfig config;

    public UtilityEvaluator(AIConfig config) {
        this.config = config;
    }

    public AIDecision evaluate(Scorer scorer, AIContext context, Personality personality,
                               AdaptiveWeightSystem weights, PlayStyle contextStyle, Strategy current, Random random) {
        Map<Strategy, Double> scores = new EnumMap<>(Strategy.class);
        Strategy best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        Strategy bestPlain = null;
        double bestPlainScore = Double.NEGATIVE_INFINITY;
        boolean bestEmergency = false;
        for (Strategy s : scorer.strategies()) {
            double noise = (random.nextDouble() - 0.5) * config.decisionNoise();
            if (!scorer.isAvailable(s, context)) {
                continue;
            }
            double base = scorer.baseUtility(s, context);
            double personal = 0.15 * scorer.personalityBias(s, personality);
            double penalty = current != null && s != current ? config.switchPenalty() : 0;
            boolean emergency = scorer.isEmergency(s, context);
            double plain = base + personal - penalty + noise + (emergency ? 1 : 0);
            double learned = 1.5 * (weights.get(s, contextStyle) - 1);
            double adaptive = context.adaptation() * clamp(scorer.adaptiveUtility(s, context) + learned
                    + WeaponAdaptation.term(s, context));
            double total = plain + adaptive;
            scores.put(s, total);
            if (total > bestScore) {
                bestScore = total;
                best = s;
                bestEmergency = emergency;
            }
            if (plain > bestPlainScore) {
                bestPlainScore = plain;
                bestPlain = s;
            }
        }
        if (best == null) {
            throw new IllegalStateException("Nenhuma estratégia disponível");
        }
        return new AIDecision(best, bestScore, scores, best != bestPlain, bestEmergency);
    }

    private static double clamp(double v) {
        return Math.max(-1.5, Math.min(1.5, v));
    }
}
