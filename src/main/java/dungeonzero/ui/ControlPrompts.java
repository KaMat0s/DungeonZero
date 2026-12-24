package dungeonzero.ui;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Dicas na tela com o dispositivo em uso (1.4): com o controle, os nomes das teclas padrão viram os botões do
 * controle (padrão Xbox) — "ESPAÇO ataca" vira "A ataca", "[F]" vira "[X]". Com o teclado, o texto fica como está.
 */
public final class ControlPrompts {

    /** Teclas das dicas → ação do jogo. */
    private static final Map<String, dungeonzero.systems.GameAction> KEY_ACTION = Map.of(
            "ESPAÇO", dungeonzero.systems.GameAction.ATTACK, "SHIFT", dungeonzero.systems.GameAction.DODGE,
            "Q", dungeonzero.systems.GameAction.BLOCK, "F", dungeonzero.systems.GameAction.WEAPON_SKILL,
            "R", dungeonzero.systems.GameAction.USE_POTION, "E", dungeonzero.systems.GameAction.INTERACT,
            "I", dungeonzero.systems.GameAction.INVENTORY, "H", dungeonzero.systems.GameAction.TOGGLE_HUD);

    /** Tecla padrão → botão do controle (mesmo mapeamento do {@code PadMapper}; 1.4.1: segue a troca de botões). */
    static volatile Map<String, String> PAD = build(Map.of());

    private static Map<String, String> build(
            Map<dungeonzero.systems.GameAction, dungeonzero.systems.gamepad.PadState.Button> overrides) {
        Map<String, String> m = new java.util.HashMap<>();
        for (Map.Entry<String, dungeonzero.systems.GameAction> e : KEY_ACTION.entrySet()) {
            m.put(e.getKey(), dungeonzero.systems.gamepad.PadBindings.label(
                    dungeonzero.systems.gamepad.PadBindings.buttonFor(e.getValue(), overrides)).toUpperCase(
                    java.util.Locale.ROOT));
        }
        m.put("ESC", "START");
        m.put("ENTER", "A");
        return Map.copyOf(m);
    }

    /** Botões escolhidos pelo jogador (1.4.1): as dicas passam a mostrar os novos. */
    public static void setPadBindings(
            Map<dungeonzero.systems.GameAction, dungeonzero.systems.gamepad.PadState.Button> overrides) {
        PAD = build(overrides == null ? Map.of() : overrides);
    }
    private static final Pattern KEY = Pattern.compile(
            "\\[(ESPAÇO|SHIFT|Q|F|R|E|I|ESC|H|ENTER)\\]|\\b(ESPAÇO|SHIFT|ESC|ENTER)\\b|(?<=\\s|^)(Q)(?= \\(segurar\\))");

    private ControlPrompts() {
    }

    /** Como {@link #adapt}, mas com os botões como ícones ({@code ⟦A⟧}, para {@link PromptText}). */
    public static String tokens(String text, boolean pad) {
        if (!pad || text == null) {
            return text;
        }
        Matcher m = KEY.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String key = m.group(1) != null ? m.group(1) : m.group(2) != null ? m.group(2) : m.group(3);
            String button = PAD.getOrDefault(key, key);
            m.appendReplacement(sb, Matcher.quoteReplacement(PromptText.OPEN + button + PromptText.CLOSE));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    public static String adapt(String text, boolean pad) {
        if (!pad || text == null) {
            return text;
        }
        Matcher m = KEY.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String key = m.group(1) != null ? m.group(1) : m.group(2) != null ? m.group(2) : m.group(3);
            String button = PAD.getOrDefault(key, key);
            String rep = m.group(1) != null ? "[" + button + "]" : button;
            m.appendReplacement(sb, Matcher.quoteReplacement(rep));
        }
        m.appendTail(sb);
        return sb.toString();
    }
}
