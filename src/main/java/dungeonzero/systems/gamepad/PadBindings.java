package dungeonzero.systems.gamepad;

import dungeonzero.systems.GameAction;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Botões do controle escolhidos pelo jogador (1.4.1), como as teclas em {@code KeyBindings}. Só as ações de jogo
 * mudam de botão; ficam fixos o analógico e o direcional (andar e navegar), Start (pausa) e A como "confirmar" nos
 * menus — assim nenhuma troca deixa o jogador sem conseguir voltar ao menu. Um botão já usado troca de lugar com o
 * da ação escolhida (nunca dois na mesma ação).
 */
public final class PadBindings {

    /** Ações que mudam de botão, na ordem da tela. */
    public static final List<GameAction> REMAPPABLE = List.of(GameAction.ATTACK, GameAction.DODGE,
            GameAction.BLOCK, GameAction.WEAPON_SKILL, GameAction.USE_POTION, GameAction.INTERACT,
            GameAction.INVENTORY, GameAction.TOGGLE_HUD);

    /** Botões que podem ser escolhidos (Start e o direcional são fixos). */
    public static final List<PadState.Button> ASSIGNABLE = List.of(PadState.Button.A, PadState.Button.B,
            PadState.Button.X, PadState.Button.Y, PadState.Button.LB, PadState.Button.RB, PadState.Button.BACK,
            PadState.Button.LS, PadState.Button.RS);

    private static final Map<GameAction, PadState.Button> DEFAULTS = new EnumMap<>(Map.of(
            GameAction.ATTACK, PadState.Button.A, GameAction.DODGE, PadState.Button.B,
            GameAction.BLOCK, PadState.Button.LB, GameAction.WEAPON_SKILL, PadState.Button.X,
            GameAction.USE_POTION, PadState.Button.Y, GameAction.INTERACT, PadState.Button.RB,
            GameAction.INVENTORY, PadState.Button.BACK, GameAction.TOGGLE_HUD, PadState.Button.RS));

    private PadBindings() {
    }

    /** Botão da ação com as escolhas do jogador (padrão quando não há escolha). */
    public static PadState.Button buttonFor(GameAction action, Map<GameAction, PadState.Button> overrides) {
        PadState.Button b = overrides == null ? null : overrides.get(action);
        return b != null ? b : DEFAULTS.get(action);
    }

    /** Mapa completo ação → botão. */
    public static Map<GameAction, PadState.Button> resolved(Map<GameAction, PadState.Button> overrides) {
        Map<GameAction, PadState.Button> out = new EnumMap<>(GameAction.class);
        for (GameAction a : REMAPPABLE) {
            out.put(a, buttonFor(a, overrides));
        }
        return out;
    }

    /**
     * Escolhe o botão da ação. Se outro botão já fazia essa ação... o outro troca de lugar. Botões fixos (Start,
     * direcional) são recusados: devolve as escolhas sem mudança.
     */
    public static Map<GameAction, PadState.Button> assign(Map<GameAction, PadState.Button> overrides,
                                                          GameAction action, PadState.Button button) {
        Map<GameAction, PadState.Button> current = resolved(overrides);
        if (!REMAPPABLE.contains(action) || !ASSIGNABLE.contains(button)) {
            return overridesOf(current);
        }
        PadState.Button old = current.get(action);
        for (GameAction other : REMAPPABLE) {
            if (other != action && current.get(other) == button) {
                current.put(other, old);
            }
        }
        current.put(action, button);
        return overridesOf(current);
    }

    /** Escolhas inválidas ou repetidas (arquivo editado à mão) voltam ao padrão. */
    public static Map<GameAction, PadState.Button> sanitize(Map<GameAction, PadState.Button> overrides) {
        Map<GameAction, PadState.Button> current = resolved(overrides);
        java.util.Set<PadState.Button> used = java.util.EnumSet.noneOf(PadState.Button.class);
        for (PadState.Button b : current.values()) {
            if (!ASSIGNABLE.contains(b) || !used.add(b)) {
                return new EnumMap<>(GameAction.class);
            }
        }
        return overridesOf(current);
    }

    /** Só o que difere do padrão (o arquivo de opções guarda o mínimo). */
    private static Map<GameAction, PadState.Button> overridesOf(Map<GameAction, PadState.Button> full) {
        Map<GameAction, PadState.Button> out = new EnumMap<>(GameAction.class);
        for (Map.Entry<GameAction, PadState.Button> e : full.entrySet()) {
            if (DEFAULTS.get(e.getKey()) != e.getValue()) {
                out.put(e.getKey(), e.getValue());
            }
        }
        return out;
    }

    /** Nome curto do botão, como impresso nos controles no padrão Xbox. */
    public static String label(PadState.Button b) {
        return switch (b) {
            case BACK -> "Back";
            case START -> "Start";
            case DPAD_UP -> "↑";
            case DPAD_DOWN -> "↓";
            case DPAD_LEFT -> "←";
            case DPAD_RIGHT -> "→";
            default -> b.name();
        };
    }

    /** Escolhas gravadas nas opções (nomes) → botões; nomes inválidos ou repetidos voltam ao padrão. */
    public static Map<GameAction, PadState.Button> fromNames(Map<GameAction, String> names) {
        Map<GameAction, PadState.Button> out = new EnumMap<>(GameAction.class);
        if (names != null) {
            for (Map.Entry<GameAction, String> e : names.entrySet()) {
                PadState.Button b = parse(e.getValue());
                if (b != null && REMAPPABLE.contains(e.getKey())) {
                    out.put(e.getKey(), b);
                }
            }
        }
        return sanitize(out);
    }

    /** Botões → nomes para gravar nas opções. */
    public static Map<GameAction, String> toNames(Map<GameAction, PadState.Button> buttons) {
        Map<GameAction, String> out = new EnumMap<>(GameAction.class);
        for (Map.Entry<GameAction, PadState.Button> e : buttons.entrySet()) {
            out.put(e.getKey(), e.getValue().name());
        }
        return out;
    }

    /** Botão pelo nome gravado nas opções, ou {@code null}. */
    public static PadState.Button parse(String name) {
        for (PadState.Button b : PadState.Button.values()) {
            if (b.name().equalsIgnoreCase(name)) {
                return b;
            }
        }
        return null;
    }
}
