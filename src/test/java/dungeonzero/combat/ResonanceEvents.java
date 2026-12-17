package dungeonzero.combat;

import java.util.ArrayList;
import java.util.List;

/** Ouvinte de teste que registra os eventos da Ressonância. */
public final class ResonanceEvents implements ResonanceListener {

    public final List<String> events = new ArrayList<>();

    @Override
    public void onFrequencyGenerated(ResonanceType type, boolean renewed) {
        events.add("gen:" + type);
    }

    @Override
    public void onFrequencyExpired(ResonanceType type) {
        events.add("expire:" + type);
    }

    @Override
    public void onCombined(ResonanceCombination combination) {
        events.add("combine:" + combination);
    }

    @Override
    public void onAbilityExpired(ResonanceCombination combination) {
        events.add("abilityExpire:" + combination);
    }

    @Override
    public void onAbilityConsumed(ResonanceCombination combination) {
        events.add("consume:" + combination);
    }

    /** Quantos eventos de geração de frequência foram registrados. */
    public long generated() {
        return events.stream().filter(e -> e.startsWith("gen:")).count();
    }
}
