package dungeonzero.utils;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Herói "Modelo D — Assimétrico" (1.4.1): quadros do corpo tirados da referência aprovada, clipes por estado e por
 * categoria de arma, e as armas na mão em 32 ângulos.
 * <p>
 * Gerado por {@code tools/art/hero_build.py} e {@code tools/art/held_weapons.py}. O atlas é recortado uma vez na
 * abertura (cada quadro vira uma imagem pequena do tamanho do desenho, com o deslocamento até a âncora dos pés) e
 * descartado — nada de folha inteira presa na memória. As armas são carregadas na primeira vez que aparecem na mão.
 */
public final class HeroAtlas {

    public static final String FOLDER = "/assets/hero/";
    /** Ângulos de cada arma na mão (passo de 11,25°). */
    public static final int WEAPON_ANGLES = 32;
    /** Lado da célula da arma; a mão fica no centro. */
    public static final int WEAPON_CELL = 96;
    /** Raio do recorte da mão desenhado por cima do cabo. */
    static final int HAND_RADIUS = 3;

    /** Desenho do corpo: imagem recortada e deslocamento do canto até a âncora (pés). */
    public record Body(BufferedImage image, int offX, int offY) {
    }

    /**
     * Um quadro de clipe. Coordenadas relativas à âncora dos pés; ângulos em graus na tela (NaN = sem arma).
     *
     * @param back arma atrás do corpo
     */
    public record Frame(String body, int dx, int dy, double handX, double handY, double angle, boolean back,
                        double offHandX, double offHandY, double offAngle, Body handPatch) {

        public boolean hasWeapon() {
            return !Double.isNaN(angle);
        }

        public boolean hasOffWeapon() {
            return !Double.isNaN(offAngle);
        }
    }

