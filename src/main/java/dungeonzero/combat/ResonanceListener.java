package dungeonzero.combat;

/**
 * Eventos da Ressonância (para mensagens, efeitos, estatísticas e tutorial).
 */
public interface ResonanceListener {

    /** Frequência gerada; {@code renewed} indica que ela já estava ativa e teve a duração renovada. */
    void onFrequencyGenerated(ResonanceType type, boolean renewed);

    void onFrequencyExpired(ResonanceType type);

    /** Duas frequências diferentes foram consumidas e formaram a habilidade. */
    void onCombined(ResonanceCombination combination);

    void onAbilityExpired(ResonanceCombination combination);

    void onAbilityConsumed(ResonanceCombination combination);
}
