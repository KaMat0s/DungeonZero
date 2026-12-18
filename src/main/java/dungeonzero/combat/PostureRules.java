package dungeonzero.combat;

import dungeonzero.utils.Balance;

/**
 * Regras de postura e interrupção (balance.properties, {@code posture.*}).
 *
 * @param vulnerableMultiplier    dano extra recebido com a postura quebrada
 * @param critMultiplier          pressão extra de golpe crítico
 * @param guardMultiplier         pressão extra de golpe que acerta a guarda
 * @param collapsePressure        pressão do Colapso Titânico em cada inimigo atingido
 * @param interruptStaggerSeconds cambaleio ao ter a preparação interrompida
 */
public record PostureRules(double vulnerableMultiplier, double critMultiplier, double guardMultiplier,
                           double collapsePressure, double interruptStaggerSeconds) {

    private static final PostureRules INSTANCE = load(Balance.get());

    public static PostureRules get() {
        return INSTANCE;
    }

    static PostureRules load(Balance b) {
        return new PostureRules(b.number("posture.vulnerableMultiplier"), b.number("posture.critMultiplier"),
                b.number("posture.guardMultiplier"), b.number("posture.collapsePressure"),
                b.numberOr("posture.interruptStagger", 0.35));
    }
}
