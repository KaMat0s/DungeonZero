package dungeonzero.items;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** I01–I08: inventário, pilhas, equipamentos, catálogo, baú e sorteios. */
class InventoryTest {

    private final Inventory inventory = new Inventory();

    @Test
    @DisplayName("I01 — Inventário tem 12 espaços; cheio, recusa novos itens sem perder nada")
    void twelveSlots() {
        assertEquals(12, Inventory.SIZE);
        for (int i = 0; i < 12; i++) {
            assertEquals(i, inventory.add(ItemCatalog.create(ItemCatalog.IRON_SWORD)));
        }
        assertEquals(0, inventory.freeSlots());
        assertFalse(inventory.canAdd(ItemCatalog.create(ItemCatalog.LEATHER_ARMOR)));
        assertEquals(-1, inventory.add(ItemCatalog.create(ItemCatalog.LEATHER_ARMOR)));
        assertEquals(12, inventory.count(ItemCatalog.IRON_SWORD));
        assertThrows(IndexOutOfBoundsException.class, () -> inventory.get(12));
    }

    @Test
    @DisplayName("I02 — Consumíveis iguais formam pilhas de até 5; tipos diferentes não se misturam")
    void stacks() {
        for (int i = 0; i < 7; i++) {
            inventory.add(ItemCatalog.create(ItemCatalog.POTION_SMALL));
        }
        inventory.add(ItemCatalog.create(ItemCatalog.POTION_LARGE));
        assertEquals(5, inventory.get(0).getCount());
        assertEquals(2, inventory.get(1).getCount());
        assertEquals(ItemCatalog.POTION_LARGE, inventory.get(2).getItem().getId());
        assertEquals(8, inventory.countPotions());
        assertEquals(3, inventory.usedSlots());

        // Inventário cheio, mas há espaço numa pilha existente: a poção ainda cabe.
        for (int i = 3; i < 12; i++) {
            inventory.add(ItemCatalog.create(ItemCatalog.BONE_CHARM));
        }
        assertTrue(inventory.canAdd(ItemCatalog.create(ItemCatalog.POTION_SMALL)));
        assertEquals(1, inventory.add(ItemCatalog.create(ItemCatalog.POTION_SMALL)));
        assertFalse(inventory.canAdd(ItemCatalog.create(ItemCatalog.POTION_MEDIUM)));

        // Equipamentos nunca empilham.
        assertFalse(ItemCatalog.create(ItemCatalog.IRON_SWORD).isStackable());
        assertEquals(Potion.MAX_STACK, ItemCatalog.create(ItemCatalog.POTION_SMALL).getMaxStack());
    }

    @Test
    @DisplayName("I03 — Equipar troca com o item equipado; desequipar exige espaço livre")
    void equipSwap() {
        Equipment rusty = ItemCatalog.equipment(ItemCatalog.RUSTY_SWORD);
        inventory.forceEquip(rusty);
        int slot = inventory.add(ItemCatalog.create(ItemCatalog.IRON_SWORD));
        assertEquals(Inventory.EquipResult.EQUIPPED, inventory.equip(slot));
        assertEquals(ItemCatalog.IRON_SWORD, inventory.getEquipped(EquipmentSlot.WEAPON).getId());
        assertSame(rusty, inventory.get(slot).getItem(), "A espada antiga volta para o mesmo espaço");

        int potion = inventory.add(ItemCatalog.create(ItemCatalog.POTION_SMALL));
        assertEquals(Inventory.EquipResult.NOT_EQUIPMENT, inventory.equip(potion));
        assertEquals(Inventory.EquipResult.EMPTY_SLOT, inventory.equip(11));

        while (inventory.freeSlots() > 0) {
            inventory.add(ItemCatalog.create(ItemCatalog.BONE_CHARM));
        }
        assertFalse(inventory.unequip(EquipmentSlot.WEAPON), "Sem espaço, nada é perdido");
        assertNotNull(inventory.getEquipped(EquipmentSlot.WEAPON));
        inventory.takeOne(11);
        assertTrue(inventory.unequip(EquipmentSlot.WEAPON));
        assertNull(inventory.getEquipped(EquipmentSlot.WEAPON));
        assertFalse(inventory.unequip(EquipmentSlot.ARMOR), "Nada equipado");
    }

