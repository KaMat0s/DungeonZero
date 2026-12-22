package dungeonzero.ui;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Rectangle;

import dungeonzero.utils.GameConfig;

/**
 * Tamanho virtual da tela para a interface (HUD). Com a escala da interface acima de 100%, o desenho é ampliado
 * e a área virtual diminui na mesma proporção: os painéis continuam presos aos cantos e nada sai da tela.
 */
public final class HudFrame {

    private static int width = GameConfig.SCREEN_WIDTH;
    private static int height = GameConfig.SCREEN_HEIGHT;
    private static double scale = 1.0;
    /** Onde a sala começa na tela lógica visível (margens da tela cheia). */
    private static int originX;
    private static int originY;
    /** Área ocupada pelo personagem, em coordenadas do HUD (null = sem personagem). */
    private static Rectangle player;
    /** Avisos de ataque (preparações, áreas anunciadas, chefes), em coordenadas do HUD. */
    private static final java.util.List<Rectangle> critical = new java.util.ArrayList<>();
    /** HUD compacta: elementos secundários (minimapa, efeitos, painel de ressonância vazio) recolhidos. */
    private static boolean compact;
    /** Há chefe em combate na sala: o minimapa se recolhe sozinho. */
    private static boolean bossFight;

    /** Opacidade dos painéis quando o personagem passa por baixo deles. */
    public static final float COVERED_ALPHA = 0.28f;
    private static final int COVER_PAD = 6;

    private HudFrame() {
    }

    /** Define a escala atual (1,0 = 100%) sobre a tela lógica padrão (960×640). */
    public static void setScale(double scale) {
        set(GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT, scale);
    }

    /**
     * Define a tela lógica visível (em tela cheia 16:9 ela é mais larga que 960, e os painéis vão para os cantos do
     * monitor) e a escala da interface.
     */
    public static void set(int logicalWidth, int logicalHeight, double scale) {
        width = (int) Math.round(logicalWidth / scale);
        height = (int) Math.round(logicalHeight / scale);
        HudFrame.scale = scale;
    }

    /**
     * Posição da sala na tela lógica visível e área do personagem na sala (pixels da sala). Os painéis que cobrem o
     * personagem ficam quase transparentes, e as dicas presas a ele aparecem no lugar certo em tela cheia.
     */
    public static void setWorld(int roomOriginX, int roomOriginY, Rectangle playerInRoom) {
        originX = roomOriginX;
        originY = roomOriginY;
        player = playerInRoom == null ? null : new Rectangle(
                (int) Math.floor(toHudX(playerInRoom.x)), (int) Math.floor(toHudY(playerInRoom.y)),
                (int) Math.ceil(playerInRoom.width / scale), (int) Math.ceil(playerInRoom.height / scale));
    }

    /**
     * Áreas que nunca podem ficar escondidas (em pixels da sala): corpo e alcance de quem prepara um golpe, áreas
     * anunciadas no chão e o chefe. Um painel do HUD sobre uma delas deixa de ser desenhado (não só fica
     * transparente) enquanto o aviso durar.
     */
    public static void setCritical(java.util.List<Rectangle> roomRects) {
        critical.clear();
        for (Rectangle r : roomRects) {
            critical.add(new Rectangle((int) Math.floor(toHudX(r.x)), (int) Math.floor(toHudY(r.y)),
                    (int) Math.ceil(r.width / scale), (int) Math.ceil(r.height / scale)));
        }
    }

    /** Verdadeiro se a área do HUD esconderia um aviso de ataque: o painel deve sair (recolher) neste quadro. */
    public static boolean hidesTelegraph(int x, int y, int w, int h) {
        for (Rectangle r : critical) {
            if (r.intersects(x, y, w, h)) {
                return true;
            }
        }
        return false;
    }

    public static void setCompact(boolean value) {
        compact = value;
    }

    public static boolean isCompact() {
        return compact;
    }

    public static void setBossFight(boolean value) {
        bossFight = value;
    }

    /** Minimapa e outros secundários aparecem só quando úteis: fora da HUD compacta e fora das lutas de chefe. */
    public static boolean showSecondary() {
        return !compact && !bossFight;
    }

    /** Volta à tela lógica padrão sem escala. */
    public static void reset() {
        setScale(1.0);
        originX = 0;
        originY = 0;
        player = null;
        critical.clear();
        bossFight = false;
    }

    /** Converte uma posição da sala para as coordenadas do HUD. */
    public static double toHudX(double roomX) {
        return (roomX + originX) / scale;
    }

    public static double toHudY(double roomY) {
        return (roomY + originY) / scale;
    }

    /** Verdadeiro se o personagem está embaixo (ou quase) da área do HUD dada. */
    public static boolean covers(int x, int y, int w, int h) {
        return player != null && player.intersects(x - COVER_PAD, y - COVER_PAD, w + 2 * COVER_PAD, h + 2 * COVER_PAD);
    }

    /**
     * Se o personagem está embaixo da área, deixa o desenho seguinte quase transparente.
     *
     * @return a composição anterior, para restaurar depois do painel
     */
    public static Composite fade(Graphics2D g, int x, int y, int w, int h) {
        Composite old = g.getComposite();
        if (covers(x, y, w, h)) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, COVERED_ALPHA));
        }
        return old;
    }

    public static int width() {
        return width;
    }

    public static int height() {
        return height;
    }
}
