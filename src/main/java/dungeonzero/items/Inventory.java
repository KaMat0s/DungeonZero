package dungeonzero.items;

import java.util.EnumMap;
import java.util.Map;

/**
 * Inventário do jogador: 12 espaços, pilhas de consumíveis iguais (até 5) e três espaços de equipamento.
 * Os bônus dos itens equipados são lidos pelo jogador ao calcular os atributos efetivos.
 */
public class Inventory {

    public static final int SIZE = 12;

    /** Resultado de equipar um item do inventário. */
    public enum EquipResult { EQUIPPED, EMPTY_SLOT, NOT_EQUIPMENT }

    private final ItemStack[] slots = new ItemStack[SIZE];
    private final Map<EquipmentSlot, Equipment> equipped = new EnumMap<>(EquipmentSlot.class);

    // ---------- Adicionar e remover ----------

    /** Verdadeiro se o item cabe (em uma pilha existente ou em um espaço livre). */
    public boolean canAdd(Item item) {
        if (item.isStackable()) {
            for (ItemStack stack : slots) {
                if (stack != null && stack.getItem().isSameKind(item) && stack.getSpace() > 0) {
                    return true;
                }
            }
        }
        return freeSlots() > 0;
    }

    /**
     * Adiciona uma unidade do item: completa uma pilha do mesmo tipo ou ocupa o primeiro espaço livre.
     *
     * @return o índice do espaço usado, ou -1 se o inventário estiver cheio
     */
    /** Coloca uma pilha num espaço específico (restaurar o ponto de salvamento). */
    public void restoreSlot(int slot, Item item, int count) {
        if (slot < 0 || slot >= SIZE || item == null || count <= 0) {
            return;
        }
        ItemStack stack = new ItemStack(item, 1);
        if (count > 1) {
            stack.add(count - 1);
        }
        slots[slot] = stack;
    }

    public int add(Item item) {
        if (item.isStackable()) {
            for (int i = 0; i < SIZE; i++) {
                ItemStack stack = slots[i];
                if (stack != null && stack.getItem().isSameKind(item) && stack.add(1) == 1) {
                    return i;
                }
            }
        }
        for (int i = 0; i < SIZE; i++) {
            if (slots[i] == null) {
                slots[i] = new ItemStack(item, 1);
                return i;
            }
        }
        return -1;
    }

    /**
     * Remove uma unidade do espaço.
     *
     * @return o item removido, ou null se o espaço estiver vazio
     */
    public Item takeOne(int slot) {
        ItemStack stack = get(slot);
        if (stack == null) {
            return null;
        }
        if (stack.removeOne()) {
            slots[slot] = null;
        }
        return stack.getItem();
    }

    public ItemStack get(int slot) {
        checkSlot(slot);
        return slots[slot];
    }

    public boolean isEmpty(int slot) {
        return get(slot) == null;
    }

    public int freeSlots() {
        int free = 0;
        for (ItemStack stack : slots) {
            if (stack == null) {
                free++;
            }
        }
        return free;
    }

    public int usedSlots() {
        return SIZE - freeSlots();
    }

