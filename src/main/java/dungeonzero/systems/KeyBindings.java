package dungeonzero.systems;

import java.awt.event.KeyEvent;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Mapeamento de teclas (1.3). Ações de jogo têm uma tecla principal que o jogador pode trocar; as setas,
 * ENTER, ESC e as teclas de função ficam fixas, para nunca ser possível "perder" a navegação dos menus.
 * Trocar para uma tecla já usada por outra ação troca as duas de lugar (sem ação sem tecla).
 */
public final class KeyBindings {

    /** Ações que o jogador pode remapear, na ordem da tela de teclas. */
    public static final List<GameAction> REMAPPABLE = List.of(GameAction.MOVE_UP, GameAction.MOVE_DOWN,
            GameAction.MOVE_LEFT, GameAction.MOVE_RIGHT, GameAction.ATTACK, GameAction.DODGE, GameAction.BLOCK,
            GameAction.WEAPON_SKILL, GameAction.INTERACT, GameAction.USE_POTION, GameAction.INVENTORY,
            GameAction.TOGGLE_HUD);

    /** Teclas principais padrão. */
    public static final Map<GameAction, Integer> DEFAULTS;

    /** Teclas fixas (não podem ser escolhidas para outra ação). */
    public static final Map<Integer, GameAction> FIXED;

    static {
        Map<GameAction, Integer> d = new EnumMap<>(GameAction.class);
        d.put(GameAction.MOVE_UP, KeyEvent.VK_W);
        d.put(GameAction.MOVE_DOWN, KeyEvent.VK_S);
        d.put(GameAction.MOVE_LEFT, KeyEvent.VK_A);
        d.put(GameAction.MOVE_RIGHT, KeyEvent.VK_D);
        d.put(GameAction.ATTACK, KeyEvent.VK_SPACE);
        d.put(GameAction.DODGE, KeyEvent.VK_SHIFT);
        d.put(GameAction.BLOCK, KeyEvent.VK_Q);
        d.put(GameAction.WEAPON_SKILL, KeyEvent.VK_F);
        d.put(GameAction.INTERACT, KeyEvent.VK_E);
        d.put(GameAction.USE_POTION, KeyEvent.VK_R);
        d.put(GameAction.INVENTORY, KeyEvent.VK_I);
        d.put(GameAction.TOGGLE_HUD, KeyEvent.VK_H);
        DEFAULTS = java.util.Collections.unmodifiableMap(d);
        Map<Integer, GameAction> f = new LinkedHashMap<>();
        f.put(KeyEvent.VK_UP, GameAction.MOVE_UP);
        f.put(KeyEvent.VK_DOWN, GameAction.MOVE_DOWN);
        f.put(KeyEvent.VK_LEFT, GameAction.MOVE_LEFT);
        f.put(KeyEvent.VK_RIGHT, GameAction.MOVE_RIGHT);
        f.put(KeyEvent.VK_ENTER, GameAction.CONFIRM);
        f.put(KeyEvent.VK_ESCAPE, GameAction.PAUSE);
        f.put(KeyEvent.VK_F3, GameAction.TOGGLE_DEBUG);
        f.put(KeyEvent.VK_F4, GameAction.TOGGLE_AI_OVERLAY);
        f.put(KeyEvent.VK_F11, GameAction.TOGGLE_FULLSCREEN);
        f.put(KeyEvent.VK_X, GameAction.DISCARD);
        f.put(KeyEvent.VK_N, GameAction.NEW_RUN);
        FIXED = java.util.Collections.unmodifiableMap(f);
    }

    private KeyBindings() {
    }

    /** A tecla pode ser escolhida para uma ação remapeável? */
    public static boolean isAssignable(int keyCode) {
        return keyCode > 0 && !FIXED.containsKey(keyCode) && keyCode != KeyEvent.VK_UNDEFINED
                && keyCode != KeyEvent.VK_WINDOWS && keyCode != KeyEvent.VK_CONTEXT_MENU;
    }

