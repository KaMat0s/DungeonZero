package dungeonzero.items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Catálogo de todos os itens do jogo, com os preços base. As armas e poções seguem os catálogos da Chloe e do Luke
 * (expansão do Santuário); armaduras e acessórios vêm do marco de itens. Todos os parâmetros dos itens ficam aqui.
 */
public final class ItemCatalog {

    // ---------- Armas (as dez da Chloe, a espada inicial e uma espada encontrada só em baús) ----------
    public static final String RUSTY_SWORD = "rusty_sword";
    public static final String IRON_DAGGER = "iron_dagger";
    public static final String IRON_SWORD = "iron_sword";
    public static final String CRIMSON_SABER = "crimson_saber";
    public static final String WAR_AXE = "war_axe";
    public static final String GUARDIAN_SPEAR = "guardian_spear";
    public static final String TITANIC_HAMMER = "titanic_hammer";
    public static final String TWIN_FANGS = "twin_fangs";
    public static final String SPECTRAL_SCYTHE = "spectral_scythe";
    public static final String ABYSS_BLADE = "abyss_blade";
    public static final String RESONANCE_SWORD = "resonance_sword";
    public static final String CURSED_SWORD = "cursed_sword";
    public static final String IRON_GREATSWORD = "iron_greatsword";
    // ---------- Cavernas da Corrupção (andar 6+) ----------
    public static final String CRYSTAL_SABER = "crystal_saber";
    public static final String SPORE_AXE = "spore_axe";
    public static final String CRYSTAL_LANCE = "crystal_lance";
    public static final String VOID_FANGS = "void_fangs";
    public static final String DESECRATED_GREATSWORD = "desecrated_greatsword";
    public static final String CORE_HAMMER = "core_hammer";
    // ---------- Fundição das Frequências (andar 21+) ----------
    // 1.3: armas novas (Criptas, Cavernas, Fundição)
    public static final String SENTINEL_SWORD = "sentinel_sword";
    public static final String SILENT_DAGGERS = "silent_daggers";
    public static final String SEPULCHRAL_AXE = "sepulchral_axe";
    public static final String OATH_RAPIER = "oath_rapier";
    public static final String CRYPT_FLAIL = "crypt_flail";
    public static final String WATCH_SPEAR = "watch_spear";
    public static final String SHARED_CRYSTAL_BLADE = "shared_crystal_blade";
    public static final String CORRUPTION_CLAWS = "corruption_claws";
    public static final String ABYSS_CRYSTAL_SCYTHE = "abyss_crystal_scythe";
    public static final String OBSIDIAN_HAMMER = "obsidian_hammer";
    public static final String DESECRATED_HALBERD = "desecrated_halberd";
    public static final String VOID_CROSSBOW = "void_crossbow";
    public static final String SPORE_GREATSWORD = "spore_greatsword";
    public static final String CONDUCTIVE_SWORD = "conductive_sword";
    public static final String PRESSURE_GAUNTLETS = "pressure_gauntlets";
    public static final String SLAG_FLAIL = "slag_flail";
    public static final String MERCURY_RAPIER = "mercury_rapier";
    public static final String OVERLOAD_HALBERD = "overload_halberd";
    public static final String BRONZE_CROSSBOW = "bronze_crossbow";
    /** 1.4: buracos de progressão (besta antes do andar 9; adagas acima de incomum). */
    public static final String HUNTER_CROSSBOW = "hunter_crossbow";
    public static final String SHARD_DAGGER = "shard_dagger";
    public static final String COPPER_STILETTO = "copper_stiletto";
    public static final java.util.List<String> ARSENAL_14 = java.util.List.of(HUNTER_CROSSBOW, SHARD_DAGGER,
            COPPER_STILETTO);
    public static final String VARKOS_HAMMER = "varkos_hammer";
    /** As 20 armas da 1.3, na ordem dos biomas. */
    public static final List<String> ARSENAL_13 = List.of(SENTINEL_SWORD, SILENT_DAGGERS, SEPULCHRAL_AXE,
            OATH_RAPIER, CRYPT_FLAIL, WATCH_SPEAR, SHARED_CRYSTAL_BLADE, CORRUPTION_CLAWS, ABYSS_CRYSTAL_SCYTHE,
            OBSIDIAN_HAMMER, DESECRATED_HALBERD, VOID_CROSSBOW, SPORE_GREATSWORD, CONDUCTIVE_SWORD,
            PRESSURE_GAUNTLETS, SLAG_FLAIL, MERCURY_RAPIER, OVERLOAD_HALBERD, BRONZE_CROSSBOW, VARKOS_HAMMER);

