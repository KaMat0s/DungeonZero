package dungeonzero.core;

import dungeonzero.combat.ResonanceConfig;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.OptionsStore;
import dungeonzero.utils.AssetManager;
import dungeonzero.utils.GameConfig;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;

/**
 * Coordena a execução geral: cria janela, sistemas e loop, e encerra tudo corretamente.
 * <p>
 * Com {@link #startSmokeTest(double)}, o jogo abre normalmente, roda por alguns segundos, verifica se está
 * funcionando (loop ativo, quadros desenhados, FPS e ícones carregados dos recursos) e fecha pelo mesmo
 * caminho do botão de fechar da janela, saindo com código 0 (ok) ou 1 (falha). Usado na validação dos pacotes.
 */
public final class Game {

    private JFrame frame;
    private GameLoop loop;
    private GamePanel panel;
    private GameManager manager;
    private InputHandler input;
    private List<Image> icons = List.of();
    private volatile int exitCode;
    /** Modo aplicado à janela (null = ainda não exibida). */
    private Boolean fullscreenApplied;
    /** Verdadeiro enquanto a janela é recriada para trocar o modo (não pausar o jogo por isso). */
    private boolean switchingDisplay;

    /** Medição de desempenho (1.4.3, só a ferramenta de diagnóstico): passo antes de cada atualização. */
    private Runnable beforeUpdate;
    /** Medição de desempenho (1.4.3): observador dos quadros do loop. */
    private GameLoop.FrameObserver frameObserver;

    /** Já gravou a partida ao sair (evita gravar de novo no gancho de desligamento). */
    private volatile boolean exitHandled;

    /** Monta a aplicação na thread do Swing e inicia o loop. */
    public void start() {
        SwingUtilities.invokeLater(this::createAndShow);
    }

    /**
     * Abre a janela com uma partida já preparada (1.4.2). Usado só pela ferramenta de diagnóstico das builds de
     * desenvolvimento ({@code DevDiagnostics}, que fica fora do pacote do jogo); a partida preparada já vem com a
     * própria pasta de salvamento, separada da do jogador.
     *
     * @param prepared gerenciador com a partida pronta
     * @param preparedInput entrada que o gerenciador usa (passa a receber o teclado da janela)
     * @param title título da janela
     */
    public void startPrepared(GameManager prepared, InputHandler preparedInput, String title) {
        SwingUtilities.invokeLater(() -> {
            this.manager = prepared;
            this.input = preparedInput;
            createAndShow(title);
        });
    }

    /**
     * Medição de quadros na janela de verdade (1.4.3, só {@code DevDiagnostics --medir-fps}): igual a
     * {@link #startPrepared}, com um passo antes de cada atualização (o bot decide as teclas do quadro) e um
     * observador que recebe o tempo de cada quadro do próprio loop do jogo.
     */
    void startMeasured(GameManager prepared, InputHandler preparedInput, String title, Runnable perFrame,
                       GameLoop.FrameObserver observer) {
        SwingUtilities.invokeLater(() -> {
            this.manager = prepared;
            this.input = preparedInput;
            this.beforeUpdate = perFrame;
            this.frameObserver = observer;
            createAndShow(title);
        });
    }

