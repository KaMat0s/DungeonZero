package dungeonzero.entities;

import dungeonzero.entities.npc.Merchant;
import dungeonzero.entities.npc.MerchantProfile;
import dungeonzero.entities.pets.KomodoDragon;
import dungeonzero.shop.MerchantId;
import dungeonzero.utils.AssetManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MR01–MR04 — Mercadores 1.4.1: respiração em quatro tempos, gesto de trabalho de cada um (frasco do Luke, adaga da
 * Chloe, frequências da Chrys) sem redesenhar o personagem, e o dragão-de-komodo com mais quadros.
 */
class Merchants141Test {

    private static final AssetManager ASSETS = new AssetManager();
    private static final double DT = 1 / 60.0;

    private static int same(BufferedImage a, BufferedImage b) {
        int n = 0;
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                n += a.getRGB(x, y) == b.getRGB(x, y) ? 1 : 0;
            }
        }
        return n;
    }

    /**
     * Semelhança tolerante a deslocamento de 1 px (respiração, inclinação, aceno movem partes inteiras da arte): um
     * pixel conta se for igual ao da arte base no mesmo lugar ou num vizinho direto.
     */
    private static double similar(BufferedImage base, BufferedImage frame) {
        int n = 0;
        int total = 0;
        for (int y = 0; y < frame.getHeight(); y++) {
            for (int x = 0; x < frame.getWidth(); x++) {
                int c = frame.getRGB(x, y);
                if ((c >>> 24) == 0 && (base.getRGB(x, y) >>> 24) == 0) {
                    continue;
                }
                total++;
                boolean ok = false;
                for (int[] d : new int[][]{{0, 0}, {0, 1}, {0, -1}, {1, 0}, {-1, 0}}) {
                    int bx = x + d[0];
                    int by = y + d[1];
                    ok |= bx >= 0 && by >= 0 && bx < base.getWidth() && by < base.getHeight() && base.getRGB(bx, by) == c;
                }
                n += ok ? 1 : 0;
            }
        }
        return n / (double) total;
    }

    private static int count(BufferedImage img, java.util.function.IntPredicate rgb) {
        int n = 0;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int c = img.getRGB(x, y);
                n += (c >>> 24) > 0 && rgb.test(c & 0xFFFFFF) ? 1 : 0;
            }
        }
        return n;
    }

    @Test
    @DisplayName("MR01 — Respiração em 4 quadros e gesto de trabalho em 4 quadros, do mesmo tamanho, mudando pouco da arte aprovada")
    void framesPreserveArt() {
        for (MerchantProfile profile : MerchantProfile.values()) {
            String prefix = profile.getSpritePrefix();
            BufferedImage idle = ASSETS.original(prefix + "_idle_0");
            String work = profile.getWorkGesture();
            assertNotNull(work, prefix);
            assertEquals(4, MerchantProfile.framesOf("idle"));
            assertEquals(4, MerchantProfile.framesOf(work));
            for (String anim : new String[]{"idle", work}) {
                for (int f = 0; f < 4; f++) {
                    BufferedImage frame = ASSETS.original(prefix + "_" + anim + "_" + f);
                    assertNotNull(frame, prefix + "_" + anim + "_" + f);
                    assertEquals(idle.getWidth(), frame.getWidth());
                    assertEquals(idle.getHeight(), frame.getHeight());
                    double kept = similar(idle, frame);
                    assertTrue(kept >= 0.88, prefix + "_" + anim + "_" + f + " não é a mesma arte: " + kept);
                }
            }
            // O gesto de trabalho desenha algo (objeto ou frequências) em todos os quadros com o objeto.
            int changed = 0;
            for (int f = 0; f < 4; f++) {
                changed += same(idle, ASSETS.original(prefix + "_" + work + "_" + f)) < idle.getWidth() * idle.getHeight()
                        ? 1 : 0;
            }
            assertEquals(4, changed, prefix);
        }
    }

    @Test
    @DisplayName("MR02 — Identidade preservada: cabelo azul da Chloe, frasco vermelho do Luke e as três cores de Ressonância da Chrys")
    void identity() {
        BufferedImage chloe = ASSETS.original("chloe_idle_0");
        int blue = count(chloe, c -> ((c & 0xFF) > 150) && ((c >> 16 & 0xFF) < 90));
        assertTrue(blue >= 20, "cabelo azul na arte base: " + blue);
        for (int f = 0; f < 4; f++) {
            int b = count(ASSETS.original("chloe_whet_" + f), c -> ((c & 0xFF) > 150) && ((c >> 16 & 0xFF) < 90));
            assertTrue(b >= blue * 0.9, "cabelo azul preservado no quadro " + f);
        }
        int red = count(ASSETS.original("luke_potion_1"), c -> c == 0xC62840);
        assertTrue(red >= 3, "líquido do frasco");
        BufferedImage weave = ASSETS.original("chrys_weave_1");
        for (int color : new int[]{0xE23434, 0x54AAFF, 0xC4CAD6}) {
            assertTrue(count(weave, c -> c == color) >= 4, "frequência " + Integer.toHexString(color));
        }
    }

    @Test
    @DisplayName("MR03 — Em dois minutos cada mercador faz o gesto de trabalho e passa pelos quatro quadros; toda chave existe")
    void workGesturePlays() {
        for (MerchantId id : MerchantId.values()) {
            Merchant m = new Merchant(id, 100, 100, 100, 130, 101, 7);
            Set<String> keys = new HashSet<>();
            for (int i = 0; i < 60 * 120; i++) {
                m.update(DT);
                String key = m.getSpriteKey();
                assertTrue(ASSETS.has(key), key);
                keys.add(key);
            }
            String work = m.getProfile().getWorkGesture();
            for (int f = 0; f < 4; f++) {
                assertTrue(keys.contains(m.getProfile().getSpritePrefix() + "_" + work + "_" + f), id + " " + f);
                assertTrue(keys.contains(m.getProfile().getSpritePrefix() + "_idle_" + f), id + " respiração " + f);
            }
        }
    }

    @Test
    @DisplayName("MR04 — Komodo: respiração em 4 tempos, cauda em 4, língua em 3; quadros válidos em todos os estados")
    void komodo() {
        KomodoDragon k = new KomodoDragon(new Rectangle2D.Double(0, 0, 400, 200), 100, 100, 3);
        Set<String> keys = new HashSet<>();
        for (int i = 0; i < 60 * 90; i++) {
            k.update(DT, i < 60 * 60 ? Double.NaN : 130, 105);
            String key = k.getSpriteKey();
            assertTrue(ASSETS.has(key), key);
            keys.add(key);
        }
        for (String expected : new String[]{"komodo_rest_0", "komodo_rest_1", "komodo_rest_2", "komodo_rest_3",
                "komodo_tail_1", "komodo_tongue_2"}) {
            assertTrue(keys.contains(expected), expected + " em " + keys);
        }
    }
}
