package dungeonzero.items;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Sorteio de recompensas por andar. Quanto mais fundo, mais chance de raridades altas.
 * Todos os sorteios usam o {@link Random} da partida (reprodutíveis pela seed).
 */
public final class LootTable {

    /**
     * Pesos de raridade por andar (Comum, Incomum, Rara, Épica, Lendária). Andares 1 a 5 são os das Criptas
     * (sem Épica: mesmo sorteio de antes); nas Cavernas a Épica cresce e a Comum some.
     */
    private static final int[][] RARITY_WEIGHTS = {
            {45, 50, 5, 0, 0},
            {25, 50, 22, 0, 3},
            {10, 45, 38, 0, 7},
            {5, 30, 48, 0, 17},
            {0, 20, 50, 0, 30},
            {0, 35, 50, 12, 3},
            {0, 30, 50, 16, 4},
            {0, 25, 50, 20, 5},
            {0, 20, 48, 26, 6},
            {0, 15, 45, 32, 8},
            {0, 12, 42, 36, 10},
            {0, 10, 40, 38, 12},
            {0, 8, 36, 42, 14},
            {0, 6, 32, 46, 16},
            {0, 5, 30, 47, 18},
            {0, 4, 26, 50, 20},
            {0, 3, 24, 51, 22},
            {0, 2, 22, 52, 24},
            {0, 1, 20, 53, 26},
            {0, 0, 18, 54, 28}
    };
    private static final Rarity[] EQUIPMENT_RARITIES = {Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC,
            Rarity.LEGENDARY};
    /** Último andar com tabela própria (além dele vale a do último). */
    public static final int MAX_FLOOR = RARITY_WEIGHTS.length;

    /** Chance de um inimigo comum deixar uma poção / um equipamento. */
    public static final double ENEMY_POTION_CHANCE = 0.12;
    public static final double ENEMY_EQUIPMENT_CHANCE = 0.03;

    private LootTable() {
    }

    public static Rarity rollRarity(int floor, Random random) {
        int[] weights = RARITY_WEIGHTS[Math.max(1, Math.min(MAX_FLOOR, floor)) - 1];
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

    /** Equipamento aleatório para o andar (arma, armadura ou acessório), sem proteção contra azar. */
    public static Equipment rollEquipment(int floor, Random random) {
        return rollEquipment(floor, random, null);
    }

    /**
     * Equipamento aleatório para o andar. Com {@code luck}, sequências ruins longas são interrompidas.
     * Se a raridade sorteada ainda não tem itens liberados no andar, desce até a mais próxima que tenha.
     */
    public static Equipment rollEquipment(int floor, Random random, LootLuck luck) {
        Rarity rarity = rollRarity(floor, random);
        if (luck != null) {
            rarity = luck.adjust(rarity, floor);
        }
        List<String> ids = ItemCatalog.equipmentIds(rarity, floor);
        for (int tier = rarity.ordinal() - 1; ids.isEmpty() && tier >= 0; tier--) {
            ids = ItemCatalog.equipmentIds(Rarity.values()[tier], floor);
        }
        return ItemCatalog.equipment(ids.get(random.nextInt(ids.size())));
    }

    /** Poção de cura adequada ao andar: grande (andar−1)×10%, média 25+andar×5%, menor o resto. */
    public static Potion rollPotion(int floor, Random random) {
        int f = Math.max(1, Math.min(MAX_FLOOR, floor));
        int roll = random.nextInt(100);
        int large = Math.min(60, (f - 1) * 10);
        int medium = Math.min(100 - large, 25 + f * 5);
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
        fillChest(chest, floor, random, null);
    }

    /** Conteúdo de um baú com proteção contra azar. */
    public static void fillChest(Chest chest, int floor, Random random, LootLuck luck) {
        List<Item> items = new ArrayList<>();
        items.add(rollEquipment(floor, random, luck));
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
        return rollEnemyDrop(floor, random, null);
    }

    /** Recompensa extra de um inimigo, com proteção contra azar nos equipamentos. */
    public static Item rollEnemyDrop(int floor, Random random, LootLuck luck) {
        double roll = random.nextDouble();
        if (roll < ENEMY_EQUIPMENT_CHANCE) {
            return rollEquipment(floor, random, luck);
        }
        if (roll < ENEMY_EQUIPMENT_CHANCE + ENEMY_POTION_CHANCE) {
            return rollPotion(floor, random);
        }
        return null;
    }

    /**
     * Recompensa garantida de chefe: um equipamento de pelo menos Rara (Épica nos chefes principais, que também
     * deixam um segundo equipamento) e uma poção de cura grande.
     */
    public static List<Item> bossReward(int floor, boolean mainBoss, Random random) {
        List<Item> out = new ArrayList<>();
        Rarity min = mainBoss ? Rarity.EPIC : Rarity.RARE;
        int count = mainBoss ? 2 : 1;
        for (int i = 0; i < count; i++) {
            Rarity r = rollRarity(Math.max(floor, 6), random);
            if (r.getTier() < min.getTier()) {
                r = min;
            }
            List<String> ids = ItemCatalog.equipmentIds(r, floor);
            for (int tier = r.ordinal() - 1; ids.isEmpty() && tier >= 0; tier--) {
                ids = ItemCatalog.equipmentIds(Rarity.values()[tier], floor);
            }
            out.add(ItemCatalog.equipment(ids.get(random.nextInt(ids.size()))));
        }
        out.add(ItemCatalog.potion(ItemCatalog.POTION_LARGE));
        return out;
    }
}
