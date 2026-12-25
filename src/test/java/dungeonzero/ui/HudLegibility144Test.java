package dungeonzero.ui;

import dungeonzero.combat.ResonanceConfig;
import dungeonzero.core.GameManager;
import dungeonzero.items.Attribute;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.OptionsStore;
import dungeonzero.utils.AssetManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * HL01/HL03 (1.4.4, §9) — Legibilidade do HUD: o número da vida cabe no painel em qualquer tamanho de texto e com vida de
 * quatro dígitos (antes "195/195" passava da borda do painel); as linhas da dica do tutorial não se sobrepõem com texto ampliado. O tamanho mínimo do texto fica em
 * {@code core.HudScale144Test}.
 */
class HudLegibility144Test {

    @Test
    @DisplayName("HL01 — Vida \"195/195\" e \"1240/1240\", texto normal e texto 150%: o número fica dentro do painel e a barra não passa por baixo dele")
    void hpFitsPanel() throws Exception {
        Path dir = Files.createTempDirectory("dz-hl144");
        GameManager g = new GameManager(new InputHandler(), ResonanceConfig.DEFAULT, new OptionsStore(dir.resolve("options.properties")));
        g.newGame(4406);
        HUD hud = new HUD(new AssetManager());
        BufferedImage img = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        try {
            check(g, hud, img);
        } finally {
            VisualComfort.setTextScale(1.0);
        }
    }

    private static void check(GameManager g, HUD hud, BufferedImage img) {
        for (double scale : new double[]{1.0, 1.3, 1.5}) {
            for (int bonus : new int[]{0, 1100}) {
                VisualComfort.setTextScale(scale);
                if (bonus > 0) {
                    g.getPlayer().getAttributes().addLevelBonus(Attribute.MAX_HP, bonus, 0);
                    g.getPlayer().heal(100000);
                }
                Graphics2D gr = img.createGraphics();
                hud.render(gr, g);
                gr.dispose();
                int[] l = hud.lastHpLayout;
                int panelRight = 8 + HUD.leftPanelWidth();
                String where = "vida " + g.getPlayer().getHp() + "/" + g.getPlayer().getMaxHp() + " texto " + scale;
                assertTrue(l[2] + l[3] <= panelRight, where + ": número passa da borda");
                assertTrue(l[0] + l[1] < l[2], where + ": barra por baixo do número");
                assertTrue(l[1] >= HUD.MIN_BAR_WIDTH, where);
                if (bonus > 0) {
                    g.getPlayer().getAttributes().addLevelBonus(Attribute.MAX_HP, -bonus, 0);
                }
            }
        }
    }

    @Test
    @DisplayName("HL03 — Dica do tutorial com texto 100%/130%/150%: as linhas não se sobrepõem e não ficam mais altas do que a fonte pede (17 px no texto normal quando a fonte cabe)")
    void tutorialLinesDoNotOverlap() {
        Graphics2D g = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB).createGraphics();
        try {
            for (double scale : new double[]{1.0, 1.3, 1.5}) {
                VisualComfort.setTextScale(scale);
                java.awt.FontMetrics fm = g.getFontMetrics(VisualComfort.font(new java.awt.Font(java.awt.Font.MONOSPACED,
                        java.awt.Font.BOLD, 13)));
                int lh = TutorialOverlay.lineHeight(fm);
                assertTrue(lh >= fm.getAscent() + fm.getDescent(), "texto " + scale + ": linha " + lh);
                // texto normal: a linha não fica mais alta do que precisa — 17 px como antes, ou a altura da própria
                // fonte quando ela é maior (no Windows a monoespaçada negrito 13 tem 18 px: as linhas de 17 encostavam)
                assertTrue(lh <= Math.max(17, fm.getAscent() + fm.getDescent()), "texto " + scale + ": linha alta demais " + lh);
            }
        } finally {
            VisualComfort.setTextScale(1.0);
            g.dispose();
        }
    }
}
