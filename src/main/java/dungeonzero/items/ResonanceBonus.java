package dungeonzero.items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Bônus de equipamento à Ressonância. Não altera as janelas de esquiva perfeita nem de bloqueio:
 * só a duração das frequências, a duração do Véu Glacial e o dano das habilidades.
 *
 * @param frequencySeconds   segundos extras de duração de cada frequência gerada
 * @param abilityDamageBonus fração extra de dano da Ruptura Carmesim e do Colapso Titânico (0,20 = +20%)
 * @param veilSeconds        segundos extras de duração do Véu Glacial
 */
public record ResonanceBonus(double frequencySeconds, double abilityDamageBonus, double veilSeconds) {

    public static final ResonanceBonus NONE = new ResonanceBonus(0, 0, 0);

    public ResonanceBonus {
        if (frequencySeconds < 0 || abilityDamageBonus < 0 || veilSeconds < 0) {
            throw new IllegalArgumentException("Bônus de Ressonância negativo");
        }
    }

    public ResonanceBonus plus(ResonanceBonus other) {
        return new ResonanceBonus(frequencySeconds + other.frequencySeconds,
                abilityDamageBonus + other.abilityDamageBonus, veilSeconds + other.veilSeconds);
    }

    public boolean isNone() {
        return frequencySeconds == 0 && abilityDamageBonus == 0 && veilSeconds == 0;
    }

    /** Linhas de descrição para o inventário. */
    public List<String> describe() {
        List<String> lines = new ArrayList<>();
        if (frequencySeconds > 0) {
            lines.add(String.format(Locale.ROOT, "Frequências duram +%s s", format(frequencySeconds)));
        }
        if (abilityDamageBonus > 0) {
            lines.add("Ruptura e Colapso: +" + Math.round(abilityDamageBonus * 100) + "% de dano");
        }
        if (veilSeconds > 0) {
            lines.add(String.format(Locale.ROOT, "Véu Glacial dura +%s s", format(veilSeconds)));
        }
        return lines;
    }

    private static String format(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value).replace('.', ',');
    }
}
