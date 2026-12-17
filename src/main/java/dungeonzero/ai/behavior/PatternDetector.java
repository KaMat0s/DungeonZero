package dungeonzero.ai.behavior;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Memória imediata: guarda as últimas ações (limite de quantidade e de tempo) e identifica sequências repetidas
 * (2 e 3 ações), a próxima ação provável e mudanças repentinas de comportamento.
 * <p>
 * Cada ocorrência de sequência recebe peso pela recência (0,9 por posição de distância do fim), de modo que
 * repetições recentes contam mais. A confiança considera a fração das sequências e a quantidade de observações.
 */
public class PatternDetector {

    /** Ocorrências ponderadas mínimas para considerar um padrão. */
    public static final double MIN_OCCURRENCES = 2.5;
    private static final double RECENCY = 0.9;

    private record Entry(ActionToken token, double time) {
    }

    private final int limit;
    private final double window;
    private final Deque<Entry> history = new ArrayDeque<>();

    public PatternDetector(int limit, double windowSeconds) {
        if (limit < 3 || windowSeconds <= 0) {
            throw new IllegalArgumentException("Histórico muito pequeno");
        }
        this.limit = limit;
        this.window = windowSeconds;
    }

    public void record(ActionToken token, double time) {
        history.addLast(new Entry(token, time));
        while (history.size() > limit) {
            history.removeFirst();
        }
    }

    /** Remove ações mais antigas que a janela. */
    public void expire(double now) {
        while (!history.isEmpty() && now - history.peekFirst().time() > window) {
            history.removeFirst();
        }
    }

    public int size() {
        return history.size();
    }

    public void clear() {
        history.clear();
    }

    /**
     * Sequência mais forte (2 ou 3 ações) na janela, ou null se nenhuma tiver observações suficientes.
     * <p>
     * Confiança = previsibilidade × quantidade: a fração de vezes em que o início da sequência foi seguido
     * pela mesma ação final (ponderada pela recência) multiplicada por min(1, ocorrências / 4).
     * Uma rotina repetida (ex.: ataque, ataque, esquiva) é muito previsível; ações variadas, pouco.
     */
    public BehaviorPattern strongestPattern() {
        List<ActionToken> tokens = tokens();
        BehaviorPattern best = null;
        for (int n = 3; n >= 2; n--) {
            if (tokens.size() < n + 1) {
                continue;
            }
            Map<List<ActionToken>, Double> weighted = new LinkedHashMap<>();
            Map<List<ActionToken>, Double> prefixes = new LinkedHashMap<>();
            int windows = tokens.size() - n + 1;
            for (int i = 0; i < windows; i++) {
                List<ActionToken> key = List.copyOf(tokens.subList(i, i + n));
                double weight = Math.pow(RECENCY, windows - 1 - i);
                weighted.merge(key, weight, Double::sum);
                prefixes.merge(key.subList(0, n - 1), weight, Double::sum);
            }
            for (Map.Entry<List<ActionToken>, Double> e : weighted.entrySet()) {
                if (e.getValue() < MIN_OCCURRENCES) {
                    continue;
                }
                double predictability = e.getValue() / prefixes.get(e.getKey().subList(0, n - 1));
                double amount = Math.min(1, e.getValue() / 4.0);
                double confidence = Math.min(1, predictability * amount);
                if (best == null || confidence > best.confidence() + 1e-9) {
                    best = new BehaviorPattern(e.getKey(), e.getValue(), confidence);
                }
            }
        }
        return best;
    }

    /**
     * Ação mais provável depois da última registrada, com a probabilidade observada.
     *
     * @return null sem observações suficientes (peso de transições recentes a partir da última ação menor que 2)
     */
    public Prediction predictNext() {
        List<ActionToken> tokens = tokens();
        if (tokens.size() < 2) {
            return null;
        }
        ActionToken last = tokens.get(tokens.size() - 1);
        Map<ActionToken, Double> next = new EnumMap<>(ActionToken.class);
        double total = 0;
        for (int i = 0; i < tokens.size() - 1; i++) {
            if (tokens.get(i) == last) {
                double w = Math.pow(RECENCY, tokens.size() - 2 - i);
                next.merge(tokens.get(i + 1), w, Double::sum);
                total += w;
            }
        }
        if (total < 2.0) {
            return null;
        }
        ActionToken best = null;
        double bestWeight = 0;
        for (Map.Entry<ActionToken, Double> e : next.entrySet()) {
            if (e.getValue() > bestWeight) {
                best = e.getKey();
                bestWeight = e.getValue();
            }
        }
        return new Prediction(best, bestWeight / total);
    }

    /**
     * Mudança repentina: a ação mais comum dos últimos 5 s difere da dos 5 s anteriores
     * (mínimo de 4 ações em cada metade).
     */
    public boolean suddenChange(double now) {
        Map<ActionToken, Integer> recent = new EnumMap<>(ActionToken.class);
        Map<ActionToken, Integer> older = new EnumMap<>(ActionToken.class);
        double half = window / 2;
        for (Entry e : history) {
            if (now - e.time() <= half) {
                recent.merge(e.token(), 1, Integer::sum);
            } else if (now - e.time() <= window) {
                older.merge(e.token(), 1, Integer::sum);
            }
        }
        if (count(recent) < 4 || count(older) < 4) {
            return false;
        }
        return top(recent) != top(older);
    }

    /** Ações na ordem (somente as dentro da janela). */
    public List<ActionToken> tokens() {
        List<ActionToken> result = new ArrayList<>(history.size());
        for (Entry e : history) {
            result.add(e.token());
        }
        return result;
    }

    private static int count(Map<ActionToken, Integer> map) {
        int sum = 0;
        for (int v : map.values()) {
            sum += v;
        }
        return sum;
    }

    private static ActionToken top(Map<ActionToken, Integer> map) {
        ActionToken best = null;
        int bestCount = -1;
        Iterator<Map.Entry<ActionToken, Integer>> it = map.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<ActionToken, Integer> e = it.next();
            if (e.getValue() > bestCount) {
                best = e.getKey();
                bestCount = e.getValue();
            }
        }
        return best;
    }

    /** Próxima ação prevista e sua probabilidade observada. */
    public record Prediction(ActionToken token, double probability) {
    }
}
