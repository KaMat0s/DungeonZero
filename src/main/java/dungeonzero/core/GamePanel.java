package dungeonzero.core;

import dungeonzero.ui.AIDebugOverlay;
import dungeonzero.ui.DebugOverlay;
import dungeonzero.ui.GameOverScreen;
import dungeonzero.ui.HUD;
import dungeonzero.ui.InventoryScreen;
import dungeonzero.ui.LevelUpScreen;
import dungeonzero.ui.MenuScreen;
import dungeonzero.ui.HudFrame;
import dungeonzero.ui.ScreenBounds;
import dungeonzero.ui.MenuView;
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
import java.awt.GraphicsConfiguration;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.geom.AffineTransform;
import java.awt.geom.NoninvertibleTransformException;
import java.awt.geom.Point2D;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.function.IntSupplier;

/**
 * Superfície de desenho. O GameLoop renderiza o quadro fora da tela ({@link #renderFrame()}) e o Swing apenas
 * copia o último quadro pronto em paintComponent. Assim, lógica e desenho ocorrem na mesma thread, sem condições
 * de corrida com o estado do jogo.
 * <p>
 * O quadro final tem a resolução real do monitor (em 1920×1080, 1920×1080 pixels):
 * <ul>
 *   <li><b>mundo</b> (pixel art e luz): desenhado na resolução do jogo, com a sala de 960×640 ocupando a altura
 *       toda e margens que completam a proporção do monitor (em 16:9, a rocha em volta da sala, dos lados), e
 *       ampliado sem borrar por uma cópia rápida. A luz e as transparências ficam na resolução do jogo, onde
 *       custam pouco;</li>
 *   <li><b>interface</b>: desenhada direto na resolução do monitor (texto e contornos nítidos). O HUD vai para os
 *       cantos do monitor; menus, lojas e telas de 960×640 ficam centralizados e
 *       o escurecimento de fundo deles cobre a tela toda; a arte 16:9 do menu inicial ocupa o monitor inteiro.</li>
 * </ul>
 * A cópia para a tela (paintComponent) é 1:1, sem custo de ampliação. Em janela de 960×640 o resultado é o mesmo
 * de antes (escala 1).
 */
