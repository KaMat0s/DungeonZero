package dungeonzero.combat;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Armazenamento próprio das modificações adquiridas (fora do inventário): o que foi comprado, a modificação
 * ativa de cada combinação (no máximo uma; null = versão original) e o encantamento equipado (no máximo um).
 */
public final class ResonanceLoadout {

    private final Set<ResonanceModifier> ownedModifiers = EnumSet.noneOf(ResonanceModifier.class);
    private final Set<ResonanceEnchantment> ownedEnchantments = EnumSet.noneOf(ResonanceEnchantment.class);
    private final Map<ResonanceCombination, ResonanceModifier> equipped = new EnumMap<>(ResonanceCombination.class);
    private ResonanceEnchantment enchantment;

    public boolean owns(ResonanceModifier modifier) {
        return ownedModifiers.contains(modifier);
    }

    public boolean owns(ResonanceEnchantment value) {
        return ownedEnchantments.contains(value);
    }

    /** Modificação ativa da combinação, ou null (original). */
    public ResonanceModifier modifierFor(ResonanceCombination combination) {
        return equipped.get(combination);
    }

    public ResonanceEnchantment getEnchantment() {
        return enchantment;
    }

    public Set<ResonanceModifier> getOwnedModifiers() {
        return Collections.unmodifiableSet(ownedModifiers);
    }

    public Set<ResonanceEnchantment> getOwnedEnchantments() {
        return Collections.unmodifiableSet(ownedEnchantments);
    }

    void addOwned(ResonanceModifier modifier) {
        ownedModifiers.add(modifier);
    }

    void addOwned(ResonanceEnchantment value) {
        ownedEnchantments.add(value);
    }

    /** Equipa (substituindo a anterior da mesma combinação). Exige posse. */
    void equip(ResonanceModifier modifier) {
        if (!owns(modifier)) {
            throw new IllegalStateException("Modificação não adquirida");
        }
        equipped.put(modifier.getCombination(), modifier);
    }

    void restore(ResonanceCombination combination) {
        equipped.remove(combination);
    }

    void equip(ResonanceEnchantment value) {
        if (value != null && !owns(value)) {
            throw new IllegalStateException("Encantamento não adquirido");
        }
        enchantment = value;
    }

    /** Restaura a Tecelagem gravada no ponto de salvamento (só o que foi comprado pode ficar equipado). */
    public void restore(java.util.Collection<ResonanceModifier> modifiers,
                        java.util.Collection<ResonanceEnchantment> enchantments,
                        java.util.Collection<ResonanceModifier> equippedModifiers, ResonanceEnchantment active) {
        clear();
        ownedModifiers.addAll(modifiers);
        ownedEnchantments.addAll(enchantments);
        for (ResonanceModifier m : equippedModifiers) {
            if (owns(m)) {
                equipped.put(m.getCombination(), m);
            }
        }
        enchantment = active != null && owns(active) ? active : null;
    }

    /** Equipadas agora (uma por combinação). */
    public java.util.Collection<ResonanceModifier> getEquippedModifiers() {
        return Collections.unmodifiableCollection(equipped.values());
    }

    /** Esquece tudo (nova partida). */
    public void clear() {
        ownedModifiers.clear();
        ownedEnchantments.clear();
        equipped.clear();
        enchantment = null;
    }
}
