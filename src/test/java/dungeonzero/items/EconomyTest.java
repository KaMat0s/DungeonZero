package dungeonzero.items;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** L01–L06 — Raridades até o andar 20, itens das Cavernas e proteção contra azar. */
class EconomyTest {

    /** Tabela das Criptas antes da expansão (Comum, Incomum, Rara, Lendária). */
    private static final int[][] OLD = {{45, 50, 5, 0}, {25, 50, 22, 3}, {10, 45, 38, 7}, {5, 30, 48, 17},
            {0, 20, 50, 30}};
    private static final Rarity[] OLD_RARITIES = {Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.LEGENDARY};

    private static Rarity oldRoll(int floor, Random random) {
        int[] w = OLD[floor - 1];
        int roll = random.nextInt(100);
        for (int i = 0; i < w.length; i++) {
            roll -= w[i];
            if (roll < 0) {
                return OLD_RARITIES[i];
            }
        }
        return Rarity.COMMON;
    }

    @Test
    @DisplayName("L01 — Criptas (1 a 5): sorteio de raridade idêntico ao de antes da expansão")
    void cryptsUnchanged() {
        for (int floor = 1; floor <= 5; floor++) {
            Random a = new Random(floor * 77L);
            Random b = new Random(floor * 77L);
            for (int i = 0; i < 2000; i++) {
                assertEquals(oldRoll(floor, a), LootTable.rollRarity(floor, b), "andar " + floor);
            }
        }
    }

    @Test
    @DisplayName("L02 — Cavernas: sem comuns, épicas aparecendo e lendárias crescendo até o andar 20")
    void cavernRarities() {
        int[] epic = new int[21];
        int[] legendary = new int[21];
        for (int floor = 6; floor <= 20; floor++) {
            Random random = new Random(floor);
            for (int i = 0; i < 4000; i++) {
                Rarity r = LootTable.rollRarity(floor, random);
                assertNotEquals(Rarity.COMMON, r);
                epic[floor] += r == Rarity.EPIC ? 1 : 0;
                legendary[floor] += r == Rarity.LEGENDARY ? 1 : 0;
            }
        }
        assertTrue(epic[6] > 0);
        assertTrue(epic[20] > epic[6] * 3);
        assertTrue(legendary[20] > legendary[6] * 5);
    }

    @Test
    @DisplayName("L03 — Itens das Cavernas só aparecem a partir do seu andar mínimo")
    void cavernItemsGated() {
        for (Rarity r : Rarity.values()) {
            for (String id : ItemCatalog.equipmentIds(r, 5)) {
                // 1.3: armas novas das Criptas entram nos andares 1–3; nada das Cavernas (6+) aparece antes
                assertTrue(ItemCatalog.minFloor(id) <= 5, id + " apareceria nas Criptas");
            }
            for (String id : ItemCatalog.ids()) {
                if (ItemCatalog.minFloor(id) >= 6) {
                    assertFalse(ItemCatalog.equipmentIds(r, 5).contains(id), id + " vazaria para as Criptas");
                }
            }
        }
        assertFalse(ItemCatalog.equipmentIds(Rarity.LEGENDARY, 13).contains(ItemCatalog.CORE_HAMMER));
        assertTrue(ItemCatalog.equipmentIds(Rarity.LEGENDARY, 14).contains(ItemCatalog.CORE_HAMMER));
        assertTrue(ItemCatalog.equipmentIds(Rarity.EPIC, 7).isEmpty(), "nenhuma épica liberada antes do 8º");
    }

    @Test
    @DisplayName("L04 — Raridade sem item liberado desce para a mais próxima (épica no 6º andar vira rara)")
    void fallbackRarity() {
        Random random = new Random(3);
        for (int i = 0; i < 3000; i++) {
            Equipment e = LootTable.rollEquipment(6, random);
            assertTrue(ItemCatalog.minFloor(e.getId()) <= 6, e.getId());
            assertNotEquals(Rarity.EPIC, e.getRarity());
        }
    }

    @Test
    @DisplayName("L05 — Proteção contra azar: 4 ruins seguidos e o 5º sai bom; um bom zera a contagem")
    void luckRules() {
        LootLuck luck = new LootLuck();
        for (int i = 0; i < 4; i++) {
            assertEquals(Rarity.COMMON, luck.adjust(Rarity.COMMON, 2));
        }
        assertEquals(Rarity.RARE, luck.adjust(Rarity.UNCOMMON, 2));
        assertEquals(0, luck.getStreak());
        assertEquals(1, luck.getProtectedRolls());
        luck.adjust(Rarity.COMMON, 2);
        luck.adjust(Rarity.LEGENDARY, 2);
        assertEquals(0, luck.getStreak());
        assertEquals(Rarity.EPIC, LootLuck.goodRarity(9));
        assertEquals(Rarity.RARE, LootLuck.goodRarity(8));
    }

    @Test
    @DisplayName("L06 — Em milhares de baús nunca há mais de 4 equipamentos ruins seguidos (andares 1, 9 e 20)")
    void luckInPractice() {
        for (int floor : new int[]{1, 9, 20}) {
            LootLuck luck = new LootLuck();
            Random random = new Random(floor * 13L);
            int streak = 0;
            int worst = 0;
            Rarity good = LootLuck.goodRarity(floor);
            for (int i = 0; i < 3000; i++) {
                Equipment e = LootTable.rollEquipment(floor, random, luck);
                streak = e.getRarity().getTier() >= good.getTier() ? 0 : streak + 1;
                worst = Math.max(worst, streak);
            }
            assertTrue(worst <= LootLuck.THRESHOLD - 1, "andar " + floor + ": " + worst);
        }
    }

    @Test
    @DisplayName("L07 — Acessórios das Cavernas mudam atributos além de ataque e defesa")
    void accessoryAttributes() {
        Equipment heart = ItemCatalog.equipment(ItemCatalog.CRYSTAL_HEART);
        assertEquals(0.08, heart.getAttributeBonus(Attribute.CRIT_CHANCE), 1e-9);
        assertTrue(heart.getEffectLines().contains("+8% de chance de crítico"));
        Equipment ring = ItemCatalog.equipment(ItemCatalog.PURITY_RING);
        assertEquals(0.15, ring.getAttributeBonus(Attribute.STATUS_RESIST), 1e-9);
        List<String> ids = List.of(ItemCatalog.CRYSTAL_SABER, ItemCatalog.SPORE_AXE, ItemCatalog.CRYSTAL_LANCE,
                ItemCatalog.VOID_FANGS, ItemCatalog.DESECRATED_GREATSWORD, ItemCatalog.CORE_HAMMER);
        for (String id : ids) {
            assertTrue(ItemCatalog.minFloor(id) >= 6, id);
        }
    }
}