    public static final String PRESS_MAUL = "press_maul";
    public static final String RELAY_BLADES = "relay_blades";
    public static final String COPPER_LANCE = "copper_lance";
    public static final String SLAG_ARMOR = "slag_armor";
    public static final String RELAY_AMULET = "relay_amulet";
    public static final String PISTON_GREAVES = "piston_greaves";
    /** Equipamentos da Fundição (21+), em ordem. */
    public static final List<String> FOUNDRY_EQUIPMENT = List.of(PRESS_MAUL, RELAY_BLADES, COPPER_LANCE, SLAG_ARMOR,
            RELAY_AMULET, PISTON_GREAVES);
    // ---------- Armaduras ----------
    public static final String ADVENTURER_CLOTHES = "adventurer_clothes";
    public static final String LEATHER_ARMOR = "leather_armor";
    public static final String IRON_ARMOR = "iron_armor";
    public static final String ABYSS_ARMOR = "abyss_armor";
    public static final String SPORE_MANTLE = "spore_mantle";
    public static final String WARDEN_MAIL = "warden_mail";
    public static final String CRYSTAL_PLATE = "crystal_plate";
    // ---------- Acessórios ----------
    public static final String BONE_CHARM = "bone_charm";
    public static final String VIGIL_RING = "vigil_ring";
    public static final String CRIMSON_AMULET = "crimson_amulet";
    public static final String GLACIAL_TALISMAN = "glacial_talisman";
    public static final String ABYSS_HEART = "abyss_heart";
    public static final String PURITY_RING = "purity_ring";
    public static final String CRYSTAL_HEART = "crystal_heart";
    // ---------- Poções (as dez do Luke e duas encontradas só na masmorra) ----------
    public static final String POTION_SMALL = "potion_small";
    public static final String POTION_GREATER = "potion_greater";
    public static final String ELIXIR_VITAL = "elixir_vital";
    public static final String POTION_FURY = "potion_fury";
    public static final String POTION_FORTITUDE = "potion_fortitude";
    public static final String POTION_AGILITY = "potion_agility";
    public static final String POTION_REFLEX = "potion_reflex";
    public static final String POTION_REGENERATION = "potion_regeneration";
    public static final String ELIXIR_RESONANCE = "elixir_resonance";
    public static final String ELIXIR_ABYSS = "elixir_abyss";
    public static final String POTION_MEDIUM = "potion_medium";
    public static final String POTION_LARGE = "potion_large";
    public static final String POTION_PURITY = "potion_purity";
    // 1.3: poções novas do Luke
    public static final String POTION_RESISTANCE = "potion_resistance";
    public static final String POTION_IMPULSE = "potion_impulse";
    public static final String POTION_STABILITY = "potion_stability";
    public static final String POTION_POSTURE = "potion_posture";
    public static final String POTION_CONDUCTION = "potion_conduction";

    /** As dez armas vendidas pela Chloe, na ordem do catálogo. */
    public static final List<String> CHLOE_WEAPONS = List.of(IRON_DAGGER, IRON_SWORD, CRIMSON_SABER, WAR_AXE,
            GUARDIAN_SPEAR, TITANIC_HAMMER, TWIN_FANGS, SPECTRAL_SCYTHE, ABYSS_BLADE, RESONANCE_SWORD);
    /** Os dez consumíveis vendidos pelo Luke, na ordem do catálogo. */
    public static final List<String> LUKE_POTIONS = List.of(POTION_SMALL, POTION_GREATER, ELIXIR_VITAL, POTION_FURY,
            POTION_FORTITUDE, POTION_AGILITY, POTION_REFLEX, POTION_REGENERATION, ELIXIR_RESONANCE, ELIXIR_ABYSS);
    /** Itens que só existem nas lojas (nunca saem de baús ou inimigos). */
    private static final Set<String> SHOP_EXCLUSIVE = Set.of(RESONANCE_SWORD);

    private static final Map<String, Supplier<Item>> FACTORIES = new LinkedHashMap<>();
    /** Itens bloqueados pelo Legado do Zero na expedição atual (fora das recompensas e das lojas). */
    private static volatile Set<String> legacyLocked = Set.of();
    /** Andar mínimo para o item aparecer em baús, inimigos e lojas (padrão 1). */
    private static final Map<String, Integer> MIN_FLOOR = new LinkedHashMap<>();

