package dungeonzero.items;

import java.util.Objects;

/** Um espaço ocupado do inventário: item e quantidade (1 para equipamentos, até 5 para poções). */
public final class ItemStack {

    private final Item item;
    private int count;

    public ItemStack(Item item, int count) {
        this.item = Objects.requireNonNull(item);
        if (count < 1 || count > item.getMaxStack()) {
            throw new IllegalArgumentException("Quantidade inválida: " + count);
        }
        this.count = count;
    }

    public Item getItem() {
        return item;
    }

    public int getCount() {
        return count;
    }

    public int getSpace() {
        return item.getMaxStack() - count;
    }

    /** Adiciona até {@code amount} unidades; retorna quantas couberam. */
    int add(int amount) {
        int added = Math.min(amount, getSpace());
        count += added;
        return added;
    }

    /** Remove uma unidade; retorna verdadeiro se a pilha ficou vazia. */
    boolean removeOne() {
        count--;
        return count == 0;
    }
}
