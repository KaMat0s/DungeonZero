package dungeonzero.entities;

/**
 * Parâmetros de dificuldade aplicados aos inimigos comuns de um andar (tabela de balance.properties).
 *
 * @param hpMultiplier     multiplicador da vida
 * @param damageMultiplier multiplicador do dano
 * @param defenseBonus     defesa somada à do inimigo
 * @param postureMultiplier multiplicador da postura
 * @param tier             nível de comportamento liberado (1 básico … 5 elite coordenado)
 */
public record Difficulty(double hpMultiplier, double damageMultiplier, int defenseBonus, double postureMultiplier,
                         int tier) {

    public static final Difficulty NORMAL = new Difficulty(1.0, 1.0);

    public Difficulty {
        if (hpMultiplier <= 0 || damageMultiplier <= 0 || postureMultiplier <= 0) {
            throw new IllegalArgumentException("Multiplicadores devem ser positivos");
        }
        if (defenseBonus < 0 || tier < 1) {
            throw new IllegalArgumentException("Defesa negativa ou nível de comportamento inválido");
        }
    }

    /** Só vida e dano (defesa 0, postura 1, comportamento básico). */
    public Difficulty(double hpMultiplier, double damageMultiplier) {
        this(hpMultiplier, damageMultiplier, 0, 1.0, 1);
    }

    public int scaleHp(int baseHp) {
        return Math.max(1, (int) Math.round(baseHp * hpMultiplier));
    }

    public int scaleDamage(int baseDamage) {
        return Math.max(1, (int) Math.round(baseDamage * damageMultiplier));
    }

    public int scaleDefense(int baseDefense) {
        return Math.max(0, baseDefense + defenseBonus);
    }
}
