package dungeonzero.shop;

import dungeonzero.items.Inventory;
import dungeonzero.items.Item;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.Wallet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** E01–E12: economia, compra, venda e estoque progressivo (E13 fica em WeavingTest, com a Tecelagem). */
class EconomyTest {

    private final ShopSystem shops = new ShopSystem(42);
    private final Inventory inventory = new Inventory();
    private final Wallet wallet = new Wallet();

    private int indexOf(MerchantId merchant, int floor, String itemId) {
        ShopInventory stock = shops.stockFor(merchant, floor);
        for (int i = 0; i < stock.size(); i++) {
            if (stock.get(i).getItemId().equals(itemId)) {
                return i;
            }
        }
        throw new AssertionError("Produto ausente: " + itemId);
    }

    @Test
    @DisplayName("E01 — Compra válida remove ouro, reduz o estoque e adiciona o produto")
    void validPurchase() {
        wallet.collect(200);
        int index = indexOf(MerchantId.CHLOE, 1, ItemCatalog.IRON_SWORD);
        ShopTransaction t = shops.buy(MerchantId.CHLOE, 1, index, 1, inventory, wallet);
        assertTrue(t.isSuccess());
        assertEquals(65, t.gold());
        assertEquals(135, wallet.getAvailable());
        assertEquals(65, wallet.getSpent());
        assertEquals(1, inventory.count(ItemCatalog.IRON_SWORD));
        assertTrue(shops.stockFor(MerchantId.CHLOE, 1).get(index).isSoldOut());
        assertEquals(1, shops.getStatistics().getPurchases());
        assertEquals(1, shops.getStatistics().getWeaponsBought());

        int potion = indexOf(MerchantId.LUKE, 1, ItemCatalog.POTION_SMALL);
        ShopTransaction p = shops.buy(MerchantId.LUKE, 1, potion, 3, inventory, wallet);
        assertTrue(p.isSuccess());
        assertEquals(75, p.gold());
        assertEquals(60, wallet.getAvailable());
        assertEquals(3, inventory.count(ItemCatalog.POTION_SMALL));
        assertEquals(2, inventory.usedSlots(), "Espada + uma pilha com as três poções");
        assertEquals(3, shops.getStatistics().getPotionsBought());
    }

    @Test
    @DisplayName("E02 — Ouro insuficiente impede a compra")
    void notEnoughGold() {
        wallet.collect(64);
        int index = indexOf(MerchantId.CHLOE, 1, ItemCatalog.IRON_SWORD);
        ShopTransaction t = shops.buy(MerchantId.CHLOE, 1, index, 1, inventory, wallet);
        assertEquals(ShopTransaction.Status.NOT_ENOUGH_GOLD, t.status());
        assertEquals(64, wallet.getAvailable());
        assertEquals(0, inventory.count(ItemCatalog.IRON_SWORD));
        assertEquals(1, shops.stockFor(MerchantId.CHLOE, 1).get(index).getStock());
    }

    @Test
    @DisplayName("E03 — Estoque insuficiente impede a compra")
    void outOfStock() {
        wallet.collect(1000);
        int index = indexOf(MerchantId.LUKE, 1, ItemCatalog.POTION_FURY);
        int stock = shops.stockFor(MerchantId.LUKE, 1).get(index).getStock();
        assertTrue(stock >= 2 && stock <= 3);
        ShopTransaction t = shops.buy(MerchantId.LUKE, 1, index, stock + 1, inventory, wallet);
        assertEquals(ShopTransaction.Status.OUT_OF_STOCK, t.status());
        assertTrue(shops.buy(MerchantId.LUKE, 1, index, stock, inventory, wallet).isSuccess());
        assertEquals(ShopTransaction.Status.OUT_OF_STOCK,
                shops.buy(MerchantId.LUKE, 1, index, 1, inventory, wallet).status());
        assertEquals(stock, inventory.count(ItemCatalog.POTION_FURY));
    }

    @Test
    @DisplayName("E04 — Inventário cheio impede a compra (considerando o empilhamento)")
    void inventoryFull() {
        wallet.collect(1000);
        for (int i = 0; i < Inventory.SIZE - 1; i++) {
            inventory.add(ItemCatalog.create(ItemCatalog.BONE_CHARM));
        }
        inventory.add(ItemCatalog.create(ItemCatalog.POTION_SMALL));
        inventory.add(ItemCatalog.create(ItemCatalog.POTION_SMALL));
        int sword = indexOf(MerchantId.CHLOE, 1, ItemCatalog.IRON_SWORD);
        assertEquals(ShopTransaction.Status.INVENTORY_FULL,
                shops.buy(MerchantId.CHLOE, 1, sword, 1, inventory, wallet).status());
        int potion = indexOf(MerchantId.LUKE, 1, ItemCatalog.POTION_SMALL);
        // A pilha tem 2 de 5: cabem 3, não 4.
        assertEquals(ShopTransaction.Status.INVENTORY_FULL,
                shops.buy(MerchantId.LUKE, 1, potion, 4, inventory, wallet).status());
        assertEquals(1000, wallet.getAvailable());
        assertTrue(shops.buy(MerchantId.LUKE, 1, potion, 3, inventory, wallet).isSuccess());
        assertEquals(5, inventory.count(ItemCatalog.POTION_SMALL));
    }

