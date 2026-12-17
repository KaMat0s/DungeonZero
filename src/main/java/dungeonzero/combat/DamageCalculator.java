package dungeonzero.combat;

/**
 * Fórmulas de dano centralizadas.
 */
public final class DamageCalculator {

    private DamageCalculator() {
    }

    /** Dano = máximo entre 1 e (ataque − defesa). Todo golpe válido causa ao menos 1 de dano. */
    public static int damage(int attack, int defense) {
        return Math.max(1, attack - defense);
    }
}