    static {
        weapon(RUSTY_SWORD, "Espada enferrujada", "Lâmina gasta das catacumbas. Melhor que as mãos nuas.",
                Rarity.COMMON, 12, 0, WeaponCategory.SWORD, 0.40, 30, WeaponEffect.NONE);
        weapon(IRON_DAGGER, "Adaga de Ferro", "Curta e rápida. Feita para quem não gosta de esperar.",
                Rarity.COMMON, 45, 4, WeaponCategory.DAGGER, 0.25, 30, WeaponEffect.NONE);
        weapon(IRON_SWORD, "Espada de Ferro", "Equilibrada, honesta e confiável. Forjada pela Chloe.",
                Rarity.COMMON, 65, 7, WeaponCategory.SWORD, 0.45, 44, WeaponEffect.NONE);
        weapon(CRIMSON_SABER, "Sabre Carmesim", "Curvo, leve e afiado. Corta e já está pronto de novo.",
                Rarity.UNCOMMON, 110, 9, WeaponCategory.SABER, 0.42, 48, WeaponEffect.NONE); // 1.4: 10/0,35 → 9/0,42
        weapon(WAR_AXE, "Machado de Guerra", "Pesado. Cada golpe varre tudo o que estiver na frente.",
                Rarity.UNCOMMON, 140, 16, WeaponCategory.AXE, 0.74, 48, WeaponEffect.NONE); // 1.4: 15/0,85 → 16/0,74
        weapon(GUARDIAN_SPEAR, "Lança do Guardião", "Mantém a morte a dois passos de distância.",
                Rarity.UNCOMMON, 135, 12, WeaponCategory.SPEAR, 0.60, 85, WeaponEffect.NONE); // 1.4: 11/0,65 → 12/0,60
        weapon(TITANIC_HAMMER, "Martelo Titânico", "Lento como uma sentença e igualmente definitivo.",
                Rarity.RARE, 180, 20, WeaponCategory.HAMMER, 1.10, 42, WeaponEffect.SHATTER);
        weapon(TWIN_FANGS, "Presas Gêmeas", "Duas lâminas curtas que nunca param de morder.",
                Rarity.RARE, 170, 9, WeaponCategory.DUAL_BLADES, 0.20, 32, WeaponEffect.NONE);
        weapon(SPECTRAL_SCYTHE, "Foice Espectral", "A lâmina atravessa a névoa e o que estiver nela.",
                Rarity.RARE, 220, 19, WeaponCategory.SCYTHE, 0.74, 72, WeaponEffect.REAPER); // 1.4: 18/0,80 → 19/0,74
        weapon(ABYSS_BLADE, "Lâmina do Abismo", "Corta como se o próprio vazio tivesse fio.",
                Rarity.LEGENDARY, 260, 28, WeaponCategory.SWORD, 0.52, 60, WeaponEffect.SUNDER); // 1.4: 24/0,60 → 28/0,52
        weapon(RESONANCE_SWORD, "Espada da Ressonância", "Vibra com as frequências de quem a empunha.",
                Rarity.LEGENDARY, 300, 22, WeaponCategory.SWORD, 0.48, 55, WeaponEffect.RESONANCE_FOCUS); // 1.4: 16/0,50 → 22/0,48
        weapon(CURSED_SWORD, "Espada amaldiçoada", "Sussurra o nome de quem a empunhou antes de você.",
                Rarity.RARE, 150, 12, WeaponCategory.SWORD, 0.45, 40, WeaponEffect.NONE);
        weapon(IRON_GREATSWORD, "Espadão de ferro", "Precisa das duas mãos e de um instante de preparo. Vale a espera.",
                Rarity.UNCOMMON, 125, 14, WeaponCategory.GREATSWORD, 0.75, 52, WeaponEffect.NONE);

        cavernWeapon(CRYSTAL_SABER, "Sabre de Cristal", "A lâmina canta quando corta o ar das cavernas.",
                Rarity.RARE, 190, 16, WeaponCategory.SABER, 0.41, 50, 6); // 1.4: 19/0,34 → 16/0,41
        cavernWeapon(SPORE_AXE, "Machado de Esporos", "Cada golpe solta uma nuvem dourada. Pesado e certeiro.",
                Rarity.RARE, 210, 26, WeaponCategory.AXE, 0.72, 50, 6); // 1.4: 24/0,82 → 26/0,72
        cavernWeapon(CRYSTAL_LANCE, "Lança Cristalina", "Uma estalactite afiada presa a uma haste de ferro negro.",
                Rarity.EPIC, 280, 28, WeaponCategory.SPEAR, 0.58, 92, 8); // 1.4: 26/0,62 → 28/0,58
        cavernWeapon(VOID_FANGS, "Presas do Vazio", "Duas lâminas que parecem não ter peso nenhum.",
                Rarity.EPIC, 300, 20, WeaponCategory.DUAL_BLADES, 0.19, 34, 9);
        cavernWeapon(DESECRATED_GREATSWORD, "Espadão Profanado", "Já foi uma arma sagrada. A corrupção a deixou mais pesada.",
                Rarity.EPIC, 340, 32, WeaponCategory.GREATSWORD, 0.74, 58, 11);
        weapon(CORE_HAMMER, "Martelo do Núcleo", "Um bloco de cristal violeta que pulsa a cada impacto.",
                Rarity.LEGENDARY, 420, 40, WeaponCategory.HAMMER, 1.05, 46, WeaponEffect.CORE_PULSE);
        MIN_FLOOR.put(CORE_HAMMER, 14);

        // ---------- 1.3: Criptas (1–5) ----------
        arsenal(SENTINEL_SWORD, "Espada do Sentinela", "Guarda larga como um escudo. Quem bloqueia primeiro corta"
                + " melhor.", Rarity.UNCOMMON, 90, 9, WeaponCategory.SWORD, 0.45, 44, WeaponEffect.SENTINEL, 1);
        arsenal(SILENT_DAGGERS, "Adagas do Silêncio", "Lâminas escurecidas que não brilham à luz das tochas.",
                Rarity.UNCOMMON, 95, 6, WeaponCategory.DAGGER, 0.26, 30, WeaponEffect.SILENT, 2);
        arsenal(SEPULCHRAL_AXE, "Machado Sepulcral", "Lâmina de osso polido. Fica mais faminta a cada queda.",
                Rarity.UNCOMMON, 120, 15, WeaponCategory.AXE, 0.75, 48, WeaponEffect.GRAVE, 2); // 1.4: 14/0,86 → 15/0,75
        arsenal(OATH_RAPIER, "Rapier do Juramento", "Uma lâmina fina com um voto gravado na guarda.",
                Rarity.UNCOMMON, 110, 9, WeaponCategory.RAPIER, 0.35, 54, WeaponEffect.OATH, 1); // 1.4: 0,32 → 0,35
        arsenal(CRYPT_FLAIL, "Mangual das Criptas", "Uma bola de ferro velho numa corrente enferrujada. Gira e"
                + " pesa.", Rarity.RARE, 150, 22, WeaponCategory.FLAIL, 0.86, 50, WeaponEffect.NONE, 3); // 15 → 20 (bot 1.3); 1.4: 20/1,05 → 22/0,86
        arsenal(WATCH_SPEAR, "Lança do Vigia", "A flâmula rasgada ainda marca a distância segura.",
                Rarity.COMMON, 60, 8, WeaponCategory.SPEAR, 0.61, 82, WeaponEffect.WATCH, 1); // 1.4: 7/0,66 → 8/0,61
        // ---------- 1.3: Cavernas da Corrupção (6–20) ----------
        arsenal(SHARED_CRYSTAL_BLADE, "Lâmina do Cristal Partilhado", "Lascas se soltam no último golpe e"
                + " procuram outro alvo.", Rarity.RARE, 200, 20, WeaponCategory.SWORD, 0.45, 46, WeaponEffect.SHARD, 6);
        arsenal(CORRUPTION_CLAWS, "Garras da Corrupção", "Manoplas com garras de cristal corrompido.",
                Rarity.RARE, 190, 11, WeaponCategory.GAUNTLETS, 0.31, 26, WeaponEffect.CORRODE, 7); // 1.4: 17/0,22 → 11/0,31
        arsenal(DESECRATED_HALBERD, "Alabarda Profanada", "O gancho prende, a lâmina empurra contra a pedra.",
                Rarity.RARE, 230, 21, WeaponCategory.HALBERD, 0.74, 66, WeaponEffect.PIN, 8); // 1.4: 22/0,70 → 21/0,74
        arsenal(VOID_CROSSBOW, "Besta do Vazio", "Os virotes atravessam como se a carne não estivesse ali.",
                Rarity.RARE, 240, 22, WeaponCategory.CROSSBOW, 0.55, 240, WeaponEffect.PIERCE, 9); // 18 → 22 (bot 1.3)
        arsenal(ABYSS_CRYSTAL_SCYTHE, "Foice do Abismo Cristalino", "Quanto mais gente na frente, mais funda a"
                + " ceifa.", Rarity.EPIC, 320, 28, WeaponCategory.SCYTHE, 0.74, 74, WeaponEffect.CROWD, 10); // 1.4: 27/0,80 → 28/0,74
        arsenal(OBSIDIAN_HAMMER, "Martelo de Obsidiana", "Pedra vulcânica negra. Nenhum feitiço termina"
                + " debaixo dele.", Rarity.EPIC, 330, 34, WeaponCategory.HAMMER, 1.08, 44, WeaponEffect.OBSIDIAN, 11);
        arsenal(SPORE_GREATSWORD, "Espadão das Esporas", "Musgo dourado cresce na lâmina e explode no impacto.",
                Rarity.EPIC, 310, 30, WeaponCategory.GREATSWORD, 0.76, 56, WeaponEffect.SPORES, 12);
        // ---------- 1.3: Fundição das Frequências (21–30) ----------
        arsenal(CONDUCTIVE_SWORD, "Espada Condutora", "Fio de cobre enrolado na lâmina; a carga cresce a cada"
                + " corte.", Rarity.EPIC, 380, 36, WeaponCategory.SWORD, 0.45, 48, WeaponEffect.CHARGE, 21);
        arsenal(PRESSURE_GAUNTLETS, "Manoplas de Pressão", "Pistões nos nós dos dedos. Guarda nenhuma aguenta.",
                Rarity.EPIC, 370, 23, WeaponCategory.GAUNTLETS, 0.31, 26, WeaponEffect.GUARDBREAK, 21); // 1.4: 32/0,22 → 23/0,31
        arsenal(SLAG_FLAIL, "Mangual de Escória", "A bola ainda está quente da fornalha.", Rarity.EPIC, 390, 40,
                WeaponCategory.FLAIL, 0.86, 54, WeaponEffect.IGNITE, 22); // 1.4: 1,05 → 0,86
        arsenal(MERCURY_RAPIER, "Rapier de Mercúrio", "Lâmina líquida que se refaz depois de cada esquiva.",
                Rarity.EPIC, 380, 29, WeaponCategory.RAPIER, 0.35, 56, WeaponEffect.MERCURY, 22); // 1.4: 31/0,32 → 29/0,35
        arsenal(OVERLOAD_HALBERD, "Alabarda de Sobrecarga", "Só desperta com uma frequência correndo pela haste.",
                Rarity.EPIC, 400, 36, WeaponCategory.HALBERD, 0.74, 70, WeaponEffect.OVERCHARGE, 23); // 1.4: 38/0,70 → 36/0,74
        arsenal(BRONZE_CROSSBOW, "Besta de Bronze", "Tambor de cinco virotes. Pesada para recarregar.",
                Rarity.EPIC, 390, 30, WeaponCategory.CROSSBOW, 0.55, 250, WeaponEffect.DRUM, 23);
        arsenal(VARKOS_HAMMER, "Martelo de Varkos", "O pistão do Mestre das Prensas, preso a um cabo de"
                + " bronze. Cada golpe final vira uma prensa.", Rarity.LEGENDARY, 520, 50, WeaponCategory.HAMMER,
                1.08, 48, WeaponEffect.PRESS_WAVE, 26);

        // ---------- 1.4: fecham buracos de progressão do arsenal ----------
        arsenal(HUNTER_CROSSBOW, "Besta de Caça", "Leve, de madeira clara. Feita para quem prefere manter distância.",
                Rarity.UNCOMMON, 110, 9, WeaponCategory.CROSSBOW, 0.55, 220, WeaponEffect.NONE, 3);
        arsenal(SHARD_DAGGER, "Adaga de Cristal Partido", "Uma lasca de cristal afiada como vidro. Corta fundo"
                + " quem não está olhando.", Rarity.RARE, 210, 13, WeaponCategory.DAGGER, 0.25, 32,
                WeaponEffect.LACERATE, 6);
        arsenal(COPPER_STILETTO, "Estilete de Cobre", "Fino como uma agulha e quente da forja. Entra no vão da"
                + " armadura.", Rarity.EPIC, 360, 24, WeaponCategory.DAGGER, 0.24, 34, WeaponEffect.AMBUSH, 21);

        foundryWeapon(PRESS_MAUL, "Malho de Prensa", "Cabeça de pistão em cabo de ferro. A postura cede e o chão treme.",
                Rarity.EPIC, 400, 44, WeaponCategory.HAMMER, 1.05, 46, WeaponEffect.AFTERSHOCK);
        foundryWeapon(RELAY_BLADES, "Lâminas de Relé", "Duas lâminas de bronze que zumbem perto dos relés.",
                Rarity.EPIC, 380, 27, WeaponCategory.DUAL_BLADES, 0.19, 34, WeaponEffect.RELAY_CHARGE);
        foundryWeapon(COPPER_LANCE, "Lança de Cobre", "Ponta de cobre enrolada em fio. Conduz através do metal.",
                Rarity.EPIC, 390, 34, WeaponCategory.SPEAR, 0.58, 92, WeaponEffect.CONDUCTOR); // 1.4: 0,62 → 0,58
        FACTORIES.put(SLAG_ARMOR, () -> new Armor(SLAG_ARMOR, "Armadura de Escória",
                "Escória fundida sobre couro. Metade do dano de calor; correntes soltam mais cedo; sobrecargas "
                        + "instáveis duram metade.", Rarity.LEGENDARY, 420, 24, ArmorClass.MEDIUM));
        MIN_FLOOR.put(SLAG_ARMOR, 21);
        FACTORIES.put(RELAY_AMULET, () -> new Accessory(RELAY_AMULET, "Amuleto do Relé",
                "Uma bobina de cobre ao pescoço. Os relés aceitam qualquer frequência ativa e recarregam 30% mais rápido.",
                Rarity.EPIC, 340, 0, 2, 10, ResonanceBonus.NONE));
        MIN_FLOOR.put(RELAY_AMULET, 21);
        FACTORIES.put(PISTON_GREAVES, () -> new Accessory(PISTON_GREAVES, "Grevas de Pistão",
                "Molas de bronze nos tornozelos: passos largos e esquivas mais curtas de recarga.", Rarity.EPIC, 330,
                0, 1, 0, ResonanceBonus.NONE, Map.of(Attribute.MOVE_SPEED, 14.0, Attribute.DODGE_RECOVERY, -0.15)));
        MIN_FLOOR.put(PISTON_GREAVES, 21);

        FACTORIES.put(ADVENTURER_CLOTHES, () -> new Armor(ADVENTURER_CLOTHES, "Roupa de aventureiro",
                "Tecido grosso e uma capa vermelha. Nada além disso.", Rarity.COMMON, 10, 0, ArmorClass.LIGHT));
        FACTORIES.put(LEATHER_ARMOR, () -> new Armor(LEATHER_ARMOR, "Armadura de couro",
                "Couro curtido e rebites de bronze.", Rarity.UNCOMMON, 50, 3, ArmorClass.LIGHT));
        FACTORIES.put(IRON_ARMOR, () -> new Armor(IRON_ARMOR, "Armadura de ferro",
                "Placas pesadas que já pararam muitas lâminas.", Rarity.RARE, 110, 7, ArmorClass.HEAVY));
        FACTORIES.put(ABYSS_ARMOR, () -> new Armor(ABYSS_ARMOR, "Armadura do abismo",
                "Fria ao toque. Absorve a luz e os golpes.", Rarity.LEGENDARY, 220, 12, ArmorClass.MEDIUM));

        FACTORIES.put(SPORE_MANTLE, () -> new Armor(SPORE_MANTLE, "Manto de Esporos",
                "Leve como musgo seco. Os esporos confundem quem tenta acertar.", Rarity.RARE, 170, 9, ArmorClass.LIGHT));
        MIN_FLOOR.put(SPORE_MANTLE, 6);
        FACTORIES.put(WARDEN_MAIL, () -> new Armor(WARDEN_MAIL, "Cota do Vigia",
                "Usada pelos guardas das minas antes da queda.", Rarity.EPIC, 260, 15, ArmorClass.MEDIUM));
        MIN_FLOOR.put(WARDEN_MAIL, 9);
        FACTORIES.put(CRYSTAL_PLATE, () -> new Armor(CRYSTAL_PLATE, "Couraça de Cristal",
                "Placas de cristal sobre aço. Quase nada atravessa.", Rarity.LEGENDARY, 380, 22, ArmorClass.HEAVY));
        MIN_FLOOR.put(CRYSTAL_PLATE, 13);

        FACTORIES.put(BONE_CHARM, () -> new Accessory(BONE_CHARM, "Amuleto de osso",
                "Um ossinho amarrado num cordão. Dá sorte, dizem.", Rarity.COMMON, 20, 0, 1, 0, ResonanceBonus.NONE));
        FACTORIES.put(VIGIL_RING, () -> new Accessory(VIGIL_RING, "Anel da Vigília",
                "A safira azul brilha quando você está em perigo.", Rarity.UNCOMMON, 70, 0, 0, 15,
                new ResonanceBonus(1.5, 0, 0)));
        FACTORIES.put(CRIMSON_AMULET, () -> new Accessory(CRIMSON_AMULET, "Amuleto Carmesim",
                "Pulsa no ritmo da Fúria.", Rarity.RARE, 120, 2, 0, 0, new ResonanceBonus(0, 0.20, 0)));
        FACTORIES.put(GLACIAL_TALISMAN, () -> new Accessory(GLACIAL_TALISMAN, "Talismã Glacial",
                "Um cristal que nunca derrete.", Rarity.RARE, 120, 0, 2, 0, new ResonanceBonus(0, 0, 1.5)));
        FACTORIES.put(ABYSS_HEART, () -> new Accessory(ABYSS_HEART, "Coração do Abismo",
                "Ainda bate. Ressoa com tudo o que você faz.", Rarity.LEGENDARY, 240, 2, 0, 20,
                new ResonanceBonus(3.0, 0.10, 0)));

        FACTORIES.put(PURITY_RING, () -> new Accessory(PURITY_RING, "Anel da Pureza",
                "Uma pedra branca que escurece quando a corrupção chega perto.", Rarity.RARE, 180, 0, 2, 10,
                ResonanceBonus.NONE, Map.of(Attribute.STATUS_RESIST, 0.15)));
        MIN_FLOOR.put(PURITY_RING, 6);
        FACTORIES.put(CRYSTAL_HEART, () -> new Accessory(CRYSTAL_HEART, "Coração de Cristal",
                "Bate fora de ritmo. Os golpes acompanham.", Rarity.EPIC, 300, 3, 0, 0, ResonanceBonus.NONE,
                Map.of(Attribute.CRIT_CHANCE, 0.08, Attribute.CRIT_DAMAGE, 0.25)));
        MIN_FLOOR.put(CRYSTAL_HEART, 10);

        heal(POTION_SMALL, "Poção de Cura Menor", "Um gole amargo e vermelho.", Rarity.COMMON, 25, 0xD83A3A, 25, 0);
        heal(POTION_GREATER, "Poção de Cura Maior", "Espessa, quente e com gosto de canela.",
                Rarity.UNCOMMON, 55, 0xE8505A, 60, 0);
        heal(ELIXIR_VITAL, "Elixir Vital", "Rosa-brilhante. O Luke jura que é a receita da avó dele.",
                Rarity.RARE, 85, 0xFF7AA8, 0, 0.5);
        buff(POTION_FURY, "Poção de Fúria", "Ferve dentro do frasco. E dentro de você.",
                Rarity.COMMON, 45, 0xE8612C, BuffType.FURY, 20);
        buff(POTION_FORTITUDE, "Poção de Fortaleza", "Pesada como chumbo; a pele endurece como pedra.",
                Rarity.COMMON, 45, 0x9AA8B8, BuffType.FORTITUDE, 25);
        buff(POTION_AGILITY, "Poção de Agilidade", "Verde e efervescente. Os pés ficam leves.",
                Rarity.COMMON, 40, 0x5CD66C, BuffType.AGILITY, 20);
        buff(POTION_REFLEX, "Poção de Reflexo", "Azul-elétrica. O mundo parece mais lento.",
                Rarity.UNCOMMON, 55, 0x4AA8FF, BuffType.REFLEX, 20);
        buff(POTION_REGENERATION, "Poção de Regeneração", "As feridas fecham enquanto você anda.",
                Rarity.UNCOMMON, 60, 0x7FE3A6, BuffType.REGENERATION, 10);
        buff(ELIXIR_RESONANCE, "Elixir de Ressonância", "Violeta e cintilante. Faz as frequências ecoarem.",
                Rarity.RARE, 90, 0xA65CFF, BuffType.RESONANCE, 30);
        buff(ELIXIR_ABYSS, "Elixir do Abismo", "Negro como a masmorra. Força em troca de proteção.",
                Rarity.RARE, 100, 0x4A2470, BuffType.ABYSS, 20);
        heal(POTION_MEDIUM, "Poção de Cura Média", "Morna, com cheiro de ferro.", Rarity.UNCOMMON, 40, 0xC43434, 50, 0);
        heal(POTION_LARGE, "Poção de Cura Grande", "Brilha no escuro como uma brasa.",
                Rarity.RARE, 65, 0xFF7A3A, 75, 0);
        buff(POTION_PURITY, "Poção de Purificação", "Clara como água de nascente. Os cristais recuam do seu sangue.",
                Rarity.UNCOMMON, 60, 0xBFF4FF, BuffType.PURITY, 20);
        MIN_FLOOR.put(POTION_PURITY, 6);
        buff(POTION_RESISTANCE, "Poção de Resistência", "Amarga como raiz. O corpo aguenta o que a masmorra joga nele.",
                Rarity.UNCOMMON, 55, 0xC9A25A, BuffType.RESISTANCE, 30);
        buff(POTION_IMPULSE, "Poção de Impulso", "Faísca na língua. Cada esquiva vira um salto para o próximo golpe.",
                Rarity.UNCOMMON, 60, 0x6CE3E8, BuffType.IMPULSE, 20);
        buff(POTION_STABILITY, "Poção de Estabilidade", "Densa e fria. Os braços não tremem diante do impacto.",
                Rarity.UNCOMMON, 60, 0x8C9CC8, BuffType.STABILITY, 25);
        buff(POTION_POSTURE, "Poção de Postura", "Cheira a ferro quente. Os golpes pesam mais do que parecem.",
                Rarity.RARE, 75, 0xD8B040, BuffType.POSTURE, 20);
        buff(POTION_CONDUCTION, "Poção de Condução", "Formiga nos dedos. O metal responde ao seu toque.",
                Rarity.RARE, 80, 0x4CC8A8, BuffType.CONDUCTION, 25);
        MIN_FLOOR.put(POTION_CONDUCTION, 21);
    }

