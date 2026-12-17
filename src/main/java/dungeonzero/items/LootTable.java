package dungeonzero.items;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Sorteio de recompensas por andar. Quanto mais fundo, mais chance de raridades altas.
 * Todos os sorteios usam o {@link Random} da partida (reprodutíveis pela seed).
 */
public final class LootTable {

    /** Pesos de raridade por andar (Comum, Incomum, Rara, Lendária). */
    private static final int[][] RARITY_WEIGHTS = {
            {45, 50, 5, 0},
            {25, 50, 22, 3},
            {10, 45, 38, 7},
            {5, 30, 48, 17},
            {0, 20, 50, 30}
    };
    private static final Rarity[] EQUIPMENT_RARITIES = {Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.LEGENDARY};

    /** Chance de um inimigo comum deixar uma poção / um equipamento. */
    public static final double ENEMY_POTION_CHANCE = 0.12;
    public static final double ENEMY_EQUIPMENT_CHANCE = 0.03;

    private LootTable() {
    }

    public static Rarity rollRarity(int floor, Random random) {
        int[] weights = RARITY_WEIGHTS[Math.max(1, Math.min(5, floor)) - 1];
        int total = 0;
        for (int w : weights) {
            total += w;
        }
        int roll = random.nextInt(total);
        for (int i = 0; i < weights.length; i++) {
            roll -= weights[i];
            if (roll < 0) {
                return EQUIPMENT_RARITIES[i];
            }
        }
        return Rarity.COMMON;
    }

    /** Equipamento aleatório para o andar (arma, armadura ou acessório). */
    public static Equipment rollEquipment(int floor, Random random) {
        Rarity rarity = rollRarity(floor, random);
        List<String> ids = ItemCatalog.equipmentIds(rarity);
        return ItemCatalog.equipment(ids.get(random.nextInt(ids.size())));
    }

    /** Poção de cura adequada ao andar: grande (andar−1)×10%, média 25+andar×5%, menor o resto. */
    public static Potion rollPotion(int floor, Random random) {
        int f = Math.max(1, Math.min(5, floor));
        int roll = random.nextInt(100);
        int large = (f - 1) * 10;
        int medium = 25 + f * 5;
        if (roll < large) {
            return ItemCatalog.potion(ItemCatalog.POTION_LARGE);
        }
        if (roll < large + medium) {
            return ItemCatalog.potion(ItemCatalog.POTION_MEDIUM);
        }
        return ItemCatalog.potion(ItemCatalog.POTION_SMALL);
    }

    /** Conteúdo de um baú: um equipamento, uma ou duas poções e ouro. */
    public static void fillChest(Chest chest, int floor, Random random) {
        List<Item> items = new ArrayList<>();
        items.add(rollEquipment(floor, random));
        int potions = 1 + (random.nextInt(100) < 40 ? 1 : 0);
        for (int i = 0; i < potions; i++) {
            items.add(rollPotion(floor, random));
        }
        int gold = 10 + random.nextInt(11) + floor * 5;
        chest.fill(items, gold);
    }

    /**
     * Recompensa extra de um inimigo derrotado (além do ouro).
     *
     * @return o item, ou null se não houver
     */
    public static Item rollEnemyDrop(int floor, Random random) {
        double roll = random.nextDouble();
        if (roll < ENEMY_EQUIPMENT_CHANCE) {
            return rollEquipment(floor, random);
        }
        if (roll < ENEMY_EQUIPMENT_CHANCE + ENEMY_POTION_CHANCE) {
            return rollPotion(floor, random);
        }
        return null;
    }
}
