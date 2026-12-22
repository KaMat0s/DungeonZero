package dungeonzero.ui;

import dungeonzero.utils.Palette;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.List;

/**
 * Iluminação ambiente: uma camada de escuridão com "furos" suaves nas fontes de luz.
 * O buffer da camada é reaproveitado entre quadros; o gradiente de cada raio é calculado uma vez (cache limitado) e
 * aplicado direto nos pixels da camada.
 */
public class LightingRenderer {

    private static final float[] FRACTIONS = {0f, 0.55f, 1f};
    private static final Color TRANSPARENT = new Color(0, 0, 0, 0);

    private static final int MAX_CACHED = 512;
    /** Teto de memória de cada cache de luz (≈ 24 MB). */
    static final long MAX_CACHED_BYTES = 24L * 1024 * 1024;

    private BufferedImage lightMap;
    private final java.util.Map<Integer, byte[]> profiles = new java.util.HashMap<>();
    private final java.util.Map<Long, BufferedImage> glows = new java.util.HashMap<>();
    private long profileBytes;
    private long glowBytes;

    public void render(Graphics2D g, List<LightSource> lights, int width, int height) {
        render(g, lights, width, height, Palette.AMBIENT_DARKNESS);
    }

    /**
     * @param darkness cor e opacidade da escuridão ambiente (o Santuário usa uma mais clara: a arte já traz a
     *                 iluminação das velas, lanternas e braseiros)
     */
    public void render(Graphics2D g, List<LightSource> lights, int width, int height, Color darkness) {
        ensureBuffer(width, height);
        // A camada é escrita direto nos pixels: o "furo" de cada luz só diminui o alfa da escuridão (o mesmo que
        // AlphaComposite.DstOut fazia), sem passar pelas rotinas genéricas de composição do Java2D, que eram a maior
        // parte do custo do quadro (medido na 1.2.0).
        int[] px = ((DataBufferInt) lightMap.getRaster().getDataBuffer()).getData();
        java.util.Arrays.fill(px, darkness.getRGB());
        for (LightSource light : lights) {
            int alpha = Math.max(0, Math.min(255, (int) Math.round(255 * light.intensity() / 4) * 4));
            if (alpha == 0) {
                continue;
            }
            int r = quantize(light.radius());
            carve(px, width, height, profile(r), r, (int) Math.round(light.x()) - r, (int) Math.round(light.y()) - r,
                    alpha);
        }
        g.drawImage(lightMap, 0, 0, null);
    }

    /** Diminui o alfa da escuridão sob o gradiente da luz: alfa' = alfa × (1 − luz). */
    private static void carve(int[] px, int width, int height, byte[] profile, int r, int x0, int y0, int alpha) {
        int size = r * 2;
        int fromX = Math.max(0, -x0);
        int toX = Math.min(size, width - x0);
        int fromY = Math.max(0, -y0);
        int toY = Math.min(size, height - y0);
        for (int y = fromY; y < toY; y++) {
            int row = (y0 + y) * width + x0;
            int prow = y * size;
            for (int x = fromX; x < toX; x++) {
                int p = profile[prow + x] & 0xFF;
                if (p == 0) {
                    continue;
                }
                int sa = (p * alpha + 127) / 255;
                int c = px[row + x];
                int da = c >>> 24;
                int na = (da * (255 - sa) + 127) / 255;
                px[row + x] = (c & 0x00FFFFFF) | (na << 24);
            }
        }
    }

    /** Gradiente da luz em intensidade máxima (255 no centro, metade em 55% do raio, 0 na borda), em cache. */
    private byte[] profile(int r) {
        byte[] p = profiles.get(r);
        if (p != null) {
            return p;
        }
        int size = r * 2;
        p = new byte[size * size];
        int mid = 255 / 2;
        for (int y = 0; y < size; y++) {
            double dy = y + 0.5 - r;
            for (int x = 0; x < size; x++) {
                double dx = x + 0.5 - r;
                double t = Math.sqrt(dx * dx + dy * dy) / r;
                double v;
                if (t >= 1) {
                    v = 0;
                } else if (t <= FRACTIONS[1]) {
                    v = 255 + (mid - 255) * (t / FRACTIONS[1]);
                } else {
                    v = mid * (1 - (t - FRACTIONS[1]) / (1 - FRACTIONS[1]));
                }
                p[y * size + x] = (byte) Math.round(v);
            }
        }
        if (profiles.size() >= MAX_CACHED || profileBytes + p.length > MAX_CACHED_BYTES) {
            profiles.clear();
            profileBytes = 0;
        }
        profileBytes += p.length;
        profiles.put(r, p);
        return p;
    }

