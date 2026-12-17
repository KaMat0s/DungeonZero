package dungeonzero.utils;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AssetManagerTest {

    private AssetManager assets;

    @BeforeEach
    void setUp() {
        assets = new AssetManager();
    }

    @Test
    @DisplayName("Herói tem 4 direções x 3 quadros em 32x32")
    void heroSprites() {
        for (String dir : new String[]{"down", "up", "left", "right"}) {
            for (int f = 0; f < 3; f++) {
                BufferedImage img = assets.hero(dir, f);
                assertEquals(GameConfig.TILE_SIZE, img.getWidth());
                assertEquals(GameConfig.TILE_SIZE, img.getHeight());
            }
        }
    }

    @Test
    @DisplayName("Esquerda é o espelho exato da direita")
    void leftMirrorsRight() {
        BufferedImage right = assets.hero("right", 0);
        BufferedImage left = assets.hero("left", 0);
        int w = right.getWidth();
        for (int y = 0; y < right.getHeight(); y++) {
            for (int x = 0; x < w; x++) {
                assertEquals(right.getRGB(x, y), left.getRGB(w - 1 - x, y));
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
