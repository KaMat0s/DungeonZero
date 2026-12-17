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
    public static final int FLOORS = 5;

    private static final StockRule SMALL_HEAL = new StockRule(POTION_SMALL, 4, 6);

    /** Andares 1 a 5: armas comuns → comuns e incomuns → incomuns e raras → raras e lendária possível → alto nível. */
    private static final FloorStock[] CHLOE = {
            FloorStock.of(List.of(StockRule.single(IRON_DAGGER), StockRule.single(IRON_SWORD))),
            new FloorStock(List.of(StockRule.single(IRON_SWORD)),
                    singles(IRON_DAGGER, CRIMSON_SABER, WAR_AXE, GUARDIAN_SPEAR), 3),
            new FloorStock(List.of(),
                    singles(CRIMSON_SABER, WAR_AXE, GUARDIAN_SPEAR, TITANIC_HAMMER, TWIN_FANGS, SPECTRAL_SCYTHE), 4),
            new FloorStock(singles(TITANIC_HAMMER, TWIN_FANGS, SPECTRAL_SCYTHE),
                    singles(ABYSS_BLADE, CRIMSON_SABER, GUARDIAN_SPEAR), 1),
            new FloorStock(singles(RESONANCE_SWORD, ABYSS_BLADE),
                    singles(WAR_AXE, TITANIC_HAMMER, TWIN_FANGS, SPECTRAL_SCYTHE), 2)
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
     * Regras de estoque do mercador no andar (1 a 5; andares fora do intervalo usam o mais próximo).
     * A Chrys não vende itens convencionais: o estoque dela é vazio aqui.
     */
    public static FloorStock stockFor(MerchantId merchant, int floor) {
        int index = Math.max(1, Math.min(FLOORS, floor)) - 1;
        return switch (merchant) {
            case CHLOE -> CHLOE[index];
            case LUKE -> LUKE[index];
            case CHRYS -> FloorStock.of(List.of());
        };
    }

    private static List<StockRule> singles(String... ids) {
        return java.util.Arrays.stream(ids).map(StockRule::single).toList();
    }

    private static List<StockRule> ranged(int min, int max, String... ids) {
        return java.util.Arrays.stream(ids).map(id -> new StockRule(id, min, max)).toList();
    }
}
