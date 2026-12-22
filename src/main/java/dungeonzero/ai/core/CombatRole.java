package dungeonzero.ai.core;

/**
 * Papéis de coordenação atribuídos aos inimigos de uma sala.
 */
public enum CombatRole {
    NONE("—"),
    PRIMARY_ATTACKER("atacante principal"),
    FLANKER("flanqueador"),
    RANGED_SUPPORT("suporte à distância"),
    RECOVERING("em recuperação"),
    REPOSITIONING("em reposicionamento"),
    WAITING("aguardando vez"),
    PROTECTOR("protegendo aliado frágil");

    private final String displayName;

    CombatRole(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
