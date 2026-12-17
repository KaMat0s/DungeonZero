package dungeonzero.entities.pets;

/** Estados do dragão-de-komodo da Chrys. */
public enum PetState {
    RESTING("Descansando"),
    SLEEPING("Dormindo"),
    WATCHING("Observando"),
    WALKING("Movimentando-se"),
    REACTING_TO_CHRYS("Reagindo a Chrys"),
    REACTING_TO_PLAYER("Reagindo ao jogador"),
    RETURNING("Retornando ao tapete");

    private final String displayName;

    PetState(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** Estados em que o animal se desloca. */
    public boolean isMoving() {
        return this == WALKING || this == RETURNING;
    }
}
