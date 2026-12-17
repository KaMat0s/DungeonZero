package dungeonzero.entities;

/**
 * Multiplicadores de dificuldade aplicados aos inimigos comuns de um andar.
 */
public record Difficulty(double hpMultiplier, double damageMultiplier) {

    public static final Difficulty NORMAL = new Difficulty(1.0, 1.0);

    public Difficulty {
        if (hpMultiplier <= 0 || damageMultiplier <= 0) {
            throw new IllegalArgumentException("Multiplicadores devem ser positivos");
        }
    }

    public int scaleHp(int baseHp) {
        return Math.max(1, (int) Math.round(baseHp * hpMultiplier));
    }

    public int scaleDamage(int baseDamage) {
        return Math.max(1, (int) Math.round(baseDamage * damageMultiplier));
    }
}
