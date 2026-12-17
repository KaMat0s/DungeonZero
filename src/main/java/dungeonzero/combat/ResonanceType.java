package dungeonzero.combat;

/**
 * As três frequências de Ressonância. Cada uma tem nome, mensagem de geração e chave de símbolo
 * próprio no HUD (a identificação não depende só da cor).
 */
public enum ResonanceType {
    RED("Fúria", "FÚRIA DESPERTADA", "symbol_red"),
    BLUE("Reflexo", "REFLEXO PERFEITO", "symbol_blue"),
    GRAY("Fortaleza", "FORTALEZA ATIVADA", "symbol_gray");

    private final String displayName;
    private final String awakenMessage;
    private final String symbolKey;

    ResonanceType(String displayName, String awakenMessage, String symbolKey) {
        this.displayName = displayName;
        this.awakenMessage = awakenMessage;
        this.symbolKey = symbolKey;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getAwakenMessage() {
        return awakenMessage;
    }

    public String getSymbolKey() {
        return symbolKey;
    }
}
