package dungeonzero.ai.core;

/**
 * Parâmetros centralizados da inteligência artificial. Tempos em segundos, distâncias em pixels.
 *
 * @param minDecisionInterval  menor intervalo entre decisões de um inimigo
 * @param maxDecisionInterval  maior intervalo entre decisões (cada decisão sorteia dentro da faixa)
 * @param minStateTime         permanência mínima em uma estratégia (exceto emergências)
 * @param switchPenalty        penalidade de utilidade para trocar de estratégia sem necessidade
 * @param decisionNoise        variação aleatória controlada somada à utilidade (± metade do valor)
 * @param reactionTime         atraso entre um acontecimento e a reação do inimigo
 * @param minPathInterval      menor intervalo entre recálculos de caminho
 * @param maxPathInterval      maior intervalo entre recálculos de caminho
 * @param maxPathSearchesPerFrame limite de buscas de caminho por quadro (todos os inimigos)
 * @param baseMeleeAttackers   atacantes corpo a corpo simultâneos (aumenta com andar e quantidade)
 * @param immediateMemorySeconds janela da memória imediata
 * @param historyLimit         ações recentes guardadas para detectar padrões
 * @param minObservations      observações mínimas para o perfil ter confiança total
 * @param profileHalfLife      meia-vida da influência de comportamentos antigos
 * @param weightMin            menor peso adaptativo de uma estratégia
 * @param weightMax            maior peso adaptativo de uma estratégia
 * @param weightReward         aumento do peso após sucesso
 * @param weightPenalty        redução do peso após falha
 * @param weightRecoverySeconds tempo característico de retorno dos pesos ao neutro
 * @param maxLeadPixels        antecipação máxima de um disparo
 * @param investigateSeconds   tempo procurando na última posição conhecida
 * @param hearingRadius        alcance dos sons de combate
 * @param adaptationCaps       influência máxima da adaptação por andar (1 a 5)
 */
public record AIConfig(
        double minDecisionInterval,
        double maxDecisionInterval,
        double minStateTime,
        double switchPenalty,
        double decisionNoise,
        double reactionTime,
        double minPathInterval,
        double maxPathInterval,
        int maxPathSearchesPerFrame,
        int baseMeleeAttackers,
        double immediateMemorySeconds,
        int historyLimit,
        int minObservations,
        double profileHalfLife,
        double weightMin,
        double weightMax,
        double weightReward,
        double weightPenalty,
        double weightRecoverySeconds,
        double maxLeadPixels,
        double investigateSeconds,
        double hearingRadius,
        double[] adaptationCaps) {

    /** Valores iniciais do documento de IA adaptativa. */
    public static final AIConfig DEFAULT = new AIConfig(
            0.20, 0.50, 0.40, 0.12, 0.06, 0.20,
            0.40, 0.80, 4, 2,
            10.0, 24, 12, 25.0,
            0.60, 1.60, 0.12, 0.10, 40.0,
            64, 3.0, 170,
            new double[]{0.10, 0.25, 0.40, 0.55, 0.70});

    public AIConfig {
        if (minDecisionInterval <= 0 || maxDecisionInterval < minDecisionInterval) {
            throw new IllegalArgumentException("Intervalo de decisão inválido");
        }
        if (weightMin <= 0 || weightMax < 1 || weightMin > 1) {
            throw new IllegalArgumentException("Limites de peso inválidos");
        }
        if (adaptationCaps == null || adaptationCaps.length == 0) {
            throw new IllegalArgumentException("Limites de adaptação ausentes");
        }
        adaptationCaps = adaptationCaps.clone();
    }

    /** Influência máxima da adaptação no andar (1 a 5). */
    public double adaptationCap(int floor) {
        int index = Math.max(1, Math.min(floor, adaptationCaps.length)) - 1;
        return adaptationCaps[index];
    }

    /**
     * Atacantes corpo a corpo simultâneos: 2 por padrão; 3 a partir do 4º andar com 5 ou mais inimigos na sala.
     */
    public int meleeAttackerLimit(int floor, int enemiesInRoom) {
        return floor >= 4 && enemiesInRoom >= 5 ? baseMeleeAttackers + 1 : baseMeleeAttackers;
    }

    @Override
    public double[] adaptationCaps() {
        return adaptationCaps.clone();
    }
}
