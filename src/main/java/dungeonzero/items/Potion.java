package dungeonzero.items;

import java.util.List;

/**
 * Poção de cura instantânea: recupera uma quantidade fixa ou uma fração da vida máxima (o maior dos dois).
 * Nunca cura acima do máximo e não é consumida com a vida cheia (regras no ItemSystem).
 */
public class Potion extends Consumable {

    public static final int MAX_STACK = Consumable.MAX_STACK;

    private final int healAmount;
    private final double healFraction;

    public Potion(String id, String name, String description, Rarity rarity, int basePrice, int tint,
                  int healAmount, double healFraction) {
        super(id, name, description, rarity, basePrice, tint);
        if (healAmount < 0 || healFraction < 0 || healFraction > 1 || (healAmount == 0 && healFraction == 0)) {
            throw new IllegalArgumentException("Cura inválida: " + id);
        }
        this.healAmount = healAmount;
        this.healFraction = healFraction;
    }

    /** Cura fixa (0 nas poções proporcionais). */
    public int getHealAmount() {
        return healAmount;
    }

    public double getHealFraction() {
        return healFraction;
    }

    /** Vida recuperada para a vida máxima informada (antes do limite do máximo). */
    public int healFor(int maxHp) {
        return Math.max(healAmount, (int) Math.round(maxHp * healFraction));
    }

    @Override
    public List<String> getEffectLines() {
        if (healFraction > 0) {
            return List.of("Recupera " + Math.round(healFraction * 100) + "% da vida máxima");
        }
        return List.of("Recupera " + healAmount + " de vida");
    }
}
