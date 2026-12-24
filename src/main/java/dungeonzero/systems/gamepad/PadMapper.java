package dungeonzero.systems.gamepad;

import dungeonzero.systems.GameAction;

import java.util.EnumSet;
import java.util.Set;

/**
 * Traduz o controle em ações do jogo (1.3), com as mesmas regras do teclado: cada aperto vira uma ação
 * "pressionada" uma vez; segurar conta como segurar a tecla.
 * <pre>
 * Analógico / direcional → mover (8 direções)     A → atacar / confirmar     B → esquivar
 * X → habilidade da arma     Y → poção rápida     LB ou gatilho esquerdo → bloquear
 * RB → interagir     Back → inventário     Start → pausa     analógico direito (clique) → HUD compacta
 * </pre>
 * O analógico só vira direção depois da zona morta, e cada eixo precisa passar de {@link #AXIS_ON} (com o
 * desligamento em {@link #AXIS_OFF}, histerese para não tremer na borda).
 */
public final class PadMapper {

    public static final double AXIS_ON = 0.45;
    public static final double AXIS_OFF = 0.30;
    public static final double TRIGGER_ON = 0.5;

    private final Set<GameAction> held = EnumSet.noneOf(GameAction.class);
    private Set<GameAction> previous = EnumSet.noneOf(GameAction.class);
    private int axisX;
    private int axisY;

    /** Lê o controle: devolve {seguradas, apertadas neste quadro}. */
    public Result update(PadState s, double deadzone) {
        double[] stick = Deadzone.apply(s.lx(), s.ly(), deadzone);
        axisX = hysteresis(axisX, stick[0]);
        axisY = hysteresis(axisY, stick[1]);
        held.clear();
        if (axisX < 0 || s.has(PadState.Button.DPAD_LEFT)) {
            held.add(GameAction.MOVE_LEFT);
        }
        if (axisX > 0 || s.has(PadState.Button.DPAD_RIGHT)) {
            held.add(GameAction.MOVE_RIGHT);
        }
        if (axisY < 0 || s.has(PadState.Button.DPAD_UP)) {
            held.add(GameAction.MOVE_UP);
        }
        if (axisY > 0 || s.has(PadState.Button.DPAD_DOWN)) {
            held.add(GameAction.MOVE_DOWN);
        }
        map(s, PadState.Button.A, GameAction.ATTACK);
        map(s, PadState.Button.A, GameAction.CONFIRM);
        map(s, PadState.Button.B, GameAction.DODGE);
        map(s, PadState.Button.X, GameAction.WEAPON_SKILL);
        map(s, PadState.Button.Y, GameAction.USE_POTION);
        map(s, PadState.Button.LB, GameAction.BLOCK);
        if (Deadzone.trigger(s.lt(), deadzone) >= TRIGGER_ON) {
            held.add(GameAction.BLOCK);
        }
        map(s, PadState.Button.RB, GameAction.INTERACT);
        map(s, PadState.Button.BACK, GameAction.INVENTORY);
        map(s, PadState.Button.START, GameAction.PAUSE);
        map(s, PadState.Button.RS, GameAction.TOGGLE_HUD);
        Set<GameAction> pressed = EnumSet.noneOf(GameAction.class);
        for (GameAction a : held) {
            if (!previous.contains(a)) {
                pressed.add(a);
            }
        }
        previous = EnumSet.copyOf(held.isEmpty() ? EnumSet.noneOf(GameAction.class) : held);
        return new Result(EnumSet.copyOf(held.isEmpty() ? EnumSet.noneOf(GameAction.class) : held), pressed);
    }

    private void map(PadState s, PadState.Button b, GameAction a) {
        if (s.has(b)) {
            held.add(a);
        }
    }

    private static int hysteresis(int current, double value) {
        if (current == 0) {
            return value >= AXIS_ON ? 1 : value <= -AXIS_ON ? -1 : 0;
        }
        if (current > 0) {
            return value > AXIS_OFF ? 1 : value <= -AXIS_ON ? -1 : 0;
        }
        return value < -AXIS_OFF ? -1 : value >= AXIS_ON ? 1 : 0;
    }

    /** Ações seguradas e apertadas. */
    public record Result(Set<GameAction> held, Set<GameAction> pressed) {
    }
}
