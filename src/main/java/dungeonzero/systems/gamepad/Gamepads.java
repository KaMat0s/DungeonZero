package dungeonzero.systems.gamepad;

/**
 * Escolhe a fonte do controle (1.4). No Windows, com a JNA no classpath, o XInput; em qualquer outro caso
 * {@link GamepadBackend#NONE}. A classe do XInput só é carregada aqui, por nome: sem a JNA (por exemplo, rodando
 * só com {@code target/classes}) nada quebra — o jogo segue no teclado.
 */
public final class Gamepads {

    private Gamepads() {
    }

    public static GamepadBackend detect() {
        String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
        if (!os.startsWith("windows") || Boolean.getBoolean("dz.noGamepad")) {
            return GamepadBackend.NONE;
        }
        try {
            Class<?> c = Class.forName("dungeonzero.systems.gamepad.XInputBackend");
            Object backend = c.getMethod("open").invoke(null);
            return backend == null ? GamepadBackend.NONE : (GamepadBackend) backend;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            return GamepadBackend.NONE; // sem JNA ou sem XInput: só teclado
        }
    }
}
