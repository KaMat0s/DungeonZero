package dungeonzero.shop;

import dungeonzero.items.Item;
import dungeonzero.items.ItemCatalog;

/**
 * Produto à venda em um estoque: item do catálogo, preço unitário e quantidade restante.
 * O estoque só muda por compras confirmadas.
 */
public final class ShopItem {

    private final Item item;
    private final int price;
    private final int initialStock;
    private int stock;

    public ShopItem(String itemId, int stock) {
        if (stock < 1) {
            throw new IllegalArgumentException("Estoque inicial inválido");
        }
        this.item = ItemCatalog.create(itemId);
        this.price = PriceCalculator.buyPrice(item);
        this.initialStock = stock;
        this.stock = stock;
    }

    /** Protótipo do item (cada compra entrega uma nova instância do catálogo). */
    public Item getItem() {
        return item;
    }

    public String getItemId() {
        return item.getId();
    }

    public int getPrice() {
        return price;
    }

    public int getStock() {
        return stock;
    }

    public int getInitialStock() {
        return initialStock;
    }

    /** Restaura o estoque gravado na partida salva (0 até o estoque inicial). */
    public void restoreStock(int saved) {
        stock = Math.max(0, Math.min(initialStock, saved));
    }

    public boolean isSoldOut() {
        return stock == 0;
    }

    /** Nova unidade do produto. */
    Item createUnit() {
        return ItemCatalog.create(item.getId());
    }

    void remove(int quantity) {
        if (quantity < 1 || quantity > stock) {
            throw new IllegalStateException("Remoção de estoque inválida");
        }
        stock -= quantity;
    }
}
