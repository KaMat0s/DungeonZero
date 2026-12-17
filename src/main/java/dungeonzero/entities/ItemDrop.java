package dungeonzero.entities;

import dungeonzero.items.Item;

import java.util.Objects;

/**
 * Item caído no chão (recompensa de inimigo, excedente de baú ou item descartado).
 * É coletado uma única vez ao encostar, se houver espaço no inventário.
 * Um item descartado só pode ser recolhido depois que o jogador sair de cima dele.
 */
public class ItemDrop extends Entity {

    public static final int SIZE = 18;

    private final Item item;
    private boolean collected;
    private boolean waitForPlayerToLeave;
    private double animationTime;
    private boolean fullWarningShown;

    public ItemDrop(double centerX, double centerY, Item item) {
        super(centerX - SIZE / 2.0, centerY - SIZE / 2.0, SIZE, SIZE);
        this.item = Objects.requireNonNull(item);
    }

    /** Item largado pelo jogador: não volta para o inventário enquanto ele estiver por cima. */
    public static ItemDrop discarded(double centerX, double centerY, Item item) {
        ItemDrop drop = new ItemDrop(centerX, centerY, item);
        drop.waitForPlayerToLeave = true;
        return drop;
    }

    @Override
    public void update(double deltaSeconds) {
        animationTime += deltaSeconds;
    }

    /** Pode ser coletado pelo jogador neste quadro? (também libera o item largado quando o jogador se afasta) */
    public boolean canBeCollectedBy(Player player) {
        boolean touching = intersects(player);
        if (waitForPlayerToLeave) {
            if (!touching) {
                waitForPlayerToLeave = false;
            }
            return false;
        }
        return !collected && touching;
    }

    /**
     * Marca como coletado.
     *
     * @return o item, ou null se já tinha sido coletado
     */
    public Item collect() {
        if (collected) {
            return null;
        }
        collected = true;
        return item;
    }

    /** Aviso de inventário cheio: mostrado uma vez por contato. Retorna verdadeiro se deve mostrar agora. */
    public boolean consumeFullWarning(boolean touching) {
        if (!touching) {
            fullWarningShown = false;
            return false;
        }
        if (fullWarningShown) {
            return false;
        }
        fullWarningShown = true;
        return true;
    }

    public Item getItem() {
        return item;
    }

    public boolean isCollected() {
        return collected;
    }

    public double getBobOffset() {
        return Math.sin(animationTime * 3) * 2;
    }

    /** Brilho pulsante (0 a 1) para destacar itens raros. */
    public double getGlow() {
        return 0.5 + 0.5 * Math.sin(animationTime * 4);
    }
}