public final class GamePanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int W = GameConfig.SCREEN_WIDTH;
    private static final int H = GameConfig.SCREEN_HEIGHT;
    /** Altura útil da arte do menu (16:9) dentro da tela lógica; o resto são faixas. */
    private static final int ART_HEIGHT = 540;
    private static final int ART_TOP = 50;

    private final GameManager manager;
    private final WorldRenderer worldRenderer;
    /** Esmaecer da tela de derrota depois da queda do herói (1.4.3). */
    static final double DEFEAT_FADE_SECONDS = 0.35;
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
    /** Mundo na resolução do jogo (viewW×viewH), só usado pela thread do jogo. */
    private BufferedImage worldBuffer;
    private Layout frontLayout;
    private IntSupplier fpsSupplier = () -> 0;
    private volatile long framesRendered;
    /** Tamanho de saída em pixels reais do monitor (atualizado pela thread do Swing). */
    private volatile int outputWidth = W;
    private volatile int outputHeight = H;
    private volatile double deviceScale = 1.0;
    /** Transformação (lógica → pixels reais) das telas que o mouse usa, publicada a cada quadro. */
    private volatile AffineTransform mouseTransform = new AffineTransform();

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
        Dimension size = new Dimension(W, H);
        setPreferredSize(size);
        setMinimumSize(size);
        setBackground(Palette.VOID);
        setFocusable(true);
        setDoubleBuffered(true);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                updateOutputSize();
            }

            @Override
            public void componentShown(ComponentEvent e) {
                updateOutputSize();
            }
        });
    }

    /**
     * Geometria de um quadro para uma saída de {@code outW}×{@code outH} pixels reais.
     *
     * @param scale    escala das telas de 960×640 (cabem inteiras, centralizadas)
     * @param boxX     canto esquerdo da área de 960×640 na saída
     * @param boxY     topo da área de 960×640 na saída
     * @param viewW    largura lógica do mundo visível (sala + margens que completam a proporção do monitor)
     * @param viewH    altura lógica do mundo visível
     * @param artScale escala da arte do menu (16:9): o maior tamanho que cabe, centralizado
     * @param artX     posição da tela lógica do menu (com as faixas) na saída
     * @param artY     idem, vertical
     */
    record Layout(int outW, int outH, double scale, double boxX, double boxY, int viewW, int viewH,
                  double artScale, double artX, double artY) {

        int marginX() {
            return (viewW - W) / 2;
        }

        int marginY() {
            return (viewH - H) / 2;
        }

        /** Telas de 960×640: centralizadas e inteiras. */
        AffineTransform box() {
            AffineTransform t = AffineTransform.getTranslateInstance(boxX, boxY);
            t.scale(scale, scale);
            return t;
        }

        /** Menu inicial: a arte 16:9 ocupa o máximo da tela (as faixas de cima e de baixo ficam de fora). */
        AffineTransform art() {
            AffineTransform t = AffineTransform.getTranslateInstance(artX, artY);
            t.scale(artScale, artScale);
            return t;
        }

        /** HUD: a tela lógica do mundo visível (cantos = cantos do monitor). */
        double hudScale() {
            return outW / (double) viewW;
        }

        /** Retângulo da tela inteira nas coordenadas das telas de 960×640. */
        Rectangle fullScreenInBox() {
            int x = (int) Math.floor(-boxX / scale);
            int y = (int) Math.floor(-boxY / scale);
            return new Rectangle(x, y, (int) Math.ceil(outW / scale) + 2, (int) Math.ceil(outH / scale) + 2);
        }
    }

    static Layout layout(int outW, int outH) {
        if (outW <= 0 || outH <= 0) {
            outW = W;
            outH = H;
        }
        double scale = Math.min(outW / (double) W, outH / (double) H);
        double boxX = (outW - W * scale) / 2;
        double boxY = (outH - H * scale) / 2;
        int viewW = Math.max(W, (int) Math.round(outW / scale));
        int viewH = Math.max(H, (int) Math.round(outH / scale));
        // margem par: a sala fica centralizada em pixels inteiros
        viewW += (viewW - W) % 2;
        viewH += (viewH - H) % 2;
        double artScale = Math.min(outW / (double) W, outH / (double) ART_HEIGHT);
        double artX = (outW - W * artScale) / 2;
        double artY = (outH - ART_HEIGHT * artScale) / 2 - ART_TOP * artScale;
        return new Layout(outW, outH, scale, boxX, boxY, viewW, viewH, artScale, artX, artY);
    }

    /** Força o tamanho de saída (capturas e medições sem janela). */
    void setOutputSize(int width, int height) {
        outputWidth = width;
        outputHeight = height;
    }

    /** Lê o tamanho do painel em pixels reais (inclui a escala de exibição do Windows). */
    private void updateOutputSize() {
        GraphicsConfiguration gc = getGraphicsConfiguration();
        double device = gc == null ? 1.0 : gc.getDefaultTransform().getScaleX();
        deviceScale = device;
        if (getWidth() > 0 && getHeight() > 0) {
            outputWidth = (int) Math.round(getWidth() * device);
            outputHeight = (int) Math.round(getHeight() * device);
        }
    }

    /** Encaminha o mouse ao InputHandler, convertendo a posição para a tela lógica (960x640). */
    public void bindMouse(InputHandler input) {
        MouseAdapter adapter = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                Point2D.Double p = logical(e.getX(), e.getY());
                input.mouseMoved((int) Math.floor(p.x), (int) Math.floor(p.y));
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                mouseMoved(e);
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    Point2D.Double p = logical(e.getX(), e.getY());
                    input.mouseClicked((int) Math.floor(p.x), (int) Math.floor(p.y));
                }
            }
        };
        addMouseListener(adapter);
        addMouseMotionListener(adapter);
    }

    private Point2D.Double logical(int panelX, int panelY) {
        Point2D.Double device = new Point2D.Double(panelX * deviceScale, panelY * deviceScale);
        return toLogical(device, mouseTransform);
    }

    /** Converte um ponto em pixels reais para a tela lógica da transformação dada. */
    static Point2D.Double toLogical(Point2D.Double device, AffineTransform transform) {
        try {
            Point2D.Double out = new Point2D.Double();
            transform.inverseTransform(device, out);
            return out;
        } catch (NoninvertibleTransformException e) {
            return new Point2D.Double(device.x, device.y);
        }
    }

    public void setFpsSupplier(IntSupplier fpsSupplier) {
        this.fpsSupplier = fpsSupplier;
    }

    /** Desenha o estado atual no buffer de trás e o publica. Chamado pela thread do GameLoop. */
    public void renderFrame() {
        Layout layout = layout(outputWidth, outputHeight);
        if (backBuffer == null || backBuffer.getWidth() != layout.outW() || backBuffer.getHeight() != layout.outH()) {
            backBuffer = new BufferedImage(layout.outW(), layout.outH(), BufferedImage.TYPE_INT_RGB);
        }
        Graphics2D g = backBuffer.createGraphics();
        try {
            pixelHints(g);
            drawWorld(g, layout);
            drawInterface(g, layout);
        } finally {
            g.dispose();
        }
        synchronized (bufferLock) {
            BufferedImage swap = frontBuffer;
            frontBuffer = backBuffer;
            backBuffer = swap;
            frontLayout = layout;
        }
        framesRendered++;
        repaint();
    }

    private static void pixelHints(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    }

    /** Total de quadros desenhados desde a abertura (usado no teste de fumaça). */
    public long getFramesRendered() {
        return framesRendered;
    }

    /** Cópia do último quadro publicado (usado para capturas e verificação visual). */
    public BufferedImage snapshot() {
        synchronized (bufferLock) {
            Layout layout = frontLayout == null ? layout(W, H) : frontLayout;
            BufferedImage copy = new BufferedImage(layout.outW(), layout.outH(), BufferedImage.TYPE_INT_RGB);
            if (frontBuffer != null) {
                Graphics2D g = copy.createGraphics();
                g.drawImage(frontBuffer, 0, 0, null);
                g.dispose();
            }
            return copy;
        }
    }

    // ---------- mundo ----------

    private void drawWorld(Graphics2D screen, Layout layout) {
        if (isMenu()) {
            screen.setColor(Palette.VOID);
            screen.fillRect(0, 0, layout.outW(), layout.outH());
            return;
        }
        if (worldBuffer == null || worldBuffer.getWidth() != layout.viewW()
                || worldBuffer.getHeight() != layout.viewH()) {
            worldBuffer = new BufferedImage(layout.viewW(), layout.viewH(), BufferedImage.TYPE_INT_RGB);
        }
        Graphics2D g = worldBuffer.createGraphics();
        pixelHints(g);
        g.setColor(Palette.VOID);
        g.fillRect(0, 0, layout.viewW(), layout.viewH());
        worldRenderer.renderSurroundings(g, manager, layout.viewW(), layout.viewH(), layout.marginX(),
                layout.marginY());
        g.translate(layout.marginX(), layout.marginY());
        worldRenderer.render(g, manager);
        if (manager.isDebugVisible()) {
            debugOverlay.render(g, manager, fpsSupplier.getAsInt());
            aiDebugOverlay.render(g, manager, manager.isAIOverlayVisible());
        }
        g.translate(-layout.marginX(), -layout.marginY());
        g.dispose();
        // Ampliação sem filtro: pixels nítidos e cópia barata (≈1 ms em 1920×1080 sem placa de vídeo).
        screen.drawImage(worldBuffer, 0, 0, layout.outW(), layout.outH(), null);
        double fade = manager.getTransitionAlpha();
        if (fade > 0) {
            screen.setColor(new Color(0, 0, 0, (int) Math.round(255 * Math.min(1, fade))));
            screen.fillRect(0, 0, layout.outW(), layout.outH());
        }
    }

    private boolean isMenu() {
        return manager.getState() == GameState.MENU || manager.getPlayer() == null;
    }

    // ---------- interface ----------

    private void drawInterface(Graphics2D g, Layout layout) {
        ScreenBounds.set(layout.fullScreenInBox());
        try {
            if (isMenu()) {
                MenuView menu = manager.getMenu();
                Graphics2D art = (Graphics2D) g.create();
                art.transform(layout.art());
                art.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                menuScreen.renderBackdrop(art, menu);
                art.dispose();
                if (menu.getScreen() == MenuView.Screen.MAIN) {
                    mouseTransform = layout.art();
                } else {
                    Graphics2D box = boxGraphics(g, layout);
                    menuScreen.render(box, menu, manager.getResonanceConfig(), false);
                    box.dispose();
                    mouseTransform = layout.box();
                }
                return;
            }
            boolean runEnded = manager.getState() == GameState.GAME_OVER
                    || manager.getState() == GameState.VICTORY;
            if (!runEnded) {
                // HUD preso aos cantos do monitor; a escala da interface amplia sobre a tela lógica do mundo visível.
                double uiScale = manager.getUiScale();
                Graphics2D hudG = (Graphics2D) g.create();
                hudG.scale(layout.hudScale() * uiScale, layout.hudScale() * uiScale);
                HudFrame.set(layout.viewW(), layout.viewH(), uiScale);
                // Área do personagem (corpo e cabeça, acima da caixa de colisão dos pés) para o HUD sair da frente.
                dungeonzero.entities.Player p = manager.getPlayer();
                Rectangle body = new Rectangle((int) p.getX() - 6, (int) p.getY() - 30, (int) p.getWidth() + 12,
                        (int) p.getHeight() + 34);
                HudFrame.setWorld(layout.marginX(), layout.marginY(), body);
                HudFrame.setCompact(manager.isHudCompact());
                HudFrame.setCritical(criticalAreas(manager.getCurrentRoom()));
                HudFrame.setBossFight(bossInFight(manager.getCurrentRoom()));
                hud.render(hudG, manager);
                resonanceHUD.render(hudG, manager);
                if (manager.getState() == GameState.PLAYING && !manager.getCurrentRoom().isSafeZone()) {
                    tutorialOverlay.setPadActive(manager.isPadActive());
                    tutorialOverlay.render(hudG, manager.getTutorial()); // no Santuário as dicas não cobrem as placas
                }
                hud.renderBossIntro(hudG, manager);
                hudG.dispose();
                HudFrame.reset();
            }
            Graphics2D box = boxGraphics(g, layout);
            switch (manager.getState()) {
                case PAUSED -> menuScreen.render(box, manager.getMenu(), manager.getResonanceConfig(), true);
                case GAME_OVER -> {
                    // 1.4.3: a tela de derrota entra depois da queda do herói, com um esmaecer curto
                    double reveal = manager.getDeathSeconds() - GameManager.DEATH_REVEAL_SECONDS;
                    if (reveal >= 0) {
                        float alpha = (float) Math.min(1, reveal / DEFEAT_FADE_SECONDS + 0.25);
                        java.awt.Composite old = box.getComposite();
                        box.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, alpha));
                        gameOverScreen.render(box, manager);
                        box.setComposite(old);
                    }
                }
                case VICTORY -> victoryScreen.render(box, manager);
                case INVENTORY -> inventoryScreen.render(box, manager);
                case LEVEL_UP -> levelUpScreen.render(box, manager.getLevelUp(), manager.getPlayer());
                case SHOP, DIALOGUE -> shopPanel.render(box, manager);
                default -> {
                    // jogando: só o HUD
                }
            }
            box.dispose();
            mouseTransform = layout.box();
        } finally {
            ScreenBounds.reset();
        }
    }

    private static Graphics2D boxGraphics(Graphics2D g, Layout layout) {
        Graphics2D box = (Graphics2D) g.create();
        box.transform(layout.box());
        // Ícones e retratos em pixel art ampliados sem borrar; o texto já sai na resolução real.
        box.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        return box;
    }

    // ---------- cópia para a tela (thread do Swing) ----------

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics;
        double device = g.getTransform().getScaleX();
        if (Math.abs(device - deviceScale) > 1e-6
                || Math.round(getWidth() * device) != outputWidth || Math.round(getHeight() * device) != outputHeight) {
            updateOutputSize();
        }
        synchronized (bufferLock) {
            if (frontBuffer == null) {
                g.setColor(Color.BLACK);
                g.fillRect(0, 0, getWidth(), getHeight());
                return;
            }
            // O quadro já está no tamanho real do monitor: cópia 1:1 (só difere por um quadro ao trocar de modo).
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(frontBuffer, 0, 0, getWidth(), getHeight(), null);
        }
    }

    /** Avisos de ataque que o HUD não pode esconder (pixels da sala). */
    static java.util.List<Rectangle> criticalAreas(dungeonzero.dungeon.Room room) {
        java.util.List<Rectangle> out = new java.util.ArrayList<>();
        if (room == null) {
            return out;
        }
        for (dungeonzero.entities.Enemy e : room.getEnemies()) {
            if (!e.isAlive()) {
                continue;
            }
            if (e.isWindingUp() || e.isContactAttackActive()) {
                int reach = (int) Math.ceil(Math.max(e.getStrikeReach(), e.getSlamRadius())) + 12;
                out.add(new Rectangle((int) e.getX() - reach, (int) e.getY() - reach - 40, e.getWidth() + reach * 2,
                        e.getHeight() + reach * 2 + 40));
            } else if (e.isBoss() && e.isAggro()) {
                out.add(new Rectangle((int) e.getX() - 12, (int) e.getY() - 60, e.getWidth() + 24, e.getHeight() + 64));
            }
        }
        for (dungeonzero.dungeon.Hazard h : room.getHazards()) {
            if (h.isWarning()) {
                int r = (int) Math.ceil(h.getRadius());
                out.add(new Rectangle((int) h.getX() - r, (int) h.getY() - r, r * 2, r * 2));
            }
        }
        return out;
    }

    static boolean bossInFight(dungeonzero.dungeon.Room room) {
        if (room == null) {
            return false;
        }
        for (dungeonzero.entities.Enemy e : room.getEnemies()) {
            if (e.isBoss() && e.isAlive() && e.isAggro()) {
                return true;
            }
        }
        return false;
    }
}
