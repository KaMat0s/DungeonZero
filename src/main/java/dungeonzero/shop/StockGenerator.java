package dungeonzero.shop;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Gera o estoque de um mercador para um andar a partir da seed da partida.
 * Cada combinação (seed, mercador, andar) tem um gerador próprio: o mesmo andar sempre gera o mesmo estoque,
 * independentemente da ordem em que as lojas são abertas.
 */
public final class StockGenerator {

    private StockGenerator() {
    }

    public static ShopInventory generate(long seed, MerchantId merchant, int floor) {
        Random random = new Random(mix(seed, merchant, floor));
        FloorStock rules = ShopConfig.stockFor(merchant, floor);
        List<ShopItem> offers = new ArrayList<>();
        for (StockRule rule : rules.guaranteed()) {
            if (!dungeonzero.items.ItemCatalog.isLegacyLocked(rule.itemId())) {
                offers.add(new ShopItem(rule.itemId(), roll(rule, random)));
            }
        }
        List<StockRule> pool = new ArrayList<>(rules.pool());
        pool.removeIf(r -> dungeonzero.items.ItemCatalog.isLegacyLocked(r.itemId())); // Legado do Zero
        pool.removeIf(r -> dungeonzero.items.ItemCatalog.minFloor(r.itemId()) > floor); // ainda não liberado
        for (int i = 0; i < rules.picks() && !pool.isEmpty(); i++) {
            StockRule rule = pool.remove(random.nextInt(pool.size()));
            offers.add(new ShopItem(rule.itemId(), roll(rule, random)));
        }
        return new ShopInventory(merchant, floor, offers);
    }

    /**
     * Encomenda da build (1.3): sem nenhuma arma da categoria em uso no estoque, acrescenta a de maior ataque dessa
     * categoria liberada no andar (sem lendárias antes do 14º). Compra possível sem depender só da sorte.
     */
    public static ShopInventory withBuildOrder(ShopInventory inv, dungeonzero.items.WeaponCategory category,
                                               int floor) {
        if (category == null) {
            return inv;
        }
        for (ShopItem offer : inv.getOffers()) {
            if (dungeonzero.items.ItemCatalog.create(offer.getItemId()) instanceof dungeonzero.items.Weapon w
                    && w.getWeaponCategory() == category) {
                return inv;
            }
        }
        dungeonzero.items.Weapon best = null;
        for (dungeonzero.items.Rarity r : dungeonzero.items.Rarity.values()) {
            if (r == dungeonzero.items.Rarity.LEGENDARY && floor < 14) {
                continue;
            }
            for (String id : dungeonzero.items.ItemCatalog.equipmentIds(r, floor)) {
                if (dungeonzero.items.ItemCatalog.isLegacyLocked(id)) {
                    continue;
                }
                if (dungeonzero.items.ItemCatalog.create(id) instanceof dungeonzero.items.Weapon w
                        && w.getWeaponCategory() == category
                        && (best == null || w.getAttackBonus() > best.getAttackBonus())) {
                    best = w;
                }
            }
        }
        if (best == null) {
            return inv;
        }
        List<ShopItem> offers = new ArrayList<>(inv.getOffers());
        offers.add(new ShopItem(best.getId(), 1));
        return new ShopInventory(inv.getMerchant(), inv.getFloor(), offers);
    }

    private static int roll(StockRule rule, Random random) {
        return rule.minQuantity() + random.nextInt(rule.maxQuantity() - rule.minQuantity() + 1);
    }

    private static long mix(long seed, MerchantId merchant, int floor) {
        long h = seed ^ 0x9E3779B97F4A7C15L;
        h = h * 31 + merchant.ordinal() * 1_000_003L;
        h = h * 31 + floor * 7_919L;
        return h;
    }
}
