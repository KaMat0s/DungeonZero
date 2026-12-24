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

    /** Maior código de tecla registrado (cobre letras, números, teclado numérico e funções). */
    private static final int BINDABLE_MAX = 0x20F;
    /** Modificadores cobertos, para que soltar uma tecla com Shift/Ctrl/Alt pressionado não a "prenda". */
    private static final int[] MODIFIERS = {0, InputEvent.SHIFT_DOWN_MASK,
            InputEvent.CTRL_DOWN_MASK, InputEvent.ALT_DOWN_MASK};

    private final Map<Integer, GameAction> keyMap = new java.util.concurrent.ConcurrentHashMap<>();
    private volatile boolean capturing;
    private volatile int capturedKey = -1;
    /** Ações seguradas e apertadas pelo controle (1.3), somadas às do teclado. */
    private final Set<GameAction> padHeld = java.util.Collections.synchronizedSet(EnumSet.noneOf(GameAction.class));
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
        keyMap.putAll(KeyBindings.keyMap(java.util.Map.of()));
    }

    /** Aplica as teclas escolhidas pelo jogador (1.3). Teclas presas são soltas para não "grudar" na troca. */
    public void applyBindings(java.util.Map<GameAction, Integer> overrides) {
        java.util.Map<Integer, GameAction> next = KeyBindings.keyMap(overrides);
        keyMap.clear();
        keyMap.putAll(next);
        heldKeys.clear();
        suppressedKeys.clear();
    }

    /** Começa a esperar a próxima tecla física (tela de teclas). */
    public void beginCapture() {
        capturedKey = -1;
        capturing = true;
    }

    public boolean isCapturing() {
        return capturing;
    }

    /** Tecla capturada desde {@link #beginCapture()}, ou -1. Encerra a captura quando há uma. */
    public int takeCapturedKey() {
        int key = capturedKey;
        if (key > 0) {
            capturing = false;
            capturedKey = -1;
        }
        return key;
    }

    public void cancelCapture() {
        capturing = false;
        capturedKey = -1;
    }

    public int keyFor(GameAction action) {
        for (java.util.Map.Entry<Integer, GameAction> e : keyMap.entrySet()) {
            if (e.getValue() == action && !KeyBindings.FIXED.containsKey(e.getKey())) {
                return e.getKey();
            }
        }
        return -1;
    }

    /** Registra as teclas no componente, ativas enquanto a janela tiver foco. */
    public void bind(JComponent component) {
        InputMap inputMap = component.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = component.getActionMap();
        for (int keyCode = 1; keyCode <= BINDABLE_MAX; keyCode++) { // todas: as teclas podem ser trocadas depois
            if (KeyEvent.getKeyText(keyCode).startsWith("Unknown")) {
                continue;
            }
            final int code = keyCode;
            String pressId = "dz-press-" + keyCode;
            String releaseId = "dz-release-" + keyCode;
            for (int modifier : MODIFIERS) {
                inputMap.put(KeyStroke.getKeyStroke(keyCode, modifier, false), pressId);
                inputMap.put(KeyStroke.getKeyStroke(keyCode, modifier, true), releaseId);
            }
            actionMap.put(pressId, new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    keyPressed(code);
                }
            });
            actionMap.put(releaseId, new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    keyReleased(code);
                }
            });
        }
    }

    /** Registra pressão de tecla. Repetições automáticas do SO não geram novo evento de "pressionado". */
    public void keyPressed(int keyCode) {
        padActive = false; // 1.4: dicas voltam para as teclas
        if (capturing && keyCode != KeyEvent.VK_ESCAPE && keyCode != KeyEvent.VK_ENTER) {
            capturedKey = keyCode; // tela de teclas: a tecla vira a nova escolha, sem disparar ação
            heldKeys.add(keyCode);
            suppressedKeys.add(keyCode);
            return;
        }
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
        if (padHeld.contains(action)) {
            return true;
        }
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

    // ---------- Controle (1.3) ----------

    /**
     * Estado do controle neste quadro: ações seguradas. Ações que acabaram de ser apertadas viram "pressionadas"
     * (como uma tecla); as seguradas contam em {@link #isHeld}.
     */
    public void applyPad(Set<GameAction> held, Set<GameAction> pressed) {
        synchronized (padHeld) {
            padHeld.clear();
            padHeld.addAll(held);
        }
        pressEvents.addAll(pressed);
        if (!pressed.isEmpty() || !held.isEmpty()) {
            padActive = true; // 1.4: dicas na tela passam a mostrar os botões do controle
        }
    }

    private volatile boolean padActive;

    /** O último dispositivo usado foi o controle (dicas com os botões do controle). */
    public boolean isPadActive() {
        return padActive;
    }


}
