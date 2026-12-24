package dungeonzero.entities.npc;

import dungeonzero.shop.MerchantId;

import java.util.List;

/**
 * Identidade visual de cada mercador: prefixo dos sprites e animações secundárias.
 * Os quadros seguem o padrão {@code <prefixo>_<animação>_<quadro>} (ex.: {@code chloe_tilt_1}). Os gestos são os
 * que dá para fazer a partir da pose da imagem oficial sem redesenhar o personagem (ver docs/MERCHANTS_DESIGN.md).
 */
public enum MerchantProfile {
    /**
     * Debruçada no balcão (pose da imagem oficial); pisca, inclina a cabeça (impaciência discreta), acena e afia a
     * adaga sobre o balcão (1.4.1: o brilho corre pela lâmina e solta faíscas).
     */
    CHLOE(MerchantId.CHLOE, "chloe", List.of("blink", "tilt", "nod", "whet", "whet")),
    /** Apoiado no balcão; pisca, inclina a cabeça, ergue uma sobrancelha e ergue e gira um frasco (1.4.1). */
    LUKE(MerchantId.LUKE, "luke", List.of("blink", "tilt", "brow", "potion", "potion")),
    /**
     * Queixo apoiado na mão; pisca, inclina a cabeça, os óculos refletem a luz e as três frequências giram perto da
     * mão, cada uma com a cor da sua Ressonância (1.4.1).
     */
    CHRYS(MerchantId.CHRYS, "chrys", List.of("blink", "tilt", "glint", "weave", "weave"));

    /** Quadros de cada animação (gestos curtos e fala alternam dois quadros). */
    public static final int FRAMES = 2;
    /** Respiração e gestos de trabalho têm quatro quadros (1.4.1). */
    public static final int LONG_FRAMES = 4;
    /**
     * Gestos de trabalho (objetos da loja). Cada um aparece duas vezes na lista do mercador: sai com o dobro da
     * frequência dos gestos curtos.
     */
    public static final java.util.Set<String> WORK_GESTURES = java.util.Set.of("whet", "potion", "weave");

    /** Quadros da animação. */
    public static int framesOf(String animation) {
        return animation.equals("idle") || WORK_GESTURES.contains(animation) ? LONG_FRAMES : FRAMES;
    }

    /** Gesto de trabalho deste mercador. */
    public String getWorkGesture() {
        for (String g : gestures) {
            if (WORK_GESTURES.contains(g)) {
                return g;
            }
        }
        return null;
    }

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