    @Test
    @DisplayName("E05 — Compra inválida não altera saldo, estoque, inventário nem estatísticas")
    void invalidPurchaseIsAtomic() {
        wallet.collect(100);
        ShopInventory stock = shops.stockFor(MerchantId.LUKE, 1);
        int[] before = stock.getOffers().stream().mapToInt(ShopItem::getStock).toArray();
        ShopTransaction[] attempts = {
                shops.buy(MerchantId.LUKE, 1, 99, 1, inventory, wallet),
                shops.buy(MerchantId.LUKE, 1, -1, 1, inventory, wallet),
                shops.buy(MerchantId.LUKE, 1, 0, 0, inventory, wallet),
                shops.buy(MerchantId.LUKE, 1, 0, 5, inventory, wallet)
        };
        for (ShopTransaction t : attempts) {
            assertFalse(t.isSuccess());
            assertEquals(0, t.gold());
        }
        assertEquals(100, wallet.getAvailable());
        assertEquals(0, wallet.getSpent());
        assertEquals(0, inventory.usedSlots());
        assertEquals(0, shops.getStatistics().getPurchases());
        int[] after = stock.getOffers().stream().mapToInt(ShopItem::getStock).toArray();
        assertTrue(java.util.Arrays.equals(before, after));
    }

    @Test
    @DisplayName("E06 — Venda válida remove exatamente uma unidade do item escolhido")
    void sellRemovesItem() {
        inventory.add(ItemCatalog.create(ItemCatalog.POTION_SMALL));
        inventory.add(ItemCatalog.create(ItemCatalog.POTION_SMALL));
        int sword = inventory.add(ItemCatalog.create(ItemCatalog.IRON_DAGGER));
        ShopTransaction t = shops.sell(MerchantId.LUKE, inventory, 0, wallet);
        assertTrue(t.isSuccess());
        assertEquals(1, inventory.count(ItemCatalog.POTION_SMALL));
        assertEquals(1, inventory.count(ItemCatalog.IRON_DAGGER));
        // Luke não compra armas; Chloe não compra poções; Chrys não compra nada.
        assertEquals(ShopTransaction.Status.NOT_ACCEPTED, shops.sell(MerchantId.LUKE, inventory, sword, wallet).status());
        assertEquals(ShopTransaction.Status.NOT_ACCEPTED, shops.sell(MerchantId.CHLOE, inventory, 0, wallet).status());
        assertEquals(ShopTransaction.Status.NOT_ACCEPTED, shops.sell(MerchantId.CHRYS, inventory, 0, wallet).status());
        assertTrue(shops.sell(MerchantId.CHLOE, inventory, sword, wallet).isSuccess());
        assertEquals(0, inventory.count(ItemCatalog.IRON_DAGGER));
        assertEquals(ShopTransaction.Status.EMPTY_SLOT, shops.sell(MerchantId.CHLOE, inventory, sword, wallet).status());
        assertEquals(ShopTransaction.Status.EMPTY_SLOT, shops.sell(MerchantId.CHLOE, inventory, 40, wallet).status());
        assertEquals(2, shops.getStatistics().getSales());
    }

    @Test
    @DisplayName("E07 — Venda paga 40% do preço base e conta como receita, não como ouro coletado")
    void saleAddsGold() {
        inventory.add(ItemCatalog.create(ItemCatalog.TITANIC_HAMMER));
        ShopTransaction t = shops.sell(MerchantId.CHLOE, inventory, 0, wallet);
        assertEquals(72, t.gold());
        assertEquals(72, wallet.getAvailable());
        assertEquals(72, wallet.getSalesIncome());
        assertEquals(0, wallet.getCollected());
        assertEquals(10, PriceCalculator.resalePrice(ItemCatalog.create(ItemCatalog.POTION_SMALL)));
    }

    @Test
    @DisplayName("E08 — Revenda nunca alcança o preço de compra: comprar e vender sempre dá prejuízo")
    void noInfiniteProfit() {
        for (String id : ItemCatalog.ids()) {
            Item item = ItemCatalog.create(id);
            assertTrue(PriceCalculator.resalePrice(item) < PriceCalculator.buyPrice(item), id);
            assertTrue(PriceCalculator.resalePrice(item) > 0, id);
        }
        wallet.collect(500);
        int index = indexOf(MerchantId.LUKE, 1, ItemCatalog.POTION_SMALL);
        int start = wallet.getAvailable();
        for (int round = 0; round < 3; round++) {
            int slot = inventory.add(ItemCatalog.create(ItemCatalog.BONE_CHARM)); // ocupa espaço para variar
            assertTrue(shops.buy(MerchantId.LUKE, 1, index, 1, inventory, wallet).isSuccess());
            int potionSlot = slotOf(ItemCatalog.POTION_SMALL);
            assertTrue(shops.sell(MerchantId.LUKE, inventory, potionSlot, wallet).isSuccess());
            assertTrue(wallet.getAvailable() < start);
            start = wallet.getAvailable();
            inventory.takeOne(slot);
        }
        // Itens vendidos não voltam ao estoque (não há como recomprar barato e revender).
        assertEquals(shops.stockFor(MerchantId.LUKE, 1).get(index).getInitialStock() - 3,
                shops.stockFor(MerchantId.LUKE, 1).get(index).getStock());
    }

