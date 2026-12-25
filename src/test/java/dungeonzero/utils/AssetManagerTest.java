package dungeonzero.utils;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
    @DisplayName("Esquerda tem quadros próprios (armadura assimétrica da referência); golpes, esquiva, queda, poção e"
            + " ressonância à esquerda sem espelho")
    void leftMirrorsRight() {
        // 1.4.1: a referência aprovada desenha a esquerda à parte (ombreira e cachecol trocam de lado),
        // então a caminhada à esquerda NÃO é o espelho.
        // 1.4.2 (§3): os golpes à esquerda deixaram de ser o espelho da direita e usam os corpos da vista esquerda.
        // 1.4.3 (§3): a esquiva, a queda, a poção e a ativação de ressonância ganharam quadros próprios nas quatro
        // direções, então o atlas não tem mais nenhum quadro espelhado ("M:") — antes este teste comparava o espelho
        // exato de dodge_1, quadro que deixou de existir.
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
        for (String clip : new String[]{"atk.SWORD.left.strikeA", "dodge.left", "death.left", "potion.left",
                "cast.left"}) {
            HeroAtlas.Frame[] frames = atlas.clip(clip);
            assertNotNull(frames, clip);
            for (HeroAtlas.Frame f : frames) {
                assertFalse(f.body().startsWith("M:"), clip + " sem espelho: " + f.body());
                assertTrue(f.body().contains("left"), clip + " usa corpo da vista esquerda: " + f.body());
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
