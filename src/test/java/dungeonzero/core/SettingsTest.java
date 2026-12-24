package dungeonzero.core;

import dungeonzero.combat.ResonanceConfig;
import dungeonzero.systems.GameAction;
import dungeonzero.systems.GameOptions;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.KeyBindings;
import dungeonzero.systems.OptionsStore;
import dungeonzero.systems.ParticleSystem;
import dungeonzero.systems.gamepad.Deadzone;
import dungeonzero.systems.gamepad.GamepadBackend;
import dungeonzero.systems.gamepad.PadMapper;
import dungeonzero.systems.gamepad.PadState;
import dungeonzero.ui.MenuLayout;
import dungeonzero.ui.MenuView;
import dungeonzero.ui.TitleLayout;
import dungeonzero.ui.VisualComfort;
import dungeonzero.utils.Palette;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** ST01–ST10: opções da 1.3 — volume geral, brilho, partículas, janela, teclas e controle. */
class SettingsTest {

    private InputHandler input;
    private GameManager game;
    private Path dir;
    private OptionsStore store;

    @BeforeEach
    void setUp() throws IOException {
        dir = Files.createTempDirectory("dz-settings");
        store = new OptionsStore(dir.resolve("options.properties"));
        input = new InputHandler();
        game = new GameManager(input, ResonanceConfig.DEFAULT, store);
    }

    private void tap(int key) {
        input.keyPressed(key);
        game.update(1 / 60.0);
        input.keyReleased(key);
        game.update(1 / 60.0);
    }

    private void click(Rectangle r) {
        input.mouseClicked(r.x + r.width / 2, r.y + r.height / 2);
        game.update(1 / 60.0);
    }

    private MenuView menu() {
        return game.getMenu();
    }

    private void openOptionsAt(int row) {
        click(TitleLayout.row(2));
        assertEquals(MenuView.Screen.OPTIONS, menu().getScreen());
        for (int i = 0; i < row; i++) {
            tap(KeyEvent.VK_DOWN);
        }
        assertEquals(row, menu().getSelected());
    }

    @Test
    @DisplayName("ST01 — 18 linhas (1.4) cabem no painel, sem sobrepor, e o mouse acerta cada uma")
    void layoutFits() {
        click(TitleLayout.row(2));
        int rows = menu().getItems().size();
        assertEquals(18, rows); // 1.4: + ambiente, tamanho do texto e legendas de sons
        Rectangle panel = MenuLayout.OPTIONS_PANEL;
        for (int i = 0; i < rows; i++) {
            Rectangle r = MenuLayout.optionRow(i);
            assertTrue(panel.contains(r), "linha " + i + " dentro do painel");
            assertTrue(r.y + r.height < panel.y + panel.height - 24, "rodapé livre");
            if (i > 0) {
                assertFalse(r.intersects(MenuLayout.optionRow(i - 1)));
            }
            assertTrue(r.contains(MenuLayout.decrease(i)) && r.contains(MenuLayout.increase(i)), "setas na linha");
        }
        click(MenuLayout.optionRow(16));
        assertEquals(MenuView.Screen.HOW_TO_PLAY, menu().getScreen(), "clique em \"Como jogar\"");
    }

