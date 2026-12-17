package dungeonzero.utils;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * Gera texturas de tiles (16x16) de forma determinística: piso de pedra, face e topo de parede.
 * As sementes são fixas para que o visual seja idêntico em toda execução.
 */
public final class TileTextures {

    public static final int FLOOR_VARIANTS = 4;
    private static final int SIZE = 16;

    private static final Color[] FLOOR_BASE = {
            new Color(58, 51, 72), new Color(54, 47, 67), new Color(62, 55, 77)
    };
    private static final Color FLOOR_MORTAR = new Color(34, 29, 44);
    private static final Color FLOOR_HIGHLIGHT = new Color(76, 68, 92);
    private static final Color FLOOR_DARK = new Color(45, 39, 57);
    private static final Color FLOOR_CRACK = new Color(28, 23, 36);
    private static final Color BONE = new Color(196, 186, 164);
    private static final Color BONE_SHADE = new Color(132, 122, 110);

    private static final Color BRICK_BASE = new Color(74, 64, 88);
    private static final Color BRICK_ALT = new Color(68, 58, 81);
    private static final Color BRICK_HIGHLIGHT = new Color(92, 81, 108);
    private static final Color BRICK_MORTAR = new Color(36, 30, 46);
    private static final Color WALL_LIP = new Color(104, 92, 122);

    private static final Color WALL_TOP = new Color(28, 23, 36);
    private static final Color WALL_TOP_LIGHT = new Color(35, 29, 45);
    private static final Color WALL_TOP_DARK = new Color(22, 18, 29);

    private TileTextures() {
    }

    /**
     * Piso de lajes de pedra. Variantes: 0 e 1 lisas, 2 rachada, 3 com fragmentos de ossos.
     */
    public static BufferedImage floor(int variant) {
        if (variant < 0 || variant >= FLOOR_VARIANTS) {
            throw new IllegalArgumentException("Variante de piso inválida: " + variant);
        }
        Random rnd = new Random(7919L * (variant + 1));
        BufferedImage img = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                boolean topHalf = y < 8;
                boolean mortar = y == 7 || y == 15 || (topHalf && x == 15) || (!topHalf && x == 7);
                if (mortar) {
                    img.setRGB(x, y, FLOOR_MORTAR.getRGB());
                    continue;
                }
                int stoneId = topHalf ? 0 : (x < 7 ? 1 : 2);
                Color color = FLOOR_BASE[(stoneId + variant) % FLOOR_BASE.length];
                boolean stoneTopEdge = y == 0 || y == 8;
                boolean stoneLeftEdge = (topHalf && x == 0) || (!topHalf && (x == 0 || x == 8));
                double noise = rnd.nextDouble();
                if (stoneTopEdge || stoneLeftEdge) {
                    color = FLOOR_HIGHLIGHT;
                } else if (noise < 0.06) {
                    color = FLOOR_DARK;
                } else if (noise < 0.09) {
                    color = FLOOR_HIGHLIGHT;
                }
                img.setRGB(x, y, color.getRGB());
            }
        }
        if (variant == 2) {
            int[][] crack = {{3, 2}, {4, 3}, {4, 4}, {5, 5}, {6, 5}, {10, 10}, {11, 11}, {11, 12}, {12, 13}};
            for (int[] p : crack) {
                img.setRGB(p[0], p[1], FLOOR_CRACK.getRGB());
            }
        } else if (variant == 3) {
            int[][] bone = {{3, 11}, {4, 11}, {5, 11}, {6, 12}, {2, 10}, {2, 12}};
            for (int[] p : bone) {
                img.setRGB(p[0], p[1], BONE.getRGB());
            }
            img.setRGB(5, 12, BONE_SHADE.getRGB());
            img.setRGB(11, 3, BONE.getRGB());
            img.setRGB(12, 3, BONE_SHADE.getRGB());
        }
        return img;
    }

    /** Face frontal da parede (tijolos), vista quando há piso logo abaixo. */
    public static BufferedImage wallFace() {
        Random rnd = new Random(4242L);
        BufferedImage img = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < SIZE; y++) {
            int course = y / 4;
            int offset = (course % 2 == 0) ? 0 : 4;
            for (int x = 0; x < SIZE; x++) {
                Color color;
                if (y == 0) {
                    color = WALL_LIP;
                } else if (y % 4 == 3 || (x + offset) % 8 == 7) {
                    color = BRICK_MORTAR;
                } else {
                    int brickIndex = ((x + offset) / 8 + course) % 2;
                    color = brickIndex == 0 ? BRICK_BASE : BRICK_ALT;
                    if (y % 4 == 0) {
                        color = BRICK_HIGHLIGHT;
                    } else if (rnd.nextDouble() < 0.12) {
                        color = BRICK_MORTAR;
                    }
                }
                if (y >= 12) {
                    color = darken(color, 0.78);
                }
                img.setRGB(x, y, color.getRGB());
            }
        }
        return img;
    }

    /** Topo da parede (massa escura), visto quando há parede logo abaixo. */
    public static BufferedImage wallTop() {
        Random rnd = new Random(1337L);
        BufferedImage img = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double n = rnd.nextDouble();
                Color color = n < 0.08 ? WALL_TOP_LIGHT : (n < 0.16 ? WALL_TOP_DARK : WALL_TOP);
                img.setRGB(x, y, color.getRGB());
            }
        }
        return img;
    }

    private static Color darken(Color c, double factor) {
        return new Color((int) (c.getRed() * factor), (int) (c.getGreen() * factor), (int) (c.getBlue() * factor));
    }
}