    /** Tecla principal da ação com as trocas do jogador. */
    public static int keyFor(GameAction action, Map<GameAction, Integer> overrides) {
        Integer o = overrides.get(action);
        return o != null ? o : DEFAULTS.getOrDefault(action, -1);
    }

    /**
     * Atribui {@code keyCode} à ação. Se outra ação usava a tecla, ela fica com a tecla antiga desta.
     *
     * @return as novas trocas, ou as mesmas se a tecla não pode ser usada
     */
    public static Map<GameAction, Integer> assign(Map<GameAction, Integer> overrides, GameAction action,
                                                  int keyCode) {
        if (!REMAPPABLE.contains(action) || !isAssignable(keyCode)) {
            return overrides;
        }
        Map<GameAction, Integer> next = new EnumMap<>(GameAction.class);
        next.putAll(overrides);
        int previous = keyFor(action, overrides);
        for (GameAction other : REMAPPABLE) {
            if (other != action && keyFor(other, overrides) == keyCode) {
                next.put(other, previous);
            }
        }
        next.put(action, keyCode);
        return clean(next);
    }

    /** Descarta trocas inválidas ou repetidas (arquivo editado à mão): o que sobrar duplicado volta ao padrão. */
    public static Map<GameAction, Integer> sanitize(Map<GameAction, Integer> overrides) {
        Map<GameAction, Integer> out = new EnumMap<>(GameAction.class);
        for (Map.Entry<GameAction, Integer> e : overrides.entrySet()) {
            if (REMAPPABLE.contains(e.getKey()) && isAssignable(e.getValue())) {
                out.put(e.getKey(), e.getValue());
            }
        }
        java.util.Set<Integer> used = new java.util.HashSet<>();
        for (GameAction a : REMAPPABLE) {
            int key = keyFor(a, out);
            if (!used.add(key)) {
                out.remove(a);
            }
        }
        used.clear();
        for (GameAction a : REMAPPABLE) {
            if (!used.add(keyFor(a, out))) {
                return new EnumMap<>(GameAction.class); // ainda repetido: tudo volta ao padrão
            }
        }
        return clean(out);
    }

    private static Map<GameAction, Integer> clean(Map<GameAction, Integer> map) {
        map.entrySet().removeIf(e -> e.getValue().equals(DEFAULTS.get(e.getKey())));
        return map;
    }

    /** Mapa completo tecla → ação (fixas + principais). */
    public static Map<Integer, GameAction> keyMap(Map<GameAction, Integer> overrides) {
        Map<Integer, GameAction> map = new java.util.HashMap<>(FIXED);
        for (GameAction a : REMAPPABLE) {
            map.put(keyFor(a, overrides), a);
        }
        return map;
    }

    /** Nome legível da tecla. */
    public static String name(int keyCode) {
        return switch (keyCode) {
            case KeyEvent.VK_SPACE -> "Espaço";
            case KeyEvent.VK_SHIFT -> "Shift";
            case KeyEvent.VK_CONTROL -> "Ctrl";
            case KeyEvent.VK_ALT -> "Alt";
            case KeyEvent.VK_TAB -> "Tab";
            case KeyEvent.VK_BACK_SPACE -> "Backspace";
            default -> KeyEvent.getKeyText(keyCode);
        };
    }

    /** Nome da ação na tela de teclas. */
    public static String label(GameAction action) {
        return switch (action) {
            case MOVE_UP -> "Mover para cima";
            case MOVE_DOWN -> "Mover para baixo";
            case MOVE_LEFT -> "Mover para a esquerda";
            case MOVE_RIGHT -> "Mover para a direita";
            case ATTACK -> "Atacar";
            case DODGE -> "Esquivar";
            case BLOCK -> "Bloquear";
            case WEAPON_SKILL -> "Habilidade da arma";
            case INTERACT -> "Interagir";
            case USE_POTION -> "Poção rápida";
            case INVENTORY -> "Inventário";
            case TOGGLE_HUD -> "HUD compacta";
            default -> action.name();
        };
    }
}
