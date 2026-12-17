package dungeonzero.shop;

import dungeonzero.items.Item;

/** Preços de compra e de revenda. A revenda é sempre menor que o preço de compra (sem lucro infinito). */
public final class PriceCalculator {

    private PriceCalculator() {
    }

    public static int buyPrice(Item item) {
        return item.getBasePrice();
    }

    /** 40% do preço base, arredondado para baixo, no mínimo 1 e sempre abaixo do preço de compra. */
    public static int resalePrice(Item item) {
        int base = item.getBasePrice();
        int value = (int) Math.floor(base * ShopConfig.RESALE_RATE);
        return Math.max(1, Math.min(value, base - 1));
    }

    /**
     * Preço total de uma quantidade.
     *
     * @throws ArithmeticException em estouro
     */
    public static int total(int unitPrice, int quantity) {
        return Math.multiplyExact(unitPrice, quantity);
    }
}
