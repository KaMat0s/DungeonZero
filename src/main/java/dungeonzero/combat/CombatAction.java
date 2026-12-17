package dungeonzero.combat;

/**
 * Ações de combate do jogador que podem disparar uma habilidade preparada.
 */
public enum CombatAction {
    ATTACK("ESPAÇO"),
    DODGE("SHIFT");

    private final String keyLabel;

    CombatAction(String keyLabel) {
        this.keyLabel = keyLabel;
    }

    /** Tecla exibida no HUD para ativar a habilidade. */
    public String getKeyLabel() {
        return keyLabel;
    }
}