    /**
     * Versão anterior (composição DstOut do Java2D), mantida só para o teste que compara as duas.
     */
    BufferedImage renderReference(List<LightSource> lights, int width, int height, Color darkness) {
        BufferedImage map = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D lg = map.createGraphics();
        try {
            lg.setComposite(AlphaComposite.Src);
            lg.setColor(darkness);
            lg.fillRect(0, 0, width, height);
            lg.setComposite(AlphaComposite.DstOut);
            for (LightSource light : lights) {
                int alpha = Math.max(0, Math.min(255, (int) Math.round(255 * light.intensity() / 4) * 4));
                int r = quantize(light.radius());
                lg.drawImage(holeImage(r, alpha), (int) Math.round(light.x()) - r, (int) Math.round(light.y()) - r, null);
            }
        } finally {
            lg.dispose();
        }
        return map;
    }

    /** Camada do último quadro (para os testes). */
    BufferedImage lastLightMap() {
        return lightMap;
    }

    /** Brilho colorido suave sobre uma fonte de luz (tochas, escadaria). */
    public void renderGlow(Graphics2D g, double x, double y, double radius, Color color) {
        int r = quantize(radius);
        long key = ((long) r << 32) | (color.getRGB() & 0xFFFFFFFFL);
        BufferedImage glow = glows.get(key);
        if (glow == null) {
            glow = glowImage(r, color);
            glowBytes = admit(glows, glowBytes, glow);
            glows.put(key, glow);
        }
        g.drawImage(glow, (int) Math.round(x) - r, (int) Math.round(y) - r, null);
    }

    /**
     * Raio em passos de 2 px até 64 e de 8 px acima disso. Ondas de choque crescem quadro a quadro; com passos finos
     * cada quadro criava uma imagem grande nova (a 1.2.0 achou isso medindo memória nas lutas da Fundição).
     */
    static int quantize(double radius) {
        if (radius <= 64) {
            return Math.max(2, (int) Math.round(radius / 2) * 2);
        }
        return (int) Math.round(radius / 8) * 8;
    }

    /** Limita o cache por bytes (e por quantidade): esvazia antes de passar do teto. */
    private static long admit(java.util.Map<Long, BufferedImage> cache, long bytes, BufferedImage added) {
        long size = (long) added.getWidth() * added.getHeight() * 4;
        if (cache.size() >= MAX_CACHED || bytes + size > MAX_CACHED_BYTES) {
            cache.clear();
            bytes = 0;
        }
        return bytes + size;
    }

    /** Bytes guardados no cache de luz (para os testes). */
    long cachedBytes() {
        return profileBytes + glowBytes;
    }

    int cachedImages() {
        return profiles.size() + glows.size();
    }

    private static BufferedImage holeImage(int r, int alpha) {
        BufferedImage image = new BufferedImage(r * 2, r * 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setPaint(new RadialGradientPaint(new Point2D.Double(r, r), r, FRACTIONS,
                new Color[]{new Color(0, 0, 0, alpha), new Color(0, 0, 0, alpha / 2), TRANSPARENT}));
        g.fill(new Ellipse2D.Double(0, 0, r * 2, r * 2));
        g.dispose();
        return image;
    }

    private static BufferedImage glowImage(int r, Color color) {
        BufferedImage image = new BufferedImage(r * 2, r * 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setPaint(new RadialGradientPaint(new Point2D.Double(r, r), r, new float[]{0f, 1f},
                new Color[]{color, TRANSPARENT}));
        g.fill(new Ellipse2D.Double(0, 0, r * 2, r * 2));
        g.dispose();
        return image;
    }

    private void ensureBuffer(int width, int height) {
        if (lightMap == null || lightMap.getWidth() != width || lightMap.getHeight() != height) {
            lightMap = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        }
    }
}
