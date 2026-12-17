package dungeonzero.ui;

/**
 * Fonte de luz circular usada pelo {@link LightingRenderer}.
 *
 * @param x         centro em pixels
 * @param y         centro em pixels
 * @param radius    raio de alcance em pixels
 * @param intensity 0 (sem efeito) a 1 (remove toda a escuridão no centro)
 */
public record LightSource(double x, double y, double radius, double intensity) {

    public LightSource {
        if (radius <= 0) {
            throw new IllegalArgumentException("Raio de luz deve ser positivo");
        }
        intensity = Math.max(0, Math.min(1, intensity));
    }
}
