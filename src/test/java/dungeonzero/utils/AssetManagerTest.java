package dungeonzero.utils;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AssetManagerTest {

    private AssetManager assets;

    @BeforeEach
    void setUp() {
        assets = new AssetManager();
    }

    @Test
    @DisplayName("Herói Modelo D (1.4.1): 4 direções x 4 quadros de caminhada, ~64 px de altura, pés na última linha")
    void heroSprites() {
        // 1.4.1: o herói passou a ser o "Modelo D" aprovado pelo usuário (antes: 3 quadros de 32x32)
        for (String dir : new String[]{"down", "up", "left", "right"}) {
            for (int f = 0; f < 4; f++) {
                BufferedImage img = assets.hero(dir, f);
                assertTrue(img.getHeight() >= 56 && img.getHeight() <= 72, dir + f + " altura " + img.getHeight());
                assertTrue(img.getWidth() <= 128, dir + f + " largura " + img.getWidth());
                boolean feet = false;
                for (int x = 0; x < img.getWidth(); x++) {
                    feet |= (img.getRGB(x, img.getHeight() - 1) >>> 24) != 0;
                }
                assertTrue(feet, "pés na última linha: " + dir + f);
            }
        }
    }

    @Test
    @DisplayName("Esquerda tem quadros próprios (armadura assimétrica da referência); golpes à esquerda sem espelho;"
            + " quadros ainda espelhados são o espelho exato")
    void leftMirrorsRight() {
        // 1.4.1: a referência aprovada desenha a esquerda à parte (ombreira e cachecol trocam de lado),
        // então a caminhada à esquerda NÃO é o espelho.
        // 1.4.2 (§3 do documento): os golpes à esquerda também deixaram de ser o espelho da direita (que trocava a
        // armadura assimétrica de lado) e usam os corpos da vista esquerda; o espelho ficou só na esquiva, na queda,
        // na poção e na conjuração (HeroAnim142Test HR01 cobre os golpes). Aqui: os quadros espelhados que restam
        // continuam sendo o espelho exato.
        BufferedImage right = assets.hero("right", 0);
        BufferedImage left = assets.hero("left", 0);
        boolean same = right.getWidth() == left.getWidth() && right.getHeight() == left.getHeight();
        if (same) {
            int diff = 0;
            for (int y = 0; y < right.getHeight(); y++) {
                for (int x = 0; x < right.getWidth(); x++) {
                    diff += right.getRGB(x, y) != left.getRGB(right.getWidth() - 1 - x, y) ? 1 : 0;
                }
            }
            same = diff == 0;
        }
        assertFalse(same, "esquerda desenhada à parte");
        HeroAtlas atlas = assets.heroAtlas();
        for (HeroAtlas.Frame f : atlas.clip("atk.SWORD.left.strikeA")) {
            assertFalse(f.body().startsWith("M:"), "golpe à esquerda sem espelho: " + f.body());
        }
        BufferedImage dodge = atlas.body("dodge_1").image();
        BufferedImage mirrored = atlas.body("M:dodge_1").image();
        int w = dodge.getWidth();
        assertEquals(w, mirrored.getWidth());
        for (int y = 0; y < dodge.getHeight(); y++) {
            for (int x = 0; x < w; x++) {
                assertEquals(dodge.getRGB(x, y), mirrored.getRGB(w - 1 - x, y));
            }
        }
    }

    @Test
    @DisplayName("Tiles do cenário existem no tamanho de tile")
    void tileSprites() {
        String[] keys = {"floor_0", "floor_1", "floor_2", "floor_3", "wall_face", "wall_top",
                "pillar", "torch_0", "torch_1"};
        for (String key : keys) {
            assertEquals(GameConfig.TILE_SIZE, assets.get(key).getWidth(), key);
        }
    }

    @Test
    @DisplayName("Texturas são determinísticas entre execuções")
    void deterministicTextures() {
        AssetManager other = new AssetManager();
        BufferedImage a = assets.get("floor_2");
        BufferedImage b = other.get("floor_2");
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                assertEquals(a.getRGB(x, y), b.getRGB(x, y));
            }
        }
    }

    @Test
    @DisplayName("Sprite inexistente gera erro claro")
    void unknownSprite() {
        assertThrows(IllegalArgumentException.class, () -> assets.get("dragao"));
    }
}
