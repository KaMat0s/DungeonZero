package dungeonzero.ui;

import java.awt.Rectangle;

/**
 * Geometria compartilhada das interfaces dos mercadores. A mesma geometria é usada para desenhar e para
 * interpretar cliques do mouse, então área clicável e área desenhada são sempre idênticas.
 */
public final class ShopLayout {

    public static final Rectangle PANEL = new Rectangle(24, 20, 912, 600);
    /** Retrato (imagem individual oficial de cada mercador, ampliada 2x, apoiada na base). */
    public static final Rectangle PORTRAIT = new Rectangle(44, 44, 180, 150);
    public static final Rectangle SPEECH = new Rectangle(44, 262, 252, 200);
    public static final int CONTENT_X = 316;
    public static final int CONTENT_TOP = 112;
    public static final int MENU_ROW_HEIGHT = 50;
    public static final int MENU_ROW_GAP = 10;
    public static final int LIST_ROW_HEIGHT = 40;
    public static final int LIST_ROW_GAP = 4;
    public static final int LIST_WIDTH = 300;
    public static final int MAX_LIST_ROWS = 10;
    public static final Rectangle DETAIL = new Rectangle(628, 146, 292, 384);
    public static final Rectangle PRIMARY = new Rectangle(628, 540, 140, 36);
    public static final Rectangle SECONDARY = new Rectangle(780, 540, 140, 36);
    public static final Rectangle QUANTITY_MINUS = new Rectangle(644, 410, 36, 30);
    public static final Rectangle QUANTITY_PLUS = new Rectangle(756, 410, 36, 30);
    public static final int TAB_WIDTH = 196;
    public static final int TAB_HEIGHT = 30;

    private ShopLayout() {
    }

    public static Rectangle menuRow(int index) {
        return new Rectangle(CONTENT_X, CONTENT_TOP + 16 + index * (MENU_ROW_HEIGHT + MENU_ROW_GAP), 360,
                MENU_ROW_HEIGHT);
    }

    /** Linha de lista (abaixo das abas quando a tela tiver abas). */
    public static Rectangle listRow(int index, boolean withTabs) {
        int top = CONTENT_TOP + (withTabs ? TAB_HEIGHT + 8 : 0);
        return new Rectangle(CONTENT_X, top + index * (LIST_ROW_HEIGHT + LIST_ROW_GAP), LIST_WIDTH, LIST_ROW_HEIGHT);
    }

    /** Abas das combinações no Ateliê (Ruptura, Véu, Colapso). */
    public static Rectangle tab(int index) {
        return new Rectangle(CONTENT_X + index * (TAB_WIDTH + 6), CONTENT_TOP - 6, TAB_WIDTH, TAB_HEIGHT);
    }

    /** Índice da linha sob o ponto, ou -1. */
    public static int listIndexAt(int x, int y, int rows, boolean withTabs) {
        for (int i = 0; i < Math.min(rows, MAX_LIST_ROWS); i++) {
            if (listRow(i, withTabs).contains(x, y)) {
                return i;
            }
        }
        return -1;
    }

    public static int menuIndexAt(int x, int y, int rows) {
        for (int i = 0; i < rows; i++) {
            if (menuRow(i).contains(x, y)) {
                return i;
            }
        }
        return -1;
    }

    public static int tabAt(int x, int y, int tabs) {
        for (int i = 0; i < tabs; i++) {
            if (tab(i).contains(x, y)) {
                return i;
            }
        }
        return -1;
    }
}
