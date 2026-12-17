package dungeonzero.dungeon;

/**
 * Fonte de cura da sala especial. Recupera parte da vida máxima uma única vez;
 * se o jogador já está com a vida cheia, a fonte não é gasta.
 */
public class Fountain {

    /** Fração da vida máxima recuperada. */
    public static final double HEAL_FRACTION = 0.5;

    private final int col;
    private final int row;
    private boolean used;

    public Fountain(int col, int row) {
        this.col = col;
        this.row = row;
    }

    /** Quanto a fonte cura para a vida máxima informada. */
    public int healAmountFor(int maxHp) {
        return (int) Math.round(maxHp * HEAL_FRACTION);
    }

    public void markUsed() {
        used = true;
    }

    public boolean isUsed() {
        return used;
    }

    public int getCol() {
        return col;
    }

    public int getRow() {
        return row;
    }
}