    private int slotOf(String id) {
        for (int i = 0; i < Inventory.SIZE; i++) {
            if (inventory.get(i) != null && inventory.get(i).getItem().getId().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    @Test
    @DisplayName("E09 — Estoque não se regenera ao reabrir a loja ou voltar ao andar")
    void stockPersists() {
        wallet.collect(500);
        ShopInventory first = shops.stockFor(MerchantId.CHLOE, 2);
        assertTrue(shops.buy(MerchantId.CHLOE, 2, 0, 1, inventory, wallet).isSuccess());
        ShopInventory again = shops.stockFor(MerchantId.CHLOE, 2);
        assertSame(first, again);
        assertTrue(again.get(0).isSoldOut());
        // Visitar outro andar e voltar não muda nada.
        shops.stockFor(MerchantId.CHLOE, 3);
        assertTrue(shops.stockFor(MerchantId.CHLOE, 2).get(0).isSoldOut());
    }

    @Test
    @DisplayName("E10 — Nova partida reinicia estoques e estatísticas; a mesma seed repete o estoque; Chrys vende acessórios")
    void newGameResetsStock() {
        wallet.collect(500);
        ShopInventory before = shops.stockFor(MerchantId.LUKE, 3);
        shops.buy(MerchantId.LUKE, 3, 0, 2, inventory, wallet);
        shops.newGame(42);
        ShopInventory after = shops.stockFor(MerchantId.LUKE, 3);
        assertNotSame(before, after);
        assertEquals(after.get(0).getInitialStock(), after.get(0).getStock());
        assertEquals(0, shops.getStatistics().getPurchases());
        for (int i = 0; i < before.size(); i++) {
            assertEquals(before.get(i).getItemId(), after.get(i).getItemId());
            assertEquals(before.get(i).getInitialStock(), after.get(i).getInitialStock());
        }
        // Estoque progressivo: andar 1 só comuns; Espada da Ressonância só no andar 5; cura menor sempre no Luke.
        for (int floor = 1; floor <= 5; floor++) {
            assertTrue(shops.stockFor(MerchantId.LUKE, floor).find(ItemCatalog.POTION_SMALL) != null);
            boolean resonance = shops.stockFor(MerchantId.CHLOE, floor).find(ItemCatalog.RESONANCE_SWORD) != null;
            assertEquals(floor == 5, resonance, "Espada da Ressonância no andar " + floor);
            // Ateliê da Chrys: só acessórios (as modificações de Ressonância ficam na Tecelagem).
            shops.stockFor(MerchantId.CHRYS, floor).getOffers().forEach(o -> assertEquals(
                    dungeonzero.items.ItemCategory.ACCESSORY, o.getItem().getCategory()));
        }
        shops.stockFor(MerchantId.CHLOE, 1).getOffers()
                .forEach(o -> assertEquals(dungeonzero.items.Rarity.COMMON, o.getItem().getRarity()));
    }

    @Test
    @DisplayName("E11 — Ouro coletado não diminui com compras (disponível = coletado + vendas − gasto)")
    void collectedNeverDecreases() {
        wallet.collect(150);
        int index = indexOf(MerchantId.LUKE, 1, ItemCatalog.POTION_SMALL);
        shops.buy(MerchantId.LUKE, 1, index, 2, inventory, wallet);
        assertEquals(150, wallet.getCollected());
        assertEquals(100, wallet.getAvailable());
        shops.sell(MerchantId.LUKE, inventory, 0, wallet);
        assertEquals(150, wallet.getCollected());
        assertEquals(wallet.getCollected() + wallet.getSalesIncome() - wallet.getSpent(), wallet.getAvailable());
        assertFalse(wallet.spend(-5));
        assertFalse(wallet.spend(10_000));
        assertThrows(IllegalArgumentException.class, () -> wallet.collect(-1));
        assertThrows(IllegalArgumentException.class, () -> wallet.receiveSale(-1));
    }

    @Test
    @DisplayName("E12 — Quantidades inválidas são rejeitadas (zero, negativas, acima do limite, estouro)")
    void invalidQuantities() {
        wallet.collect(10_000);
        int index = indexOf(MerchantId.LUKE, 1, ItemCatalog.POTION_SMALL);
        for (int q : new int[]{0, -1, -100, ShopConfig.MAX_PURCHASE_QUANTITY + 1, Integer.MAX_VALUE}) {
            assertEquals(ShopTransaction.Status.INVALID_QUANTITY,
                    shops.buy(MerchantId.LUKE, 1, index, q, inventory, wallet).status(), "q=" + q);
        }
        assertEquals(10_000, wallet.getAvailable());
        assertEquals(0, inventory.usedSlots());
    }
}
