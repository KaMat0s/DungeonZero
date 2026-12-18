package dungeonzero.items;

/**
 * Raridade dos itens. Cada raridade tem um nível (1 a 5) usado como símbolo na interface
 * (losangos desenhados ao lado do nome), para que a raridade não dependa só da cor.
 */
public enum Rarity {
    COMMON("Comum", 1),
    UNCOMMON("Incomum", 2),
    RARE("Rara", 3),
    EPIC("Épica", 4),
    LEGENDARY("Lendária", 5);

    private final String displayName;
    private final int tier;

    Rarity(String displayName, int tier) {
        this.displayName = displayName;
        this.tier = tier;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** Nível da raridade: 1 (comum) a 5 (lendária). É o número de losangos do símbolo. */
    public int getTier() {
        return tier;
    }

    /** Símbolo textual (losangos), usado onde não há desenho (relatórios e testes). */
    public String getSymbol() {
        return "◆".repeat(tier);
    }
}