    @Test
    @DisplayName("I04 — Bônus de arma, armadura e acessório são somados")
    void bonuses() {
        inventory.forceEquip(ItemCatalog.equipment(ItemCatalog.CURSED_SWORD));
        inventory.forceEquip(ItemCatalog.equipment(ItemCatalog.IRON_ARMOR));
        inventory.forceEquip(ItemCatalog.equipment(ItemCatalog.ABYSS_HEART));
        assertEquals(12 + 2, inventory.getAttackBonus());
        assertEquals(7, inventory.getDefenseBonus());
        assertEquals(20, inventory.getMaxHpBonus());
        assertEquals(3.0, inventory.getResonanceBonus().frequencySeconds(), 1e-9);
        assertEquals(0.10, inventory.getResonanceBonus().abilityDamageBonus(), 1e-9);
        assertThrows(IllegalArgumentException.class, () -> new ResonanceBonus(-1, 0, 0));
    }

    @Test
    @DisplayName("I05 — Poção rápida escolhe a menor que cura tudo; se nenhuma basta, a maior")
    void bestPotion() {
        assertEquals(-1, inventory.bestPotionSlot(30, 100));
        int small = inventory.add(ItemCatalog.create(ItemCatalog.POTION_SMALL));
        int medium = inventory.add(ItemCatalog.create(ItemCatalog.POTION_MEDIUM));
        int large = inventory.add(ItemCatalog.create(ItemCatalog.POTION_LARGE));
        assertEquals(small, inventory.bestPotionSlot(10, 100));
        assertEquals(small, inventory.bestPotionSlot(25, 100));
        assertEquals(medium, inventory.bestPotionSlot(40, 100));
        assertEquals(large, inventory.bestPotionSlot(70, 100));
        assertEquals(large, inventory.bestPotionSlot(95, 100));
    }

    @Test
    @DisplayName("I06 — Catálogo: armas da Chloe, armaduras, poções de cura e raridades")
    void catalog() {
        Object[][] expected = {
                {ItemCatalog.RUSTY_SWORD, 0, Rarity.COMMON}, {ItemCatalog.IRON_SWORD, 7, Rarity.COMMON},
                {ItemCatalog.CURSED_SWORD, 12, Rarity.RARE}, {ItemCatalog.ABYSS_BLADE, 28, Rarity.LEGENDARY}}; // 1.4: 24 → 28 (arena de armas)
        for (Object[] e : expected) {
            Weapon w = (Weapon) ItemCatalog.create((String) e[0]);
            assertEquals(e[1], w.getAttackBonus());
            assertEquals(e[2], w.getRarity());
        }
        Object[][] armors = {
                {ItemCatalog.ADVENTURER_CLOTHES, 0, Rarity.COMMON}, {ItemCatalog.LEATHER_ARMOR, 3, Rarity.UNCOMMON},
                {ItemCatalog.IRON_ARMOR, 7, Rarity.RARE}, {ItemCatalog.ABYSS_ARMOR, 12, Rarity.LEGENDARY}};
        for (Object[] e : armors) {
            Armor a = (Armor) ItemCatalog.create((String) e[0]);
            assertEquals(e[1], a.getDefenseBonus());
            assertEquals(e[2], a.getRarity());
        }
        assertEquals(25, ItemCatalog.potion(ItemCatalog.POTION_SMALL).getHealAmount());
        assertEquals(50, ItemCatalog.potion(ItemCatalog.POTION_MEDIUM).getHealAmount());
        assertEquals(75, ItemCatalog.potion(ItemCatalog.POTION_LARGE).getHealAmount());
        assertEquals(Rarity.RARE, ItemCatalog.create(ItemCatalog.POTION_LARGE).getRarity());

        Set<String> ids = new HashSet<>(ItemCatalog.ids());
        assertEquals(ItemCatalog.ids().size(), ids.size(), "Identificadores únicos");
        for (Rarity r : List.of(Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.LEGENDARY)) {
            assertFalse(ItemCatalog.equipmentIds(r).isEmpty(), "Há equipamentos " + r);
        }
        assertThrows(IllegalArgumentException.class, () -> ItemCatalog.create("nada"));
        assertTrue(ItemCatalog.create(ItemCatalog.IRON_SWORD).getEffectLines().contains("+7 de ataque"));
        assertTrue(ItemCatalog.create(ItemCatalog.GLACIAL_TALISMAN).getEffectLines().stream()
                .anyMatch(l -> l.contains("Véu Glacial")));

        ItemCatalog.giveStartingKit(inventory);
        assertEquals(ItemCatalog.RUSTY_SWORD, inventory.getEquipped(EquipmentSlot.WEAPON).getId());
        assertEquals(ItemCatalog.ADVENTURER_CLOTHES, inventory.getEquipped(EquipmentSlot.ARMOR).getId());
        assertEquals(1, inventory.countPotions());
        assertEquals(0, inventory.getAttackBonus());
        assertEquals(0, inventory.getDefenseBonus());
    }

