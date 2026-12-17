package dungeonzero.utils;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Pixel art dos itens, do baú e da fonte de cura (grades de caracteres; cores em {@link Palette#SPRITE_COLORS}).
 * Ícones de 16x16 (32x32 na tela). Gerados por script e revisados visualmente.
 */
public final class ItemSpriteData {

    public static final String[] RUSTY_SWORD = {
            "............KKK.",
            "...........KcoK.",
            "..........KcoK..",
            ".........KcoK...",
            "........KcoK....",
            ".......KcoK.....",
            "......KcoK......",
            ".....KcoK.......",
            "..K.KcoK........",
            "..KKKoK.........",
            "...KuK..........",
            "..KTKuK.........",
            ".KTK.KK.........",
            "KuK.............",
            "KK..............",
            "................",
    };

    public static final String[] IRON_SWORD = {
            "............KKK.",
            "...........KWiK.",
            "..........KWiK..",
            ".........KWiK...",
            "........KWiK....",
            ".......KWiK.....",
            "......KWiK......",
            ".....KWiK.......",
            "..K.KWiK........",
            "..KKKiK.........",
            "...KaK..........",
            "..KBKaK.........",
            ".KBK.KK.........",
            "KiK.............",
            "KK..............",
            "................",
    };

    public static final String[] CURSED_SWORD = {
            "............KKK.",
            "...........KerK.",
            "..........KerK..",
            ".........KerK...",
            "........KerK....",
            ".......KerK.....",
            "......KerK......",
            ".....KerK.......",
            "..K.KerK........",
            "..KKKrK.........",
            "...KRK..........",
            "..KxKRK.........",
            ".KxK.KK.........",
            "KeK.............",
            "KK..............",
            "................",
    };

    public static final String[] ABYSS_BLADE = {
            "............KKK.",
            "...........KZpK.",
            "..........KZpK..",
            ".........KZpK...",
            "........KZpK....",
            ".......KZpK.....",
            "......KZpK......",
            ".....KZpK.......",
            "..K.KZpK........",
            "..KKKpK.........",
            "...KGK..........",
            "..KwKGK.........",
            ".KwK.KK.........",
            "KPK.............",
            "KK..............",
            "................",
    };

    public static final String[] ADVENTURER_CLOTHES = {
            "................",
            "...KKK....KKK...",
            "..KrrRKKKKRrrK..",
            "..KrRRRRRRRRrK..",
            "..KKrRRRRRRrKK..",
            "...KrRRRRRRrK...",
            "...KrRRRRRRrK...",
            "...KrRRRRRRrK...",
            "...KBBBBBBBBK...",
            "...KrRRRRRRrK...",
            "...KrrRRRRrrK...",
            "....KKKKKKKK....",
            "................",
    };

    public static final String[] LEATHER_ARMOR = {
            "................",
            "...KKK....KKK...",
            "..KTTtKKKKtTTK..",
            "..KTttttttttTK..",
            "..KKTttttttTKK..",
            "...KTttttttTK...",
            "...KTttGGttTK...",
            "...KTttttttTK...",
            "...KBBBBBBBBK...",
            "...KTttttttTK...",
            "...KTTttttTTK...",
            "....KKKKKKKK....",
            "................",
    };

    public static final String[] IRON_ARMOR = {
            "................",
            "...KKK....KKK...",
            "..KLLAKKKKALLK..",
            "..KLAAAAAAAALK..",
            "..KKLAAAAAALKK..",
            "...KLAAAAAALK...",
            "...KLAAaaAALK...",
            "...KLAAAAAALK...",
            "...KuuuuuuuuK...",
            "...KLAAAAAALK...",
            "...KLLAAAALLK...",
            "....KKKKKKKK....",
            "................",
    };

    public static final String[] ABYSS_ARMOR = {
            "................",
            "...KKK....KKK...",
            "..KPPpKKKKpPPK..",
            "..KPppppppppPK..",
            "..KKPppppppPKK..",
            "...KPppppppPK...",
            "...KPppeeppPK...",
            "...KPppppppPK...",
            "...KxxxxxxxxK...",
            "...KPppppppPK...",
            "...KPPppppPPK...",
            "....KKKKKKKK....",
            "................",
    };

    public static final String[] BONE_CHARM = {
            "......KK........",
            ".....K..K.......",
            "....K....K......",
            "....K....K......",
            ".....K..K.......",
            "....KbKKbK......",
            "...KbbccbbK.....",
            "...KbKccKbK.....",
            "....K.cc.K......",
            "......cc........",
            "....KbKKbK......",
            "...KbbKKbbK.....",
            "....KK..KK......",
    };

    public static final String[] VIGIL_RING = {
            "................",
            "......KKKK......",
            ".....KZzzwK.....",
            ".....KzZzwK.....",
            "....KKKwwKKK....",
            "...KGGK..KGGK...",
            "..KGy......yGK..",
            "..KG........GK..",
            "..KG........yK..",
            "..KyG......GyK..",
            "...KyGG..GGyK...",
            "....KKyyyyKK....",
            "......KKKK......",
    };

    public static final String[] CRIMSON_AMULET = {
            "..G..........G..",
            "...G........G...",
            "....G......G....",
            ".....G....G.....",
            "......GKKG......",
            ".....KGyyGK.....",
            "....KRReRRRK....",
            "....KReFeRrK....",
            "....KRReRRrK....",
            ".....KRRRrK.....",
            "......KRrK......",
            ".......KK.......",
    };

    public static final String[] GLACIAL_TALISMAN = {
            ".......KK.......",
            "......KZzK......",
            ".....KZZzzK.....",
            "....KZZzzzwK....",
            "....KZzzzzwK....",
            "...KZZzzzzzwK...",
            "...KZzzZzzzwK...",
            "....KZzzzzwK....",
            "....KzzzzwwK....",
            ".....KzzwwK.....",
            "......KwwK......",
            ".......KK.......",
    };

    public static final String[] ABYSS_HEART = {
            "................",
            "...KKK...KKK....",
            "..KpPpK.KpppK...",
            ".KpPPppKppppxK..",
            ".KpPpppppppxxK..",
            ".KppppepppppxK..",
            "..KpppeeppxxK...",
            "...KppppppxK....",
            "....KppppxK.....",
            ".....KppxK......",
            "......KxK.......",
            ".......K........",
    };

    public static final String[] POTION_SMALL = {
            "................",
            "................",
            "......KKKK......",
            "......KttK......",
            ".......KK.......",
            "......KLLK......",
            ".....KLRRrK.....",
            ".....KRFRrK.....",
            ".....KRRRrK.....",
            "......KKKK......",
    };

    public static final String[] POTION_MEDIUM = {
            "................",
            "......KKKK......",
            "......KttK......",
            ".......KK.......",
            "......KLLK......",
            "....KKLLLLKK....",
            "...KLRRRRRrrK...",
            "...KRFRRRRRrK...",
            "...KRRRRRRRrK...",
            "...KRRRRRRrrK...",
            "....KKKKKKKK....",
    };

    public static final String[] POTION_LARGE = {
            ".....KKKKKK.....",
            ".....KttttK.....",
            "......KKKK......",
            "......KLLK......",
            "....KKLLLLKK....",
            "...KLLLLLLLLK...",
            "..KLRRRRRRRRrK..",
            "..KRFFRRRRRRrK..",
            "..KRFRRRRRRRrK..",
            "..KRRRRRRRRRrK..",
            "..KRRRRRRRRrrK..",
            "...KRRRRRRrrK...",
            "....KKKKKKKK....",
    };

    public static final String[] CHEST_CLOSED = {
            "................",
            "...KKKKKKKKKK...",
            "..KtttttttttTK..",
            ".KtttttttttttTK.",
            ".KGGGGGGGGGGGGK.",
            ".KTtttGyyGtttTK.",
            ".KKKKKGFyGKKKKK.",
            ".KtttTKGGKTtttK.",
            ".KttttttttttttK.",
            ".KGttttttttttGK.",
            ".KTttttttttttTK.",
            ".KGGGGGGGGGGGGK.",
            "..KKKKKKKKKKKK..",
    };

    public static final String[] CHEST_OPEN = {
            "...KKKKKKKKKK...",
            "..KTTTTTTTTTTK..",
            ".KTttttttttttTK.",
            ".KGGGGGGGGGGGGK.",
            ".KKKKKKKKKKKKKK.",
            ".KxxxxxxxxxxxxK.",
            ".KGxxYxxxxYxxGK.",
            ".KtxxxxxxxxxxtK.",
            ".KttttttttttttK.",
            ".KGttttttttttGK.",
            ".KTttttttttttTK.",
            ".KGGGGGGGGGGGGK.",
            "..KKKKKKKKKKKK..",
    };

    public static final String[] FOUNTAIN_FULL = {
            "......KKKK......",
            ".....KnMMnK.....",
            "......KMMK......",
            "......KzZK......",
            ".....KZzzZK.....",
            "..KKKKzzZzKKKK..",
            ".KnnnnnnnnnnnnK.",
            "KnMzzZzzzZzzzMnK",
            "KMzzZzzzZzzzzzMK",
            "KmMzzzzZzzzzzMmK",
            ".KmMMMMMMMMMMmK.",
            "..KmmMMMMMMmmK..",
            "...KKKKKKKKKK...",
    };

    public static final String[] FOUNTAIN_EMPTY = {
            "......KKKK......",
            ".....KnMMnK.....",
            "......KMMK......",
            "......KmmK......",
            ".....KmmmmK.....",
            "..KKKKmmmmKKKK..",
            ".KnnnnnnnnnnnnK.",
            "KnMddddddddddMnK",
            "KMddddddddddddMK",
            "KmMddddddddddMmK",
            ".KmMMMMMMMMMMmK.",
            "..KmmMMMMMMmmK..",
            "...KKKKKKKKKK...",
    };

    /** Todas as grades por chave de sprite (nome do campo em minúsculas), na ordem de declaração. */
    public static Map<String, String[]> all() {
        Map<String, String[]> map = new LinkedHashMap<>();
        map.put("rusty_sword", RUSTY_SWORD);
        map.put("iron_sword", IRON_SWORD);
        map.put("cursed_sword", CURSED_SWORD);
        map.put("abyss_blade", ABYSS_BLADE);
        map.put("adventurer_clothes", ADVENTURER_CLOTHES);
        map.put("leather_armor", LEATHER_ARMOR);
        map.put("iron_armor", IRON_ARMOR);
        map.put("abyss_armor", ABYSS_ARMOR);
        map.put("bone_charm", BONE_CHARM);
        map.put("vigil_ring", VIGIL_RING);
        map.put("crimson_amulet", CRIMSON_AMULET);
        map.put("glacial_talisman", GLACIAL_TALISMAN);
        map.put("abyss_heart", ABYSS_HEART);
        map.put("potion_small", POTION_SMALL);
        map.put("potion_medium", POTION_MEDIUM);
        map.put("potion_large", POTION_LARGE);
        map.put("chest_closed", CHEST_CLOSED);
        map.put("chest_open", CHEST_OPEN);
        map.put("fountain_full", FOUNTAIN_FULL);
        map.put("fountain_empty", FOUNTAIN_EMPTY);
        return map;
    }

    private ItemSpriteData() {
    }
}
