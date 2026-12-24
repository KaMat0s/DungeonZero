package dungeonzero.ui;

/**
 * Conforto visual (opção "Reduzir clarões"): sem clarão branco de dano nos inimigos e com piscadas lentas nos avisos
 * de área. Os avisos continuam visíveis (forma e cor não mudam); só a frequência da piscada cai.
 */
public final class VisualComfort {

    private static volatile boolean reduceFlashes;
    /** Brilho escolhido nas opções (0–100; 1.3). */
    private static volatile int brightness = dungeonzero.systems.GameOptions.DEFAULT_BRIGHTNESS;
    /** Tamanho do texto da interface (1.4). */
    private static volatile double textScale = 1.0;
    private static final java.util.Map<java.awt.Font, java.awt.Font> SCALED = new java.util.concurrent.ConcurrentHashMap<>();
    private static volatile double scaledFor = 1.0;

    public static void setTextScale(double scale) {
        textScale = Math.max(1.0, Math.min(1.5, scale));
    }

    public static double getTextScale() {
        return textScale;
    }

    /** Fonte da interface no tamanho escolhido nas opções (fontes derivadas ficam em cache). */
    public static java.awt.Font font(java.awt.Font base) {
        double s = textScale;
        if (s == 1.0) {
            return base;
        }
        if (s != scaledFor) {
            SCALED.clear();
            scaledFor = s;
        }
        return SCALED.computeIfAbsent(base, b -> b.deriveFont((float) (b.getSize2D() * s)));
    }

    private VisualComfort() {
    }

    public static void setReduceFlashes(boolean reduce) {
        reduceFlashes = reduce;
    }

    public static boolean isReduceFlashes() {
        return reduceFlashes;
    }

    public static void setBrightness(int value) {
        brightness = Math.max(0, Math.min(100, value));
    }

    public static int getBrightness() {
        return brightness;
    }

    /**
     * Escuridão ambiente ajustada ao brilho: 25 equivale à 1.2; 60 (padrão) tira ~35% da escuridão; 100 deixa só um
     * véu leve. A cor da escuridão (o clima do bioma) fica a mesma; só a opacidade muda.
     */
    public static java.awt.Color darkness(java.awt.Color base) {
        return darkness(base, brightness);
    }

    public static java.awt.Color darkness(java.awt.Color base, int level) {
        double factor = Math.max(0.2, Math.min(1.25, 1.25 - level / 100.0));
        int alpha = (int) Math.round(Math.min(235, base.getAlpha() * factor));
        return new java.awt.Color(base.getRed(), base.getGreen(), base.getBlue(), alpha);
    }

    /** Fase de uma piscada (0–1): na velocidade pedida ou, reduzida, no máximo 2 piscadas por segundo. */
    public static double blink(double time, double speed) {
        double s = reduceFlashes ? Math.min(speed, 4) : speed;
        return Math.abs(Math.sin(time * s));
    }
}
