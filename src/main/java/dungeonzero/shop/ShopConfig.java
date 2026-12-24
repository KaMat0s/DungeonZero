package dungeonzero.shop;

import dungeonzero.items.ItemCatalog;

import java.util.List;

import static dungeonzero.items.ItemCatalog.*;

/**
 * Parâmetros centralizados do comércio: taxa de revenda e estoque progressivo por andar da Chloe e do Luke.
 * Os preços base ficam no {@link ItemCatalog}; o catálogo da Chrys fica na configuração da Tecelagem.
 */
public final class ShopConfig {

    /** Fração do preço base paga pelos mercadores na revenda de itens convencionais. */
    public static final double RESALE_RATE = 0.40;
    /** Maior quantidade de uma compra única (a interface do Luke limita a este valor). */
    public static final int MAX_PURCHASE_QUANTITY = 5;
    /** Andares das Criptas (tabelas detalhadas por andar). */
    public static final int FLOORS = 5;
    /** Último andar com estoque próprio (Cavernas e Fundição: faixas de andares). */
    public static final int MAX_FLOOR = 30;
    /** Primeiro andar da Fundição (estoque próprio, faixas 21–25 e 26–30). */
    public static final int FOUNDRY_FLOOR = 21;

    private static final StockRule SMALL_HEAL = new StockRule(POTION_SMALL, 4, 6);

    /** Andares 1 a 5: armas comuns → comuns e incomuns → incomuns e raras → raras e lendária possível → alto nível. */
    private static final FloorStock[] CHLOE = {
            new FloorStock(List.of(StockRule.single(IRON_DAGGER), StockRule.single(IRON_SWORD)),
                    singles(WATCH_SPEAR, SENTINEL_SWORD, OATH_RAPIER), 1),
            new FloorStock(List.of(StockRule.single(IRON_SWORD)),
                    singles(IRON_DAGGER, CRIMSON_SABER, WAR_AXE, GUARDIAN_SPEAR, SENTINEL_SWORD, OATH_RAPIER,
                            SILENT_DAGGERS, WATCH_SPEAR, HUNTER_CROSSBOW), 3),
            new FloorStock(singles(SEPULCHRAL_AXE),
                    singles(CRIMSON_SABER, WAR_AXE, GUARDIAN_SPEAR, IRON_GREATSWORD, TITANIC_HAMMER, TWIN_FANGS,
                            SPECTRAL_SCYTHE, SILENT_DAGGERS, CRYPT_FLAIL, OATH_RAPIER, HUNTER_CROSSBOW), 4),
            new FloorStock(singles(TITANIC_HAMMER, TWIN_FANGS, SPECTRAL_SCYTHE),
                    singles(ABYSS_BLADE, CRIMSON_SABER, GUARDIAN_SPEAR, CRYPT_FLAIL, SEPULCHRAL_AXE, HUNTER_CROSSBOW), 2),
            new FloorStock(singles(RESONANCE_SWORD, ABYSS_BLADE),
                    singles(WAR_AXE, IRON_GREATSWORD, TITANIC_HAMMER, TWIN_FANGS, SPECTRAL_SCYTHE, CRYPT_FLAIL,
                            SENTINEL_SWORD, OATH_RAPIER), 3)
    };

    /**
     * Cavernas (andares 6 a 20), por faixa: 6–8, 9–12, 13–16, 17–20. Cada faixa garante uma arma da faixa nova e
     * sorteia o resto entre as anteriores, para que trocar de arma continue valendo a pena.
     */
    private static final FloorStock[] CHLOE_CAVERNS = {
            new FloorStock(singles(CRYSTAL_SABER),
                    singles(SPORE_AXE, IRON_GREATSWORD, TITANIC_HAMMER, TWIN_FANGS, SPECTRAL_SCYTHE,
                            SHARED_CRYSTAL_BLADE, SHARD_DAGGER, HUNTER_CROSSBOW), 2),
            new FloorStock(singles(CRYSTAL_LANCE),
                    singles(VOID_FANGS, SPORE_AXE, CRYSTAL_SABER, ABYSS_BLADE, VOID_CROSSBOW, DESECRATED_HALBERD,
                            CORRUPTION_CLAWS, SHARED_CRYSTAL_BLADE, SHARD_DAGGER), 3),
            new FloorStock(singles(DESECRATED_GREATSWORD, VOID_FANGS),
                    singles(CRYSTAL_LANCE, ABYSS_BLADE, RESONANCE_SWORD, ABYSS_CRYSTAL_SCYTHE, OBSIDIAN_HAMMER,
                            SPORE_GREATSWORD, VOID_CROSSBOW, SHARD_DAGGER), 2),
            new FloorStock(singles(CORE_HAMMER, DESECRATED_GREATSWORD),
                    singles(VOID_FANGS, CRYSTAL_LANCE, RESONANCE_SWORD, ABYSS_CRYSTAL_SCYTHE, OBSIDIAN_HAMMER,
                            SPORE_GREATSWORD), 3)
    };

