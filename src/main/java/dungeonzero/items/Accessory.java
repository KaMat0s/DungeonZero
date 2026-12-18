package dungeonzero.items;

import java.util.EnumMap;
import java.util.Map;

/** Acessório: atributos menores e um bônus ligado à Ressonância. */
public class Accessory extends Equipment {

    private final ResonanceBonus resonanceBonus;
    private final Map<Attribute, Double> attributes;

    public Accessory(String id, String name, String description, Rarity rarity, int basePrice, int attackBonus,
                     int defenseBonus, int maxHpBonus, ResonanceBonus resonanceBonus) {
        this(id, name, description, rarity, basePrice, attackBonus, defenseBonus, maxHpBonus, resonanceBonus,
                Map.of());
    }

    /** Acessório que também muda outros atributos (crítico, resistência a efeitos...). */
    public Accessory(String id, String name, String description, Rarity rarity, int basePrice, int attackBonus,
                     int defenseBonus, int maxHpBonus, ResonanceBonus resonanceBonus,
                     Map<Attribute, Double> attributes) {
        super(id, name, description, rarity, basePrice, attackBonus, defenseBonus, maxHpBonus);
        this.resonanceBonus = resonanceBonus == null ? ResonanceBonus.NONE : resonanceBonus;
        this.attributes = attributes.isEmpty() ? Map.of() : new EnumMap<>(attributes);
    }

    @Override
    public double getAttributeBonus(Attribute attribute) {
        return attributes.getOrDefault(attribute, 0.0);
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
