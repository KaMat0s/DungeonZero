package dungeonzero.shop;

import java.util.List;

/**
 * Estoque de um mercador em um andar: produtos garantidos (essenciais) e um sorteio de {@code picks}
 * produtos distintos do {@code pool}.
 */
public record FloorStock(List<StockRule> guaranteed, List<StockRule> pool, int picks) {

    public FloorStock {
        guaranteed = List.copyOf(guaranteed);
        pool = List.copyOf(pool);
        if (picks < 0 || picks > pool.size()) {
            throw new IllegalArgumentException("Sorteio maior que o conjunto");
        }
    }

    public static FloorStock of(List<StockRule> guaranteed) {
        return new FloorStock(guaranteed, List.of(), 0);
    }
}
