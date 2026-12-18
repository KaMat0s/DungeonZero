package dungeonzero.combat;

import dungeonzero.utils.Balance;

/**
 * Fórmulas de dano centralizadas.
 */
public final class DamageCalculator {

    private DamageCalculator() {
    }

    /**
     * Redução proporcional: dano = ataque × K / (K + defesa), arredondado, mínimo 1. A defesa nunca anula o ataque
     * (não existe "invencível por armadura") e cada ponto de defesa vale menos que o anterior. K vem de
     * balance.properties ({@code combat.defenseK}).
     */
    public static int damage(int attack, int defense) {
        if (attack <= 0) {
            return 1;
        }
        double k = DEFENSE_K;
        return Math.max(1, (int) Math.round(attack * k / (k + Math.max(0, defense))));
    }

    /** Fração do dano que passa com a defesa informada (para mostrar na interface). */
    public static double passFraction(int defense) {
        return DEFENSE_K / (DEFENSE_K + Math.max(0, defense));
    }

    private static final double DEFENSE_K = Balance.get().number("combat.defenseK");
}
