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

    /** Define a escala atual (1,0 = 100%) sobre a tela lógica padrão (960×640). */
    public static void setScale(double scale) {
        set(GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT, scale);
    }

    /**
     * Define a tela lógica visível (em tela cheia 16:9 ela é mais larga que 960, e os painéis vão para os cantos do
     * monitor) e a escala da interface.
     */
    public static void set(int logicalWidth, int logicalHeight, double scale) {
        width = (int) Math.round(logicalWidth / scale);
        height = (int) Math.round(logicalHeight / scale);
    }

    /** Volta à tela lógica padrão sem escala. */
    public static void reset() {
        setScale(1.0);
    }

    public static int width() {
        return width;
    }

    public static int height() {
        return height;
    }
}
