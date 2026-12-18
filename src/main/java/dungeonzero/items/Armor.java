package dungeonzero.items;

/** Armadura: soma defesa e aplica os bônus e penalidades da sua classe (leve, média ou pesada). */
public class Armor extends Equipment {

    private final ArmorClass armorClass;

    public Armor(String id, String name, String description, Rarity rarity, int basePrice, int defenseBonus,
                 ArmorClass armorClass) {
        super(id, name, description, rarity, basePrice, 0, defenseBonus, 0);
        if (armorClass == null) {
            throw new IllegalArgumentException("Classe de armadura ausente");
        }
        this.armorClass = armorClass;
    }

    /** Armadura média (compatibilidade com itens sem classe definida). */
    public Armor(String id, String name, String description, Rarity rarity, int basePrice, int defenseBonus) {
        this(id, name, description, rarity, basePrice, defenseBonus, ArmorClass.MEDIUM);
    }

    public ArmorClass getArmorClass() {
        return armorClass;
    }

    @Override
    public double getAttributeBonus(Attribute attribute) {
        return armorClass.bonus(attribute);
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
