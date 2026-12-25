package dungeonzero.core;

import dungeonzero.combat.ResonanceConfig;
import dungeonzero.systems.GameOptions;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.OptionsStore;
import dungeonzero.systems.RunRecords;
import dungeonzero.systems.SoundSystem;
import dungeonzero.systems.TutorialSystem;
import dungeonzero.ui.MenuLayout;
import dungeonzero.ui.MenuView;
import dungeonzero.ui.TitleLayout;
import dungeonzero.utils.AssetManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** M5 — menu inicial, pausa, opções, "Como jogar" e gravação das opções. */
class MenuTest {

    private InputHandler input;
    private GameManager game;
    private Path dir;
    private OptionsStore store;
    private int exits;

    @BeforeEach
    void setUp() throws IOException {
        dir = Files.createTempDirectory("dz-options");
        store = new OptionsStore(dir.resolve("sub").resolve("options.properties"));
        input = new InputHandler();
        game = new GameManager(input, ResonanceConfig.DEFAULT, store);
        game.setExitHandler(() -> exits++);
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

    @Test
    @DisplayName("M01 — O jogo abre no menu inicial (itens da imagem oficial), sem partida e sem simular o mundo")
    void startsInMenu() {
        assertEquals(GameState.MENU, game.getState());
        assertNull(game.getPlayer());
        assertEquals(MenuView.Screen.MAIN, menu().getScreen());
        assertEquals(java.util.List.of("Novo Jogo", "Continuar", "Opções", "Estatísticas", "Créditos", "Sair"),
                menu().getItems());
        assertFalse(menu().isContinueAvailable());
        for (int i = 0; i < 120; i++) {
            game.update(1 / 60.0);
        }
        assertEquals(GameState.MENU, game.getState());
        assertEquals(0, game.getPlayTimeSeconds(), 1e-12);
    }

    @Test
    @DisplayName("M02 — \"Novo Jogo\" (ENTER) inicia a partida no andar 1")
    void playStartsGame() {
        tap(KeyEvent.VK_ENTER);
        tap(KeyEvent.VK_ENTER); // modo: Expedição
        assertEquals(GameState.PLAYING, game.getState());
        assertEquals(1, game.getFloorNumber());
        assertTrue(game.getPlayer() != null);
    }

    @Test
    @DisplayName("M03 — Navegação circular pula \"Continuar\" sem partida; mouse seleciona e clica nas linhas")
    void navigation() {
        tap(KeyEvent.VK_UP);
        assertEquals(5, menu().getSelected(), "de \"Novo Jogo\" para cima vai a \"Sair\"");
        tap(KeyEvent.VK_S);
        assertEquals(0, menu().getSelected());
        tap(KeyEvent.VK_DOWN);
        assertEquals(2, menu().getSelected(), "\"Continuar\" desabilitado é pulado");
        Rectangle stats = TitleLayout.row(3);
        input.mouseMoved(stats.x + 5, stats.y + 5);
        game.update(1 / 60.0);
        assertEquals(3, menu().getSelected(), "passar o mouse seleciona");
        click(stats);
        assertEquals(MenuView.Screen.STATISTICS, menu().getScreen());
        tap(KeyEvent.VK_ESCAPE);
        assertEquals(MenuView.Screen.MAIN, menu().getScreen());
        assertEquals(3, menu().getSelected(), "volta com \"Estatísticas\" selecionado");
        click(TitleLayout.row(4));
        assertEquals(MenuView.Screen.CREDITS, menu().getScreen());
        tap(KeyEvent.VK_ENTER);
        assertEquals(MenuView.Screen.MAIN, menu().getScreen());
        click(TitleLayout.row(1));
        assertEquals(MenuView.Screen.MAIN, menu().getScreen(), "\"Continuar\" sem partida não faz nada");
        assertFalse(menu().getFeedback().isEmpty());
    }

    @Test
    @DisplayName("M04 — \"Sair\" pede para fechar o jogo")
    void quit() {
        click(TitleLayout.row(5));
        assertEquals(1, exits);
        assertEquals(GameState.MENU, game.getState());
    }

    private void openOptionsFromMain() {
        click(TitleLayout.row(2));
        assertEquals(MenuView.Screen.OPTIONS, menu().getScreen());
    }

    @Test
    @DisplayName("M05 — Volumes vão de 0 a 100 em passos de 10 e não passam dos limites")
    void volumes() {
        openOptionsFromMain();
        int music = menu().getMusicVolume();
        tap(KeyEvent.VK_LEFT);
        assertEquals(music - 10, menu().getMusicVolume());
        for (int i = 0; i < 15; i++) {
            tap(KeyEvent.VK_LEFT);
        }
        assertEquals(0, menu().getMusicVolume());
        tap(KeyEvent.VK_DOWN);
        for (int i = 0; i < 15; i++) {
            tap(KeyEvent.VK_RIGHT);
        }
        assertEquals(100, menu().getEffectsVolume());
        click(MenuLayout.decrease(1));
        assertEquals(90, menu().getEffectsVolume(), "seta ◄ com o mouse");
        click(MenuLayout.increase(0));
        assertEquals(10, menu().getMusicVolume(), "seta ► com o mouse");
        assertEquals(30, GameOptions.clamp(33));
        assertEquals(40, GameOptions.clamp(35));
        assertEquals(0, GameOptions.clamp(-40));
        assertEquals(100, GameOptions.clamp(250));
    }

    @Test
    @DisplayName("M06 — Desligar as dicas vale na hora e na próxima partida; \"Como jogar\" abre pelas Opções")
    void tutorialToggle() {
        openOptionsFromMain();
        tap(KeyEvent.VK_DOWN);
        tap(KeyEvent.VK_DOWN);
        assertTrue(menu().isTutorialEnabled());
        tap(KeyEvent.VK_ENTER);
        assertFalse(menu().isTutorialEnabled());
        assertFalse(game.getTutorial().isEnabled());
        for (int i = 0; i < 14; i++) {
            tap(KeyEvent.VK_DOWN); // "Como jogar" depois das opções da 1.3 e das três da 1.4 (ambiente, texto, legendas)
        }
        tap(KeyEvent.VK_ENTER);
        assertEquals(MenuView.Screen.HOW_TO_PLAY, menu().getScreen());
        tap(KeyEvent.VK_ESCAPE);
        assertEquals(MenuView.Screen.OPTIONS, menu().getScreen());
        tap(KeyEvent.VK_ESCAPE);
        assertEquals(MenuView.Screen.MAIN, menu().getScreen());
        click(TitleLayout.row(0));
        tap(KeyEvent.VK_ENTER); // modo: Expedição
        assertEquals(GameState.PLAYING, game.getState());
        for (int i = 0; i < 30; i++) {
            game.update(1 / 60.0);
        }
        assertNull(game.getTutorial().getCurrent(), "nenhuma dica com o tutorial desligado");
        assertFalse(game.getTutorial().wasShown(TutorialSystem.Tip.CONTROLS));
    }

    @Test
    @DisplayName("M07 — As opções são gravadas ao sair da tela e lidas na próxima abertura")
    void optionsPersist() {
        openOptionsFromMain();
        tap(KeyEvent.VK_LEFT); // música 60
        tap(KeyEvent.VK_DOWN);
        tap(KeyEvent.VK_LEFT);
        tap(KeyEvent.VK_LEFT); // efeitos 60
        tap(KeyEvent.VK_DOWN);
        tap(KeyEvent.VK_ENTER); // dicas desligadas
        tap(KeyEvent.VK_ESCAPE);
        assertTrue(Files.isRegularFile(store.getFile()), "pasta criada e arquivo gravado");
        assertEquals("", menu().getFeedback());

        GameManager reopened = new GameManager(new InputHandler(), ResonanceConfig.DEFAULT, store);
        assertEquals(GameOptions.DEFAULT_MUSIC - 10, reopened.getMenu().getMusicVolume());
        assertEquals(GameOptions.DEFAULT_EFFECTS - 20, reopened.getMenu().getEffectsVolume());
        assertFalse(reopened.getMenu().isTutorialEnabled());
        assertFalse(reopened.getTutorial().isEnabled());
    }

    @Test
    @DisplayName("M08 — Arquivos ausentes, corrompidos ou com valores fora do limite voltam aos padrões")
    void corruptOptions() throws IOException {
        GameOptions missing = new OptionsStore(dir.resolve("nao-existe.properties")).load();
        assertEquals(GameOptions.DEFAULT_MUSIC, missing.getMusicVolume());

        Path bad = dir.resolve("bad.properties");
        Files.writeString(bad, "music.volume=muito\neffects.volume=999\ntutorial.enabled=talvez\n\\u00zz",
                StandardCharsets.ISO_8859_1);
        GameOptions read = new OptionsStore(bad).load();
        assertEquals(GameOptions.DEFAULT_MUSIC, read.getMusicVolume());
        assertTrue(read.getEffectsVolume() == 100 || read.getEffectsVolume() == GameOptions.DEFAULT_EFFECTS);
        assertTrue(read.isTutorialEnabled());

        Path partial = dir.resolve("partial.properties");
        Files.writeString(partial, "music.volume=-30\ntutorial.enabled=false\n", StandardCharsets.ISO_8859_1);
        GameOptions p = new OptionsStore(partial).load();
        assertEquals(0, p.getMusicVolume());
        assertEquals(GameOptions.DEFAULT_EFFECTS, p.getEffectsVolume());
        assertFalse(p.isTutorialEnabled());

        Files.writeString(dir.resolve("records.properties"),
                "runs=abc\nvictories=-4\ndeepest.floor=99\nplay.seconds=NaN\ngold=12\n", StandardCharsets.ISO_8859_1);
        RunRecords r = new OptionsStore(dir.resolve("x.properties")).loadRecords();
        assertEquals(0, r.getRuns());
        assertEquals(0, r.getVictories());
        assertEquals(dungeonzero.utils.GameConfig.FINAL_FLOOR, r.getDeepestFloor(), "limitado ao último andar");
        assertEquals(0, r.getPlaySeconds(), 1e-12);
        assertEquals(12, r.getGoldCollected());
    }

    @Test
    @DisplayName("M09 — Falha ao gravar não trava o jogo e mostra um aviso")
    void saveFailure() throws IOException {
        Path blocker = dir.resolve("arquivo");
        Files.writeString(blocker, "x");
        OptionsStore broken = new OptionsStore(blocker.resolve("options.properties")); // pai é um arquivo
        game = new GameManager(input, ResonanceConfig.DEFAULT, broken);
        openOptionsFromMain();
        tap(KeyEvent.VK_LEFT);
        tap(KeyEvent.VK_ESCAPE);
        assertEquals(MenuView.Screen.MAIN, menu().getScreen());
        assertFalse(menu().getFeedback().isEmpty());
        assertEquals(GameOptions.DEFAULT_MUSIC - 10, menu().getMusicVolume(), "continua valendo em memória");
    }

    @Test
    @DisplayName("M10 — Pausa: ESC abre e fecha; Opções e Como jogar voltam à pausa; o mundo fica congelado")
    void pauseMenu() {
        tap(KeyEvent.VK_ENTER);
        tap(KeyEvent.VK_ENTER); // modo: Expedição
        tap(KeyEvent.VK_ESCAPE);
        assertEquals(GameState.PAUSED, game.getState());
        assertEquals(MenuView.Screen.PAUSE, menu().getScreen());
        double time = game.getPlayTimeSeconds();
        tap(KeyEvent.VK_DOWN);
        tap(KeyEvent.VK_ENTER);
        assertEquals(MenuView.Screen.OPTIONS, menu().getScreen());
        tap(KeyEvent.VK_ESCAPE);
        assertEquals(MenuView.Screen.PAUSE, menu().getScreen());
        assertEquals(GameState.PAUSED, game.getState());
        tap(KeyEvent.VK_DOWN);
        tap(KeyEvent.VK_ENTER);
        assertEquals(MenuView.Screen.HOW_TO_PLAY, menu().getScreen());
        tap(KeyEvent.VK_ENTER);
        assertEquals(MenuView.Screen.PAUSE, menu().getScreen());
        assertEquals(time, game.getPlayTimeSeconds(), 1e-12);
        tap(KeyEvent.VK_ESCAPE);
        assertEquals(GameState.PLAYING, game.getState());
        tap(KeyEvent.VK_ESCAPE);
        click(MenuLayout.listItem(MenuView.Screen.PAUSE, 0));
        assertEquals(GameState.PLAYING, game.getState(), "\"Continuar\" com o mouse");
    }

    @Test
    @DisplayName("M11 — \"Menu principal\" guarda a partida: \"Continuar\" volta; \"Novo Jogo\" pede confirmação")
    void continueAndConfirm() {
        tap(KeyEvent.VK_ENTER);
        tap(KeyEvent.VK_ENTER); // modo: Expedição
        for (int i = 0; i < 30; i++) {
            game.update(1 / 60.0);
        }
        var player = game.getPlayer();
        tap(KeyEvent.VK_ESCAPE);
        tap(KeyEvent.VK_UP); // "Menu principal"
        tap(KeyEvent.VK_ENTER);
        assertEquals(GameState.MENU, game.getState());
        assertTrue(menu().isContinueAvailable());
        assertEquals(1, menu().getSelected(), "\"Continuar\" já selecionado");
        tap(KeyEvent.VK_ENTER);
        assertEquals(GameState.PLAYING, game.getState());
        assertSame(player, game.getPlayer(), "mesma partida");

        tap(KeyEvent.VK_ESCAPE);
        tap(KeyEvent.VK_UP);
        tap(KeyEvent.VK_ENTER);
        click(TitleLayout.row(0));
        assertEquals(MenuView.Screen.CONFIRM_NEW_GAME, menu().getScreen());
        assertEquals(0, menu().getSelected(), "o padrão é NÃO abandonar");
        tap(KeyEvent.VK_ENTER);
        assertEquals(MenuView.Screen.MAIN, menu().getScreen());
        assertSame(player, game.getPlayer());
        click(TitleLayout.row(0));
        tap(KeyEvent.VK_DOWN);
        tap(KeyEvent.VK_ENTER);
        assertEquals(MenuView.Screen.SELECT_MODE, menu().getScreen());
        tap(KeyEvent.VK_ENTER); // modo: Expedição
        assertEquals(GameState.PLAYING, game.getState());
        assertNotSame(player, game.getPlayer(), "nova partida");
        assertEquals(1, game.getRecords().getAbandoned(), "a anterior conta como abandonada");
    }

    @Test
    @DisplayName("M12 — Fim de partida: ENTER retenta o andar (Expedição); ESC volta ao menu e \"Continuar\" retenta (1.3)")
    void endOfRun() {
        tap(KeyEvent.VK_ENTER);
        tap(KeyEvent.VK_ENTER); // modo: Expedição
        game.getPlayer().takeDamage(10_000);
        game.update(1 / 60.0);
        assertEquals(GameState.GAME_OVER, game.getState());
        assertEquals(1, game.getRecords().getDeaths());
        DefeatReveal.await(game);
        tap(KeyEvent.VK_ESCAPE);
        assertEquals(GameState.MENU, game.getState());
        assertTrue(menu().isContinueAvailable(), "voltar ao menu não apaga o progresso");
        tap(KeyEvent.VK_ENTER); // "Continuar" já vem selecionado
        assertEquals(GameState.PLAYING, game.getState());
        assertEquals(1, game.getRecords().getDeaths(), "a derrota já contada não conta de novo");
        game.getPlayer().takeDamage(10_000);
        game.update(1 / 60.0);
        DefeatReveal.await(game);
        tap(KeyEvent.VK_ENTER); // Retentar andar
        assertEquals(GameState.PLAYING, game.getState());
        assertEquals(2, game.getRecords().getDeaths());
    }

    @Test
    @DisplayName("M15 — Estatísticas acumulam e são gravadas; fechar no meio conta como abandono")
    void recordsPersist() {
        tap(KeyEvent.VK_ENTER);
        tap(KeyEvent.VK_ENTER); // modo: Expedição
        game.getPlayer().takeDamage(10_000);
        game.update(1 / 60.0);
        DefeatReveal.await(game);
        tap(KeyEvent.VK_ENTER);
        game.recordAbandonIfActive();
        game.recordAbandonIfActive(); // só uma vez
        RunRecords r = new OptionsStore(store.getFile()).loadRecords();
        assertEquals(1, r.getRuns(), "na Expedição a derrota não encerra a partida (1.3); o abandono encerra");
        assertEquals(1, r.getDeaths());
        assertEquals(1, r.getAbandoned());
        assertEquals(1, r.getDeepestFloor());
        RunRecords v = new RunRecords();
        v.record(RunRecords.Outcome.VICTORY, 5, 40, 900, 1500);
        v.record(RunRecords.Outcome.VICTORY, 5, 30, 700, 1200);
        assertEquals(1200, v.getFastestVictorySeconds(), 1e-9);
        assertEquals(70, v.getEnemiesDefeated());
        assertEquals("45min 00s", RunRecords.formatDuration(2700));
        assertEquals("1h 05min", RunRecords.formatDuration(3900));
        assertEquals("9s", RunRecords.formatDuration(9.4));
    }

    @Test
    @DisplayName("M13 — Volume: 0 não toca; 100 mantém o som; 50 reduz a amplitude (curva quadrática)")
    void soundVolume() {
        SoundSystem sound = new SoundSystem(false);
        sound.setVolumes(0, 50);
        assertEquals(0, sound.volumeFor(SoundSystem.Sound.SANCTUARY_THEME));
        assertEquals(50, sound.volumeFor(SoundSystem.Sound.COINS));
        assertFalse(sound.play(SoundSystem.Sound.SANCTUARY_THEME));
        assertEquals(1, sound.getRequested());

        byte[] pcm = SoundSystem.synthesize(SoundSystem.Sound.COINS);
        assertArrayEquals(pcm, SoundSystem.scale(pcm, 100));
        byte[] half = SoundSystem.scale(pcm, 50);
        long full = 0;
        long reduced = 0;
        for (int i = 0; i + 1 < pcm.length; i += 2) {
            full += Math.abs((short) ((pcm[i] & 0xFF) | (pcm[i + 1] << 8)));
            reduced += Math.abs((short) ((half[i] & 0xFF) | (half[i + 1] << 8)));
        }
        assertEquals(0.25, reduced / (double) full, 0.01);
        byte[] silent = SoundSystem.scale(pcm, 0);
        for (byte b : silent) {
            assertEquals(0, b);
        }
    }

    @Test
    @DisplayName("M14 — Todas as telas de menu são desenhadas; o menu inicial é a imagem oficial")
    void rendersMenus() {
        AssetManager assets = new AssetManager();
        for (String key : TitleLayout.KEYS) {
            assertTrue(assets.has("title_label_" + key));
        }
        assertEquals(960, assets.get("title_bg_0").getWidth(), "arte na resolução da tela, sem ampliar");
        GamePanel panel = new GamePanel(game, assets);
        assertDoesNotThrow(panel::renderFrame);
        assertTrue(nonBlack(panel.snapshot()) > 400_000, "fundo do menu desenhado");
        for (int item : new int[]{2, 3, 4}) {
            click(TitleLayout.row(item));
            assertDoesNotThrow(panel::renderFrame);
            tap(KeyEvent.VK_ESCAPE);
        }
        click(TitleLayout.row(0));
        assertEquals(MenuView.Screen.SELECT_MODE, menu().getScreen());
        assertDoesNotThrow(panel::renderFrame);
        tap(KeyEvent.VK_ENTER); // modo: Expedição
        assertEquals(GameState.PLAYING, game.getState());
        tap(KeyEvent.VK_ESCAPE);
        assertDoesNotThrow(panel::renderFrame);
        tap(KeyEvent.VK_UP);
        tap(KeyEvent.VK_ENTER);
        click(TitleLayout.row(0));
        assertEquals(MenuView.Screen.CONFIRM_NEW_GAME, menu().getScreen());
        assertDoesNotThrow(panel::renderFrame);
        for (int i = 0; i < 90; i++) {
            game.update(1 / 60.0);
        }
        assertDoesNotThrow(panel::renderFrame);
    }

    private static int nonBlack(BufferedImage image) {
        int count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) & 0xFFFFFF) > 0x101010) {
                    count++;
                }
            }
        }
        return count;
    }

    @Test
    @DisplayName("M16 — Escala da interface (90–130%) e Reduzir tremor: ajustáveis, valem na hora e são gravados")
    void uiScaleAndShake() {
        openOptionsFromMain();
        for (int i = 0; i < 3; i++) {
            tap(KeyEvent.VK_DOWN);
        }
        assertEquals(100, menu().getUiScale());
        tap(KeyEvent.VK_RIGHT);
        assertEquals(115, menu().getUiScale());
        tap(KeyEvent.VK_RIGHT);
        tap(KeyEvent.VK_RIGHT);
        assertEquals(130, menu().getUiScale(), "não passa do máximo");
        assertEquals(1.3, game.getUiScale(), 1e-9);
        tap(KeyEvent.VK_DOWN);
        assertFalse(menu().isReduceShake());
        tap(KeyEvent.VK_ENTER);
        assertTrue(menu().isReduceShake());
        game.getEffects().shake(8, 1.0);
        game.getEffects().update(0.0001);
        assertTrue(Math.abs(game.getEffects().getShakeOffsetX()) <= 2, "tremor reduzido a 25%");
        dungeonzero.systems.GameOptions copy = new dungeonzero.systems.GameOptions();
        copy.copyFrom(game.getMenu().getOptions());
        assertEquals(130, copy.getUiScale());
        assertTrue(copy.isReduceShake());
    }

    @Test
    @DisplayName("M17 — Tela cheia: ligada por padrão; Opções e F11 alternam, avisam a janela e gravam a escolha")
    void fullscreenOption() {
        java.util.List<Boolean> applied = new java.util.ArrayList<>();
        game.setDisplayHandler(applied::add);
        assertEquals(java.util.List.of(true), applied, "a janela abre em tela cheia");
        assertTrue(menu().isFullscreen());
        openOptionsFromMain();
        for (int i = 0; i < 5; i++) {
            tap(KeyEvent.VK_DOWN);
        }
        tap(KeyEvent.VK_ENTER);
        assertFalse(menu().isFullscreen());
        assertEquals(Boolean.FALSE, applied.get(applied.size() - 1), "trocou para janela na hora");
        tap(KeyEvent.VK_ESCAPE);
        assertFalse(store.load().isFullscreen(), "gravado ao sair das opções");
        tap(KeyEvent.VK_F11);
        assertTrue(menu().isFullscreen());
        assertEquals(Boolean.TRUE, applied.get(applied.size() - 1));
        assertTrue(store.load().isFullscreen(), "F11 grava na hora");
        GameOptions fresh = new OptionsStore(dir.resolve("vazio.properties")).load();
        assertTrue(fresh.isFullscreen(), "sem arquivo de opções: tela cheia");
    }

    @Test
    @DisplayName("M18 — Tela cheia 1920×1080: mundo cobre a tela toda sem distorcer; menus centralizados; mouse acerta")
    void fullscreenLayout() {
        GamePanel.Layout hd = GamePanel.layout(1920, 1080);
        assertEquals(1.6875, hd.scale(), 1e-9, "telas de 960×640 cabem inteiras na altura");
        assertEquals(150, hd.boxX(), 1e-9);
        assertEquals(0, hd.boxY(), 1e-9);
        assertEquals(1138, hd.viewW(), "o mundo visível ganha rocha dos lados até 16:9");
        assertEquals(640, hd.viewH());
        assertEquals(89, hd.marginX());
        assertEquals(1920.0 / 1138, hd.hudScale(), 1e-9);
        assertEquals(1920.0 / 1080, hd.viewW() / (double) hd.viewH(), 0.002, "mesma proporção do monitor");
        assertEquals(2.0, hd.artScale(), 1e-9, "arte 16:9 do menu ocupa o monitor todo");
        assertEquals(-100, hd.artY(), 1e-9);
        java.awt.Rectangle full = hd.fullScreenInBox();
        assertTrue(full.x <= -88 && full.x + full.width >= 960 + 88, "escurecimento cobre as laterais: " + full);

        GamePanel.Layout window = GamePanel.layout(960, 640);
        assertEquals(1.0, window.scale(), 1e-9);
        assertEquals(960, window.viewW());
        assertEquals(0, window.artX(), 1e-9);
        assertEquals(0, window.artY(), 1e-9);

        // Clique no centro de "Opções": na arte (menu inicial) e numa tela centralizada.
        java.awt.Rectangle row = TitleLayout.row(2);
        java.awt.geom.Point2D.Double screen = new java.awt.geom.Point2D.Double();
        hd.art().transform(new java.awt.geom.Point2D.Double(row.getCenterX(), row.getCenterY()), screen);
        java.awt.geom.Point2D.Double back = GamePanel.toLogical(screen, hd.art());
        assertTrue(row.contains(back), "menu inicial: " + back);
        java.awt.Rectangle opt = MenuLayout.optionRow(0);
        hd.box().transform(new java.awt.geom.Point2D.Double(opt.getCenterX(), opt.getCenterY()), screen);
        assertTrue(opt.contains(GamePanel.toLogical(screen, hd.box())), "opções centralizadas");
        assertTrue(GamePanel.toLogical(new java.awt.geom.Point2D.Double(10, 500), hd.box()).x < 0,
                "lateral fica fora das telas de 960×640");
    }
}