    private static void arsenal(String id, String name, String description, Rarity rarity, int price, int attack,
                                WeaponCategory category, double cooldown, int reach, WeaponEffect effect,
                                int minFloor) {
        weapon(id, name, description, rarity, price, attack, category, cooldown, reach, effect);
        if (minFloor > 1) {
            MIN_FLOOR.put(id, minFloor);
        }
    }

    private static void foundryWeapon(String id, String name, String description, Rarity rarity, int price,
                                      int attack, WeaponCategory category, double cooldown, int reach,
                                      WeaponEffect effect) {
        weapon(id, name, description, rarity, price, attack, category, cooldown, reach, effect);
        MIN_FLOOR.put(id, 21);
    }

    private static void cavernWeapon(String id, String name, String description, Rarity rarity, int price,
                                     int attack, WeaponCategory category, double cooldown, int reach, int minFloor) {
        weapon(id, name, description, rarity, price, attack, category, cooldown, reach, WeaponEffect.NONE);
        MIN_FLOOR.put(id, minFloor);
    }

    private static void weapon(String id, String name, String description, Rarity rarity, int price, int attack,
                               WeaponCategory category, double cooldown, int reach, WeaponEffect effect) {
        FACTORIES.put(id, () -> new Weapon(id, name, description, rarity, price, attack, category, cooldown, reach,
                effect));
    }

