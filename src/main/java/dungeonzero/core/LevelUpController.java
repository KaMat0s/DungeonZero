package dungeonzero.core;

import dungeonzero.systems.GameAction;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.Upgrade;
import dungeonzero.ui.LevelUpLayout;
import dungeonzero.ui.LevelUpView;

import java.awt.Point;
import java.util.List;

/**
 * Escolha da melhoria de nível: ←/→ (ou A/D) escolhem, ENTER/ESPAÇO confirma; o mouse seleciona ao passar e
 * confirma com clique. Um atraso curto evita confirmar sem querer com a tecla que estava apertada no combate.
 */
public final class LevelUpController implements LevelUpView {

    /** Segundos antes de aceitar a confirmação. */
    static final double INPUT_DELAY = 0.35;

    private final InputHandler input;
    private List<Upgrade> choices = List.of();
    private int selected;
    private double openSeconds;

    public LevelUpController(InputHandler input) {
        this.input = input;
    }

    public void open(List<Upgrade> choices) {
        this.choices = List.copyOf(choices);
        this.selected = 0;
        this.openSeconds = 0;
    }

    /** @return índice escolhido neste quadro, ou -1 */
    public int update(double deltaSeconds) {
        openSeconds += deltaSeconds;
        int n = choices.size();
        if (n == 0) {
            return -1;
        }
        if (input.wasPressed(GameAction.MOVE_LEFT) || input.wasPressed(GameAction.MOVE_UP)) {
            selected = Math.floorMod(selected - 1, n);
        } else if (input.wasPressed(GameAction.MOVE_RIGHT) || input.wasPressed(GameAction.MOVE_DOWN)) {
            selected = Math.floorMod(selected + 1, n);
        }
        if (input.wasMouseMoved()) {
            Point mouse = new Point(input.getMouseX(), input.getMouseY());
            for (int i = 0; i < n; i++) {
                if (LevelUpLayout.card(i, n).contains(mouse)) {
                    selected = i;
                }
            }
        }
        Point click = input.getClick();
        if (openSeconds < INPUT_DELAY) {
            return -1;
        }
        if (click != null) {
            for (int i = 0; i < n; i++) {
                if (LevelUpLayout.card(i, n).contains(click)) {
                    selected = i;
                    return i;
                }
            }
        }
        if (input.wasPressed(GameAction.CONFIRM) || input.wasPressed(GameAction.ATTACK)) {
            return selected;
        }
        return -1;
    }

    @Override
    public List<Upgrade> getChoices() {
        return choices;
    }

    @Override
    public int getSelected() {
        return selected;
    }

    @Override
    public double getOpenSeconds() {
        return openSeconds;
    }
}
