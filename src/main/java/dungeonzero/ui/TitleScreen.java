package dungeonzero.ui;

import dungeonzero.utils.AssetManager;
import dungeonzero.utils.GameConfig;
import dungeonzero.utils.Palette;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/**
 * Menu inicial idêntico à imagem oficial: fundo com o Guardião e o herói (chamas roxas e runas da espada
 * animadas), logo, divisórias e os seis itens com a moldura vermelha de seleção.
 */
public class TitleScreen {

    private static final Font VERSION = new Font(Font.MONOSPACED, Font.PLAIN, 11);
    private static final Font SAVED_INFO = new Font(Font.SERIF, Font.BOLD, 14);
    private static final float DISABLED_ALPHA = 0.38f;

    private final AssetManager assets;
    /** Camadas do menu já no tamanho da tela (só a thread do jogo usa). */
    private final java.util.Map<String, BufferedImage> scaledCache = new java.util.HashMap<>();
    private static final int MAX_SCALED = 64;

    public TitleScreen(AssetManager assets) {
        this.assets = assets;
    }

    /** Só o fundo animado (também usado atrás de opções, estatísticas e créditos). */
    public void renderBackground(Graphics2D g, double time) {
        draw(g, "title_bg_" + frame(time, 5, 4), new Rectangle(0, 0, 0, 0));
        draw(g, "title_runes_" + frame(time, 6, 4), TitleLayout.runes());
    }

    public void render(Graphics2D g, MenuView menu) {
        double time = menu.getMenuTime();
        renderBackground(g, time);
        int selected = menu.getScreen() == MenuView.Screen.MAIN ? menu.getSelected() : -1;
        for (int i = 0; i < TitleLayout.count(); i++) {
            boolean disabled = i == 1 && !menu.isContinueAvailable();
            Composite old = g.getComposite();
            if (disabled) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, DISABLED_ALPHA));
            }
            if (i == selected) {
                draw(g, "title_frame", TitleLayout.frame(i));
                Rectangle a = TitleLayout.arrow(i);
                int nudge = (int) Math.round(Math.max(0, Math.sin(time * 4)) * 2);
                draw(g, "title_arrow", new Rectangle(a.x + nudge, a.y, a.width, a.height));
            } else if (TitleLayout.icon(i) != null) {
                draw(g, "title_icon_" + TitleLayout.KEYS[i], TitleLayout.icon(i));
            } else {
                draw(g, "title_arrow", TitleLayout.arrow(i));
            }
            draw(g, "title_label_" + TitleLayout.KEYS[i], TitleLayout.label(i));
            g.setComposite(old);
        }
        String saved = menu.getSavedRunInfo();
        if (saved != null && !saved.isEmpty()) {
            g.setFont(SAVED_INFO);
            Rectangle label = TitleLayout.label(1);
            HUD.shadowText(g, saved, label.x, TitleLayout.OFFSET_Y + 506, Palette.UI_TEXT_GOLD);
        }
        g.setFont(VERSION);
        // Dentro da arte (16:9): em tela cheia as faixas de cima e de baixo ficam fora do monitor.
        HUD.shadowText(g, "v" + GameConfig.VERSION, 10, TitleLayout.OFFSET_Y + 530, Palette.UI_TEXT_MUTED);
    }

    /**
     * Desenha uma camada do menu. Com a tela ampliada (tela cheia) usa a versão em alta resolução, recortada da
     * imagem oficial sem redução, no mesmo lugar e tamanho da versão de 960 px.
     */
    private void draw(Graphics2D g, String key, Rectangle at) {
        BufferedImage image = assets.get(key);
        String hd = "hd_" + key;
        AffineTransform t = g.getTransform();
        boolean plainScale = t.getShearX() == 0 && t.getShearY() == 0;
        if (t.getScaleX() <= 1.05 || !assets.has(hd) || !plainScale) {
            g.drawImage(image, at.x, at.y, null);
            return;
        }
        // Posição e tamanho em pixels reais; a versão ampliada fica em cache (redimensionar a cada quadro custaria
        // dezenas de milissegundos sem placa de vídeo).
        double x0 = t.getScaleX() * at.x + t.getTranslateX();
        double y0 = t.getScaleY() * at.y + t.getTranslateY();
        double x1 = t.getScaleX() * (at.x + image.getWidth()) + t.getTranslateX();
        double y1 = t.getScaleY() * (at.y + image.getHeight()) + t.getTranslateY();
        int dx = (int) Math.round(x0);
        int dy = (int) Math.round(y0);
        BufferedImage scaled = scaled(hd, (int) Math.round(x1) - dx, (int) Math.round(y1) - dy);
        AffineTransform old = g.getTransform();
        g.setTransform(new AffineTransform());
        g.drawImage(scaled, dx, dy, null);
        g.setTransform(old);
    }

    /** Versão em alta resolução redimensionada (com suavização) para o tamanho em pixels reais, guardada. */
    private BufferedImage scaled(String key, int width, int height) {
        String cacheKey = key + "@" + width + "x" + height;
        BufferedImage cached = scaledCache.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        if (scaledCache.size() > MAX_SCALED) {
            scaledCache.clear(); // troca de resolução: os tamanhos antigos não servem mais
        }
        BufferedImage source = assets.get(key);
        boolean opaque = source.getColorModel().getTransparency() == java.awt.Transparency.OPAQUE
                || key.contains("_bg_");
        BufferedImage out = new BufferedImage(Math.max(1, width), Math.max(1, height),
                opaque ? BufferedImage.TYPE_INT_RGB : BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D sg = out.createGraphics();
        sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        sg.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        sg.drawImage(source, 0, 0, out.getWidth(), out.getHeight(), null);
        sg.dispose();
        scaledCache.put(cacheKey, out);
        return out;
    }

    private static int frame(double time, double fps, int frames) {
        return Math.floorMod((int) Math.floor(time * fps), frames);
    }
}
