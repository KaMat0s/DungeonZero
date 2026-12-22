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
        for (int i = 0; i < rules.picks() && !pool.isEmpty(); i++) {
            StockRule rule = pool.remove(random.nextInt(pool.size()));
            offers.add(new ShopItem(rule.itemId(), roll(rule, random)));
        }
        return new ShopInventory(merchant, floor, offers);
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
