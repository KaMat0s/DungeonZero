package dungeonzero.combat;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/**
 * Estado da Ressonância: frequências disponíveis com tempo restante e a habilidade preparada.
 * Contém só dados; as regras ficam no {@link ResonanceSystem}.
 */
public class ResonanceState {

    private final Map<ResonanceType, Double> active = new EnumMap<>(ResonanceType.class);
    private final Map<ResonanceType, Double> durations = new EnumMap<>(ResonanceType.class);
    private ResonanceCombination prepared;
    private double preparedRemaining;
    private double preparedDuration;
    private ResonanceModifier preparedModifier;

    public boolean isActive(ResonanceType type) {
        return active.containsKey(type);
    }

    /** Tempo restante da frequência (0 se não estiver ativa). */
    public double getRemaining(ResonanceType type) {
        return active.getOrDefault(type, 0.0);
    }

    public Set<ResonanceType> getActiveTypes() {
        return Collections.unmodifiableSet(active.keySet());
    }

    public ResonanceCombination getPrepared() {
        return prepared;
    }

    public double getPreparedRemaining() {
        return preparedRemaining;
    }

    /** Fração restante da habilidade preparada (1 a 0). */
    public double getPreparedFraction() {
        return prepared == null || preparedDuration <= 0 ? 0 : preparedRemaining / preparedDuration;
    }

    void activate(ResonanceType type, double duration) {
        active.put(type, duration);
        durations.put(type, duration);
    }

    /** Duração total com que a frequência foi gerada (para a barra do HUD). */
    public double getDuration(ResonanceType type) {
        return durations.getOrDefault(type, 0.0);
    }

    void setRemaining(ResonanceType type, double remaining) {
        active.put(type, remaining);
    }

    void remove(ResonanceType type) {
        active.remove(type);
    }

    /** Modificação fixada no momento em que a habilidade foi preparada (null = original). */
    public ResonanceModifier getPreparedModifier() {
        return preparedModifier;
    }

    void prepare(ResonanceCombination combination, double duration) {
        prepare(combination, duration, null);
    }

    void prepare(ResonanceCombination combination, double duration, ResonanceModifier modifier) {
        prepared = combination;
        preparedRemaining = duration;
        preparedDuration = duration;
        preparedModifier = modifier;
    }

    void setPreparedRemaining(double remaining) {
        preparedRemaining = remaining;
    }

    void clearPrepared() {
        prepared = null;
        preparedModifier = null;
        preparedRemaining = 0;
        preparedDuration = 0;
    }

    void clear() {
        active.clear();
        clearPrepared();
    }
}
