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
    /** Fundição: relés usados e sobrecargas observados. */
    private int circuitUses;
    private int overloadsObserved;
    /** Golpes que acertaram por categoria de arma (preferência de arma do jogador). */
    private final java.util.Map<String, Integer> weaponHits = new java.util.TreeMap<>();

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
    public void recordCircuitUse(boolean overload) {
        circuitUses++;
        if (overload) {
            overloadsObserved++;
        }
    }

    /** Um golpe do jogador acertou com uma arma da categoria (nome da categoria). */
    public void recordWeaponHit(String category) {
        weaponHits.merge(category, 1, Integer::sum);
    }

    /** Categoria de arma preferida (mais da metade dos acertos, com pelo menos 20 acertos), ou null. */
    public String weaponPreference() {
        int total = 0;
        String best = null;
        int bestN = 0;
        for (java.util.Map.Entry<String, Integer> e : weaponHits.entrySet()) {
            total += e.getValue();
            if (e.getValue() > bestN) {
                bestN = e.getValue();
                best = e.getKey();
            }
        }
        return total >= 20 && bestN * 2 > total ? best : null;
    }

    /** Habilidades de Ressonância observadas no total. */
    /**
     * Pesos dos tipos de evento de decisão (Relé instável, Câmara de troca, Prova de domínio, Tesouro de sobrecarga),
     * entre 0,75 e 1,5: favorecem o que combina com o estilo observado (quem usa ressonâncias e relés vê mais relés;
     * quem defende ou esquiva vê mais provas que premiam isso; quem ataca vê mais tesouros). Nunca garante nem
     * proíbe um tipo; sem observações suficientes, todos valem 1.
     */
    public double[] eventBias() {
        double[] w = {1, 1, 1, 1};
        PlayerBehaviorProfile p = getProfile();
        if (getCombatsObserved() < 3 || p == null) {
            return w;
        }
        double conf = Math.min(1, p.confidence());
        w[0] += Math.min(0.5, (resonanceUses() + circuitUses * 2) / 60.0);
        w[2] += 0.5 * conf * Math.max(p.defense(), p.evasion());
        w[3] += 0.4 * conf * p.aggression();
        w[1] += 0.2 * conf * p.caution();
        for (int i = 0; i < w.length; i++) {
            w[i] = Math.max(0.75, Math.min(1.5, w[i]));
        }
        return w;
    }

    public int resonanceUses() {
        return rupturesObserved + collapsesObserved + veilsObserved;
    }

    public int getCircuitUses() {
        return circuitUses;
    }

    public int getOverloadsObserved() {
        return overloadsObserved;
    }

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
