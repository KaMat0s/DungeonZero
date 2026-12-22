package dungeonzero.core;

/** Modo da expedição: com checkpoints (padrão) ou clássica (morte permanente). Os dois salvam ao fechar o jogo. */
public enum ExpeditionMode {
    EXPEDITION("Expedição", true),
    CLASSIC("Expedição Clássica", false);

    private final String displayName;
    private final boolean checkpoints;

    ExpeditionMode(String displayName, boolean checkpoints) {
        this.displayName = displayName;
        this.checkpoints = checkpoints;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean usesCheckpoints() {
        return checkpoints;
    }

    /** Lê o modo gravado; ausente (salvos da 1.1.0) = Expedição. */
    public static ExpeditionMode parse(String value) {
        if (value == null) {
            return EXPEDITION;
        }
        try {
            return valueOf(value);
        } catch (IllegalArgumentException e) {
            return EXPEDITION;
        }
    }
}
