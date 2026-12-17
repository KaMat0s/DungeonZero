package dungeonzero.utils;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PixelArtTest {

    @Test
    @DisplayName("'.' é transparente e letras usam a paleta")
    void gridToImage() {
        BufferedImage img = PixelArt.fromGrid(new String[]{"K.", ".R"}, Palette.SPRITE_COLORS);
        assertEquals(0, img.getRGB(1, 0) >>> 24);
        assertEquals(Palette.SPRITE_COLORS.get('K').getRGB(), img.getRGB(0, 0));
        assertEquals(Palette.SPRITE_COLORS.get('R').getRGB(), img.getRGB(1, 1));
    }

    @Test
    @DisplayName("Escala por vizinho mais próximo forma blocos nítidos")
    void nearestNeighborScale() {
        BufferedImage img = PixelArt.scale(PixelArt.fromGrid(new String[]{"KR"}, Palette.SPRITE_COLORS), 2);
        assertEquals(4, img.getWidth());
        assertEquals(2, img.getHeight());
        assertEquals(img.getRGB(0, 0), img.getRGB(1, 1));
        assertEquals(img.getRGB(2, 0), img.getRGB(3, 1));
    }

    @Test
    @DisplayName("Grades irregulares e cores desconhecidas são rejeitadas")
    void invalidGrids() {
        assertThrows(IllegalArgumentException.class,
                () -> PixelArt.fromGrid(new String[]{"KK", "K"}, Palette.SPRITE_COLORS));
        assertThrows(IllegalArgumentException.class,
                () -> PixelArt.fromGrid(new String[]{"K%"}, Palette.SPRITE_COLORS));
        assertThrows(IllegalArgumentException.class,
                () -> PixelArt.scale(new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB), 0));
    }

    @Test
    @DisplayName("Todas as grades de SpriteData são válidas")
    void allSpriteDataValid() {
        String[][] all = {SpriteData.HERO_DOWN_0, SpriteData.HERO_DOWN_1, SpriteData.HERO_DOWN_2,
                SpriteData.HERO_UP_0, SpriteData.HERO_UP_1, SpriteData.HERO_UP_2,
                SpriteData.HERO_RIGHT_0, SpriteData.HERO_RIGHT_1, SpriteData.HERO_RIGHT_2,
                SpriteData.PILLAR, SpriteData.TORCH_0, SpriteData.TORCH_1,
                SpriteData.ICON_HEART, SpriteData.ICON_SWORD, SpriteData.ICON_SHIELD,
                SpriteData.SYMBOL_RED, SpriteData.SYMBOL_BLUE, SpriteData.SYMBOL_GRAY,
                SpriteData.EXCLAIM, SpriteData.FROST, SpriteData.RUNE};
        for (String[] grid : all) {
            PixelArt.fromGrid(grid, Palette.SPRITE_COLORS);
        }
    }
}
