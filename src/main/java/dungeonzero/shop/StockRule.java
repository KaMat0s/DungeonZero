package dungeonzero.shop;

/**
 * Regra de estoque de um produto: quantidade sorteada entre {@code minQuantity} e {@code maxQuantity}
 * (inclusive) com o gerador da partida.
 */
public record StockRule(String itemId, int minQuantity, int maxQuantity) {

    public StockRule {
        if (itemId == null || minQuantity < 1 || maxQuantity < minQuantity) {
            throw new IllegalArgumentException("Regra de estoque inválida: " + itemId);
        }
    }

    /** Produto único (uma unidade). */
    public static StockRule single(String itemId) {
        return new StockRule(itemId, 1, 1);
    }
}