    private final int cellW;
    private final int cellH;
    private final int anchorX;
    private final int anchorY;
    private final Map<String, Body> bodies = new HashMap<>();
    private final Map<String, Frame[]> clips = new HashMap<>();
    private final Map<String, Body[]> weapons = new LinkedHashMap<>(8, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Body[]> eldest) {
            return size() > 6;
        }
    };

    public HeroAtlas() {
        Properties frames = props(FOLDER + "hero_frames.properties");
        String[] cell = frames.getProperty("cell").split("x");
        cellW = Integer.parseInt(cell[0].trim());
        cellH = Integer.parseInt(cell[1].trim());
        String[] anchor = frames.getProperty("anchor").split(",");
        anchorX = Integer.parseInt(anchor[0].trim());
        anchorY = Integer.parseInt(anchor[1].trim());
        int columns = Integer.parseInt(frames.getProperty("columns").trim());
        String[] keys = frames.getProperty("frames").split(",");
        BufferedImage atlas = read(FOLDER + "hero_frames.png");
        Map<String, BufferedImage> cells = new HashMap<>();
        for (int i = 0; i < keys.length; i++) {
            String key = keys[i].trim();
            int x = (i % columns) * cellW;
            int y = (i / columns) * cellH;
            BufferedImage c = copy(atlas, x, y, cellW, cellH);
            cells.put(key, c);
            bodies.put(key, crop(c, anchorX, anchorY));
        }
        loadClips(cells);
    }

    private void loadClips(Map<String, BufferedImage> cells) {
        Map<String, BufferedImage> mirroredCells = new HashMap<>();
        try (InputStream in = HeroAtlas.class.getResourceAsStream(FOLDER + "hero_clips.properties")) {
            if (in == null) {
                throw new IllegalStateException("Clipes do herói ausentes");
            }
            java.io.BufferedReader r = new java.io.BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) {
                line = line.strip();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int eq = line.indexOf('=');
                String name = line.substring(0, eq);
                String[] entries = line.substring(eq + 1).split(";");
                Frame[] seq = new Frame[entries.length];
                for (int i = 0; i < entries.length; i++) {
                    seq[i] = parse(entries[i], cells, mirroredCells);
                }
                clips.put(name, seq);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Frame parse(String entry, Map<String, BufferedImage> cells, Map<String, BufferedImage> mirroredCells) {
        String[] f = entry.split("\\|", -1);
        String body = f[0];
        BufferedImage cell;
        if (body.startsWith("M:")) {
            String base = body.substring(2);
            cell = mirroredCells.computeIfAbsent(base, k -> PixelArt.flipHorizontal(required(cells, k)));
            bodies.computeIfAbsent(body, k -> crop(cell, anchorX, anchorY));
        } else {
            cell = required(cells, body);
        }
        int dx = Integer.parseInt(f[1]);
        int dy = Integer.parseInt(f[2]);
        double hx = num(f[3]);
        double hy = num(f[4]);
        double ang = num(f[5]);
        boolean back = "back".equals(f[6]);
        double ox = num(f[7]);
        double oy = num(f[8]);
        double oang = num(f[9]);
        Body patch = null;
        if (!Double.isNaN(ang) && !back && !Double.isNaN(hx)) {
            int px = (int) Math.floor(hx) - HAND_RADIUS;
            int py = (int) Math.floor(hy) - HAND_RADIUS;
            int size = HAND_RADIUS * 2 + 1;
            BufferedImage p = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    int sx = px + x;
                    int sy = py + y;
                    if (sx >= 0 && sy >= 0 && sx < cell.getWidth() && sy < cell.getHeight()) {
                        p.setRGB(x, y, cell.getRGB(sx, sy));
                    }
                }
            }
            patch = new Body(p, px - anchorX, py - anchorY);
        }
        return new Frame(body, dx, dy, hx - anchorX, hy - anchorY, ang, back, ox - anchorX, oy - anchorY, oang, patch);
    }

    private static BufferedImage required(Map<String, BufferedImage> cells, String key) {
        BufferedImage c = cells.get(key);
        if (c == null) {
            throw new IllegalStateException("Quadro do herói ausente: " + key);
        }
        return c;
    }

    private static double num(String s) {
        return s == null || s.isBlank() ? Double.NaN : Double.parseDouble(s);
    }

    /** Clipe pelo nome (ex.: {@code walk.one.down}, {@code atk.SWORD.right.strikeA}); null se não existir. */
    public Frame[] clip(String name) {
        return clips.get(name);
    }

    public java.util.Set<String> clipNames() {
        return java.util.Collections.unmodifiableSet(clips.keySet());
    }

    /** Corpo do quadro (inclusive os espelhados, prefixo {@code M:}). */
    public Body body(String key) {
        Body b = bodies.get(key);
        if (b == null) {
            throw new IllegalArgumentException("Quadro do herói desconhecido: " + key);
        }
        return b;
    }

    public int cellWidth() {
        return cellW;
    }

    public int cellHeight() {
        return cellH;
    }

    /**
     * Arma na mão no ângulo mais próximo (32 passos), com o deslocamento do canto até a mão; null se a arma não
     * tiver desenho na mão.
     */
    public synchronized Body weapon(String id, double angle) {
        Body[] sheet = weapons.get(id);
        if (sheet == null) {
            sheet = loadWeapon(id);
            if (sheet == null) {
                return null;
            }
            weapons.put(id, sheet);
        }
        int k = Math.floorMod((int) Math.round(angle / (360.0 / WEAPON_ANGLES)), WEAPON_ANGLES);
        return sheet[k];
    }

    /** A arma tem desenho na mão (todas as armas do catálogo devem ter). */
    public static boolean hasWeaponSprite(String id) {
        return HeroAtlas.class.getResource(FOLDER + "weapons/" + id + ".png") != null;
    }

    private static Body[] loadWeapon(String id) {
        String path = FOLDER + "weapons/" + id + ".png";
        if (HeroAtlas.class.getResource(path) == null) {
            return null;
        }
        BufferedImage sheet = read(path);
        Body[] out = new Body[WEAPON_ANGLES];
        int half = WEAPON_CELL / 2;
        for (int k = 0; k < WEAPON_ANGLES; k++) {
            BufferedImage cell = copy(sheet, k * WEAPON_CELL, 0, WEAPON_CELL, WEAPON_CELL);
            out[k] = crop(cell, half, half);
        }
        return out;
    }

    /** Recorta a célula ao retângulo desenhado; o deslocamento é do canto até a âncora. */
    static Body crop(BufferedImage cell, int ax, int ay) {
        int w = cell.getWidth();
        int h = cell.getHeight();
        int minX = w;
        int minY = h;
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if ((cell.getRGB(x, y) >>> 24) != 0) {
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < 0) {
            return new Body(new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB), 0, 0);
        }
        BufferedImage img = copy(cell, minX, minY, maxX - minX + 1, maxY - minY + 1);
        return new Body(img, minX - ax, minY - ay);
    }

    private static BufferedImage copy(BufferedImage src, int x, int y, int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int[] row = new int[w];
        for (int yy = 0; yy < h; yy++) {
            src.getRGB(x, y + yy, w, 1, row, 0, w);
            out.setRGB(0, yy, w, 1, row, 0, w);
        }
        return out;
    }

    private static Properties props(String path) {
        try (InputStream in = HeroAtlas.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Asset ausente: " + path);
            }
            Properties p = new Properties();
            p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            return p;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static BufferedImage read(String path) {
        try (InputStream in = HeroAtlas.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Asset ausente: " + path);
            }
            BufferedImage img = ImageIO.read(in);
            if (img == null) {
                throw new IllegalStateException("Não é imagem: " + path);
            }
            return img;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
