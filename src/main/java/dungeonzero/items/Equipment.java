package dungeonzero.items;

import java.util.ArrayList;
import java.util.List;

/** Item que ocupa um espaço de equipamento e altera os atributos reais do jogador. */
public abstract class Equipment extends Item {

    private final int attackBonus;
    private final int defenseBonus;
    private final int maxHpBonus;

    protected Equipment(String id, String name, String description, Rarity rarity, int basePrice,
                        int attackBonus, int defenseBonus, int maxHpBonus) {
        super(id, name, description, rarity, basePrice);
        if (attackBonus < 0 || defenseBonus < 0 || maxHpBonus < 0) {
            throw new IllegalArgumentException("Bônus negativo");
        }
        this.attackBonus = attackBonus;
        this.defenseBonus = defenseBonus;
        this.maxHpBonus = maxHpBonus;
    }

    public abstract EquipmentSlot getSlot();

    public int getAttackBonus() {
        return attackBonus;
    }

    public int getDefenseBonus() {
        return defenseBonus;
    }

    public int getMaxHpBonus() {
        return maxHpBonus;
    }

    /** Bônus aplicados à Ressonância (zero, exceto em acessórios). */
    public ResonanceBonus getResonanceBonus() {
        return ResonanceBonus.NONE;
    }

    @Override
    public List<String> getEffectLines() {
        List<String> lines = new ArrayList<>();
        if (attackBonus > 0 || getSlot() == EquipmentSlot.WEAPON) {
            lines.add("+" + attackBonus + " de ataque");
        }
        if (defenseBonus > 0 || getSlot() == EquipmentSlot.ARMOR) {
            lines.add("+" + defenseBonus + " de defesa");
        }
        if (maxHpBonus > 0) {
            lines.add("+" + maxHpBonus + " de vida máxima");
        }
        lines.addAll(getResonanceBonus().describe());
        return lines;
    }
}
