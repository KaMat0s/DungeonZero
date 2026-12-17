package dungeonzero.systems;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.event.KeyEvent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InputHandlerTest {

    private InputHandler input;

    @BeforeEach
    void setUp() {
        input = new InputHandler();
    }

    @Test
    @DisplayName("WASD e setas produzem os eixos corretos")
    void axesFromKeys() {
        input.keyPressed(KeyEvent.VK_W);
        assertEquals(-1, input.getMoveY());
        input.keyReleased(KeyEvent.VK_W);
        input.keyPressed(KeyEvent.VK_DOWN);
        assertEquals(1, input.getMoveY());
        input.keyPressed(KeyEvent.VK_A);
        assertEquals(-1, input.getMoveX());
        input.keyReleased(KeyEvent.VK_A);
        input.keyPressed(KeyEvent.VK_RIGHT);
        assertEquals(1, input.getMoveX());
    }

    @Test
    @DisplayName("Teclas opostas se anulam")
    void oppositeKeysCancel() {
        input.keyPressed(KeyEvent.VK_A);
        input.keyPressed(KeyEvent.VK_D);
        assertEquals(0, input.getMoveX());
    }

    @Test
    @DisplayName("Soltar W mantém a ação se a seta para cima continua pressionada")
    void twoKeysSameAction() {
        input.keyPressed(KeyEvent.VK_W);
        input.keyPressed(KeyEvent.VK_UP);
        input.keyReleased(KeyEvent.VK_W);
        assertTrue(input.isHeld(GameAction.MOVE_UP));
        input.keyReleased(KeyEvent.VK_UP);
        assertFalse(input.isHeld(GameAction.MOVE_UP));
    }

    @Test
    @DisplayName("'Pressionado' vale só para o quadro seguinte")
    void pressedOnlyOneFrame() {
        input.keyPressed(KeyEvent.VK_F3);
        input.beginFrame();
        assertTrue(input.wasPressed(GameAction.TOGGLE_DEBUG));
        input.beginFrame();
        assertFalse(input.wasPressed(GameAction.TOGGLE_DEBUG));
    }

    @Test
    @DisplayName("Repetição automática do teclado não gera novo 'pressionado'")
    void autoRepeatIgnored() {
        input.keyPressed(KeyEvent.VK_F3);
        input.beginFrame();
        input.keyPressed(KeyEvent.VK_F3);
        input.beginFrame();
        assertFalse(input.wasPressed(GameAction.TOGGLE_DEBUG));
    }

    @Test
    @DisplayName("Perda de foco solta todas as teclas")
    void releaseAll() {
        input.keyPressed(KeyEvent.VK_W);
        input.keyPressed(KeyEvent.VK_D);
        input.releaseAll();
        assertEquals(0, input.getMoveX());
        assertEquals(0, input.getMoveY());
    }

    @Test
    @DisplayName("Teclas sem mapeamento são ignoradas")
    void unmappedKeyIgnored() {
        input.keyPressed(KeyEvent.VK_Z);
        input.beginFrame();
        for (GameAction action : GameAction.values()) {
            assertFalse(input.isHeld(action));
            assertFalse(input.wasPressed(action));
        }
    }
}
