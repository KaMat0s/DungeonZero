package dungeonzero.shop;

import dungeonzero.items.Consumable;
import dungeonzero.items.Equipment;
import dungeonzero.items.Inventory;
import dungeonzero.items.Item;
import dungeonzero.items.ItemStack;
import dungeonzero.items.Wallet;
import dungeonzero.items.Weapon;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Compra e venda de itens convencionais (Chloe e Luke).
 * <ul>
 *   <li>O estoque de cada mercador é gerado na primeira visita de cada andar (seed da partida) e mantido até a
 *       nova partida: fechar a loja ou sair do Santuário não o regenera.</li>
 *   <li>Toda transação é atômica: todas as condições são verificadas antes de qualquer alteração.</li>
 *   <li>Luke compra consumíveis; Chloe compra equipamentos guardados na mochila (o que está equipado não fica
 *       na mochila e por isso não pode ser vendido); Chrys não compra itens.</li>
 * </ul>
 */
public final class ShopSystem {

    private long seed;
    private final Map<MerchantId, Map<Integer, ShopInventory>> stocks = new EnumMap<>(MerchantId.class);
    private TradeStatistics statistics = new TradeStatistics();

    public ShopSystem(long seed) {
        this.seed = seed;
    }

    /** Descarta estoques e estatísticas (nova partida). */
    public void newGame(long newSeed) {
        seed = newSeed;
        stocks.clear();
        statistics = new TradeStatistics();
    }

    /** Categoria da arma em uso, para a encomenda da Chloe (1.3); null = sem arma. */
    private java.util.function.Supplier<dungeonzero.items.WeaponCategory> preferred = () -> null;

    public void setPreferredCategory(java.util.function.Supplier<dungeonzero.items.WeaponCategory> supplier) {
        this.preferred = supplier == null ? () -> null : supplier;
    }

    /**
     * Estoque do mercador no andar (gerado na primeira consulta e mantido depois). A Chloe sempre tem ao menos uma
     * arma da categoria em uso (1.3): se o sorteio não trouxe, ela encomenda a melhor liberada no andar.
     */
    public ShopInventory stockFor(MerchantId merchant, int floor) {
        return stocks.computeIfAbsent(merchant, m -> new HashMap<>())
                .computeIfAbsent(floor, f -> {
                    ShopInventory inv = StockGenerator.generate(seed, merchant, f);
                    return merchant == MerchantId.CHLOE ? StockGenerator.withBuildOrder(inv, preferred.get(), f) : inv;
                });
    }

    /** Estoque do mercador no andar se já foi gerado (sem gerar), ou null. */
    public ShopInventory peekStock(MerchantId merchant, int floor) {
        Map<Integer, ShopInventory> byFloor = stocks.get(merchant);
        return byFloor == null ? null : byFloor.get(floor);
    }

    /** Restaura as estatísticas de comércio gravadas no ponto de salvamento. */
    public void restoreStatistics(TradeStatistics saved) {
        statistics = saved;
    }

    public TradeStatistics getStatistics() {
        return statistics;
    }

    // =====================================================================================
    // Compra
    // =====================================================================================

    /**
     * Compra {@code quantity} unidades do produto {@code offerIndex} do estoque do andar.
     * Verifica: quantidade, disponibilidade, estoque, saldo e espaço (com empilhamento) — nessa ordem.
     */
    public ShopTransaction buy(MerchantId merchant, int floor, int offerIndex, int quantity,
                               Inventory inventory, Wallet wallet) {
        ShopInventory stock = stockFor(merchant, floor);
        ShopItem offer = stock.get(offerIndex);
        Item item = offer == null ? null : offer.getItem();
        if (quantity < 1 || quantity > ShopConfig.MAX_PURCHASE_QUANTITY) {
            return ShopTransaction.refused(ShopTransaction.Status.INVALID_QUANTITY, merchant, item, quantity);
        }
        if (offer == null) {
            return ShopTransaction.refused(ShopTransaction.Status.NOT_AVAILABLE, merchant, null, quantity);
        }
        if (quantity > offer.getStock()) {
            return ShopTransaction.refused(ShopTransaction.Status.OUT_OF_STOCK, merchant, item, quantity);
        }
        int total;
        try {
            total = PriceCalculator.total(offer.getPrice(), quantity);
        } catch (ArithmeticException overflow) {
            return ShopTransaction.refused(ShopTransaction.Status.INVALID_QUANTITY, merchant, item, quantity);
        }
        if (!wallet.canAfford(total)) {
            return ShopTransaction.refused(ShopTransaction.Status.NOT_ENOUGH_GOLD, merchant, item, quantity);
        }
        if (inventory.capacityFor(item) < quantity) {
            return ShopTransaction.refused(ShopTransaction.Status.INVENTORY_FULL, merchant, item, quantity);
        }
        // Todas as condições verificadas: aplica.
        wallet.spend(total);
        offer.remove(quantity);
        for (int i = 0; i < quantity; i++) {
            if (inventory.add(offer.createUnit()) < 0) {
                throw new IllegalStateException("Capacidade verificada, mas o item não coube");
            }
        }
        statistics.recordPurchase(quantity, item instanceof Consumable, item instanceof Weapon);
        return new ShopTransaction(ShopTransaction.Status.BOUGHT, merchant, item, quantity, total);
    }

    // =====================================================================================
    // Venda
    // =====================================================================================

    /** Verdadeiro se o mercador compra este tipo de item. */
    public static boolean accepts(MerchantId merchant, Item item) {
        return switch (merchant) {
            case CHLOE -> item instanceof Equipment;
            case LUKE -> item instanceof Consumable;
            case CHRYS -> false;
        };
    }

    /** Vende uma unidade do espaço da mochila pelo preço de revenda. */
    public ShopTransaction sell(MerchantId merchant, Inventory inventory, int slot, Wallet wallet) {
        if (slot < 0 || slot >= Inventory.SIZE) {
            return ShopTransaction.refused(ShopTransaction.Status.EMPTY_SLOT, merchant, null, 1);
        }
        ItemStack stack = inventory.get(slot);
        if (stack == null) {
            return ShopTransaction.refused(ShopTransaction.Status.EMPTY_SLOT, merchant, null, 1);
        }
        Item item = stack.getItem();
        if (!accepts(merchant, item)) {
            return ShopTransaction.refused(ShopTransaction.Status.NOT_ACCEPTED, merchant, item, 1);
        }
        int value = PriceCalculator.resalePrice(item);
        inventory.takeOne(slot);
        wallet.receiveSale(value);
        statistics.recordSale();
        return new ShopTransaction(ShopTransaction.Status.SOLD, merchant, item, 1, value);
    }
}
