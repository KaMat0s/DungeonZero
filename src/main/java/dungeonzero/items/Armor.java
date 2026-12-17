package dungeonzero.items;

/** Armadura: soma defesa. */
public class Armor extends Equipment {

    public Armor(String id, String name, String description, Rarity rarity, int basePrice, int defenseBonus) {
        super(id, name, description, rarity, basePrice, 0, defenseBonus, 0);
    }

    @Override
    public ItemCategory getCategory() {
        return ItemCategory.ARMOR;
    }

    @Override
    public EquipmentSlot getSlot() {
        return EquipmentSlot.ARMOR;
    }
}
