package dungeonzero.ui;

import dungeonzero.utils.Palette;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Iluminação ambiente: uma camada de escuridão com "furos" suaves nas fontes de luz.
 * O buffer da camada é reaproveitado entre quadros, e cada gradiente (raio arredondado a 2 px, intensidade e cor)
 * é desenhado uma única vez numa imagem em cache: depois disso, cada luz custa apenas uma cópia de imagem.
 */
public class LightingRenderer {

    private static final float[] FRACTIONS = {0f, 0.55f, 1f};
    private static final Color TRANSPARENT = new Color(0, 0, 0, 0);

    private static final int MAX_CACHED = 512;

    private BufferedImage lightMap;
    private final java.util.Map<Long, BufferedImage> holes = new java.util.HashMap<>();
    private final java.util.Map<Long, BufferedImage> glows = new java.util.HashMap<>();

    public void render(Graphics2D g, List<LightSource> lights, int width, int height) {
        render(g, lights, width, height, Palette.AMBIENT_DARKNESS);
    }

    /**
     * @param darkness cor e opacidade da escuridão ambiente (o Santuário usa uma mais clara: a arte já traz a
     *                 iluminação das velas, lanternas e braseiros)
     */
    public void render(Graphics2D g, List<LightSource> lights, int width, int height, Color darkness) {
        ensureBuffer(width, height);
        Graphics2D lg = lightMap.createGraphics();
        try {
            lg.setComposite(AlphaComposite.Src);
            lg.setColor(darkness);
            lg.fillRect(0, 0, width, height);
            lg.setComposite(AlphaComposite.DstOut);
            for (LightSource light : lights) {
                int alpha = Math.max(0, Math.min(255, (int) Math.round(255 * light.intensity())));
                int r = quantize(light.radius());
                BufferedImage hole = holes.computeIfAbsent(((long) r << 16) | alpha, k -> holeImage(r, alpha));
                lg.drawImage(hole, (int) Math.round(light.x()) - r, (int) Math.round(light.y()) - r, null);
            }
        } finally {
            lg.dispose();
        }
        g.drawImage(lightMap, 0, 0, null);
    }

    /** Brilho colorido suave sobre uma fonte de luz (tochas, escadaria). */
    public void renderGlow(Graphics2D g, double x, double y, double radius, Color color) {
        int r = quantize(radius);
        long key = ((long) r << 32) | (color.getRGB() & 0xFFFFFFFFL);
        if (glows.size() > MAX_CACHED) {
            glows.clear();
        }
        BufferedImage glow = glows.computeIfAbsent(key, k -> glowImage(r, color));
        g.drawImage(glow, (int) Math.round(x) - r, (int) Math.round(y) - r, null);
    }

    private static int quantize(double radius) {
        return Math.max(2, (int) Math.round(radius / 2) * 2);
    }

    private BufferedImage holeImage(int r, int alpha) {
        if (holes.size() > MAX_CACHED) {
            holes.clear();
        }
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
