package dungeonzero.ai.memory;

import dungeonzero.ai.core.Strategy;

import java.util.EnumMap;
import java.util.Map;

/**
 * Sucessos e falhas de cada estratégia (contagens limitadas para não crescer indefinidamente).
 */
public class StrategyHistory {

    /**
     * Limite de tentativas guardadas por estratégia. Ao ultrapassar, as contagens são reduzidas à metade
     * (resultados antigos perdem peso, a proporção é preservada).
     */
    public static final int CAP = 50;

    private final Map<Strategy, int[]> results = new EnumMap<>(Strategy.class);

    public void record(Strategy strategy, boolean success) {
        int[] r = results.computeIfAbsent(strategy, s -> new int[2]);
        r[success ? 0 : 1]++;
        age(r);
    }

    private static void age(int[] r) {
        while (r[0] + r[1] > CAP) {
            r[0] = (r[0] + 1) / 2;
            r[1] = (r[1] + 1) / 2;
        }
    }

    public int successes(Strategy strategy) {
        return results.getOrDefault(strategy, new int[2])[0];
    }

    public int failures(Strategy strategy) {
        return results.getOrDefault(strategy, new int[2])[1];
    }

    public int attempts(Strategy strategy) {
        return successes(strategy) + failures(strategy);
    }

    /** Taxa de sucesso suavizada (prior de 1 sucesso em 2 tentativas). */
    public double successRate(Strategy strategy) {
        return (successes(strategy) + 1.0) / (attempts(strategy) + 2.0);
    }

    /** Soma os resultados de outro histórico (usada pela memória coletiva). */
    public void addAll(StrategyHistory other) {
        for (Map.Entry<Strategy, int[]> e : other.results.entrySet()) {
            int[] r = results.computeIfAbsent(e.getKey(), s -> new int[2]);
            r[0] += e.getValue()[0];
            r[1] += e.getValue()[1];
            age(r);
        }
    }

    public boolean isEmpty() {
        return results.isEmpty();
    }
}
