package dungeonzero.entities;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntUnaryOperator;

/**
 * Evolução do jogador durante a partida: nível, experiência e quantas vezes cada melhoria foi escolhida.
 * Recomeça em cada partida (natureza roguelike). As regras (curva, fontes de XP) ficam em
 * {@code systems.ExperienceSystem}; aqui só o estado.
 */
public final class PlayerProgress {

    private int level = 1;
    private int xp;
    private long totalXp;
    private int pendingLevelUps;
    private final Map<String, Integer> upgradeStacks = new HashMap<>();

    public int getLevel() {
        return level;
    }

    /** XP acumulada dentro do nível atual. */
    public int getXp() {
        return xp;
    }

    public long getTotalXp() {
        return totalXp;
    }

    /** Níveis ganhos cuja melhoria ainda não foi escolhida. */
    public int getPendingLevelUps() {
        return pendingLevelUps;
    }

    public int stacks(String upgradeId) {
        return upgradeStacks.getOrDefault(upgradeId, 0);
    }

    public Map<String, Integer> getUpgradeStacks() {
        return Collections.unmodifiableMap(upgradeStacks);
    }

    /**
     * Restaura o progresso gravado no ponto de salvamento (continuar a partida depois de fechar o jogo). Os bônus
     * de atributo das melhorias são reaplicados à parte, por quem conhece o catálogo.
     */
    public void restore(int savedLevel, int savedXp, long savedTotalXp, int savedPending,
                        Map<String, Integer> savedStacks) {
        level = Math.max(1, savedLevel);
        xp = Math.max(0, savedXp);
        totalXp = Math.max(0, savedTotalXp);
        pendingLevelUps = Math.max(0, savedPending);
        upgradeStacks.clear();
        savedStacks.forEach((id, count) -> {
            if (count != null && count > 0) {
                upgradeStacks.put(id, count);
            }
        });
    }

    /** Usado pelo sistema de experiência. */
    void addXpRaw(int amount) {
        xp += amount;
        totalXp += amount;
    }

    /** Passa de nível consumindo {@code cost} de XP. */
    void levelUp(int cost) {
        xp -= cost;
        level++;
        pendingLevelUps++;
    }

    /** Guarda XP sem passar do nível máximo (o excedente é descartado). */
    void capXp() {
        xp = 0;
    }

    /** Uma melhoria escolhida para um nível pendente. */
    public void consumeLevelUp(String upgradeId) {
        if (pendingLevelUps <= 0) {
            throw new IllegalStateException("Nenhum nível pendente");
        }
        pendingLevelUps--;
        upgradeStacks.merge(upgradeId, 1, Integer::sum);
    }

    /**
     * Soma XP e sobe quantos níveis couberem.
     *
     * @param cost função XP para passar do nível N
     * @return níveis ganhos
     */
    public int gain(int amount, IntUnaryOperator cost, int maxLevel) {
        if (amount <= 0 || level >= maxLevel) {
            return 0;
        }
        addXpRaw(amount);
        int gained = 0;
        while (level < maxLevel && xp >= cost.applyAsInt(level)) {
            levelUp(cost.applyAsInt(level));
            gained++;
        }
        if (level >= maxLevel) {
            capXp();
        }
        return gained;
    }
}
