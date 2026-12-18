package dungeonzero.core;

import dungeonzero.ui.AIDebugOverlay;
import dungeonzero.ui.DebugOverlay;
import dungeonzero.ui.GameOverScreen;
import dungeonzero.ui.HUD;
import dungeonzero.ui.InventoryScreen;
import dungeonzero.ui.LevelUpScreen;
import dungeonzero.ui.MenuScreen;
import dungeonzero.ui.HudFrame;
import dungeonzero.ui.ResonanceHUD;
import dungeonzero.ui.ShopPanel;
import dungeonzero.ui.TutorialOverlay;
import dungeonzero.ui.VictoryScreen;
import dungeonzero.ui.WorldRenderer;
import dungeonzero.utils.AssetManager;
import dungeonzero.utils.GameConfig;
import dungeonzero.utils.Palette;

import dungeonzero.systems.InputHandler;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.function.IntSupplier;

/**
 * Superfície de desenho. O GameLoop renderiza o quadro em um buffer fora da tela
 * ({@link #renderFrame()}) e o Swing apenas copia o último quadro pronto em paintComponent.
 * Assim, lógica e desenho ocorrem na mesma thread, sem condições de corrida com o estado do jogo.
 */
public final class GamePanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final GameManager manager;
    private final WorldRenderer worldRenderer;
    private final HUD hud;
    private final DebugOverlay debugOverlay;
    private final GameOverScreen gameOverScreen;
    private final VictoryScreen victoryScreen = new VictoryScreen();
    private final InventoryScreen inventoryScreen;
    private final LevelUpScreen levelUpScreen = new LevelUpScreen();
    private final ShopPanel shopPanel;
    private final AIDebugOverlay aiDebugOverlay = new AIDebugOverlay();
    private final ResonanceHUD resonanceHUD;
    private final TutorialOverlay tutorialOverlay;
    private final MenuScreen menuScreen;
    private final Object bufferLock = new Object();

    private BufferedImage backBuffer;
    private BufferedImage frontBuffer;
    private IntSupplier fpsSupplier = () -> 0;
    private volatile long framesRendered;

    public GamePanel(GameManager manager, AssetManager assets) {
        this.manager = manager;
        this.worldRenderer = new WorldRenderer(assets);
        this.hud = new HUD(assets);
        this.inventoryScreen = new InventoryScreen(assets);
        this.shopPanel = new ShopPanel(assets);
        this.debugOverlay = new DebugOverlay();
        this.gameOverScreen = new GameOverScreen();
        this.resonanceHUD = new ResonanceHUD(assets);
        this.tutorialOverlay = new TutorialOverlay();
        this.menuScreen = new MenuScreen(assets);
        this.backBuffer = createBuffer();
        this.frontBuffer = createBuffer();
        Dimension size = new Dimension(GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT);
        setPreferredSize(size);
        setMinimumSize(size);
        setBackground(Palette.VOID);
        setFocusable(true);
        setDoubleBuffered(true);
    }

    /** Encaminha o mouse ao InputHandler, convertendo a posição para a tela lógica (960x640). */
    public void bindMouse(InputHandler input) {
        MouseAdapter adapter = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                input.mouseMoved(logicalX(e.getX()), logicalY(e.getY()));
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                mouseMoved(e);
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    input.mouseClicked(logicalX(e.getX()), logicalY(e.getY()));
                }
            }
        };
        addMouseListener(adapter);
        addMouseMotionListener(adapter);
    }

    private int logicalX(int x) {
        return getWidth() <= 0 ? x : (int) Math.floor(x * (double) GameConfig.SCREEN_WIDTH / getWidth());
    }

    private int logicalY(int y) {
        return getHeight() <= 0 ? y : (int) Math.floor(y * (double) GameConfig.SCREEN_HEIGHT / getHeight());
    }

    public void setFpsSupplier(IntSupplier fpsSupplier) {
        this.fpsSupplier = fpsSupplier;
    }

    /** Desenha o estado atual no buffer de trás e o publica. Chamado pela thread do GameLoop. */
    public void renderFrame() {
        Graphics2D g = backBuffer.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            drawFrame(g);
        } finally {
            g.dispose();
        }
        synchronized (bufferLock) {
            BufferedImage swap = frontBuffer;
            frontBuffer = backBuffer;
            backBuffer = swap;
        }
        framesRendered++;
        repaint();
    }

    /** Total de quadros desenhados desde a abertura (usado no teste de fumaça). */
    public long getFramesRendered() {
        return framesRendered;
    }

    /** Cópia do último quadro publicado (usado para capturas e verificação visual). */
    public BufferedImage snapshot() {
        synchronized (bufferLock) {
            BufferedImage copy = createBuffer();
            Graphics2D g = copy.createGraphics();
            g.drawImage(frontBuffer, 0, 0, null);
            g.dispose();
            return copy;
        }
    }

    private void drawFrame(Graphics2D g) {
        g.setColor(Palette.VOID);
        g.fillRect(0, 0, GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT);
        if (manager.getState() == GameState.MENU || manager.getPlayer() == null) {
            menuScreen.render(g, manager.getMenu(), manager.getResonanceConfig(), false);
            return;
        }
        worldRenderer.render(g, manager);
        double fade = manager.getTransitionAlpha();
        if (fade > 0) {
            g.setColor(new Color(0, 0, 0, (int) Math.round(255 * Math.min(1, fade))));
            g.fillRect(0, 0, GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT);
        }
        boolean runEnded = manager.getState() == GameState.GAME_OVER || manager.getState() == GameState.VICTORY;
        if (!runEnded) {
            // Escala da interface: os painéis são desenhados ampliados numa tela virtual menor (presos aos cantos).
            double scale = manager.getUiScale();
            Graphics2D hudG = (Graphics2D) g.create();
            hudG.scale(scale, scale);
            HudFrame.setScale(scale);
            hud.render(hudG, manager);
            resonanceHUD.render(hudG, manager);
            if (manager.getState() == GameState.PLAYING && !manager.getCurrentRoom().isSafeZone()) {
                tutorialOverlay.render(hudG, manager.getTutorial()); // no Santuário as dicas não cobrem as placas
            }
            hudG.dispose();
            HudFrame.setScale(1.0);
        }
        if (manager.isDebugVisible()) {
            debugOverlay.render(g, manager, fpsSupplier.getAsInt());
            aiDebugOverlay.render(g, manager, manager.isAIOverlayVisible());
        }
        if (manager.getState() == GameState.PAUSED) {
            menuScreen.render(g, manager.getMenu(), manager.getResonanceConfig(), true);
        } else if (manager.getState() == GameState.GAME_OVER) {
            gameOverScreen.render(g, manager);
        } else if (manager.getState() == GameState.VICTORY) {
            victoryScreen.render(g, manager);
        } else if (manager.getState() == GameState.INVENTORY) {
            inventoryScreen.render(g, manager);
        } else if (manager.getState() == GameState.LEVEL_UP) {
            levelUpScreen.render(g, manager.getLevelUp(), manager.getPlayer());
        } else if (manager.getState() == GameState.SHOP || manager.getState() == GameState.DIALOGUE) {
            shopPanel.render(g, manager);
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics;
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        synchronized (bufferLock) {
            g.drawImage(frontBuffer, 0, 0, getWidth(), getHeight(), null);
        }
    }

    private static BufferedImage createBuffer() {
        return new BufferedImage(GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT, BufferedImage.TYPE_INT_RGB);
    }
}
