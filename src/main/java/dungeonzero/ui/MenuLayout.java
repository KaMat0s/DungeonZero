package dungeonzero.ui;

import dungeonzero.utils.GameConfig;

import java.awt.Rectangle;

/**
 * Geometria das telas de menu, compartilhada pelo desenho (ui) e pelo mouse (core.MenuController),
 * para o clique sempre cair onde o item foi desenhado.
 */
public final class MenuLayout {

    public static final int ITEM_WIDTH = 340;
    public static final int ITEM_HEIGHT = 40;
    public static final int ITEM_GAP = 8;
    public static final int PAUSE_TOP = 230;
    public static final int CONFIRM_TOP = 330;

    /** 1.3: 15 opções — painel mais alto e linhas mais baixas. 1.4: 18 opções, linhas de 29 px. */
    public static final Rectangle OPTIONS_PANEL = new Rectangle(180, 8, 600, 624);
    public static final int OPTIONS_TOP = 62;
    /** Painel de estatísticas e de créditos. */
    public static final Rectangle INFO_PANEL = new Rectangle(190, 80, 580, 480);
    public static final int OPTIONS_ROW = 29;
    public static final int ARROW = 22;
    /** Coluna dos valores (entre as setas) na tela de opções. */
    public static final int VALUE_LEFT = 540;
    public static final int VALUE_RIGHT = 722;

    private MenuLayout() {
    }

    /** Retângulo do item {@code index} de uma lista vertical (PAUSE, CONFIRM_NEW_GAME). */
    public static Rectangle listItem(MenuView.Screen screen, int index) {
        int top = screen == MenuView.Screen.PAUSE ? PAUSE_TOP : CONFIRM_TOP;
        int x = (GameConfig.SCREEN_WIDTH - ITEM_WIDTH) / 2;
        return new Rectangle(x, top + index * (ITEM_HEIGHT + ITEM_GAP), ITEM_WIDTH, ITEM_HEIGHT);
    }

    /** Linha inteira de uma opção. */
    public static Rectangle optionRow(int index) {
        return new Rectangle(OPTIONS_PANEL.x + 20, OPTIONS_TOP + index * OPTIONS_ROW,
                OPTIONS_PANEL.width - 40, OPTIONS_ROW - 4);
    }

    /** Seta "diminuir" da opção (à esquerda do valor). */
    public static Rectangle decrease(int index) {
        Rectangle row = optionRow(index);
        return new Rectangle(VALUE_LEFT - ARROW - 6, row.y + (row.height - ARROW) / 2, ARROW, ARROW);
    }

    /** Seta "aumentar" da opção (à direita do valor). */
    public static Rectangle increase(int index) {
        Rectangle row = optionRow(index);
        return new Rectangle(VALUE_RIGHT + 6, row.y + (row.height - ARROW) / 2, ARROW, ARROW);
    }
}
