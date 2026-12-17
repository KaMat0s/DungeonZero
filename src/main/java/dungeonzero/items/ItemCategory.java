package dungeonzero.items;

/** Categoria do item, que define a ação contextual no inventário. */
public enum ItemCategory {
    WEAPON("Arma"),
    ARMOR("Armadura"),
    ACCESSORY("Acessório"),
    POTION("Poção");

    private final String displayName;

    ItemCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