    /** Total de unidades de um tipo de item. */
    public int count(String itemId) {
        int total = 0;
        for (ItemStack stack : slots) {
            if (stack != null && stack.getItem().getId().equals(itemId)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    // ---------- Equipamentos ----------

    /**
     * Equipa o item do espaço. O item que estava equipado no mesmo tipo de espaço volta para o lugar dele
     * (troca direta, então nunca falta espaço).
     */
    public EquipResult equip(int slot) {
        ItemStack stack = get(slot);
        if (stack == null) {
            return EquipResult.EMPTY_SLOT;
        }
        if (!(stack.getItem() instanceof Equipment equipment)) {
            return EquipResult.NOT_EQUIPMENT;
        }
        Equipment previous = equipped.put(equipment.getSlot(), equipment);
        slots[slot] = previous == null ? null : new ItemStack(previous, 1);
        return EquipResult.EQUIPPED;
    }

    /**
     * Desequipa e guarda no primeiro espaço livre.
     *
     * @return verdadeiro se desequipou (falso se não havia item ou o inventário está cheio)
     */
    public boolean unequip(EquipmentSlot slot) {
        Equipment current = equipped.get(slot);
        if (current == null || freeSlots() == 0) {
            return false;
        }
        equipped.remove(slot);
        add(current);
        return true;
    }

    /** Equipa diretamente, sem passar pelo inventário (equipamento inicial). Devolve o que estava equipado. */
    public Equipment forceEquip(Equipment equipment) {
        return equipped.put(equipment.getSlot(), equipment);
    }

    public Equipment getEquipped(EquipmentSlot slot) {
        return equipped.get(slot);
    }

    // ---------- Bônus ----------

    public int getAttackBonus() {
        int total = 0;
        for (Equipment e : equipped.values()) {
            total += e.getAttackBonus();
        }
        return total;
    }

    public int getDefenseBonus() {
        int total = 0;
        for (Equipment e : equipped.values()) {
            total += e.getDefenseBonus();
        }
        return total;
    }

    public int getMaxHpBonus() {
        int total = 0;
        for (Equipment e : equipped.values()) {
            total += e.getMaxHpBonus();
        }
        return total;
    }

    /** Soma do bônus de um atributo em todos os equipamentos usados. */
    public double getAttributeBonus(Attribute attribute) {
        double total = 0;
        for (Equipment e : equipped.values()) {
            total += e.getAttributeBonus(attribute);
        }
        return total;
    }

    public ResonanceBonus getResonanceBonus() {
        ResonanceBonus total = ResonanceBonus.NONE;
        for (Equipment e : equipped.values()) {
            total = total.plus(e.getResonanceBonus());
        }
        return total;
    }

    // ---------- Poções ----------

    /** Quantas unidades do item ainda cabem (pilhas existentes + espaços livres). */
    public int capacityFor(Item item) {
        int capacity = 0;
        for (ItemStack stack : slots) {
            if (stack == null) {
                capacity += item.getMaxStack();
            } else if (item.isStackable() && stack.getItem().isSameKind(item)) {
                capacity += stack.getSpace();
            }
        }
        return capacity;
    }

    /** Unidades de poções de cura (as poções de efeito não entram no uso rápido). */
    public int countPotions() {
        int total = 0;
        for (ItemStack stack : slots) {
            if (stack != null && stack.getItem() instanceof Potion) {
                total += stack.getCount();
            }
        }
        return total;
    }

    /**
     * Escolhe a poção de cura para o uso rápido: a menor que recupera toda a vida que falta; se nenhuma bastar,
     * a maior. Poções proporcionais são avaliadas pela vida máxima informada.
     *
     * @return índice do espaço, ou -1 sem poções de cura
     */
    public int bestPotionSlot(int missingHp, int maxHp) {
        int best = -1;
        int bestHeal = 0;
        boolean bestCovers = false;
        for (int i = 0; i < SIZE; i++) {
            if (slots[i] == null || !(slots[i].getItem() instanceof Potion potion)) {
                continue;
            }
            int heal = potion.healFor(maxHp);
            boolean covers = heal >= missingHp;
            boolean better = best < 0
                    || (covers && !bestCovers)
                    || (covers && heal < bestHeal)
                    || (!covers && !bestCovers && heal > bestHeal);
            if (better) {
                best = i;
                bestHeal = heal;
                bestCovers = covers;
            }
        }
        return best;
    }

    /** Esvazia tudo (nova partida). */
    public void clear() {
        for (int i = 0; i < SIZE; i++) {
            slots[i] = null;
        }
        equipped.clear();
    }

    private static void checkSlot(int slot) {
        if (slot < 0 || slot >= SIZE) {
            throw new IndexOutOfBoundsException("Espaço inválido: " + slot);
        }
    }
}
