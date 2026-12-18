package dungeonzero.ui;

import dungeonzero.utils.GameConfig;

import java.awt.Rectangle;

/** Geometria das cartas de melhoria (desenho e mouse usam a mesma). */
public final class LevelUpLayout {

    public static final int CARD_WIDTH = 236;
    public static final int CARD_HEIGHT = 230;
    public static final int GAP = 22;
    public static final int TOP = 196;

    private LevelUpLayout() {
    }

    /** Carta {@code index} de {@code count} cartas centralizadas. */
    public static Rectangle card(int index, int count) {
        int total = count * CARD_WIDTH + (count - 1) * GAP;
        int x = (GameConfig.SCREEN_WIDTH - total) / 2 + index * (CARD_WIDTH + GAP);
        return new Rectangle(x, TOP, CARD_WIDTH, CARD_HEIGHT);
    }
}
