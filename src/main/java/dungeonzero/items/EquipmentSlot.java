package dungeonzero.items;

/** Espaços de equipamento: uma arma, uma armadura e um acessório. */
public enum EquipmentSlot {
    WEAPON("Arma"),
    ARMOR("Armadura"),
    ACCESSORY("Acessório");

    private final String displayName;

    EquipmentSlot(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
