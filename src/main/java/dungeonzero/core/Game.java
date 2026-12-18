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
    private List<Image> icons = List.of();
    private volatile int exitCode;
    /** Modo aplicado à janela (null = ainda não exibida). */
    private Boolean fullscreenApplied;
    /** Verdadeiro enquanto a janela é recriada para trocar o modo (não pausar o jogo por isso). */
    private boolean switchingDisplay;

    /** Monta a aplicação na thread do Swing e inicia o loop. */
    public void start() {
        SwingUtilities.invokeLater(this::createAndShow);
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
        AssetManager assets = new AssetManager();
        InputHandler input = new InputHandler();
        manager = new GameManager(input, ResonanceConfig.DEFAULT, OptionsStore.forCurrentUser());
        manager.setExitHandler(() -> SwingUtilities.invokeLater(this::shutdown));

        panel = new GamePanel(manager, assets);
        input.bind(panel);
        panel.bindMouse(input);

        frame = new JFrame(GameConfig.TITLE);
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

        loop = new GameLoop(manager::update, panel::renderFrame, this::onFatalError);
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
            manager.prepareExit(); // a partida fica gravada no começo do andar; "Continuar" volta a ela
        }
        if (frame != null) {
            frame.dispose();
        }
        System.exit(exitCode);
    }
}
