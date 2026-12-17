package dungeonzero.entities.npc;

import dungeonzero.shop.MerchantId;

import java.util.List;

/**
 * Identidade visual de cada mercador: prefixo dos sprites e animações secundárias.
 * Os quadros seguem o padrão {@code <prefixo>_<animação>_<quadro>} (ex.: {@code chloe_tilt_1}). Os gestos são os
 * que dá para fazer a partir da pose da imagem oficial sem redesenhar o personagem (ver docs/MERCHANTS_DESIGN.md).
 */
public enum MerchantProfile {
    /** Debruçada no balcão (pose da imagem oficial); pisca, inclina a cabeça (impaciência discreta) e acena. */
    CHLOE(MerchantId.CHLOE, "chloe", List.of("blink", "tilt", "nod")),
    /** Apoiado no balcão; pisca, inclina a cabeça e ergue uma sobrancelha. */
    LUKE(MerchantId.LUKE, "luke", List.of("blink", "tilt", "brow")),
    /** Queixo apoiado na mão; pisca, inclina a cabeça e os óculos refletem a luz. */
    CHRYS(MerchantId.CHRYS, "chrys", List.of("blink", "tilt", "glint"));

    /** Quadros de cada animação (respiração, gestos e fala alternam dois quadros). */
    public static final int FRAMES = 2;

    private final MerchantId id;
    private final String spritePrefix;
    private final List<String> gestures;

    MerchantProfile(MerchantId id, String spritePrefix, List<String> gestures) {
        this.id = id;
        this.spritePrefix = spritePrefix;
        this.gestures = gestures;
    }

    public MerchantId getId() {
        return id;
    }

    public String getSpritePrefix() {
        return spritePrefix;
    }

    public List<String> getGestures() {
        return gestures;
    }

    public static MerchantProfile of(MerchantId id) {
        for (MerchantProfile profile : values()) {
            if (profile.id == id) {
                return profile;
            }
        }
        throw new IllegalArgumentException("Sem perfil: " + id);
    }
}
