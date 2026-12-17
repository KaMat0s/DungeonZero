package dungeonzero.ai.decision;

import dungeonzero.ai.core.Strategy;

import java.util.Collections;
import java.util.Map;

/**
 * Resultado de uma avaliação de utilidade.
 *
 * @param strategy  estratégia escolhida
 * @param utility   utilidade da escolhida
 * @param scores    utilidade de cada estratégia disponível (diagnóstico)
 * @param adapted   a adaptação mudou a escolha (sem ela, outra estratégia venceria)
 * @param emergency escolhida por prioridade emergencial
 */
public record AIDecision(Strategy strategy, double utility, Map<Strategy, Double> scores, boolean adapted,
                         boolean emergency) {

    public AIDecision {
        scores = Collections.unmodifiableMap(scores);
    }
}