    @Test
    @DisplayName("ST02 — Volume geral multiplica música e efeitos; brilho, partículas, janela e zona morta ajustam e gravam")
    void newOptionsPersist() {
        openOptionsAt(7);
        for (int i = 0; i < 5; i++) {
            tap(KeyEvent.VK_LEFT);
        }
        assertEquals(50, menu().getMasterVolume());
        GameOptions o = new GameOptions();
        o.copyFrom(game.getMenu().getOptions());
        assertEquals(Math.round(GameOptions.DEFAULT_MUSIC * 0.5f), o.effectiveMusic());
        tap(KeyEvent.VK_DOWN);
        tap(KeyEvent.VK_RIGHT);
        assertEquals(70, menu().getBrightness());
        assertEquals(70, VisualComfort.getBrightness(), "brilho vale na hora");
        tap(KeyEvent.VK_DOWN);
        tap(KeyEvent.VK_LEFT);
        assertEquals("Médias", menu().getParticlesLabel());
        tap(KeyEvent.VK_DOWN);
        tap(KeyEvent.VK_RIGHT);
        assertEquals("1280×720", menu().getWindowLabel());
        tap(KeyEvent.VK_DOWN);
        tap(KeyEvent.VK_DOWN);
        tap(KeyEvent.VK_RIGHT);
        assertEquals("25%", menu().getDeadzoneLabel());
        tap(KeyEvent.VK_ESCAPE);
        GameOptions saved = store.load();
        assertEquals(50, saved.getMasterVolume());
        assertEquals(70, saved.getBrightness());
        assertEquals(1, saved.getParticles());
        assertEquals(1, saved.getWindowSize());
        assertEquals(3, saved.getDeadzone());
        GameOptions fresh = new OptionsStore(dir.resolve("nada.properties")).load();
        assertEquals(GameOptions.DEFAULT_BRIGHTNESS, fresh.getBrightness());
        assertEquals(2, fresh.getParticles(), "padrão: todas as partículas");
    }

    @Test
    @DisplayName("ST03 — Brilho: mais brilho, menos escuridão (a cor do bioma fica); o padrão é mais claro que a 1.2")
    void brightness() {
        Color base = Palette.AMBIENT_DARKNESS;
        int prev = 256;
        for (int b = 0; b <= 100; b += 10) {
            Color c = VisualComfort.darkness(base, b);
            assertTrue(c.getAlpha() <= prev, "brilho " + b);
            assertEquals(base.getRed(), c.getRed());
            prev = c.getAlpha();
        }
        assertEquals(base.getAlpha(), VisualComfort.darkness(base, 25).getAlpha(), 1, "25 ≈ 1.2");
        assertTrue(VisualComfort.darkness(base, GameOptions.DEFAULT_BRIGHTNESS).getAlpha()
                < base.getAlpha() * 0.7, "padrão claramente mais claro");
        assertTrue(VisualComfort.darkness(base, 100).getAlpha() > 0, "nunca some de todo: ainda é uma masmorra");
    }

    @Test
    @DisplayName("ST04 — Partículas: a opção corta na proporção certa, sem sortear")
    void particles() {
        ParticleSystem full = new ParticleSystem();
        ParticleSystem low = new ParticleSystem();
        low.setDensity(GameOptions.PARTICLE_DENSITY[0]);
        for (int i = 0; i < 200; i++) {
            full.emit(0, 0, 0, 0, 0, 5, 2, 0xFFFFFFFF);
            low.emit(0, 0, 0, 0, 0, 5, 2, 0xFFFFFFFF);
        }
        assertEquals(200, full.getParticles().size());
        assertEquals(Math.round(200 * GameOptions.PARTICLE_DENSITY[0]), low.getParticles().size(), 1);
    }

