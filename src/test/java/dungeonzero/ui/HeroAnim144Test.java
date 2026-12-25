package dungeonzero.ui;

import dungeonzero.utils.HeroAtlas;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * HQ01–HQ03 (1.4.4, §1) — Queda sem corte nem achatamento e poção com o frasco na boca. Na 1.4.3 o corpo deitado
 * girava em volta dos pés e saía da célula (cabeça e capa cortadas) e o tronco era achatado (escala vertical 0,86–0,9);
 * na poção o braço de frente/costas abria para fora e, de lado, o frasco flutuava sem braço.
 */
class HeroAnim144Test {

    private static final HeroAtlas ATLAS = new HeroAtlas();
    private static final String[] VIEWS = {"down", "up", "right", "left"};

    private static int[] bbox(BufferedImage img) {
        int x0 = img.getWidth();
        int y0 = img.getHeight();
        int x1 = -1;
        int y1 = -1;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if ((img.getRGB(x, y) >>> 24) > 0) {
                    x0 = Math.min(x0, x);
                    y0 = Math.min(y0, y);
                    x1 = Math.max(x1, x);
                    y1 = Math.max(y1, y);
                }
            }
        }
        return new int[]{x0, y0, x1, y1};
    }

    @Test
    @DisplayName("HQ01 — Queda: nenhum quadro encosta na borda da célula (nada cortado) e o corpo deitado fica deitado de verdade")
    void fallInsideCell() {
        int ax = -ATLAS.body("idle_down_0").offX() + 0; // âncora em relação ao canto do recorte do quadro parado
        for (String v : VIEWS) {
            for (int k = 0; k < 4; k++) {
                HeroAtlas.Body b = ATLAS.body("death_" + v + "_" + k);
                int left = b.offX();
                int right = b.offX() + b.image().getWidth();
                int top = b.offY();
                int cellLeft = -anchorX();
                int cellRight = ATLAS.cellWidth() - anchorX();
                int cellTop = -anchorY();
                assertTrue(left > cellLeft, "death_" + v + "_" + k + " cortado à esquerda");
                assertTrue(right < cellRight, "death_" + v + "_" + k + " cortado à direita");
                assertTrue(top > cellTop, "death_" + v + "_" + k + " cortado em cima");
            }
            int[] lying = bbox(ATLAS.body("death_" + v + "_3").image());
            int w = lying[2] - lying[0] + 1;
            int h = lying[3] - lying[1] + 1;
            assertTrue(w > 1.6 * h, "death_" + v + "_3 deitado: " + w + "x" + h);
        }
        assertTrue(ax >= 0);
    }

    @Test
    @DisplayName("HQ02 — Ao cair de joelhos o tronco mantém a altura (só as pernas dobram): não há corpo achatado")
    void kneelKeepsTorso() {
        for (String v : VIEWS) {
            int[] idle = bbox(ATLAS.body("idle_" + v + "_0").image());
            int[] kneel = bbox(ATLAS.body("death_" + v + "_1").image());
            int idleH = idle[3] - idle[1] + 1;
            int kneelH = kneel[3] - kneel[1] + 1;
            // pernas (~18 px) encurtam pela metade: o quadro perde ~8 px, nunca os 10%+ do corpo inteiro achatado
            assertTrue(kneelH >= idleH - 11 && kneelH <= idleH - 4, v + ": parado " + idleH + " x de joelhos " + kneelH);
        }
    }

    @Test
    @DisplayName("HQ03 — Poção: no gole o frasco fica na altura da cabeça e o braço não abre para fora do corpo")
    void potionAtMouth() {
        for (String v : VIEWS) {
            HeroAtlas.Body idle = ATLAS.body("idle_" + v + "_0");
            HeroAtlas.Body sip = ATLAS.body("potion_" + v + "_1");
            int[] ib = bbox(idle.image());
            int[] sb = bbox(sip.image());
            int idleTop = idle.offY() + ib[1];
            int idleH = ib[3] - ib[1] + 1;
            int[] flask = findFlask(sip.image());
            if (!v.equals("up")) { // de costas o frasco fica atrás da cabeça
                assertTrue(flask != null, v + ": frasco visível no gole");
                int fy = sip.offY() + flask[1];
                assertTrue(fy <= idleTop + idleH * 0.42, v + ": frasco na altura da cabeça (y=" + fy + ", topo=" + idleTop + ")");
            }
            int idleW = ib[2] - ib[0] + 1;
            int sipW = sb[2] - sb[0] + 1;
            assertTrue(sipW <= idleW + 12, v + ": braço abriu para fora (" + idleW + " -> " + sipW + ")");
        }
    }

    /** Pixel do vidro do frasco (vermelho vivo 230,60,70 desenhado pela ferramenta). */
    private static int[] findFlask(BufferedImage img) {
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int c = img.getRGB(x, y);
                if ((c >>> 24) > 0 && ((c >> 16) & 255) == 230 && ((c >> 8) & 255) == 60 && (c & 255) == 70) {
                    return new int[]{x, y};
                }
            }
        }
        return null;
    }

    private static int anchorX() {
        return Integer.parseInt(prop("anchor").split(",")[0].trim());
    }

    private static int anchorY() {
        return Integer.parseInt(prop("anchor").split(",")[1].trim());
    }

    private static String prop(String key) {
        try (java.io.InputStream in = HeroAnim144Test.class.getResourceAsStream("/assets/hero/hero_frames.properties")) {
            java.util.Properties p = new java.util.Properties();
            p.load(in);
            return p.getProperty(key);
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
