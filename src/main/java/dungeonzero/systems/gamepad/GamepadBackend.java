package dungeonzero.systems.gamepad;

/**
 * Fonte de leitura do controle. A leitura é feita no laço do jogo, uma vez por quadro (sem thread própria).
 */
public interface GamepadBackend {

    /** Leitura atual do primeiro controle conectado, ou {@link PadState#NONE}. */
    PadState poll();

    /** Há um controle conectado agora? */
    boolean isConnected();

    /** Nome para a tela de opções (ex.: "Controle Xbox" ou "Nenhum controle"). */
    String describe();

    /** Sem biblioteca de controle disponível. */
    GamepadBackend NONE = new GamepadBackend() {
        @Override
        public PadState poll() {
            return PadState.NONE;
        }

        @Override
        public boolean isConnected() {
            return false;
        }

        @Override
        public String describe() {
            return "Indisponível";
        }
    };
}