    /** Cavernas: mais curas grandes e elixires; a variedade de atributos continua no sorteio. */
    private static final FloorStock[] LUKE_CAVERNS = {
            new FloorStock(List.of(new StockRule(POTION_GREATER, 3, 5), new StockRule(POTION_LARGE, 1, 2),
                    new StockRule(ELIXIR_VITAL, 1, 2), new StockRule(POTION_PURITY, 2, 3)),
                    ranged(2, 3, POTION_FURY, POTION_FORTITUDE, POTION_AGILITY, POTION_REFLEX, POTION_REGENERATION,
                            ELIXIR_RESONANCE, POTION_RESISTANCE, POTION_IMPULSE, POTION_STABILITY, POTION_POSTURE), 4),
            new FloorStock(List.of(new StockRule(POTION_GREATER, 3, 5), new StockRule(POTION_LARGE, 2, 3),
                    new StockRule(ELIXIR_VITAL, 1, 2), new StockRule(ELIXIR_RESONANCE, 1, 2),
                    new StockRule(POTION_PURITY, 2, 3)),
                    ranged(2, 3, POTION_FURY, POTION_FORTITUDE, POTION_AGILITY, POTION_REFLEX, POTION_REGENERATION,
                            ELIXIR_ABYSS, POTION_RESISTANCE, POTION_IMPULSE, POTION_STABILITY, POTION_POSTURE), 4),
            new FloorStock(List.of(new StockRule(POTION_GREATER, 4, 5), new StockRule(POTION_LARGE, 2, 4),
                    new StockRule(ELIXIR_VITAL, 2, 3), new StockRule(ELIXIR_RESONANCE, 1, 2),
                    new StockRule(POTION_PURITY, 2, 4)),
                    ranged(2, 3, POTION_FURY, POTION_FORTITUDE, POTION_AGILITY, POTION_REFLEX, POTION_REGENERATION,
                            ELIXIR_ABYSS, POTION_RESISTANCE, POTION_IMPULSE, POTION_STABILITY, POTION_POSTURE), 5),
            new FloorStock(List.of(new StockRule(POTION_GREATER, 4, 5), new StockRule(POTION_LARGE, 3, 5),
                    new StockRule(ELIXIR_VITAL, 2, 3), new StockRule(ELIXIR_RESONANCE, 2, 3),
                    new StockRule(ELIXIR_ABYSS, 1, 2), new StockRule(POTION_PURITY, 3, 4)),
                    ranged(2, 4, POTION_FURY, POTION_FORTITUDE, POTION_AGILITY, POTION_REFLEX, POTION_REGENERATION), 4)
    };

    /**
     * Ateliê da Chrys: acessórios (defensivos, ofensivos, de ressonância) e, nas Cavernas, resistência à corrupção
     * (Anel da Pureza sempre à venda) e o Coração de Cristal a partir da faixa 13–16.
     */
    private static final FloorStock[] CHRYS = {
            FloorStock.of(singles(BONE_CHARM)),
            FloorStock.of(singles(BONE_CHARM, VIGIL_RING)),
            new FloorStock(singles(VIGIL_RING), singles(CRIMSON_AMULET, GLACIAL_TALISMAN, BONE_CHARM), 2),
            new FloorStock(List.of(), singles(VIGIL_RING, CRIMSON_AMULET, GLACIAL_TALISMAN), 3),
            new FloorStock(singles(ABYSS_HEART), singles(VIGIL_RING, CRIMSON_AMULET, GLACIAL_TALISMAN), 2)
    };
    private static final FloorStock[] CHRYS_CAVERNS = {
            new FloorStock(singles(PURITY_RING), singles(VIGIL_RING, CRIMSON_AMULET, GLACIAL_TALISMAN), 2),
            new FloorStock(singles(PURITY_RING), singles(ABYSS_HEART, CRIMSON_AMULET, GLACIAL_TALISMAN), 2),
            new FloorStock(singles(PURITY_RING, CRYSTAL_HEART), singles(ABYSS_HEART, CRIMSON_AMULET, GLACIAL_TALISMAN),
                    1),
            new FloorStock(singles(PURITY_RING, CRYSTAL_HEART, ABYSS_HEART), singles(CRIMSON_AMULET, GLACIAL_TALISMAN),
                    1)
    };

