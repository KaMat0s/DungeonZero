package dungeonzero.systems;

import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import java.awt.Point;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Captura de teclado via InputMap/ActionMap (independe do foco em botões).
 * Eventos chegam na thread do Swing; o GameLoop lê o estado com estruturas thread-safe.
 */
public class InputHandler {

    /** Modificadores cobertos, para que soltar uma tecla com Shift/Ctrl/Alt pressionado não a "prenda". */
    private static final int[] MODIFIERS = {0, InputEvent.SHIFT_DOWN_MASK,
            InputEvent.CTRL_DOWN_MASK, InputEvent.ALT_DOWN_MASK};

    private final Map<Integer, GameAction> keyMap;
    private final Set<Integer> heldKeys = ConcurrentHashMap.newKeySet();
    /** Teclas que estavam presas numa troca de tela: não contam até serem soltas e pressionadas de novo. */
    private final Set<Integer> suppressedKeys = ConcurrentHashMap.newKeySet();
    private final Queue<GameAction> pressEvents = new ConcurrentLinkedQueue<>();
    private final Set<GameAction> pressedThisFrame = EnumSet.noneOf(GameAction.class);
    private final Queue<Point> clicks = new ConcurrentLinkedQueue<>();
    private volatile int mouseX = -1;
    private volatile int mouseY = -1;
    private volatile boolean mouseMoved;
    private boolean mouseMovedThisFrame;
    private Point clickThisFrame;

    public InputHandler() {
        Map<Integer, GameAction> map = new HashMap<>();
        map.put(KeyEvent.VK_W, GameAction.MOVE_UP);
        map.put(KeyEvent.VK_UP, GameAction.MOVE_UP);
        map.put(KeyEvent.VK_S, GameAction.MOVE_DOWN);
        map.put(KeyEvent.VK_DOWN, GameAction.MOVE_DOWN);
        map.put(KeyEvent.VK_A, GameAction.MOVE_LEFT);
        map.put(KeyEvent.VK_LEFT, GameAction.MOVE_LEFT);
        map.put(KeyEvent.VK_D, GameAction.MOVE_RIGHT);
        map.put(KeyEvent.VK_RIGHT, GameAction.MOVE_RIGHT);
        map.put(KeyEvent.VK_SPACE, GameAction.ATTACK);
        map.put(KeyEvent.VK_SHIFT, GameAction.DODGE);
        map.put(KeyEvent.VK_Q, GameAction.BLOCK);
        map.put(KeyEvent.VK_E, GameAction.INTERACT);
        map.put(KeyEvent.VK_ENTER, GameAction.CONFIRM);
        map.put(KeyEvent.VK_ESCAPE, GameAction.PAUSE);
        map.put(KeyEvent.VK_F3, GameAction.TOGGLE_DEBUG);
        map.put(KeyEvent.VK_F4, GameAction.TOGGLE_AI_OVERLAY);
        map.put(KeyEvent.VK_F11, GameAction.TOGGLE_FULLSCREEN);
        map.put(KeyEvent.VK_I, GameAction.INVENTORY);
        map.put(KeyEvent.VK_R, GameAction.USE_POTION);
        map.put(KeyEvent.VK_X, GameAction.DISCARD);
        map.put(KeyEvent.VK_H, GameAction.TOGGLE_HUD);
        map.put(KeyEvent.VK_N, GameAction.NEW_RUN);
        this.keyMap = Collections.unmodifiableMap(map);
    }

