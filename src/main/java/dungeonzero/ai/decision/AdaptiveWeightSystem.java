package dungeonzero.ai.decision;

import dungeonzero.ai.behavior.PlayStyle;
import dungeonzero.ai.core.AIConfig;
import dungeonzero.ai.core.Strategy;

/**
 * Pesos adaptativos por estratégia e por contexto (estilo dominante do jogador), inspirados em aprendizado
 * por reforço leve: sucesso aumenta, falha reduz, sempre dentro de [mínimo, máximo] e voltando gradualmente
 * ao neutro (1,0) com o tempo, o que permite recuperar estratégias malsucedidas.
 */
public class AdaptiveWeightSystem {

    private final AIConfig config;
    private final double[][] weights = new double[Strategy.values().length][PlayStyle.values().length];

    public AdaptiveWeightSystem(AIConfig config) {
        this.config = config;
        for (double[] row : weights) {
            java.util.Arrays.fill(row, 1.0);
        }
    }

    public double get(Strategy strategy, PlayStyle context) {
        return weights[strategy.ordinal()][context.ordinal()];
    }

    /** Define o valor inicial de uma estratégia em todos os contextos (memória coletiva). */
    public void seed(Strategy strategy, double value) {
        java.util.Arrays.fill(weights[strategy.ordinal()], clamp(value));
    }

    /**
     * Atualiza o peso após um resultado.
     *
     * @param intensity 0 a 1 (resultado parcial, ex.: golpe no vazio = 0,5)
     */
    public void reward(Strategy strategy, PlayStyle context, boolean success, double intensity) {
        double delta = (success ? config.weightReward() : -config.weightPenalty()) * Math.max(0, Math.min(1, intensity));
        int s = strategy.ordinal();
        int c = context.ordinal();
        weights[s][c] = clamp(weights[s][c] + delta);
        // Contextos semelhantes aprendem um pouco (generalização leve).
        for (int other = 0; other < weights[s].length; other++) {
            if (other != c) {
                weights[s][other] = clamp(weights[s][other] + delta * 0.2);
            }
        }
    }

    /** Retorno gradual ao neutro: a influência de resultados antigos diminui. */
    public void decay(double deltaSeconds) {
        double k = 1 - Math.exp(-deltaSeconds / config.weightRecoverySeconds());
        for (double[] row : weights) {
            for (int i = 0; i < row.length; i++) {
                row[i] += (1.0 - row[i]) * k;
            }
        }
    }

    private double clamp(double v) {
        return Math.max(config.weightMin(), Math.min(config.weightMax(), v));
    }
}