    /**
     * Verificação do salvamento com a janela de verdade (usada no workflow do Windows):
     * <ul>
     *   <li>{@code write}: começa uma partida, anda alguns segundos com o personagem e fecha pela janela (mesmo
     *       caminho do botão de fechar);</li>
     *   <li>{@code verify}: reabre e continua a partida salva; sai com código 0 se ela voltou com o tempo de jogo e
     *       a posição gravados, 1 se não.</li>
     * </ul>
     */
    public void startSaveCheck(String mode) {
        SwingUtilities.invokeLater(() -> {
            createAndShow();
            if ("write".equals(mode)) {
                manager.requestCheckNewGame();
                // Anda para a direita (tecla D de verdade, pelo InputHandler) e fecha pela janela.
                Timer walk = new Timer(1500, e -> input.keyPressed(java.awt.event.KeyEvent.VK_D));
                walk.setRepeats(false);
                walk.start();
                // Golpes enquanto anda: as estatísticas de combate ficam preenchidas como numa partida de verdade.
                Timer swing = new Timer(250, e -> {
                    input.keyPressed(java.awt.event.KeyEvent.VK_SPACE);
                    input.keyReleased(java.awt.event.KeyEvent.VK_SPACE);
                });
                swing.setInitialDelay(1600);
                swing.start();
                Timer close = new Timer(4000, e -> {
                    swing.stop();
                    input.keyReleased(java.awt.event.KeyEvent.VK_D);
                    System.out.println("SAVE CHECK WRITE: fechando a janela | " + manager.describeForCheck());
                    frame.dispatchEvent(new WindowEvent(frame, WindowEvent.WINDOW_CLOSING));
                });
                close.setRepeats(false);
                close.start();
            } else {
                Timer request = new Timer(1500, e -> manager.requestCheckContinue());
                request.setRepeats(false);
                request.start();
                Timer verify = new Timer(3000, e -> finishSaveCheck());
                verify.setRepeats(false);
                verify.start();
            }
        });
    }

    private void finishSaveCheck() {
        boolean available = manager.hasSavedRun() || manager.isRunInProgress();
        String info = manager.getMenu().getSavedRunInfo();
        boolean loaded = manager.isCheckContinued();
        String state = manager.describeForCheck();
        boolean ok = loaded && manager.getPlayTimeSeconds() >= 2.0;
        System.out.println("SAVE CHECK VERIFY: " + (ok ? "OK" : "FALHA") + " | continuar=" + available
                + " | menu=\"" + info + "\" | " + state);
        exitCode = ok ? 0 : 1;
        frame.dispatchEvent(new WindowEvent(frame, WindowEvent.WINDOW_CLOSING));
    }

    /** Inicia o jogo e o encerra sozinho após {@code seconds}, informando o resultado da verificação. */
    public void startSmokeTest(double seconds) {
        SwingUtilities.invokeLater(() -> {
            createAndShow();
            Timer timer = new Timer((int) Math.round(seconds * 1000), e -> finishSmokeTest());
            timer.setRepeats(false);
            timer.start();
        });
    }

    private void createAndShow() {
        input = new InputHandler();
        manager = new GameManager(input, ResonanceConfig.DEFAULT, OptionsStore.forCurrentUser());
        createAndShow(GameConfig.TITLE);
    }

    private void createAndShow(String title) {
        AssetManager assets = new AssetManager();
        manager.setExitHandler(() -> SwingUtilities.invokeLater(this::shutdown));

        panel = new GamePanel(manager, assets);
        input.bind(panel);
        panel.bindMouse(input);

        frame = new JFrame(title);
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        icons = WindowIcons.load();
        frame.setIconImages(icons);
        frame.add(panel);
        frame.setResizable(false);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                shutdown();
            }

            @Override
            public void windowDeactivated(WindowEvent e) {
                input.releaseAll();
                if (!switchingDisplay) {
                    manager.pauseIfPlaying();
                }
            }

