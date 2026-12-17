package dungeonzero.ai.behavior;

/**
 * Tendências de estilo de jogo. O jogador pode apresentar várias ao mesmo tempo (pontuações independentes);
 * a dominante é usada como contexto do aprendizado.
 */
public enum PlayStyle {
    AGGRESSIVE("agressivo"),
    DEFENSIVE("defensivo"),
    EVASIVE("evasivo"),
    CAUTIOUS("cauteloso"),
    HEALING("dependente de cura"),
    BALANCED("equilibrado"),
    UNKNOWN("indefinido");

    private final String displayName;

    PlayStyle(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