    @Test
    @DisplayName("ST05 — Teclas: trocar a de Atacar vale na hora; a antiga para de atacar; gravado e relido")
    void remapAttack() {
        openOptionsAt(11);
        tap(KeyEvent.VK_ENTER);
        assertEquals(MenuView.Screen.KEYS, menu().getScreen());
        int attackRow = KeyBindings.REMAPPABLE.indexOf(GameAction.ATTACK);
        for (int i = 0; i < attackRow; i++) {
            tap(KeyEvent.VK_DOWN);
        }
        tap(KeyEvent.VK_ENTER);
        assertTrue(menu().isCapturingKey());
        tap(KeyEvent.VK_J);
        assertFalse(menu().isCapturingKey());
        assertEquals("J", menu().getKeyNames().get(attackRow));
        assertEquals(MenuView.Screen.KEYS, menu().getScreen(), "a tecla capturada não dispara ação no menu");
        input.keyPressed(KeyEvent.VK_J);
        input.beginFrame();
        assertTrue(input.wasPressed(GameAction.ATTACK));
        input.keyReleased(KeyEvent.VK_J);
        input.keyPressed(KeyEvent.VK_SPACE);
        input.beginFrame();
        assertFalse(input.wasPressed(GameAction.ATTACK), "Espaço não ataca mais");
        input.keyReleased(KeyEvent.VK_SPACE);
        tap(KeyEvent.VK_ESCAPE);
        tap(KeyEvent.VK_ESCAPE);
        assertEquals(KeyEvent.VK_J, KeyBindings.keyFor(GameAction.ATTACK, store.load().getKeyOverrides()));
        InputHandler other = new InputHandler();
        GameManager reopened = new GameManager(other, ResonanceConfig.DEFAULT, store);
        other.keyPressed(KeyEvent.VK_J);
        other.beginFrame();
        assertTrue(other.wasPressed(GameAction.ATTACK), "relido ao abrir o jogo: " + reopened.getState());
    }

    @Test
    @DisplayName("ST06 — Tecla já usada troca de lugar; teclas reservadas são recusadas; restaurar volta ao padrão")
    void swapReservedRestore() {
        Map<GameAction, Integer> none = new EnumMap<>(GameAction.class);
        Map<GameAction, Integer> swapped = KeyBindings.assign(none, GameAction.ATTACK, KeyEvent.VK_Q);
        assertEquals(KeyEvent.VK_Q, KeyBindings.keyFor(GameAction.ATTACK, swapped));
        assertEquals(KeyEvent.VK_SPACE, KeyBindings.keyFor(GameAction.BLOCK, swapped), "Bloquear ficou com o Espaço");
        assertEquals(swapped, KeyBindings.assign(swapped, GameAction.DODGE, KeyEvent.VK_ESCAPE), "ESC é fixo");
        assertEquals(swapped, KeyBindings.assign(swapped, GameAction.DODGE, KeyEvent.VK_UP), "setas são fixas");
        Set<Integer> used = new java.util.HashSet<>();
        for (GameAction a : KeyBindings.REMAPPABLE) {
            assertTrue(used.add(KeyBindings.keyFor(a, swapped)), "sem tecla repetida");
        }
        // arquivo editado à mão com tecla repetida: volta ao padrão
        Map<GameAction, Integer> broken = new EnumMap<>(GameAction.class);
        broken.put(GameAction.ATTACK, KeyEvent.VK_E);
        Map<GameAction, Integer> fixed = KeyBindings.sanitize(broken);
        used.clear();
        for (GameAction a : KeyBindings.REMAPPABLE) {
            assertTrue(used.add(KeyBindings.keyFor(a, fixed)));
        }
        openOptionsAt(11);
        tap(KeyEvent.VK_ENTER);
        game.getMenu().getOptions().setKeyOverrides(swapped);
        for (int i = 0; i < KeyBindings.REMAPPABLE.size(); i++) {
            tap(KeyEvent.VK_DOWN);
        }
        tap(KeyEvent.VK_ENTER); // Restaurar padrão
        assertTrue(game.getMenu().getOptions().getKeyOverrides().isEmpty());
    }

    @Test
    @DisplayName("ST07 — ESC cancela a espera da tecla sem trocar nada")
    void cancelCapture() {
        openOptionsAt(11);
        tap(KeyEvent.VK_ENTER);
        tap(KeyEvent.VK_ENTER);
        assertTrue(menu().isCapturingKey());
        tap(KeyEvent.VK_ESCAPE);
        assertFalse(menu().isCapturingKey());
        assertEquals(MenuView.Screen.KEYS, menu().getScreen());
        assertTrue(game.getMenu().getOptions().getKeyOverrides().isEmpty());
    }

