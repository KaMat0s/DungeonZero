package dungeonzero.combat;

/**
 * Limites globais de balanceamento, centralizados. Nenhuma combinação de poções, armas, encantamentos,
 * modificações e equipamentos pode passar destes tetos.
 */
public final class WeavingLimits {

    /** Duração máxima de frequências, habilidades preparadas e áreas: 2x a original. */
    public static final double MAX_DURATION_MULTIPLIER = 2.0;
    /** Multiplicador máximo de dano das habilidades (produto dos bônus de habilidade): 2x. */
    public static final double MAX_ABILITY_DAMAGE_MULTIPLIER = 2.0;

    private WeavingLimits() {
    }

    /**
     * Duração final = (base + segundos extras) x (1 + soma das frações), limitada a base x 2 e nunca abaixo de
     * uma fração positiva da base.
     */
    public static double duration(double base, double extraSeconds, double extraFraction) {
        double value = (base + Math.max(0, extraSeconds)) * (1 + extraFraction);
        return Math.max(base * 0.1, Math.min(base * MAX_DURATION_MULTIPLIER, value));
    }

    public static double abilityDamage(double multiplier) {
        return Math.max(0, Math.min(MAX_ABILITY_DAMAGE_MULTIPLIER, multiplier));
    }
}