    /**
     * Fundição (21–30), por faixa: 21–25 e 26–30. A Chloe garante uma arma da Fundição por faixa (malho, lâminas ou
     * lança); o Luke vende curas grandes, purificação e elixires em quantidade; a Chrys garante o acessório da
     * Fundição da faixa (Grevas de Pistão, depois o Amuleto do Relé) e a Armadura de Escória entra no sorteio.
     */
    private static final FloorStock[] CHLOE_FOUNDRY = {
            new FloorStock(singles(COPPER_LANCE),
                    singles(PRESS_MAUL, RELAY_BLADES, CORE_HAMMER, DESECRATED_GREATSWORD, VOID_FANGS, CONDUCTIVE_SWORD,
                            PRESSURE_GAUNTLETS, SLAG_FLAIL, MERCURY_RAPIER, OVERLOAD_HALBERD, BRONZE_CROSSBOW,
                            COPPER_STILETTO), 4),
            new FloorStock(singles(PRESS_MAUL, RELAY_BLADES),
                    singles(COPPER_LANCE, CORE_HAMMER, RESONANCE_SWORD, ABYSS_BLADE, VARKOS_HAMMER, CONDUCTIVE_SWORD,
                            PRESSURE_GAUNTLETS, SLAG_FLAIL, MERCURY_RAPIER, OVERLOAD_HALBERD, BRONZE_CROSSBOW,
                            COPPER_STILETTO), 4)
    };
    private static final FloorStock[] LUKE_FOUNDRY = {
            new FloorStock(List.of(new StockRule(POTION_GREATER, 4, 5), new StockRule(POTION_LARGE, 3, 5),
                    new StockRule(ELIXIR_VITAL, 2, 3), new StockRule(ELIXIR_RESONANCE, 2, 3),
                    new StockRule(POTION_PURITY, 1, 2)),
                    ranged(2, 4, POTION_FURY, POTION_FORTITUDE, POTION_AGILITY, POTION_REFLEX, POTION_REGENERATION,
                            ELIXIR_ABYSS, POTION_RESISTANCE, POTION_IMPULSE, POTION_STABILITY, POTION_POSTURE,
                            POTION_CONDUCTION), 5),
            new FloorStock(List.of(new StockRule(POTION_GREATER, 4, 5), new StockRule(POTION_LARGE, 4, 5),
                    new StockRule(ELIXIR_VITAL, 2, 4), new StockRule(ELIXIR_RESONANCE, 2, 3),
                    new StockRule(ELIXIR_ABYSS, 1, 2), new StockRule(POTION_PURITY, 1, 2),
                    new StockRule(POTION_CONDUCTION, 1, 2)),
                    ranged(2, 4, POTION_FURY, POTION_FORTITUDE, POTION_AGILITY, POTION_REFLEX, POTION_REGENERATION,
                            POTION_RESISTANCE, POTION_IMPULSE, POTION_STABILITY, POTION_POSTURE), 5)
    };
    private static final FloorStock[] CHRYS_FOUNDRY = {
            new FloorStock(singles(PISTON_GREAVES), singles(SLAG_ARMOR, CRYSTAL_HEART, ABYSS_HEART, PURITY_RING), 2),
            new FloorStock(singles(RELAY_AMULET, PISTON_GREAVES), singles(SLAG_ARMOR, CRYSTAL_HEART, ABYSS_HEART), 2)
    };

