package dungeonzero.systems.gamepad;

/**
 * Zona morta radial com reescala: dentro do raio o analógico vale zero; fora, o curso restante vai de 0 a 1 sem
 * "pulo" na borda e sem favorecer as diagonais (o que uma zona morta por eixo faria).
 */
public final class Deadzone {

    private Deadzone() {
    }

    /** @return {x, y} já com a zona morta aplicada e limitados ao círculo unitário */
    public static double[] apply(double x, double y, double deadzone) {
        double dz = Math.max(0, Math.min(0.9, deadzone));
        double length = Math.hypot(x, y);
        if (length <= dz || length == 0) {
            return new double[]{0, 0};
        }
        double clamped = Math.min(1, length);
        double scaled = (clamped - dz) / (1 - dz);
        return new double[]{x / length * scaled, y / length * scaled};
    }

    /** Gatilho com zona morta simples. */
    public static double trigger(double value, double deadzone) {
        double dz = Math.max(0, Math.min(0.9, deadzone));
        return value <= dz ? 0 : Math.min(1, (value - dz) / (1 - dz));
    }
}
