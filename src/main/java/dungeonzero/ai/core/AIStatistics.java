package dungeonzero.ai.core;

import java.util.EnumMap;
import java.util.Map;

/**
 * Estatísticas da inteligência artificial na partida (dados efetivamente registrados).
 */
public class AIStatistics {

    private int decisions;
    private int adaptations;
    private int flankAttempts;
    private int counterAttacks;
    private int successes;
    private int failures;
    private int profileChanges;
    private int weaponReads;
    private double keeperAdaptation = -1;
    private final Map<Strategy, Integer> strategyUses = new EnumMap<>(Strategy.class);

    public void recordDecision(Strategy chosen, boolean changed, boolean adapted) {
        decisions++;
        if (adapted) {
            adaptations++;
        }
        if (changed) {
            strategyUses.merge(chosen, 1, Integer::sum);
            if (chosen == Strategy.FLANK) {
                flankAttempts++;
            } else if (chosen == Strategy.COUNTER) {
                counterAttacks++;
            }
        }
    }

    public void recordOutcome(boolean success) {
        if (success) {
            successes++;
        } else {
            failures++;
        }
    }

    /** Um inimigo reconheceu a arma do jogador (1.3). */
    public void recordWeaponRead() {
        weaponReads++;
    }

    public int getWeaponReads() {
        return weaponReads;
    }

    public void recordProfileChange() {
        profileChanges++;
    }

    /** Maior influência de adaptação efetivamente aplicada pelo Dungeon Keeper (0 a 1). */
    public void recordKeeperAdaptation(double influence) {
        keeperAdaptation = Math.max(keeperAdaptation, influence);
    }

    public int getDecisions() {
        return decisions;
    }

    public int getAdaptations() {
        return adaptations;
    }

    public int getFlankAttempts() {
        return flankAttempts;
    }

    public int getCounterAttacks() {
        return counterAttacks;
    }

    public int getSuccesses() {
        return successes;
    }

    public int getFailures() {
        return failures;
    }

    public int getProfileChanges() {
        return profileChanges;
    }

    /** Adaptação do chefe (negativo se ele não foi enfrentado). */
    public double getKeeperAdaptation() {
        return keeperAdaptation;
    }

    public int getStrategyUses(Strategy strategy) {
        return strategyUses.getOrDefault(strategy, 0);
    }

    /** Estratégia de combate mais usada (ignora patrulha, perseguição e investigação), ou null. */
    public Strategy getMostUsedStrategy() {
        Strategy best = null;
        int bestCount = 0;
        for (Map.Entry<Strategy, Integer> e : strategyUses.entrySet()) {
            Strategy s = e.getKey();
            if (s == Strategy.PATROL || s == Strategy.CHASE || s == Strategy.INVESTIGATE) {
                continue;
            }
            if (e.getValue() > bestCount) {
                best = s;
                bestCount = e.getValue();
            }
        }
        return best;
    }
}