    @Test
    @DisplayName("I07 — Baú entrega conteúdo e ouro uma única vez")
    void chestOnce() {
        Chest chest = new Chest(3, 4);
        chest.fill(List.of(ItemCatalog.create(ItemCatalog.IRON_SWORD)), 20);
        assertEquals(1, chest.open().size());
        assertEquals(20, chest.takeGold());
        assertTrue(chest.isOpened());
        assertTrue(chest.open().isEmpty());
        assertEquals(0, chest.takeGold());
        assertThrows(IllegalStateException.class, () -> chest.fill(List.of(), 1));
    }

    @Test
    @DisplayName("I08 — Recompensas melhoram com o andar e são reprodutíveis pela seed")
    void lootByFloor() {
        Map<Rarity, Integer> first = new EnumMap<>(Rarity.class);
        Map<Rarity, Integer> last = new EnumMap<>(Rarity.class);
        Random random = new Random(1);
        for (int i = 0; i < 3000; i++) {
            first.merge(LootTable.rollRarity(1, random), 1, Integer::sum);
            last.merge(LootTable.rollRarity(5, random), 1, Integer::sum);
        }
        assertEquals(0, (int) first.getOrDefault(Rarity.LEGENDARY, 0), "1º andar: sem lendários");
        assertEquals(0, (int) last.getOrDefault(Rarity.COMMON, 0), "5º andar: sem comuns");
        assertTrue(last.get(Rarity.LEGENDARY) > 600);

        Chest a = new Chest(0, 0);
        Chest b = new Chest(0, 0);
        LootTable.fillChest(a, 3, new Random(9));
        LootTable.fillChest(b, 3, new Random(9));
        assertEquals(a.getGold(), b.getGold());
        assertEquals(a.peekContents().size(), b.peekContents().size());
        for (int i = 0; i < a.peekContents().size(); i++) {
            assertEquals(a.peekContents().get(i).getId(), b.peekContents().get(i).getId());
        }
        assertTrue(a.peekContents().get(0) instanceof Equipment, "Todo baú tem um equipamento");
        assertTrue(a.peekContents().size() >= 2, "e ao menos uma poção");

        int drops = 0;
        Random r = new Random(4);
        for (int i = 0; i < 4000; i++) {
            if (LootTable.rollEnemyDrop(2, r) != null) {
                drops++;
            }
        }
        double rate = drops / 4000.0;
        assertEquals(LootTable.ENEMY_POTION_CHANCE + LootTable.ENEMY_EQUIPMENT_CHANCE, rate, 0.02);
    }
}