    private static void heal(String id, String name, String description, Rarity rarity, int price, int tint,
                             int amount, double fraction) {
        FACTORIES.put(id, () -> new Potion(id, name, description, rarity, price, tint, amount, fraction));
    }

    private static void buff(String id, String name, String description, Rarity rarity, int price, int tint,
                             BuffType type, double seconds) {
        FACTORIES.put(id, () -> new BuffPotion(id, name, description, rarity, price, tint, type, seconds));
    }

    private ItemCatalog() {
    }

    /** Cria uma instância do item pelo identificador. */
    public static Item create(String id) {
        Supplier<Item> factory = FACTORIES.get(id);
        if (factory == null) {
            throw new IllegalArgumentException("Item desconhecido: " + id);
        }
        return factory.get();
    }

    public static Equipment equipment(String id) {
        Item item = create(id);
        if (!(item instanceof Equipment equipment)) {
            throw new IllegalArgumentException("Não é equipamento: " + id);
        }
        return equipment;
    }

    public static Potion potion(String id) {
        Item item = create(id);
        if (!(item instanceof Potion potion)) {
            throw new IllegalArgumentException("Não é poção: " + id);
        }
        return potion;
    }

    public static List<String> ids() {
        return Collections.unmodifiableList(new ArrayList<>(FACTORIES.keySet()));
    }

