package dungeonzero.items;

import java.util.List;

/** Poção de efeito temporário (Fúria, Fortaleza, Agilidade, Reflexo, Regeneração e elixires). */
public class BuffPotion extends Consumable {

    private final BuffType buff;
    private final double durationSeconds;

    public BuffPotion(String id, String name, String description, Rarity rarity, int basePrice, int tint,
                      BuffType buff, double durationSeconds) {
        super(id, name, description, rarity, basePrice, tint);
        if (buff == null || durationSeconds <= 0) {
            throw new IllegalArgumentException("Efeito inválido: " + id);
        }
        this.buff = buff;
        this.durationSeconds = durationSeconds;
    }

    public BuffType getBuff() {
        return buff;
    }

    public double getDurationSeconds() {
        return durationSeconds;
    }

    @Override
    public List<String> getEffectLines() {
        return buff.describe(durationSeconds);
    }
}
