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
    /** Último andar com estoque próprio (Cavernas: faixas de andares). */
    public static final int MAX_FLOOR = 20;

    private static final StockRule SMALL_HEAL = new StockRule(POTION_SMALL, 4, 6);

    /** Andares 1 a 5: armas comuns → comuns e incomuns → incomuns e raras → raras e lendária possível → alto nível. */
    private static final FloorStock[] CHLOE = {
            FloorStock.of(List.of(StockRule.single(IRON_DAGGER), StockRule.single(IRON_SWORD))),
            new FloorStock(List.of(StockRule.single(IRON_SWORD)),
                    singles(IRON_DAGGER, CRIMSON_SABER, WAR_AXE, GUARDIAN_SPEAR), 3),
            new FloorStock(List.of(),
                    singles(CRIMSON_SABER, WAR_AXE, GUARDIAN_SPEAR, IRON_GREATSWORD, TITANIC_HAMMER, TWIN_FANGS,
                            SPECTRAL_SCYTHE), 4),
            new FloorStock(singles(TITANIC_HAMMER, TWIN_FANGS, SPECTRAL_SCYTHE),
                    singles(ABYSS_BLADE, CRIMSON_SABER, GUARDIAN_SPEAR), 1),
            new FloorStock(singles(RESONANCE_SWORD, ABYSS_BLADE),
                    singles(WAR_AXE, IRON_GREATSWORD, TITANIC_HAMMER, TWIN_FANGS, SPECTRAL_SCYTHE), 2)
    };

    /**
     * Cavernas (andares 6 a 20), por faixa: 6–8, 9–12, 13–16, 17–20. Cada faixa garante uma arma da faixa nova e
     * sorteia o resto entre as anteriores, para que trocar de arma continue valendo a pena.
     */
    private static final FloorStock[] CHLOE_CAVERNS = {
            new FloorStock(singles(CRYSTAL_SABER),
                    singles(SPORE_AXE, IRON_GREATSWORD, TITANIC_HAMMER, TWIN_FANGS, SPECTRAL_SCYTHE), 2),
            new FloorStock(singles(CRYSTAL_LANCE),
                    singles(VOID_FANGS, SPORE_AXE, CRYSTAL_SABER, ABYSS_BLADE), 2),
            new FloorStock(singles(DESECRATED_GREATSWORD, VOID_FANGS),
                    singles(CRYSTAL_LANCE, ABYSS_BLADE, RESONANCE_SWORD), 1),
            new FloorStock(singles(CORE_HAMMER, DESECRATED_GREATSWORD),
                    singles(VOID_FANGS, CRYSTAL_LANCE, RESONANCE_SWORD), 2)
    };

    /** Cavernas: mais curas grandes e elixires; a variedade de atributos continua no sorteio. */
    private static final FloorStock[] LUKE_CAVERNS = {
            new FloorStock(List.of(new StockRule(POTION_GREATER, 3, 5), new StockRule(POTION_LARGE, 1, 2),
                    new StockRule(ELIXIR_VITAL, 1, 2), new StockRule(POTION_PURITY, 2, 3)),
                    ranged(2, 3, POTION_FURY, POTION_FORTITUDE, POTION_AGILITY, POTION_REFLEX, POTION_REGENERATION,
                            ELIXIR_RESONANCE), 3),
            new FloorStock(List.of(new StockRule(POTION_GREATER, 3, 5), new StockRule(POTION_LARGE, 2, 3),
                    new StockRule(ELIXIR_VITAL, 1, 2), new StockRule(ELIXIR_RESONANCE, 1, 2),
                    new StockRule(POTION_PURITY, 2, 3)),
                    ranged(2, 3, POTION_FURY, POTION_FORTITUDE, POTION_AGILITY, POTION_REFLEX, POTION_REGENERATION,
                            ELIXIR_ABYSS), 3),
            new FloorStock(List.of(new StockRule(POTION_GREATER, 4, 5), new StockRule(POTION_LARGE, 2, 4),
                    new StockRule(ELIXIR_VITAL, 2, 3), new StockRule(ELIXIR_RESONANCE, 1, 2),
                    new StockRule(POTION_PURITY, 2, 4)),
                    ranged(2, 3, POTION_FURY, POTION_FORTITUDE, POTION_AGILITY, POTION_REFLEX, POTION_REGENERATION,
                            ELIXIR_ABYSS), 4),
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

    /** Andares 1 a 5: cura e atributos básicos → atributos → avançadas → elixires especiais → preparação para o chefe. */
    private static final FloorStock[] LUKE = {
            FloorStock.of(List.of(SMALL_HEAL, new StockRule(POTION_FURY, 2, 3),
                    new StockRule(POTION_FORTITUDE, 2, 3), new StockRule(POTION_AGILITY, 2, 3))),
            new FloorStock(List.of(SMALL_HEAL, new StockRule(POTION_GREATER, 2, 3), new StockRule(POTION_REFLEX, 2, 3)),
                    ranged(2, 3, POTION_FURY, POTION_FORTITUDE, POTION_AGILITY), 2),
            new FloorStock(List.of(SMALL_HEAL, new StockRule(POTION_GREATER, 3, 4),
                    new StockRule(POTION_REGENERATION, 2, 3), new StockRule(ELIXIR_VITAL, 1, 2)),
                    ranged(2, 3, POTION_FURY, POTION_FORTITUDE, POTION_AGILITY, POTION_REFLEX), 2),
            new FloorStock(List.of(new StockRule(POTION_SMALL, 3, 5), new StockRule(POTION_GREATER, 3, 4),
                    new StockRule(ELIXIR_VITAL, 1, 2), new StockRule(ELIXIR_RESONANCE, 1, 2)),
                    ranged(2, 3, POTION_FURY, POTION_FORTITUDE, POTION_AGILITY, POTION_REFLEX, POTION_REGENERATION), 3),
            new FloorStock(List.of(new StockRule(POTION_SMALL, 3, 5), new StockRule(POTION_GREATER, 3, 5),
                    new StockRule(ELIXIR_VITAL, 2, 3), new StockRule(ELIXIR_RESONANCE, 1, 2),
                    new StockRule(ELIXIR_ABYSS, 1, 2)),
                    ranged(2, 3, POTION_FURY, POTION_FORTITUDE, POTION_AGILITY, POTION_REFLEX, POTION_REGENERATION), 3)
    };

    private ShopConfig() {
    }

    /**
     * Regras de estoque do mercador no andar (1 a 20; fora do intervalo vale o mais próximo).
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
