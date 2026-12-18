package dungeonzero.ui;

import dungeonzero.utils.GameConfig;

import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * Retângulo da tela inteira nas coordenadas das telas de 960×640. Em tela cheia 16:9 essas telas ficam
 * centralizadas e o retângulo passa das bordas (x negativo e largura maior), para que o escurecimento de fundo de
 * menus, lojas e inventário cubra o monitor todo. Só a thread do jogo usa (definido pelo painel a cada quadro).
 */
public final class ScreenBounds {

    private static final Rectangle LOGICAL = new Rectangle(0, 0, GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT);
    private static Rectangle current = LOGICAL;

    private ScreenBounds() {
    }

    public static void set(Rectangle full) {
        current = new Rectangle(full);
    }

    public static void reset() {
        current = LOGICAL;
    }

    public static Rectangle full() {
        return new Rectangle(current);
    }

    /** Pinta a tela inteira com a cor atual do contexto. */
    public static void fill(Graphics2D g) {
        g.fill(current);
    }
}
