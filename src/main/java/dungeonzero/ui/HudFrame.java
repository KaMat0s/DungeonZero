package dungeonzero.ui;

import dungeonzero.utils.GameConfig;

/**
 * Tamanho virtual da tela para a interface (HUD). Com a escala da interface acima de 100%, o desenho é ampliado
 * e a área virtual diminui na mesma proporção: os painéis continuam presos aos cantos e nada sai da tela.
 */
public final class HudFrame {

    private static int width = GameConfig.SCREEN_WIDTH;
    private static int height = GameConfig.SCREEN_HEIGHT;

    private HudFrame() {
    }

    /** Define a escala atual (1,0 = 100%). */
    public static void setScale(double scale) {
        width = (int) Math.round(GameConfig.SCREEN_WIDTH / scale);
        height = (int) Math.round(GameConfig.SCREEN_HEIGHT / scale);
    }

    public static int width() {
        return width;
    }

    public static int height() {
        return height;
    }
}
