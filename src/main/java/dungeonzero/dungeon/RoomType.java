package dungeonzero.dungeon;

/**
 * Tipos de sala previstos na especificação.
 */
public enum RoomType {
    START("Inicial"),
    COMBAT("Combate"),
    TREASURE("Tesouro"),
    SPECIAL("Especial"),
    EXIT("Saída"),
    BOSS("Arena do Chefe"),
    /** Santuário do Abismo: sala segura com os três mercadores (um por andar). */
    SAFE_ZONE("Santuário do Abismo");

    private final String displayName;

    RoomType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** Salas com inimigos que trancam as portas até serem limpas (combate e arena do chefe). */
    public boolean isHostile() {
        return this == COMBAT || this == BOSS;
    }

    /** Sala segura: sem inimigos, sem dano e com os temporizadores de combate congelados. */
    public boolean isSafe() {
        return this == SAFE_ZONE;
    }
}
