package dungeonzero.ui;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/**
 * Arma na mão do herói (1.3): usa o próprio ícone da arma e descobre, pelos pixels, para onde ele aponta (eixo
 * principal dos pixels visíveis, do cabo para a ponta) e onde fica o cabo. Assim cada arma — inclusive as que forem
 * trocadas por arte nova com o mesmo nome — gira em volta da mão sem tabela feita à mão.
 */
public final class WeaponSprites {

    /** Ícone, ângulo em que ele aponta (graus na tela) e o ponto do cabo (pixels do ícone). */
    public record Grip(BufferedImage image, double angle, double pivotX, double pivotY) {
    }

    private final Map<String, Grip> cache = new HashMap<>();

    public Grip grip(String id, BufferedImage icon) {
        return cache.computeIfAbsent(id, k -> analyze(icon));
    }

    /** Eixo principal dos pixels opacos; a ponta é o lado de cima (os ícones têm o cabo embaixo). */
    public static Grip analyze(BufferedImage icon) {
        if (icon == null) {
            return null;
        }
        int w = icon.getWidth();
        int h = icon.getHeight();
        double sx = 0;
        double sy = 0;
        int n = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if ((icon.getRGB(x, y) >>> 24) > 40) {
                    sx += x + 0.5;
                    sy += y + 0.5;
                    n++;
                }
            }
        }
        if (n == 0) {
            return new Grip(icon, -90, w / 2.0, h);
        }
        double cx = sx / n;
        double cy = sy / n;
        double cxx = 0;
        double cyy = 0;
        double cxy = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if ((icon.getRGB(x, y) >>> 24) > 40) {
                    double dx = x + 0.5 - cx;
                    double dy = y + 0.5 - cy;
                    cxx += dx * dx;
                    cyy += dy * dy;
                    cxy += dx * dy;
                }
            }
        }
        double theta = 0.5 * Math.atan2(2 * cxy, cxx - cyy); // eixo principal
        double ax = Math.cos(theta);
        double ay = Math.sin(theta);
        if (ay > 0 || (Math.abs(ay) < 1e-6 && ax < 0)) { // aponta para cima (ponta)
            ax = -ax;
            ay = -ay;
        }
        // cabo: pixel opaco mais distante no sentido contrário à ponta
        double best = Double.POSITIVE_INFINITY;
        double px = cx;
        double py = cy;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if ((icon.getRGB(x, y) >>> 24) > 40) {
                    double proj = (x + 0.5 - cx) * ax + (y + 0.5 - cy) * ay;
                    if (proj < best) {
                        best = proj;
                        px = x + 0.5;
                        py = y + 0.5;
                    }
                }
            }
        }
        return new Grip(icon, Math.toDegrees(Math.atan2(ay, ax)), px, py);
    }
}
