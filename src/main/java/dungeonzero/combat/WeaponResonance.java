package dungeonzero.combat;

import dungeonzero.items.WeaponCategory;

/**
 * Interação entre as categorias de arma e as ressonâncias: cada categoria sustenta por mais tempo a frequência
 * do seu estilo — leves e ágeis → azul (esquivas), pesadas de corte → vermelho (sequência de golpes), impacto e
 * haste → cinza (bloqueio e controle). A espada (equilíbrio) dá um bônus menor em todas.
 */
public final class WeaponResonance {

    /** Fração de duração extra da frequência da afinidade. */
    public static final double AFFINITY_BONUS = 0.25;
    /** Espada: bônus menor, mas em todas as frequências. */
    public static final double BALANCED_BONUS = 0.10;

    private WeaponResonance() {
    }

    /** Frequência favorecida pela categoria (null = equilíbrio). */
    public static ResonanceType affinity(WeaponCategory category) {
        return switch (category) {
            case DAGGER, DUAL_BLADES, SABER, RAPIER, CROSSBOW -> ResonanceType.BLUE;
            case AXE, SCYTHE, GREATSWORD, GAUNTLETS -> ResonanceType.RED;
            case HAMMER, SPEAR, HALBERD, FLAIL -> ResonanceType.GRAY;
            case SWORD -> null;
        };
    }

    /** Duração extra (fração) que a categoria dá a uma frequência. */
    public static double frequencyBonus(WeaponCategory category, ResonanceType type) {
        if (category == null) {
            return 0;
        }
        ResonanceType a = affinity(category);
        if (a == null) {
            return BALANCED_BONUS;
        }
        return a == type ? AFFINITY_BONUS : 0;
    }

    /** Resumo da identidade da categoria para a loja e a forja. */
    public static String describe(WeaponCategory category) {
        ResonanceType a = affinity(category);
        String res = a == null ? "frequências +10%" : a.getDisplayName().toLowerCase() + " +25%";
        int speed = (int) Math.round((category.getMoveSpeedFactor() - 1) * 100);
        int block = (int) Math.round((category.getBlockFactor() - 1) * 100);
        return "Passo " + (speed >= 0 ? "+" : "") + speed + "% · bloqueio " + (block >= 0 ? "+" : "") + block
                + "% · " + res;
    }
}