    /** Andares 1 a 5: cura e atributos básicos → atributos → avançadas → elixires especiais → preparação para o chefe. */
    private static final FloorStock[] LUKE = {
            FloorStock.of(List.of(SMALL_HEAL, new StockRule(POTION_FURY, 2, 3),
                    new StockRule(POTION_FORTITUDE, 2, 3), new StockRule(POTION_AGILITY, 2, 3))),
            new FloorStock(List.of(SMALL_HEAL, new StockRule(POTION_GREATER, 2, 3), new StockRule(POTION_REFLEX, 2, 3)),
                    ranged(2, 3, POTION_FURY, POTION_FORTITUDE, POTION_AGILITY), 2),
            new FloorStock(List.of(SMALL_HEAL, new StockRule(POTION_GREATER, 3, 4),
                    new StockRule(POTION_REGENERATION, 2, 3), new StockRule(ELIXIR_VITAL, 1, 2)),
                    ranged(2, 3, POTION_FURY, POTION_FORTITUDE, POTION_AGILITY, POTION_REFLEX, POTION_IMPULSE,
                            POTION_STABILITY), 3),
            new FloorStock(List.of(new StockRule(POTION_SMALL, 3, 5), new StockRule(POTION_GREATER, 3, 4),
                    new StockRule(ELIXIR_VITAL, 1, 2), new StockRule(ELIXIR_RESONANCE, 1, 2)),
                    ranged(2, 3, POTION_FURY, POTION_FORTITUDE, POTION_AGILITY, POTION_REFLEX, POTION_REGENERATION,
                            POTION_IMPULSE, POTION_STABILITY, POTION_POSTURE), 4),
            new FloorStock(List.of(new StockRule(POTION_SMALL, 3, 5), new StockRule(POTION_GREATER, 3, 5),
                    new StockRule(ELIXIR_VITAL, 2, 3), new StockRule(ELIXIR_RESONANCE, 1, 2),
                    new StockRule(ELIXIR_ABYSS, 1, 2)),
                    ranged(2, 3, POTION_FURY, POTION_FORTITUDE, POTION_AGILITY, POTION_REFLEX, POTION_REGENERATION,
                            POTION_IMPULSE, POTION_STABILITY, POTION_POSTURE, POTION_RESISTANCE), 4)
    };

    private ShopConfig() {
    }

    /**
     * Regras de estoque do mercador no andar (1 a 30; fora do intervalo vale o mais próximo).
     * A Chrys vende acessórios (as modificações de Ressonância ficam na configuração da Tecelagem).
     */
    public static FloorStock stockFor(MerchantId merchant, int floor) {
        int f = Math.max(1, Math.min(MAX_FLOOR, floor));
        if (f <= FLOORS) {
            return switch (merchant) {
                case CHLOE -> CHLOE[f - 1];
                case LUKE -> LUKE[f - 1];
                case CHRYS -> CHRYS[f - 1];
            };
        }
        if (f >= FOUNDRY_FLOOR) {
            int band = f <= 25 ? 0 : 1;
            return switch (merchant) {
                case CHLOE -> CHLOE_FOUNDRY[band];
                case LUKE -> LUKE_FOUNDRY[band];
                case CHRYS -> CHRYS_FOUNDRY[band];
            };
        }
        int band = cavernBand(f);
        return switch (merchant) {
            case CHLOE -> CHLOE_CAVERNS[band];
            case LUKE -> LUKE_CAVERNS[band];
            case CHRYS -> CHRYS_CAVERNS[band];
        };
    }

    /** Faixa das Cavernas: 0 (6–8), 1 (9–12), 2 (13–16), 3 (17–20). */
    static int cavernBand(int floor) {
        return floor <= 8 ? 0 : floor <= 12 ? 1 : floor <= 16 ? 2 : 3;
    }

    // ---------- Forja da Chloe ----------

    /** Nível máximo de aprimoramento liberado no andar: 2 nas Criptas, depois 3, 4 e 5. */
    public static int maxUpgradeLevel(int floor) {
        return floor <= 5 ? 2 : floor <= 10 ? 3 : floor <= 15 ? 4 : 5;
    }

    /** Preço do próximo nível de aprimoramento (sobe a cada nível e com o valor da arma). */
    public static int upgradePrice(int basePrice, int currentLevel) {
        return (int) Math.round((40 + basePrice * 0.35) * (currentLevel + 1));
    }

    private static List<StockRule> singles(String... ids) {
        return java.util.Arrays.stream(ids).map(StockRule::single).toList();
    }

    private static List<StockRule> ranged(int min, int max, String... ids) {
        return java.util.Arrays.stream(ids).map(id -> new StockRule(id, min, max)).toList();
    }
}
