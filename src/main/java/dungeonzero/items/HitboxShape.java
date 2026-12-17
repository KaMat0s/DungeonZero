package dungeonzero.items;

/** Formato da área atingida por um golpe comum. */
public enum HitboxShape {
    /** Retângulo à frente do corpo (largura lateral em pixels). */
    FRONT("Frontal"),
    /** Retângulo estreito e comprido na direção do golpe (largura lateral em pixels). */
    LINE("Estocada"),
    /** Setor circular centrado no corpo (abertura em graus). */
    ARC("Arco amplo");

    private final String displayName;

    HitboxShape(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