            @Override
            public void windowIconified(WindowEvent e) {
                input.releaseAll();
                if (!switchingDisplay) {
                    manager.pauseIfPlaying();
                }
            }
        });
        // Exibe a janela no modo salvo nas opções (tela cheia por padrão); F11 e Opções trocam depois.
        manager.setDisplayHandler(fullscreen -> {
            if (SwingUtilities.isEventDispatchThread()) {
                applyDisplay(fullscreen);
            } else {
                SwingUtilities.invokeLater(() -> applyDisplay(fullscreen));
            }
        });

        // Tamanho da janela (modo janela) escolhido nas opções (1.3).
        manager.setWindowSizeHandler(size -> SwingUtilities.invokeLater(() -> applyWindowSize(size)));
        // Controle (1.4): XInput no Windows; sem biblioteca, só teclado
        manager.setGamepad(dungeonzero.systems.gamepad.Gamepads.detect());

        // Último recurso: se o Windows encerrar o jogo (desligar, sair da conta) sem passar pelo botão de fechar,
        // a partida ainda é gravada antes de a JVM terminar.
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (!exitHandled && loop != null && manager != null) {
                loop.stop();
                manager.prepareExit();
            }
        }, "dungeonzero-save-on-exit"));
        Runnable pre = beforeUpdate;
        loop = new GameLoop(pre == null ? manager::update : dt -> {
            pre.run();
            manager.update(dt);
        }, panel::renderFrame, this::onFatalError);
        loop.setFrameObserver(frameObserver);
        panel.setFpsSupplier(loop::getFps);
        loop.start();
    }

    /**
     * Tela cheia sem bordas no monitor em que a janela está (sem trocar a resolução do monitor), ou janela de
     * 960×640 centralizada. A imagem do jogo é ampliada mantendo a proporção (faixas pretas nas sobras).
     */
    private void applyDisplay(boolean fullscreen) {
        if (frame == null || (fullscreenApplied != null && fullscreenApplied == fullscreen)) {
            return;
        }
        switchingDisplay = true;
        Rectangle screen = frame.getGraphicsConfiguration().getBounds();
        if (frame.isDisplayable()) {
            frame.dispose(); // a borda da janela só pode mudar com a janela fechada
        }
        frame.setUndecorated(fullscreen);
        if (fullscreen) {
            frame.setBounds(screen);
        } else {
            frame.pack();
            frame.setLocationRelativeTo(null);
        }
        frame.setVisible(true);
        frame.toFront();
        panel.requestFocusInWindow();
        fullscreenApplied = fullscreen;
        SwingUtilities.invokeLater(() -> switchingDisplay = false);
    }

    /** Tamanho da janela (modo janela); limitado à área útil do monitor. Em tela cheia vale na próxima troca. */
    private void applyWindowSize(java.awt.Dimension size) {
        if (frame == null || panel == null) {
            return;
        }
        Rectangle usable = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        java.awt.Dimension fit = new java.awt.Dimension(Math.min(size.width, usable.width - 16),
                Math.min(size.height, usable.height - 40));
        panel.setPreferredSize(fit);
        if (Boolean.FALSE.equals(fullscreenApplied)) {
            frame.pack();
            frame.setLocationRelativeTo(null);
        }
    }

    public GamePanel getPanel() {
        return panel;
    }

    private void finishSmokeTest() {
        boolean loopRunning = loop != null && loop.isRunning();
        int fps = loop == null ? 0 : loop.getFps();
        long frames = panel == null ? 0 : panel.getFramesRendered();
        boolean iconsOk = icons.size() == WindowIcons.RESOURCES.length;
        boolean stateOk = manager != null
                && (manager.getState() == GameState.MENU || manager.getState() == GameState.PLAYING
                || manager.getState() == GameState.PAUSED);
        boolean ok = loopRunning && fps > 0 && frames > 0 && iconsOk && stateOk;
        System.out.println("DUNGEON ZERO SMOKE TEST: " + (ok ? "OK" : "FALHA")
                + " | loop=" + loopRunning + " fps=" + fps + " quadros=" + frames
                + " icones=" + icons.size() + "/" + WindowIcons.RESOURCES.length
                + " estado=" + (manager == null ? "-" : manager.getState())
                + " java=" + System.getProperty("java.version")
                + " runtime=" + System.getProperty("java.home"));
        exitCode = ok ? 0 : 1;
        // Fecha pelo mesmo caminho do botão de fechar (valida o encerramento normal).
        frame.dispatchEvent(new WindowEvent(frame, WindowEvent.WINDOW_CLOSING));
    }

    private void onFatalError(Throwable error) {
        error.printStackTrace();
        exitCode = 1;
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(frame,
                    "Erro inesperado: " + error.getMessage() + "\nO jogo será encerrado.",
                    GameConfig.TITLE, JOptionPane.ERROR_MESSAGE);
            shutdown();
        });
    }

    private void shutdown() {
        if (loop != null) {
            loop.stop();
        }
        if (manager != null) {
            manager.prepareExit(); // grava a partida no ponto exato; "Continuar" volta a ela
            exitHandled = true;
        }
        if (frame != null) {
            frame.dispose();
        }
        System.exit(exitCode);
    }
}
