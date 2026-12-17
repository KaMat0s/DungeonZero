package dungeonzero.shop;

import java.util.Collections;
import java.util.List;

/** Produtos de um mercador em um andar. Gerado uma vez por andar e mantido até a nova partida. */
public final class ShopInventory {

    private final MerchantId merchant;
    private final int floor;
    private final List<ShopItem> offers;

    public ShopInventory(MerchantId merchant, int floor, List<ShopItem> offers) {
        this.merchant = merchant;
        this.floor = floor;
        this.offers = List.copyOf(offers);
    }

    public MerchantId getMerchant() {
        return merchant;
    }

    public int getFloor() {
        return floor;
    }

    public List<ShopItem> getOffers() {
        return Collections.unmodifiableList(offers);
    }

    public int size() {
        return offers.size();
    }

    /** Produto pelo índice, ou null fora do intervalo. */
    public ShopItem get(int index) {
        return index >= 0 && index < offers.size() ? offers.get(index) : null;
    }

    /** Produto pelo identificador do item, ou null. */
    public ShopItem find(String itemId) {
        for (ShopItem offer : offers) {
            if (offer.getItemId().equals(itemId)) {
                return offer;
            }
        }
        return null;
    }
}
