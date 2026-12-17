package dungeonzero.ai;

import dungeonzero.ai.behavior.PlayStyle;
import dungeonzero.ai.behavior.PlayerBehaviorProfile;
import dungeonzero.ai.behavior.PlayerBehaviorTracker;
import dungeonzero.ai.core.AIStatistics;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.memory.DungeonMemory;
import dungeonzero.combat.ResonanceCombination;
import dungeonzero.entities.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Monta o relatório "O que a masmorra aprendeu sobre você" exclusivamente com dados registrados na partida.
 * Quando não há dados suficientes, o relatório diz isso em vez de inventar conclusões.
 */
public final class AIReport {

    public static final String TITLE = "O QUE A MASMORRA APRENDEU SOBRE VOCÊ";

    private AIReport() {
    }

    public static List<String> build(PlayerBehaviorTracker tracker, AIStatistics stats, DungeonMemory memory,
                                     int leadShots, int guardSuccesses) {
        List<String> lines = new ArrayList<>();
        PlayerBehaviorProfile profile = tracker.profile();
        PlayStyle dominant = profile.dominant();
        if (dominant == PlayStyle.UNKNOWN) {
            lines.add("Estilo: dados insuficientes para concluir.");
        } else {
            PlayStyle second = profile.secondary();
            lines.add("Estilo predominante: " + dominant.getDisplayName()
                    + (second != null ? " (também " + second.getDisplayName() + ")" : ""));
        }
        lines.add(String.format(Locale.ROOT, "Ataques: %d (acertos %d) · Esquivas: %d (perfeitas %d) · Bloqueios: %d",
                tracker.getAttacks(), tracker.getAttacksLanded(), tracker.getDodges(), tracker.getPerfectDodges(),
                tracker.getBlocks()));
        String dodge = preferredDodge(tracker.getDodgeDirections());
        if (dodge != null) {
            lines.add("Esquiva preferida: " + dodge);
        }
        ResonanceCombination favorite = null;
        for (ResonanceCombination c : ResonanceCombination.values()) {
            if (tracker.getSpecialUses(c) > 0 && (favorite == null
                    || tracker.getSpecialUses(c) > tracker.getSpecialUses(favorite))) {
                favorite = c;
            }
        }
        if (favorite != null) {
            lines.add("Ressonância favorita: " + favorite.getDisplayName() + " (" + tracker.getSpecialUses(favorite)
                    + "x)");
        }
        String pattern = tracker.getMostObservedPattern();
        if (pattern != null) {
            lines.add("Padrão mais repetido: " + pattern);
        }
        if (tracker.getMaxConsecutiveAttacks() >= 3) {
            lines.add("Maior sequência de ataques: " + tracker.getMaxConsecutiveAttacks());
        }
        Strategy most = stats.getMostUsedStrategy();
        if (most != null) {
            lines.add("Resposta mais usada pelos inimigos: " + most.getDisplayName());
        }
        lines.add(String.format(Locale.ROOT, "Decisões adaptadas: %d · Flanqueios: %d · Contra-ataques: %d",
                stats.getAdaptations(), stats.getFlankAttempts(), stats.getCounterAttacks()));
        if (leadShots > 0 || guardSuccesses > 0) {
            lines.add(String.format(Locale.ROOT, "Disparos antecipados: %d · Golpes defendidos pela guarda: %d",
                    leadShots, guardSuccesses));
        }
        lines.add("Combates registrados pela masmorra: " + memory.getCombatsObserved());
        if (stats.getKeeperAdaptation() >= 0) {
            lines.add(String.format(Locale.ROOT, "Adaptação máxima do Guardião: %d%%",
                    Math.round(stats.getKeeperAdaptation() * 100)));
        }
        return lines;
    }

    private static String preferredDodge(Map<Direction, Integer> directions) {
        int total = 0;
        Direction best = null;
        int bestCount = 0;
        for (Map.Entry<Direction, Integer> e : directions.entrySet()) {
            total += e.getValue();
            if (e.getValue() > bestCount) {
                best = e.getKey();
                bestCount = e.getValue();
            }
        }
        if (best == null || total < 4 || bestCount * 2 < total) {
            return null;
        }
        String name = switch (best) {
            case UP -> "para cima";
            case DOWN -> "para baixo";
            case LEFT -> "para a esquerda";
            case RIGHT -> "para a direita";
        };
        return name + " (" + Math.round(bestCount * 100.0 / total) + "%)";
    }
}
