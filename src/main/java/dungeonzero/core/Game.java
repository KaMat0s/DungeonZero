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
        frame.pack();
        frame.setResizable(false);
        frame.setLocationRelativeTo(null);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                shutdown();
            }

            @Override
            public void windowDeactivated(WindowEvent e) {
                input.releaseAll();
                manager.pauseIfPlaying();
            }

            @Override
            public void windowIconified(WindowEvent e) {
                input.releaseAll();
                manager.pauseIfPlaying();
            }
        });
        frame.setVisible(true);
        panel.requestFocusInWindow();

        loop = new GameLoop(manager::update, panel::renderFrame, this::onFatalError);
        panel.setFpsSupplier(loop::getFps);
        loop.start();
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
            manager.recordAbandonIfActive(); // fechar no meio da partida conta como abandono
        }
        if (frame != null) {
            frame.dispose();
        }
        System.exit(exitCode);
    }
}
