package dungeonzero.ui;

/**
 * Conforto visual (opção "Reduzir clarões"): sem clarão branco de dano nos inimigos e com piscadas lentas nos avisos
 * de área. Os avisos continuam visíveis (forma e cor não mudam); só a frequência da piscada cai.
 */
public final class VisualComfort {

    private static volatile boolean reduceFlashes;

    private VisualComfort() {
    }

    public static void setReduceFlashes(boolean reduce) {
        reduceFlashes = reduce;
    }

    public static boolean isReduceFlashes() {
        return reduceFlashes;
    }

    /** Fase de uma piscada (0–1): na velocidade pedida ou, reduzida, no máximo 2 piscadas por segundo. */
    public static double blink(double time, double speed) {
        double s = reduceFlashes ? Math.min(speed, 4) : speed;
        return Math.abs(Math.sin(time * s));
    }
}
