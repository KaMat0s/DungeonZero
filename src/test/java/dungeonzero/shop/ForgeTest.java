package dungeonzero.shop;

import dungeonzero.entities.Player;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.Wallet;
import dungeonzero.items.Weapon;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** L08–L11 — Forja da Chloe e estoque das Cavernas. */
class ForgeTest {

    private static Wallet wallet(int gold) {
        Wallet w = new Wallet();
        w.collect(gold);
        return w;
    }

    @Test
    @DisplayName("L08 — Espada inicial evolui na forja: +5 por nível (comum, 1.4; era +3), limite 2 nas Criptas, preço crescente")
    void starterSword() {
        Weapon rusty = (Weapon) ItemCatalog.equipment(ItemCatalog.RUSTY_SWORD);
        Wallet w = wallet(1000);
        int first = ForgeSystem.priceFor(rusty);
        assertEquals(ForgeSystem.Result.UPGRADED, ForgeSystem.upgrade(rusty, 1, w));
        assertEquals(5, rusty.getAttackBonus()); // 1.4: comum ganha no mínimo 5 por nível
        assertTrue(ForgeSystem.priceFor(rusty) > first);
        assertEquals(ForgeSystem.Result.UPGRADED, ForgeSystem.upgrade(rusty, 1, w));
        assertEquals(ForgeSystem.Result.FLOOR_LIMIT, ForgeSystem.upgrade(rusty, 5, w));
        assertEquals("Espada enferrujada +2", rusty.getName());
        for (int floor : new int[]{6, 11, 16}) {
            assertEquals(ForgeSystem.Result.UPGRADED, ForgeSystem.upgrade(rusty, floor, w));
        }
        assertEquals(25, rusty.getAttackBonus());
        assertEquals(ForgeSystem.Result.MAX_LEVEL, ForgeSystem.upgrade(rusty, 20, w));
        assertEquals(0, rusty.getBaseAttackBonus());
    }

    @Test
    @DisplayName("L09 — Sem ouro não aprimora nem cobra; sem arma não faz nada")
    void refusals() {
        Weapon sword = (Weapon) ItemCatalog.equipment(ItemCatalog.IRON_SWORD);
        Wallet poor = wallet(10);
        assertEquals(ForgeSystem.Result.NOT_ENOUGH_GOLD, ForgeSystem.upgrade(sword, 3, poor));
        assertEquals(10, poor.getAvailable());
        assertEquals(0, sword.getUpgradeLevel());
        assertEquals(ForgeSystem.Result.NO_WEAPON, ForgeSystem.upgrade(null, 3, poor));
    }

    @Test
    @DisplayName("L10 — Arma aprimorada aumenta o ataque real; lendária ganha 10% do bônus por nível (1.4), comum ao menos 5")
    void playerAttack() {
        Player p = new Player(0, 0);
        Weapon hammer = (Weapon) ItemCatalog.equipment(ItemCatalog.CORE_HAMMER);
        p.getInventory().forceEquip(hammer);
        int before = p.getAttack();
        ForgeSystem.upgrade(hammer, 20, wallet(5000));
        p.onEquipmentChanged();
        assertEquals(before + Math.round(40 * 0.10), p.getAttack()); // Martelo do Núcleo é lendário
        Weapon iron = (Weapon) ItemCatalog.equipment(ItemCatalog.IRON_SWORD);
        assertEquals(5, iron.getUpgradeStep(), "comum: no mínimo 5");
        assertEquals(4, ((Weapon) ItemCatalog.equipment(ItemCatalog.CRIMSON_SABER)).getUpgradeStep(), "incomum: 4");
        assertEquals(Math.round(32 * 0.12), ((Weapon) ItemCatalog.equipment(ItemCatalog.DESECRATED_GREATSWORD))
                .getUpgradeStep(), "épica: 12%");
    }

    @Test
    @DisplayName("L11 — Estoque das Cavernas: só itens liberados no andar e uma arma nova garantida por faixa")
    void cavernStock() {
        Set<String> guaranteed = new HashSet<>();
        for (int floor = 6; floor <= 20; floor++) {
            FloorStock stock = ShopConfig.stockFor(MerchantId.CHLOE, floor);
            for (StockRule r : stock.guaranteed()) {
                assertTrue(ItemCatalog.minFloor(r.itemId()) <= floor, r.itemId() + " no andar " + floor);
                guaranteed.add(r.itemId());
            }
            for (StockRule r : stock.pool()) {
                assertTrue(ItemCatalog.minFloor(r.itemId()) <= floor, r.itemId() + " no andar " + floor);
            }
            for (int seed = 0; seed < 5; seed++) {
                assertTrue(StockGenerator.generate(seed, MerchantId.CHLOE, floor).size() >= 3);
                assertTrue(StockGenerator.generate(seed, MerchantId.LUKE, floor).size() >= 4);
            }
        }
        assertTrue(guaranteed.contains(ItemCatalog.CORE_HAMMER));
        assertTrue(guaranteed.contains(ItemCatalog.CRYSTAL_SABER));
        assertEquals(2, ShopConfig.maxUpgradeLevel(5));
        assertEquals(5, ShopConfig.maxUpgradeLevel(20));
    }
}
