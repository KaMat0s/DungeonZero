package dungeonzero.combat;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Estatísticas da partida: combate, Ressonância e itens. Uma instância nova por partida.
 */
public class CombatStatistics implements java.io.Serializable {

    private static final long serialVersionUID = 1L;

    private int enemiesDefeated;
    private int validAttacks;
    private int perfectDodges;
    private int blockedAttacks;
    private int combinations;
    private int specialKills;
    private int specialDamage;
    private int postureBreaks;
    private final Map<ResonanceType, Integer> generated = new EnumMap<>(ResonanceType.class);
    private final Map<ResonanceCombination, Integer> abilityUses = new EnumMap<>(ResonanceCombination.class);

    private int itemsCollected;
    private int potionsUsed;
    private int chestsOpened;

    public void recordItemCollected() {
        itemsCollected++;
    }

    public void recordPotionUsed() {
        potionsUsed++;
    }

    public void recordChestOpened() {
        chestsOpened++;
    }

    /** Postura de um inimigo quebrada (por golpe, habilidade ou onda). */
    public void recordPostureBreak() {
        postureBreaks++;
    }

    public int getPostureBreaks() {
        return postureBreaks;
    }

    public int getItemsCollected() {
        return itemsCollected;
    }

    public int getPotionsUsed() {
        return potionsUsed;
    }

    public int getChestsOpened() {
        return chestsOpened;
    }

    public void recordEnemyDefeated(boolean bySpecial) {
        enemiesDefeated++;
        if (bySpecial) {
            specialKills++;
        }
    }

    public void recordValidAttack() {
        validAttacks++;
    }

    public void recordPerfectDodge() {
        perfectDodges++;
    }

    public void recordBlockedAttack() {
        blockedAttacks++;
    }

    public void recordGenerated(ResonanceType type) {
        generated.merge(type, 1, Integer::sum);
    }

    public void recordCombination() {
        combinations++;
    }

    public void recordAbilityUse(ResonanceCombination combination) {
        abilityUses.merge(combination, 1, Integer::sum);
    }

    public void recordSpecialDamage(int amount) {
        specialDamage += Math.max(0, amount);
    }

    public int getEnemiesDefeated() {
        return enemiesDefeated;
    }

    public int getValidAttacks() {
        return validAttacks;
    }

    public int getPerfectDodges() {
        return perfectDodges;
    }

    public int getBlockedAttacks() {
        return blockedAttacks;
    }

    public int getGenerated(ResonanceType type) {
        return generated.getOrDefault(type, 0);
    }

    public int getCombinations() {
        return combinations;
    }

    public int getAbilityUses(ResonanceCombination combination) {
        return abilityUses.getOrDefault(combination, 0);
    }

    public Map<ResonanceCombination, Integer> getAbilityUses() {
        return Collections.unmodifiableMap(abilityUses);
    }

    public int getSpecialKills() {
        return specialKills;
    }

    public int getSpecialDamage() {
        return specialDamage;
    }

    /** Habilidade mais utilizada (empate: a primeira na ordem do enum), ou null se nenhuma foi usada. */
    public ResonanceCombination getMostUsedCombination() {
        ResonanceCombination best = null;
        int bestCount = 0;
        for (ResonanceCombination c : ResonanceCombination.values()) {
            int count = getAbilityUses(c);
            if (count > bestCount) {
                best = c;
                bestCount = count;
            }
        }
        return best;
    }

    // ---------- Armas e Tecelagem ----------

    private final java.util.Map<String, Integer> weaponSwings = new java.util.LinkedHashMap<>();
    private final java.util.Map<ResonanceModifier, Integer> modifierUses = new java.util.EnumMap<>(ResonanceModifier.class);

    /** Golpe comum iniciado com a arma indicada (nome exibido). */
    public void recordWeaponSwing(String weaponName) {
        weaponSwings.merge(weaponName, 1, Integer::sum);
    }

    /** Habilidade disparada com uma modificação da Tecelagem. */
    public void recordModifierUse(ResonanceModifier modifier) {
        modifierUses.merge(modifier, 1, Integer::sum);
    }

    public int getWeaponSwings(String weaponName) {
        return weaponSwings.getOrDefault(weaponName, 0);
    }

    /** Arma com mais golpes na partida, ou null. */
    public String getMostUsedWeapon() {
        return weaponSwings.entrySet().stream().max(java.util.Map.Entry.comparingByValue())
                .map(java.util.Map.Entry::getKey).orElse(null);
    }

    public int getModifierUses(ResonanceModifier modifier) {
        return modifierUses.getOrDefault(modifier, 0);
    }

    /** Modificação mais usada, ou null. */
    public ResonanceModifier getMostUsedModifier() {
        return modifierUses.entrySet().stream().max(java.util.Map.Entry.comparingByValue())
                .map(java.util.Map.Entry::getKey).orElse(null);
    }
}
