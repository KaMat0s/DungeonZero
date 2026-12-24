package dungeonzero.core;

import dungeonzero.combat.ResonanceConfig;
import dungeonzero.systems.GameAction;
import dungeonzero.systems.GameOptions;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.OptionsStore;
import dungeonzero.systems.gamepad.GamepadBackend;
import dungeonzero.systems.gamepad.PadBindings;
import dungeonzero.systems.gamepad.PadMapper;
import dungeonzero.systems.gamepad.PadState;
import dungeonzero.ui.ControlPrompts;
import dungeonzero.ui.MenuView;
import dungeonzero.ui.PromptText;
import dungeonzero.ui.TitleLayout;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PD01–PD06 — Controle 1.4.1 (lógica; sem controle físico neste ambiente): troca de botões, sensibilidade, tela do
 * controle com captura do botão, desconexão que pausa, dicas com os botões escolhidos e dispositivo em uso.
 */
class Pad141Test {

    /** Controle de mentira: o teste decide o que está apertado e se está ligado. */
    static final class FakePad implements GamepadBackend {
        PadState state = PadState.NONE;
        boolean connected = true;

        @Override
        public PadState poll() {
            return connected ? state : PadState.NONE;
        }

        @Override
        public boolean isConnected() {
            return connected;
        }

        @Override
        public String describe() {
            return "Controle de teste";
        }
    }

    private static PadState press(PadState.Button... buttons) {
        int bits = 0;
        for (PadState.Button b : buttons) {
            bits |= b.bit();
        }
        return new PadState(0, 0, 0, 0, bits);
    }

    @Test
    @DisplayName("PD01 — Troca de botões: o botão já usado troca de lugar; Start e direcional são recusados; arquivo repetido volta ao padrão; gravado e relido")
    void bindings() throws Exception {
        Map<GameAction, PadState.Button> none = new EnumMap<>(GameAction.class);
        Map<GameAction, PadState.Button> swapped = PadBindings.assign(none, GameAction.ATTACK, PadState.Button.Y);
        assertEquals(PadState.Button.Y, PadBindings.buttonFor(GameAction.ATTACK, swapped));
        assertEquals(PadState.Button.A, PadBindings.buttonFor(GameAction.USE_POTION, swapped), "Poção ficou com o A");
        assertEquals(swapped, PadBindings.assign(swapped, GameAction.DODGE, PadState.Button.START), "Start é fixo");
        assertEquals(swapped, PadBindings.assign(swapped, GameAction.DODGE, PadState.Button.DPAD_UP));
        Set<PadState.Button> used = new HashSet<>();
        for (GameAction a : PadBindings.REMAPPABLE) {
            assertTrue(used.add(PadBindings.buttonFor(a, swapped)), "sem botão repetido");
        }
        Map<GameAction, PadState.Button> broken = new EnumMap<>(GameAction.class);
        broken.put(GameAction.ATTACK, PadState.Button.B);
        assertTrue(PadBindings.sanitize(broken).isEmpty(), "repetido: volta ao padrão");
        Path dir = Files.createTempDirectory("dz-pad");
        OptionsStore store = new OptionsStore(dir.resolve("o.properties"));
        GameOptions o = new GameOptions();
        o.setPadOverrides(PadBindings.toNames(swapped));
        o.setPadSensitivity(2);
        assertTrue(store.save(o));
        GameOptions back = store.load();
        assertEquals(swapped, PadBindings.fromNames(back.getPadOverrides()));
        Map<GameAction, String> handEdited = new EnumMap<>(GameAction.class);
        handEdited.put(GameAction.ATTACK, "START");
        assertTrue(PadBindings.fromNames(handEdited).isEmpty(), "nome inválido no arquivo: padrão");
        assertEquals(2, back.getPadSensitivity());
    }

