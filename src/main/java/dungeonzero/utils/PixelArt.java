package dungeonzero.utils;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.Map;

/**
 * Utilitários para construir e transformar imagens de pixel art sem suavização.
 */
public final class PixelArt {

    private PixelArt() {
    }

    /**
     * Converte uma grade de caracteres em imagem. '.' e ' ' são transparentes.
     *
     * @throws IllegalArgumentException se a grade estiver vazia, irregular ou usar cor desconhecida
     */
    public static BufferedImage fromGrid(String[] grid, Map<Character, Color> palette) {
        if (grid == null || grid.length == 0 || grid[0].isEmpty()) {
            throw new IllegalArgumentException("Grade de sprite vazia");
        }
        int width = grid[0].length();
        BufferedImage image = new BufferedImage(width, grid.length, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < grid.length; y++) {
            String row = grid[y];
            if (row.length() != width) {
                throw new IllegalArgumentException(
                        "Linha " + y + " com largura " + row.length() + ", esperado " + width);
            }
            for (int x = 0; x < width; x++) {
                char c = row.charAt(x);
                if (c == '.' || c == ' ') {
                    continue;
                }
                Color color = palette.get(c);
                if (color == null) {
                    throw new IllegalArgumentException("Cor desconhecida '" + c + "' na linha " + y);
                }
                image.setRGB(x, y, color.getRGB());
            }
        }
        return image;
    }

    /** Amplia a imagem por um fator inteiro usando vizinho mais próximo (pixels nítidos). */
    public static BufferedImage scale(BufferedImage source, int factor) {
        if (factor < 1) {
            throw new IllegalArgumentException("Fator de escala inválido: " + factor);
        }
        int w = source.getWidth();
        int h = source.getHeight();
        BufferedImage result = new BufferedImage(w * factor, h * factor, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h * factor; y++) {
            for (int x = 0; x < w * factor; x++) {
                result.setRGB(x, y, source.getRGB(x / factor, y / factor));
            }
        }
        return result;
    }

    /** Espelha a imagem horizontalmente (usado para gerar a direção esquerda a partir da direita). */
    public static BufferedImage flipHorizontal(BufferedImage source) {
        int w = source.getWidth();
        int h = source.getHeight();
        BufferedImage result = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                result.setRGB(w - 1 - x, y, source.getRGB(x, y));
            }
        }
        return result;
    }

    /** Gira a imagem 90° no sentido horário. */
    public static BufferedImage rotateClockwise(BufferedImage source) {
        int w = source.getWidth();
        int h = source.getHeight();
        BufferedImage result = new BufferedImage(h, w, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                result.setRGB(h - 1 - y, x, source.getRGB(x, y));
            }
        }
        return result;
    }

    /** Silhueta branca com a mesma transparência (usada no "flash" de dano). */
    public static BufferedImage whiteSilhouette(BufferedImage source) {
        int w = source.getWidth();
        int h = source.getHeight();
        BufferedImage result = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int alpha = source.getRGB(x, y) >>> 24;
                if (alpha > 0) {
                    result.setRGB(x, y, (alpha << 24) | 0xFFFFFF);
                }
            }
        }
        return result;
    }

    /** Silhueta em uma cor só, mantendo a forma e aplicando a opacidade indicada (0 a 255). */
    public static BufferedImage tintedSilhouette(BufferedImage source, Color color, int alpha) {
        int w = source.getWidth();
        int h = source.getHeight();
        BufferedImage result = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int rgb = color.getRGB() & 0xFFFFFF;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if ((source.getRGB(x, y) >>> 24) > 0) {
                    result.setRGB(x, y, (alpha << 24) | rgb);
                }
            }
        }
        return result;
    }
}
