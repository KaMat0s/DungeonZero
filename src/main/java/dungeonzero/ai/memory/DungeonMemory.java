package dungeonzero.ai.memory;

import dungeonzero.ai.behavior.PlayerBehaviorProfile;
import dungeonzero.ai.core.Strategy;

/**
 * Memória coletiva da masmorra: acumula, ao fim de cada combate, um resumo do comportamento do jogador
 * e dos resultados das estratégias dos inimigos.
 * <ul>
 *   <li>Não é compartilhada durante um combate: só recebe dados quando o combate termina ({@link #commit}).</li>
 *   <li>É limitada: o conhecimento cresce aos poucos (máximo após {@value #COMBATS_FOR_FULL_KNOWLEDGE}
 *       combates) e sua influência é sempre multiplicada pelo limite de adaptação do andar.</li>
 *   <li>É preservada entre andares e reiniciada a cada nova partida (sem persistência entre partidas).</li>
 * </ul>
 */
public class DungeonMemory {

    public static final int COMBATS_FOR_FULL_KNOWLEDGE = 6;
    private static final double BLEND = 0.35;

    private PlayerBehaviorProfile profile = PlayerBehaviorProfile.UNKNOWN;
    private final StrategyHistory strategies = new StrategyHistory();
    private int combatsObserved;
    private int rupturesObserved;
    private int collapsesObserved;
    private int veilsObserved;

    /**
     * Registra o fim de um combate.
     *
     * @param observedProfile perfil observado do jogador no fim do combate
     * @param combatHistory   resultados das estratégias usadas nesse combate
     */
    public void commit(PlayerBehaviorProfile observedProfile, StrategyHistory combatHistory) {
        if (observedProfile.confidence() > 0) {
            profile = combatsObserved == 0 ? observedProfile : profile.blend(observedProfile, BLEND);
            combatsObserved++;
        }
        if (combatHistory != null) {
            strategies.addAll(combatHistory);
        }
    }

    public void recordAbilityObserved(String ability) {
        switch (ability) {
            case "rupture" -> rupturesObserved++;
            case "collapse" -> collapsesObserved++;
            case "veil" -> veilsObserved++;
            default -> throw new IllegalArgumentException("Habilidade desconhecida: " + ability);
        }
    }

    /** Conhecimento acumulado (0 a 1). */
    public double knowledge() {
        return Math.min(1.0, combatsObserved / (double) COMBATS_FOR_FULL_KNOWLEDGE);
    }

    /**
     * Predisposição inicial para um inimigo novo: o perfil coletivo, atenuado pelo conhecimento.
     * A confiança indica o quanto essa predisposição pode ser usada.
     */
    public PlayerBehaviorProfile predisposition() {
        double k = knowledge();
        return new PlayerBehaviorProfile(profile.aggression() * k, profile.defense() * k, profile.evasion() * k,
                profile.caution() * k, profile.healing() * k, k);
    }

    /** Peso inicial sugerido para uma estratégia (0,85 a 1,15), conforme os resultados coletivos. */
    public double initialWeight(Strategy strategy) {
        if (strategies.attempts(strategy) < 3) {
            return 1.0;
        }
        return 1.0 + (strategies.successRate(strategy) - 0.5) * 0.3 * knowledge();
    }

    public PlayerBehaviorProfile getProfile() {
        return profile;
    }

    public StrategyHistory getStrategies() {
        return strategies;
    }

    public int getCombatsObserved() {
        return combatsObserved;
    }

    public int getRupturesObserved() {
        return rupturesObserved;
    }

    public int getCollapsesObserved() {
        return collapsesObserved;
    }

    public int getVeilsObserved() {
        return veilsObserved;
    }
}