    /** Registra as teclas no componente, ativas enquanto a janela tiver foco. */
    public void bind(JComponent component) {
        InputMap inputMap = component.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = component.getActionMap();
        for (int keyCode : keyMap.keySet()) {
            String pressId = "dz-press-" + keyCode;
            String releaseId = "dz-release-" + keyCode;
            for (int modifier : MODIFIERS) {
                inputMap.put(KeyStroke.getKeyStroke(keyCode, modifier, false), pressId);
                inputMap.put(KeyStroke.getKeyStroke(keyCode, modifier, true), releaseId);
            }
            actionMap.put(pressId, new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    keyPressed(keyCode);
                }
            });
            actionMap.put(releaseId, new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    keyReleased(keyCode);
                }
            });
        }
    }

    /** Registra pressão de tecla. Repetições automáticas do SO não geram novo evento de "pressionado". */
    public void keyPressed(int keyCode) {
        GameAction action = keyMap.get(keyCode);
        if (action != null && heldKeys.add(keyCode)) {
            pressEvents.add(action);
        }
    }

    public void keyReleased(int keyCode) {
        heldKeys.remove(keyCode);
        suppressedKeys.remove(keyCode);
    }

    /**
     * Troca de tela (abrir/fechar loja ou inventário): as teclas ainda presas deixam de contar como seguradas e
     * as repetições automáticas do sistema continuam ignoradas até a tecla ser solta. Assim uma tecla presa
     * não abre, confirma e fecha em sequência nem faz o personagem andar sozinho. Descarta cliques pendentes.
     */
    public void suppressHeld() {
        suppressedKeys.addAll(heldKeys);
        clicks.clear();
    }

    /** Solta todas as teclas (ex.: janela perdeu o foco), evitando movimento travado. Descarta cliques pendentes. */
    public void releaseAll() {
        heldKeys.clear();
        suppressedKeys.clear();
        clicks.clear();
    }

    /** Deve ser chamado uma vez por quadro, antes de consultar {@link #wasPressed}. */
    public void beginFrame() {
        pressedThisFrame.clear();
        GameAction action;
        while ((action = pressEvents.poll()) != null) {
            pressedThisFrame.add(action);
        }
        clickThisFrame = clicks.poll();
        clicks.clear(); // um clique por quadro: cliques acumulados não repetem ações
        mouseMovedThisFrame = mouseMoved;
        mouseMoved = false;
    }

    // ---------- Mouse (coordenadas da tela lógica de 960x640) ----------

    /** Posição do cursor, já convertida para as coordenadas lógicas do jogo. */
    public void mouseMoved(int x, int y) {
        mouseX = x;
        mouseY = y;
        mouseMoved = true;
    }

    /** Clique com o botão principal, em coordenadas lógicas. */
    public void mouseClicked(int x, int y) {
        mouseMoved(x, y);
        clicks.add(new Point(x, y));
    }

    public int getMouseX() {
        return mouseX;
    }

    public int getMouseY() {
        return mouseY;
    }

    /** Verdadeiro se o cursor se moveu desde o quadro anterior (o foco segue o mouse só nesse caso). */
    public boolean wasMouseMoved() {
        return mouseMovedThisFrame;
    }

    /** Clique recebido neste quadro, ou null. */
    public Point getClick() {
        return clickThisFrame == null ? null : new Point(clickThisFrame);
    }

    /** Verdadeiro se a ação foi pressionada desde o quadro anterior. */
    public boolean wasPressed(GameAction action) {
        return pressedThisFrame.contains(action);
    }

    public boolean isHeld(GameAction action) {
        for (int keyCode : heldKeys) {
            if (keyMap.get(keyCode) == action && !suppressedKeys.contains(keyCode)) {
                return true;
            }
        }
        return false;
    }

    /** Eixo horizontal: -1 (esquerda), 0 ou 1 (direita). Teclas opostas se anulam. */
    public int getMoveX() {
        return (isHeld(GameAction.MOVE_RIGHT) ? 1 : 0) - (isHeld(GameAction.MOVE_LEFT) ? 1 : 0);
    }

    /** Eixo vertical: -1 (cima), 0 ou 1 (baixo). Teclas opostas se anulam. */
    public int getMoveY() {
        return (isHeld(GameAction.MOVE_DOWN) ? 1 : 0) - (isHeld(GameAction.MOVE_UP) ? 1 : 0);
    }
}
