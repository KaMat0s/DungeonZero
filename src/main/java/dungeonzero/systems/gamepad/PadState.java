package dungeonzero.systems.gamepad;

/**
 * Leitura de um controle num quadro: analógico esquerdo (-1 a 1, y para baixo), gatilhos (0 a 1) e botões.
 *
 * @param lx      eixo horizontal do analógico esquerdo
 * @param ly      eixo vertical do analógico esquerdo (positivo = baixo)
 * @param lt      gatilho esquerdo
 * @param rt      gatilho direito
 * @param buttons botões apertados (bits de {@link Button})
 */
public record PadState(double lx, double ly, double lt, double rt, int buttons) {

    public static final PadState NONE = new PadState(0, 0, 0, 0, 0);

    /** Botões no padrão Xbox (as outras marcas usam a mesma posição). */
    public enum Button {
        A, B, X, Y, LB, RB, BACK, START, LS, RS, DPAD_UP, DPAD_DOWN, DPAD_LEFT, DPAD_RIGHT;

        public int bit() {
            return 1 << ordinal();
        }
    }

    public boolean has(Button b) {
        return (buttons & b.bit()) != 0;
    }
}
