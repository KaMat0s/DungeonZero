package dungeonzero.combat;

/**
 * Habilidades especiais formadas por duas frequências diferentes. A ordem não importa.
 */
public enum ResonanceCombination {
    CRIMSON_RUPTURE("Ruptura Carmesim", "RUPTURA CARMESIM PREPARADA",
            ResonanceType.RED, ResonanceType.BLUE, CombatAction.ATTACK),
    GLACIAL_VEIL("Véu Glacial", "VÉU GLACIAL PREPARADO",
            ResonanceType.BLUE, ResonanceType.GRAY, CombatAction.DODGE),
    TITANIC_COLLAPSE("Colapso Titânico", "COLAPSO TITÂNICO PREPARADO",
            ResonanceType.RED, ResonanceType.GRAY, CombatAction.ATTACK);

    private final String displayName;
    private final String preparedMessage;
    private final ResonanceType first;
    private final ResonanceType second;
    private final CombatAction trigger;

    ResonanceCombination(String displayName, String preparedMessage,
                         ResonanceType first, ResonanceType second, CombatAction trigger) {
        this.displayName = displayName;
        this.preparedMessage = preparedMessage;
        this.first = first;
        this.second = second;
        this.trigger = trigger;
    }

    /**
     * Combinação formada por duas frequências, em qualquer ordem.
     *
     * @return a combinação, ou null se as frequências forem iguais
     */
    public static ResonanceCombination of(ResonanceType a, ResonanceType b) {
        if (a == null || b == null || a == b) {
            return null;
        }
        for (ResonanceCombination c : values()) {
            if ((c.first == a && c.second == b) || (c.first == b && c.second == a)) {
                return c;
            }
        }
        throw new IllegalStateException("Combinação não mapeada: " + a + " + " + b);
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getPreparedMessage() {
        return preparedMessage;
    }

    public ResonanceType getFirst() {
        return first;
    }

    public ResonanceType getSecond() {
        return second;
    }

    public CombatAction getTrigger() {
        return trigger;
    }
}
