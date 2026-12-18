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

    /**
     * Bônus de um atributo além de ataque, defesa e vida (ex.: chance de crítico, velocidade de movimento).
     * Valores fracionários como no atributo (0,05 = 5%). Zero por padrão; armas, armaduras e acessórios que mudam
     * outros atributos sobrescrevem.
     */
    public double getAttributeBonus(Attribute attribute) {
        return 0;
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
        for (Attribute attribute : Attribute.values()) {
            double bonus = getAttributeBonus(attribute);
            if (bonus != 0) {
                lines.add(describeAttribute(attribute, bonus));
            }
        }
        lines.addAll(getResonanceBonus().describe());
        return lines;
    }

    /**
     * Linha de efeito que é uma desvantagem (penalidade de armadura pesada, por exemplo): a interface a pinta de
     * vermelho. Na recarga da esquiva, menos é melhor.
     */
    public static boolean isDrawbackLine(String line) {
        String dodge = Attribute.DODGE_RECOVERY.getDisplayName().toLowerCase(java.util.Locale.ROOT);
        boolean dodgeLine = line.endsWith(dodge);
        return dodgeLine ? line.startsWith("+") : line.startsWith("-");
    }

    /** Texto de um bônus de atributo ("+10 de velocidade de movimento", "-0,12 s de recarga da esquiva"). */
    static String describeAttribute(Attribute attribute, double bonus) {
        String sign = bonus > 0 ? "+" : "-";
        double v = Math.abs(bonus);
        String name = attribute.getDisplayName().toLowerCase(java.util.Locale.ROOT);
        if (attribute == Attribute.DODGE_RECOVERY) {
            return sign + String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.2f", v) + " s de " + name;
        }
        if (attribute.isFractional()) {
            return sign + Math.round(v * 100) + "% de " + name;
        }
        return sign + Math.round(v) + " de " + name;
    }
}
