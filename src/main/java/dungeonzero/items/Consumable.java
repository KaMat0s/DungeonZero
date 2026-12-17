package dungeonzero.items;

/**
 * Consumível empilhável (até 5 por espaço): poções de cura e poções de efeito temporário.
 * Cada consumível tem uma cor característica (RGB) usada no ícone e no HUD.
 */
public abstract class Consumable extends Item {

    public static final int MAX_STACK = 5;

    private final int tint;

    protected Consumable(String id, String name, String description, Rarity rarity, int basePrice, int tint) {
        super(id, name, description, rarity, basePrice);
        this.tint = tint;
    }

    @Override
    public ItemCategory getCategory() {
        return ItemCategory.POTION;
    }

    @Override
    public int getMaxStack() {
        return MAX_STACK;
    }

    /** Cor característica (0xRRGGBB). */
    public int getTint() {
        return tint;
    }
}