    @Test
    @DisplayName("PD02 — Mapeador: ação no botão escolhido, A sempre confirma; sensibilidade muda o curso necessário do analógico")
    void mapper() {
        Map<GameAction, PadState.Button> swapped = PadBindings.assign(Map.of(), GameAction.ATTACK, PadState.Button.Y);
        PadMapper m = new PadMapper();
        PadMapper.Result r = m.update(press(PadState.Button.Y), 0.2, swapped, PadMapper.AXIS_ON);
        assertTrue(r.pressed().contains(GameAction.ATTACK));
        m.update(PadState.NONE, 0.2, swapped, PadMapper.AXIS_ON);
        r = m.update(press(PadState.Button.A), 0.2, swapped, PadMapper.AXIS_ON);
        assertTrue(r.pressed().contains(GameAction.CONFIRM));
        assertTrue(r.pressed().contains(GameAction.USE_POTION));
        assertFalse(r.pressed().contains(GameAction.ATTACK));
        // lx 0,55 com zona morta 0,2 → 0,44 de curso: anda na alta (0,30), não na média (0,45) nem na baixa (0,60)
        PadState tilt = new PadState(0.55, 0, 0, 0, 0);
        double[] axis = GameOptions.PAD_SENSITIVITY_AXIS;
        assertFalse(new PadMapper().update(tilt, 0.2, Map.of(), axis[0]).held().contains(GameAction.MOVE_RIGHT));
        assertFalse(new PadMapper().update(tilt, 0.2, Map.of(), axis[1]).held().contains(GameAction.MOVE_RIGHT));
        assertTrue(new PadMapper().update(tilt, 0.2, Map.of(), axis[2]).held().contains(GameAction.MOVE_RIGHT));
    }

    private InputHandler input;
    private GameManager game;
    private FakePad pad;
    private OptionsStore store;

    private void setUp() throws Exception {
        Path dir = Files.createTempDirectory("dz-pad-menu");
        store = new OptionsStore(dir.resolve("options.properties"));
        input = new InputHandler();
        game = new GameManager(input, ResonanceConfig.DEFAULT, store);
        pad = new FakePad();
        game.setGamepad(pad);
    }

    private void tap(int key) {
        input.keyPressed(key);
        game.update(1 / 60.0);
        input.keyReleased(key);
        game.update(1 / 60.0);
    }

    private void padTap(PadState.Button b) {
        pad.state = press(b);
        game.update(1 / 60.0);
        pad.state = PadState.NONE;
        game.update(1 / 60.0);
    }

    @Test
    @DisplayName("PD03 — Tela do controle: ENTER na linha do controle abre a tela; trocar Atacar para Y apertando Y; Start recusado; gravado ao sair")
    void padScreen() throws Exception {
        setUp();
        Rectangle options = TitleLayout.row(2);
        input.mouseClicked(options.x + options.width / 2, options.y + options.height / 2);
        game.update(1 / 60.0);
        for (int i = 0; i < MenuController.OPTION_DEADZONE; i++) {
            tap(KeyEvent.VK_DOWN);
        }
        tap(KeyEvent.VK_ENTER);
        assertEquals(MenuView.Screen.PAD, game.getMenu().getScreen());
        assertTrue(game.getMenu().getDeviceLine().startsWith("Em uso"));
        int attackRow = MenuController.PAD_FIRST_ACTION + PadBindings.REMAPPABLE.indexOf(GameAction.ATTACK);
        for (int i = 0; i < attackRow; i++) {
            padTap(PadState.Button.DPAD_DOWN); // navegação completa pelo direcional
        }
        assertEquals(attackRow, game.getMenu().getSelected());
        padTap(PadState.Button.A); // A confirma: começa a esperar o botão
        assertTrue(game.getMenu().isCapturingPad());
        padTap(PadState.Button.START);
        assertFalse(game.getMenu().isCapturingPad(), "Start recusado cancela");
        assertEquals(PadState.Button.A, PadBindings.buttonFor(GameAction.ATTACK,
                PadBindings.fromNames(game.getMenu().getOptions().getPadOverrides())));
        padTap(PadState.Button.A);
        assertTrue(game.getMenu().isCapturingPad());
        padTap(PadState.Button.Y);
        assertFalse(game.getMenu().isCapturingPad());
        assertEquals(PadState.Button.Y, PadBindings.buttonFor(GameAction.ATTACK,
                PadBindings.fromNames(game.getMenu().getOptions().getPadOverrides())));
        assertEquals(MenuView.Screen.PAD, game.getMenu().getScreen(), "o botão capturado não dispara ação no menu");
        tap(KeyEvent.VK_ESCAPE);
        tap(KeyEvent.VK_ESCAPE);
        assertEquals(PadState.Button.Y, PadBindings.buttonFor(GameAction.ATTACK,
                PadBindings.fromNames(store.load().getPadOverrides())));
    }

