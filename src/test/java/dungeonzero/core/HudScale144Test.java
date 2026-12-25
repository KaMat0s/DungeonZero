package dungeonzero.core;

import dungeonzero.systems.GameOptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * HL02 (1.4.4, §9) — Com a escala real do HUD ({@link GamePanel#layout}), o menor texto do HUD (rótulos da
 * ressonância e do tutorial, 10 px lógicos) fica com pelo menos 10 px na tela em todas as janelas das opções e nas
 * telas cheias comuns (inclusive 21:9 e 4:3/5:4). Os 9 px das letras dentro dos ícones de botão não contam (são
 * parte do desenho do ícone).
 */
class HudScale144Test {

    private static final int SMALLEST_HUD_TEXT = 10;

    @Test
    @DisplayName("HL02 — Menor texto do HUD ≥ 10 px na tela em 960x640…3840x2160 (escala do próprio jogo)")
    void smallestTextStaysReadable() {
        int[][] fullscreen = {{1280, 1024}, {1366, 768}, {1920, 1080}, {2560, 1080}, {2560, 1440}, {3840, 2160}};
        for (int[][] set : new int[][][]{GameOptions.WINDOW_SIZES, fullscreen}) {
            for (int[] r : set) {
                double px = SMALLEST_HUD_TEXT * GamePanel.layout(r[0], r[1]).hudScale();
                assertTrue(px >= SMALLEST_HUD_TEXT - 0.01, r[0] + "x" + r[1] + ": " + px + " px");
            }
        }
    }
}
