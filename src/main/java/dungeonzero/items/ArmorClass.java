package dungeonzero.items;

import java.util.EnumMap;
import java.util.Map;

/**
 * Classe de armadura: define o estilo de jogo, não só a defesa.
 * <ul>
 *   <li>Leve: mais velocidade e esquiva que recarrega mais rápido (mobilidade);</li>
 *   <li>Média: equilibrada, com resistência a efeitos;</li>
 *   <li>Pesada: bloqueio mais eficiente, porém mais lenta e com esquiva mais demorada.</li>
 * </ul>
 */
public enum ArmorClass {
    LIGHT("Leve", Map.of(Attribute.MOVE_SPEED, 10.0, Attribute.DODGE_RECOVERY, -0.12)),
    MEDIUM("Média", Map.of(Attribute.STATUS_RESIST, 0.05)),
    HEAVY("Pesada", Map.of(Attribute.BLOCK_EFFICIENCY, 0.08, Attribute.MOVE_SPEED, -12.0,
            Attribute.DODGE_RECOVERY, 0.15));

    private final String displayName;
    private final Map<Attribute, Double> bonuses;

    ArmorClass(String displayName, Map<Attribute, Double> bonuses) {
        this.displayName = displayName;
        this.bonuses = new EnumMap<>(bonuses);
    }

    public String getDisplayName() {
        return displayName;
    }

    /** Bônus (ou penalidade) da classe no atributo. */
    public double bonus(Attribute attribute) {
        return bonuses.getOrDefault(attribute, 0.0);
    }
}