    @Test
    @DisplayName("ST08 — Zona morta radial: dentro dela nada; fora, curso contínuo de 0 a 1 sem favorecer diagonais")
    void deadzone() {
        double[] in = Deadzone.apply(0.1, 0.1, 0.2);
        assertEquals(0, in[0], 1e-12);
        assertEquals(0, in[1], 1e-12);
        double[] edge = Deadzone.apply(0.2001, 0, 0.2);
        assertTrue(edge[0] < 0.01, "sem pulo na borda");
        double[] full = Deadzone.apply(1, 0, 0.2);
        assertEquals(1, full[0], 1e-9);
        double[] diag = Deadzone.apply(0.8, 0.8, 0.2);
        assertEquals(1, Math.hypot(diag[0], diag[1]), 1e-9, "diagonal limitada ao círculo");
        assertEquals(0, Deadzone.trigger(0.15, 0.2), 1e-12);
        assertEquals(1, Deadzone.trigger(1, 0.2), 1e-12);
    }

    @Test
    @DisplayName("ST09 — Controle: botões viram ações (aperto conta uma vez), analógico com histerese, gatilho bloqueia")
    void padMapping() {
        PadMapper mapper = new PadMapper();
        PadMapper.Result r = mapper.update(new PadState(0.9, 0, 0, 0, PadState.Button.A.bit()), 0.2);
        assertTrue(r.held().contains(GameAction.MOVE_RIGHT));
        assertTrue(r.pressed().contains(GameAction.ATTACK));
        r = mapper.update(new PadState(0.48, 0, 0, 0, PadState.Button.A.bit()), 0.2); // 0,35 depois da zona morta
        assertTrue(r.held().contains(GameAction.MOVE_RIGHT), "histerese: continua andando perto da borda");
        assertFalse(r.pressed().contains(GameAction.ATTACK), "segurar A não repete o ataque");
        r = mapper.update(new PadState(0.1, 0, 0.9, 0, 0), 0.2);
        assertFalse(r.held().contains(GameAction.MOVE_RIGHT), "dentro da zona morta: parado");
        assertTrue(r.held().contains(GameAction.BLOCK), "gatilho esquerdo bloqueia");
        r = mapper.update(new PadState(0, 0, 0, 0, PadState.Button.START.bit() | PadState.Button.B.bit()), 0.2);
        assertTrue(r.pressed().contains(GameAction.PAUSE));
        assertTrue(r.pressed().contains(GameAction.DODGE));
    }

    @Test
    @DisplayName("ST10 — Controle no jogo: lido no quadro, abre a pausa e anda; sem controle, nada muda")
    void padInGame() {
        final PadState[] state = {PadState.NONE};
        game.setGamepad(new GamepadBackend() {
            @Override
            public PadState poll() {
                return state[0];
            }

            @Override
            public boolean isConnected() {
                return true;
            }

            @Override
            public String describe() {
                return "Controle de teste";
            }
        });
        assertEquals("Controle de teste", menu().getGamepadStatus());
        state[0] = new PadState(0, 0, 0, 0, PadState.Button.A.bit());
        game.update(1 / 60.0); // A no menu: Novo Jogo → escolha do modo
        state[0] = PadState.NONE;
        game.update(1 / 60.0);
        state[0] = new PadState(0, 0, 0, 0, PadState.Button.A.bit());
        game.update(1 / 60.0); // Expedição
        state[0] = PadState.NONE;
        game.update(1 / 60.0);
        assertEquals(GameState.PLAYING, game.getState());
        double x = game.getPlayer().getX();
        state[0] = new PadState(1, 0, 0, 0, 0);
        for (int i = 0; i < 30; i++) {
            game.update(1 / 60.0);
        }
        assertTrue(game.getPlayer().getX() > x, "analógico anda");
        state[0] = new PadState(0, 0, 0, 0, PadState.Button.START.bit());
        game.update(1 / 60.0);
        assertEquals(GameState.PAUSED, game.getState());
        game.setGamepad(null);
        assertEquals("Indisponível", menu().getGamepadStatus());
    }
}
