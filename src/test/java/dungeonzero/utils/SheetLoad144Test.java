package dungeonzero.utils;

import dungeonzero.animation.AnimationClip;
import dungeonzero.animation.AnimationLibrary;
import dungeonzero.animation.AnimationSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SL01–SL02 (1.4.4, §7) — Abertura das folhas de animação sem a cópia ARGB da folha inteira: os quadros recortados são
 * os mesmos de antes, pixel por pixel.
 */
class SheetLoad144Test {

    @Test
    @DisplayName("SL01 — A folha do Axioma (a maior) é usada como vem do PNG, sem cópia do tamanho da folha inteira")
    void noFullCopy() throws Exception {
        BufferedImage sheet = AssetManager.readSheet(AnimationLibrary.sheetPath("fdy_axioma"));
        assertTrue(AssetManager.alphaBand(sheet) >= 0, "alfa lido direto do raster");
        assertEquals(BufferedImage.TYPE_4BYTE_ABGR, sheet.getType(), "o PNG decodificado, não uma cópia ARGB");
    }

    @Test
    @DisplayName("SL02 — Quadros recortados iguais aos da abertura antiga em seis folhas (opacos idênticos; semitransparentes dentro do arredondamento antigo)")
    void framesUnchanged() throws Exception {
        AssetManager assets = new AssetManager();
        for (String name : new String[]{"fdy_axioma", "fdy_varkos", "boss_malakar", "golem", "crypt_keeper", "fdy_bell"}) {
            AnimationSet set = AnimationLibrary.get(name);
            BufferedImage old = oldWay(AnimationLibrary.sheetPath(name));
            int checked = 0;
            for (AnimationClip clip : set.getClips().values()) {
                for (int col = 0; col < clip.frames(); col += 3) {
                    AssetManager.AnimFrame f = assets.animationSprite(set, clip.row(), col, false, false);
                    int x0 = col * set.getCellWidth() + f.offX();
                    int y0 = clip.row() * set.getCellHeight() + f.offY();
                    BufferedImage img = f.image();
                    for (int y = 0; y < img.getHeight(); y += 2) {
                        for (int x = 0; x < img.getWidth(); x += 2) {
                            int a = old.getRGB(x0 + x, y0 + y);
                            int b = img.getRGB(x, y);
                            String where = name + " " + clip.name() + "#" + col + " (" + x + "," + y + ")";
                            assertEquals(a >>> 24, b >>> 24, where + " alfa");
                            if ((a >>> 24) == 255) {
                                assertEquals(a, b, where);
                            } else {
                                // semitransparente: a cópia antiga (drawImage) arredondava ±1 por canal; agora é o
                                // pixel exato do arquivo
                                int alpha = a >>> 24;
                                int tolerance = 1 + 255 / Math.max(1, alpha); // erro do pré-multiplicado cresce com pouco alfa
                                for (int sh = 0; sh <= 16; sh += 8) {
                                    assertTrue(Math.abs(((a >> sh) & 255) - ((b >> sh) & 255)) <= tolerance, where);
                                }
                            }
                        }
                    }
                    checked++;
                }
            }
            assertTrue(checked > 3, name);
        }
    }

    private static BufferedImage oldWay(String path) throws Exception {
        try (InputStream in = SheetLoad144Test.class.getResourceAsStream(path)) {
            BufferedImage read = ImageIO.read(in);
            BufferedImage argb = new BufferedImage(read.getWidth(), read.getHeight(), BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics g = argb.getGraphics();
            g.drawImage(read, 0, 0, null);
            g.dispose();
            return argb;
        }
    }
}
