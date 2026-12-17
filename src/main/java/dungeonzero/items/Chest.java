package dungeonzero.items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Baú de uma sala de tesouro. Fica em um tile (é sólido) e só pode ser aberto uma vez:
 * a segunda tentativa não entrega nada.
 */
public class Chest {

    private final int col;
    private final int row;
    private final List<Item> contents = new ArrayList<>();
    private int gold;
    private boolean opened;

    public Chest(int col, int row) {
        this.col = col;
        this.row = row;
    }

    /** Define o conteúdo (antes de abrir). */
    public void fill(List<Item> items, int goldAmount) {
        if (opened) {
            throw new IllegalStateException("Baú já aberto");
        }
        if (goldAmount < 0) {
            throw new IllegalArgumentException("Ouro negativo");
        }
        contents.clear();
        contents.addAll(items);
        gold = goldAmount;
    }

    /**
     * Abre o baú.
     *
     * @return o conteúdo (vazio se já estava aberto)
     */
    public List<Item> open() {
        if (opened) {
            return List.of();
        }
        opened = true;
        List<Item> out = new ArrayList<>(contents);
        contents.clear();
        return out;
    }

    /** Ouro do baú; entregue uma única vez, na abertura. */
    public int takeGold() {
        int amount = gold;
        gold = 0;
        return amount;
    }

    public boolean isOpened() {
        return opened;
    }

    public List<Item> peekContents() {
        return Collections.unmodifiableList(contents);
    }

    public int getGold() {
        return gold;
    }

    public int getCol() {
        return col;
    }

    public int getRow() {
        return row;
    }
}
