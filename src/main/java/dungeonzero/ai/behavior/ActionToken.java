package dungeonzero.ai.behavior;

/**
 * Ações do jogador usadas na detecção de padrões.
 */
public enum ActionToken {
    ATTACK("ataque"),
    DODGE_UP("esquiva para cima"),
    DODGE_DOWN("esquiva para baixo"),
    DODGE_LEFT("esquiva para a esquerda"),
    DODGE_RIGHT("esquiva para a direita"),
    BLOCK("bloqueio"),
    APPROACH("aproximação"),
    RETREAT("recuo"),
    SPECIAL("habilidade");

    private final String displayName;

    ActionToken(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isDodge() {
        return this == DODGE_UP || this == DODGE_DOWN || this == DODGE_LEFT || this == DODGE_RIGHT;
    }

    /** Token de esquiva pela direção dominante do vetor. */
    public static ActionToken dodgeFor(double dx, double dy) {
        if (Math.abs(dx) >= Math.abs(dy)) {
            return dx < 0 ? DODGE_LEFT : DODGE_RIGHT;
        }
        return dy < 0 ? DODGE_UP : DODGE_DOWN;
    }
}