    public static Weapon weapon(String id) {
        Item item = create(id);
        if (!(item instanceof Weapon weapon)) {
            throw new IllegalArgumentException("Não é arma: " + id);
        }
        return weapon;
    }

    /** Verdadeiro se o item existe só nas lojas (fora dos sorteios de baús e inimigos). */
    public static boolean isShopExclusive(String id) {
        return SHOP_EXCLUSIVE.contains(id);
    }

    /** Equipamentos de uma raridade que podem sair de baús e inimigos (sem os exclusivos das lojas). */
    public static List<String> equipmentIds(Rarity rarity) {
        return equipmentIds(rarity, Integer.MAX_VALUE);
    }

    /** Equipamentos da raridade liberados no andar (os das Cavernas só a partir do andar mínimo de cada um). */
    public static List<String> equipmentIds(Rarity rarity, int floor) {
        List<String> out = new ArrayList<>();
        for (String id : FACTORIES.keySet()) {
            Item item = create(id);
            if (item instanceof Equipment && item.getRarity() == rarity && !SHOP_EXCLUSIVE.contains(id)
                    && minFloor(id) <= floor && !legacyLocked.contains(id)) {
                out.add(id);
            }
        }
        return out;
    }

    /** Define os itens bloqueados pelo Legado do Zero para a expedição que começa ou é carregada. */
    public static void setLegacyLocked(Set<String> ids) {
        legacyLocked = ids == null ? Set.of() : Set.copyOf(ids);
    }

    public static boolean isLegacyLocked(String id) {
        return legacyLocked.contains(id);
    }

    public static Set<String> getLegacyLocked() {
        return legacyLocked;
    }

    /** Andar mínimo em que o item aparece (1 para os itens das Criptas). */
    public static int minFloor(String id) {
        return MIN_FLOOR.getOrDefault(id, 1);
    }

    /** Equipamento inicial: espada enferrujada e roupa de aventureiro equipadas, e uma Poção de Cura Menor. */
    public static void giveStartingKit(Inventory inventory) {
        inventory.clear();
        inventory.forceEquip(equipment(RUSTY_SWORD));
        inventory.forceEquip(equipment(ADVENTURER_CLOTHES));
        inventory.add(create(POTION_SMALL));
    }
}
