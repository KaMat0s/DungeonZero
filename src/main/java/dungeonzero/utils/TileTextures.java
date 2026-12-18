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

    // ---------- Cavernas da Corrupção ----------

    private static final Color[] CAVE_STONE = {
            new Color(74, 56, 76), new Color(66, 50, 70), new Color(80, 61, 80), new Color(70, 52, 66)
    };
    private static final Color CAVE_GAP = new Color(30, 21, 36);
    private static final Color CAVE_LIGHT = new Color(98, 76, 96);
    private static final Color CAVE_DARK = new Color(52, 38, 56);
    private static final Color CAVE_GLOW = new Color(150, 84, 210);
    private static final Color CAVE_GLOW_DIM = new Color(98, 56, 140);
    private static final Color CAVE_ROCK = new Color(56, 42, 64);
    private static final Color CAVE_ROCK_ALT = new Color(48, 36, 56);
    private static final Color CAVE_ROCK_LIGHT = new Color(78, 60, 86);
    private static final Color CAVE_ROCK_DARK = new Color(32, 24, 40);
    private static final Color CAVE_VEIN = new Color(170, 96, 235);

    /**
     * Piso das Cavernas: pedras irregulares (calçamento rachado do guia do bioma). Variantes: 0 e 1 lisas,
     * 2 com rachadura de brilho violeta, 3 com lascas de cristal.
     */
    public static BufferedImage cavernFloor(int variant) {
        if (variant < 0 || variant >= FLOOR_VARIANTS) {
            throw new IllegalArgumentException("Variante de piso inválida: " + variant);
        }
        Random rnd = new Random(6151L * (variant + 3));
        BufferedImage img = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        // Pedras de tamanhos diferentes: cada pixel pertence à pedra cujo centro (deslocado) está mais perto.
        int[][] centers = {{3, 3}, {11, 2}, {7, 8}, {2, 12}, {13, 10}, {9, 14}};
        for (int[] c : centers) {
            c[0] = Math.floorMod(c[0] + variant * 3, SIZE);
            c[1] = Math.floorMod(c[1] + variant, SIZE);
        }
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int best = -1;
                int second = Integer.MAX_VALUE;
                int bestD = Integer.MAX_VALUE;
                for (int i = 0; i < centers.length; i++) {
                    int dx = Math.min(Math.abs(x - centers[i][0]), SIZE - Math.abs(x - centers[i][0]));
                    int dy = Math.min(Math.abs(y - centers[i][1]), SIZE - Math.abs(y - centers[i][1]));
                    int d = dx * dx + dy * dy;
                    if (d < bestD) {
                        second = bestD;
                        bestD = d;
                        best = i;
                    } else if (d < second) {
                        second = d;
                    }
                }
                Color color;
                if (second - bestD <= 3) {
                    color = CAVE_GAP; // junta entre pedras
                } else {
                    color = CAVE_STONE[(best + variant) % CAVE_STONE.length];
                    double n = rnd.nextDouble();
                    if (n < 0.07) {
                        color = CAVE_DARK;
                    } else if (n < 0.11) {
                        color = CAVE_LIGHT;
                    }
                }
                img.setRGB(x, y, color.getRGB());
            }
        }
        if (variant == 2) {
            int[][] crack = {{4, 5}, {5, 6}, {6, 6}, {7, 7}, {8, 8}, {8, 9}, {9, 10}};
            for (int i = 0; i < crack.length; i++) {
                img.setRGB(crack[i][0], crack[i][1], (i % 3 == 1 ? CAVE_GLOW : CAVE_GLOW_DIM).getRGB());
            }
        } else if (variant == 3) {
            int[][] shard = {{11, 4}, {11, 5}, {12, 5}, {4, 11}, {5, 12}};
            for (int[] p : shard) {
                img.setRGB(p[0], p[1], CAVE_GLOW.getRGB());
            }
            img.setRGB(12, 4, CAVE_VEIN.brighter().getRGB());
        }
        return img;
    }

    /** Face da rocha das Cavernas: blocos de rocha bruta com veios de cristal violeta. */
    public static BufferedImage cavernWallFace() {
        Random rnd = new Random(9001L);
        BufferedImage img = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                Color color;
                int block = ((x + (y / 5 % 2) * 5) / 6 + y / 5) % 2;
                boolean seam = y % 5 == 4 || (x + (y / 5 % 2) * 5) % 6 == 5;
                if (y == 0) {
                    color = CAVE_ROCK_LIGHT;
                } else if (seam) {
                    color = CAVE_ROCK_DARK;
                } else {
                    color = block == 0 ? CAVE_ROCK : CAVE_ROCK_ALT;
                    double n = rnd.nextDouble();
                    if (y % 5 == 0 || n < 0.08) {
                        color = CAVE_ROCK_LIGHT;
                    } else if (n < 0.16) {
                        color = CAVE_ROCK_DARK;
                    }
                }
                if (y >= 12) {
                    color = darken(color, 0.75);
                }
                img.setRGB(x, y, color.getRGB());
            }
        }
        int[][] vein = {{3, 2}, {4, 3}, {4, 4}, {5, 5}, {12, 8}, {12, 9}, {13, 10}};
        for (int[] p : vein) {
            img.setRGB(p[0], p[1], CAVE_VEIN.getRGB());
        }
        return img;
    }

    /** Topo da rocha das Cavernas (massa escura arroxeada). */
    public static BufferedImage cavernWallTop() {
        Random rnd = new Random(2718L);
        BufferedImage img = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        Color base = new Color(26, 19, 33);
        Color light = new Color(36, 26, 45);
        Color dark = new Color(19, 14, 25);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double n = rnd.nextDouble();
                Color color = n < 0.09 ? light : (n < 0.18 ? dark : base);
                if (n > 0.995) {
                    color = CAVE_GLOW_DIM;
                }
                img.setRGB(x, y, color.getRGB());
            }
        }
        return img;
    }

    private static Color darken(Color c, double factor) {
        return new Color((int) (c.getRed() * factor), (int) (c.getGreen() * factor), (int) (c.getBlue() * factor));
    }
}
