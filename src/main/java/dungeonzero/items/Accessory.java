package dungeonzero.items;

/** Acessório: atributos menores e um bônus ligado à Ressonância. */
public class Accessory extends Equipment {

    private final ResonanceBonus resonanceBonus;

    public Accessory(String id, String name, String description, Rarity rarity, int basePrice, int attackBonus,
                     int defenseBonus, int maxHpBonus, ResonanceBonus resonanceBonus) {
        super(id, name, description, rarity, basePrice, attackBonus, defenseBonus, maxHpBonus);
        this.resonanceBonus = resonanceBonus == null ? ResonanceBonus.NONE : resonanceBonus;
    }

    @Override
    public ItemCategory getCategory() {
        return ItemCategory.ACCESSORY;
    }

    @Override
    public EquipmentSlot getSlot() {
        return EquipmentSlot.ACCESSORY;
    }

    @Override
    public ResonanceBonus getResonanceBonus() {
        return resonanceBonus;
    }
}
