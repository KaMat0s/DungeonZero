package dungeonzero.ai.core;

/**
 * Ações avaliadas pela Utility AI. Cada inimigo declara quais possui.
 */
public enum Strategy {
    PATROL("Patrulhar", false),
    INVESTIGATE("Investigar", false),
    CHASE("Perseguir", false),
    ATTACK("Atacar", true),
    HEAVY_ATTACK("Ataque pesado", true),
    FEINT("Finta", true),
    COUNTER("Contra-ataque", true),
    DEFEND("Defender", false),
    RETREAT("Recuar", false),
    FLANK("Flanquear", true),
    REPOSITION("Reposicionar", false),
    WAIT("Esperar oportunidade", false),
    AVOID_AREA("Evitar área", false),
    SHOOT("Disparar", true),
    LEAD_SHOT("Disparo antecipado", true),
    SLAM("Impacto", true),
    BOLTS("Rajada", true),
    CHARGE("Investida", true),
    VOID_ZONE("Zona do vazio", true),
    CONE("Sopro em cone", true),
    RING("Ondas de ressonância", true),
    ECHO("Eco de combate", true);

    private final String displayName;
    private final boolean offensive;

    Strategy(String displayName, boolean offensive) {
        this.displayName = displayName;
        this.offensive = offensive;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** Estratégias que terminam em um ataque (exigem recarga pronta). */
    public boolean isOffensive() {
        return offensive;
    }
}