    @Test
    @DisplayName("PD04 — Desconexão em jogo: pausa, solta o que estava segurado e avisa; ao religar, avisa de novo")
    void disconnect() throws Exception {
        setUp();
        game.newGame(3);
        game.forceState(GameState.PLAYING);
        pad.state = press(PadState.Button.LB);
        game.update(1 / 60.0);
        assertTrue(input.isHeld(GameAction.BLOCK));
        pad.connected = false;
        game.update(1 / 60.0);
        assertEquals(GameState.PAUSED, game.getState());
        assertFalse(input.isHeld(GameAction.BLOCK), "nada fica segurado");
        assertEquals(1, game.getPadDisconnects());
        pad.connected = true;
        pad.state = PadState.NONE;
        game.update(1 / 60.0);
        assertEquals(GameState.PAUSED, game.getState(), "volta só quando o jogador quiser");
    }

    @Test
    @DisplayName("PD05 — Dicas: com o controle, os botões escolhidos viram ícones; com o teclado, o texto fica igual")
    void prompts() {
        try {
            ControlPrompts.setPadBindings(PadBindings.assign(Map.of(), GameAction.ATTACK, PadState.Button.Y));
            assertEquals("⟦Y⟧ ataca", ControlPrompts.tokens("ESPAÇO ataca", true));
            assertEquals("Y ataca", ControlPrompts.adapt("ESPAÇO ataca", true));
            assertEquals("ESPAÇO ataca", ControlPrompts.tokens("ESPAÇO ataca", false));
            assertEquals("⟦START⟧ pausa", ControlPrompts.tokens("ESC pausa", true));
            BufferedImage img = new BufferedImage(200, 30, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            int w = PromptText.width(g, "⟦Y⟧ ataca");
            int drawn = PromptText.draw(g, "⟦Y⟧ ataca", 2, 20, java.awt.Color.WHITE);
            g.dispose();
            assertEquals(w, drawn);
            int green = 0;
            for (int y = 0; y < 30; y++) {
                for (int x = 0; x < 20; x++) {
                    int c = img.getRGB(x, y);
                    green += (c >>> 24) > 200 && (c >> 16 & 0xFF) > 180 && (c >> 8 & 0xFF) > 140 && (c & 0xFF) < 120 ? 1 : 0;
                }
            }
            assertTrue(green > 20, "ícone amarelo do Y desenhado: " + green);
        } finally {
            ControlPrompts.setPadBindings(Map.of());
        }
    }

    @Test
    @DisplayName("PD06 — Teclado e controle juntos: o último usado decide as dicas; o dispositivo em uso aparece na tela do controle")
    void deviceLine() throws Exception {
        setUp();
        game.update(1 / 60.0);
        padTap(PadState.Button.B);
        assertTrue(game.isPadActive());
        assertTrue(game.getMenu().getDeviceLine().contains("controle — Controle de teste"));
        tap(KeyEvent.VK_DOWN);
        assertFalse(game.isPadActive());
        assertTrue(game.getMenu().getDeviceLine().contains("teclado"));
        pad.connected = false;
        game.update(1 / 60.0);
        assertTrue(game.getMenu().getDeviceLine().contains("nenhum controle"));
    }
}
