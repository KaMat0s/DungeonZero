package dungeonzero.items;

import java.util.List;
import java.util.Objects;

/**
 * Item da masmorra. Itens com o mesmo identificador são do mesmo tipo (e podem formar pilhas, se empilháveis).
 * Instâncias são imutáveis; a quantidade fica na {@link ItemStack}. Todo item tem um preço base positivo.
 */
public abstract class Item {

    private final String id;
    private final String name;
    private final String description;
    private final Rarity rarity;
    private final int basePrice;

    /**
     * @param basePrice preço base em ouro (preço de compra nos mercadores; a revenda é uma fração dele)
     */
    protected Item(String id, String name, String description, Rarity rarity, int basePrice) {
        this.id = Objects.requireNonNull(id);
        this.name = Objects.requireNonNull(name);
        this.description = Objects.requireNonNull(description);
        this.rarity = Objects.requireNonNull(rarity);
        if (basePrice <= 0) {
            throw new IllegalArgumentException("Preço base deve ser positivo: " + id);
        }
        this.basePrice = basePrice;
    }

    public abstract ItemCategory getCategory();

    /** Linhas de efeito mostradas no inventário (ex.: "+5 de ataque"). */
    public abstract List<String> getEffectLines();

    /** Quantidade máxima por espaço do inventário. */
    public int getMaxStack() {
        return 1;
    }

    public boolean isStackable() {
        return getMaxStack() > 1;
    }

    /** Mesmo tipo de item (mesmo identificador do catálogo). */
    public boolean isSameKind(Item other) {
        return other != null && id.equals(other.id);
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Rarity getRarity() {
        return rarity;
    }

    /** Preço base em ouro. */
    public int getBasePrice() {
        return basePrice;
    }

    /** Chave do sprite no AssetManager (igual ao identificador). */
    public String getSpriteKey() {
        return id;
    }

    @Override
    public String toString() {
        return name;
    }
}
