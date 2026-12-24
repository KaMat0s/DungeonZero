package dungeonzero.systems.gamepad;

import com.sun.jna.Function;
import com.sun.jna.Memory;
import com.sun.jna.NativeLibrary;

/**
 * Controles XInput (Xbox e compatíveis) no Windows (1.4), pela biblioteca do sistema {@code xinput1_4.dll}
 * (Windows 8+) ou {@code xinput9_1_0.dll} (Windows 7), chamada pela JNA (Apache 2.0). Lê os quatro espaços do XInput:
 * usa o primeiro conectado e troca sozinho quando ele é desligado ou outro é ligado (conexão a quente).
 * <p>
 * Consultar um espaço vazio do XInput é lento (milissegundos): os espaços vazios só são consultados a cada
 * {@link #RESCAN_SECONDS} s; o espaço em uso é lido todo quadro (uma chamada, sem alocar memória).
 * Fora do Windows, ou sem a JNA, {@link Gamepads#detect()} nem carrega esta classe.
 */
public final class XInputBackend implements GamepadBackend {

    public static final double RESCAN_SECONDS = 2.0;
    private static final int ERROR_SUCCESS = 0;
    /** Botões do XINPUT_GAMEPAD. */
    private static final int DPAD_UP = 0x0001;
    private static final int DPAD_DOWN = 0x0002;
    private static final int DPAD_LEFT = 0x0004;
    private static final int DPAD_RIGHT = 0x0008;
    private static final int START = 0x0010;
    private static final int BACK = 0x0020;
    private static final int LEFT_THUMB = 0x0040;
    private static final int RIGHT_THUMB = 0x0080;
    private static final int LEFT_SHOULDER = 0x0100;
    private static final int RIGHT_SHOULDER = 0x0200;
    private static final int A = 0x1000;
    private static final int B = 0x2000;
    private static final int X = 0x4000;
    private static final int Y = 0x8000;

    private final Function getState;
    private final String library;
    /** XINPUT_STATE: DWORD pacote; WORD botões; BYTE gatilhos ×2; SHORT eixos ×4 = 16 bytes. */
    private final Memory state = new Memory(16);
    private int slot = -1;
    private long lastScan;
    private PadState last = PadState.NONE;

    private XInputBackend(Function getState, String library) {
        this.getState = getState;
        this.library = library;
    }

    /** Abre o XInput; null se a biblioteca não existe nesta máquina. */
    public static XInputBackend open() {
        for (String lib : new String[]{"xinput1_4", "xinput9_1_0", "xinput1_3"}) {
            try {
                NativeLibrary nl = NativeLibrary.getInstance(lib);
                return new XInputBackend(nl.getFunction("XInputGetState"), lib);
            } catch (UnsatisfiedLinkError e) {
                // tenta a próxima versão
            }
        }
        return null;
    }

    private boolean read(int index) {
        return getState.invokeInt(new Object[]{index, state}) == ERROR_SUCCESS;
    }

    @Override
    public PadState poll() {
        if (slot >= 0 && !read(slot)) {
            slot = -1; // desligado: volta a procurar
            lastScan = 0;
        }
        if (slot < 0) {
            long now = System.nanoTime();
            if (now - lastScan < (long) (RESCAN_SECONDS * 1e9) && lastScan != 0) {
                last = PadState.NONE;
                return last;
            }
            lastScan = now;
            for (int i = 0; i < 4 && slot < 0; i++) {
                if (read(i)) {
                    slot = i;
                }
            }
            if (slot < 0) {
                last = PadState.NONE;
                return last;
            }
        }
        last = decode(state.getShort(4) & 0xFFFF, state.getByte(6) & 0xFF, state.getByte(7) & 0xFF,
                state.getShort(8), state.getShort(10));
        return last;
    }

    /** Converte a leitura crua do XInput (eixo Y do XInput é para cima; o do jogo, para baixo). */
    static PadState decode(int w, int lt, int rt, short lx, short ly) {
        int b = 0;
        b |= (w & A) != 0 ? PadState.Button.A.bit() : 0;
        b |= (w & B) != 0 ? PadState.Button.B.bit() : 0;
        b |= (w & X) != 0 ? PadState.Button.X.bit() : 0;
        b |= (w & Y) != 0 ? PadState.Button.Y.bit() : 0;
        b |= (w & LEFT_SHOULDER) != 0 ? PadState.Button.LB.bit() : 0;
        b |= (w & RIGHT_SHOULDER) != 0 ? PadState.Button.RB.bit() : 0;
        b |= (w & BACK) != 0 ? PadState.Button.BACK.bit() : 0;
        b |= (w & START) != 0 ? PadState.Button.START.bit() : 0;
        b |= (w & LEFT_THUMB) != 0 ? PadState.Button.LS.bit() : 0;
        b |= (w & RIGHT_THUMB) != 0 ? PadState.Button.RS.bit() : 0;
        b |= (w & DPAD_UP) != 0 ? PadState.Button.DPAD_UP.bit() : 0;
        b |= (w & DPAD_DOWN) != 0 ? PadState.Button.DPAD_DOWN.bit() : 0;
        b |= (w & DPAD_LEFT) != 0 ? PadState.Button.DPAD_LEFT.bit() : 0;
        b |= (w & DPAD_RIGHT) != 0 ? PadState.Button.DPAD_RIGHT.bit() : 0;
        return new PadState(axis(lx), -axis(ly), lt / 255.0, rt / 255.0, b);
    }

    private static double axis(short v) {
        return Math.max(-1, v / 32767.0);
    }

    @Override
    public boolean isConnected() {
        return slot >= 0;
    }

    @Override
    public String describe() {
        return slot >= 0 ? "Controle XInput " + (slot + 1) : "Nenhum controle (" + library + ")";
    }
}
