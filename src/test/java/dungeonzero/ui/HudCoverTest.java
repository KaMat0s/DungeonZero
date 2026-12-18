package dungeonzero.ui;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** H03–H04 — Painéis do HUD saem da frente do personagem; posições da sala viram posições do HUD em tela cheia. */
class HudCoverTest {

    @Test
    @DisplayName("H03 — Personagem embaixo do painel de Ressonância (canto inferior direito): painel quase transparente")
    void panelFadesOverPlayer() {
        try {
            checkFade();
        } finally {
            HudFrame.reset();
        }
    }

    private void checkFade() {
        HudFrame.set(1138, 640, 1.0); // tela cheia 16:9: margens de 89 px dos lados da sala
        int x = HudFrame.width() - ResonanceHUD.PANEL_WIDTH - 8;
        int y = HudFrame.height() - ResonanceHUD.PANEL_HEIGHT - 8;
        HudFrame.setWorld(89, 0, new Rectangle(900, 560, 30, 50)); // canto inferior direito da sala
        assertTrue(HudFrame.covers(x, y, ResonanceHUD.PANEL_WIDTH, ResonanceHUD.PANEL_HEIGHT));
        Graphics2D g = new BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB).createGraphics();
        Composite old = HudFrame.fade(g, x, y, ResonanceHUD.PANEL_WIDTH, ResonanceHUD.PANEL_HEIGHT);
        AlphaComposite now = (AlphaComposite) g.getComposite();
        assertEquals(HudFrame.COVERED_ALPHA, now.getAlpha(), 1e-6);
        g.setComposite(old);

        HudFrame.setWorld(89, 0, new Rectangle(400, 300, 30, 50)); // meio da sala
        assertFalse(HudFrame.covers(x, y, ResonanceHUD.PANEL_WIDTH, ResonanceHUD.PANEL_HEIGHT));
        Composite before = g.getComposite();
        assertSame(before, HudFrame.fade(g, x, y, ResonanceHUD.PANEL_WIDTH, ResonanceHUD.PANEL_HEIGHT));
        assertSame(before, g.getComposite(), "longe do painel: opaco");
        g.dispose();
    }

    @Test
    @DisplayName("H04 — Posição da sala convertida para o HUD com margem da tela cheia e escala da interface")
    void roomToHud() {
        try {
            checkConversion();
        } finally {
            HudFrame.reset();
        }
    }

    private void checkConversion() {
        HudFrame.set(1138, 640, 1.3);
        HudFrame.setWorld(89, 0, new Rectangle(100, 100, 20, 20));
        assertEquals((100 + 89) / 1.3, HudFrame.toHudX(100), 1e-9);
        assertEquals(100 / 1.3, HudFrame.toHudY(100), 1e-9);
        assertEquals(Math.round(1138 / 1.3), HudFrame.width());
    }
}
