package dungeonzero.ui;

import dungeonzero.utils.AssetManager;
import dungeonzero.utils.GameConfig;
import dungeonzero.utils.Palette;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * Menu inicial idêntico à imagem oficial: fundo com o Guardião e o herói (chamas roxas e runas da espada
 * animadas), logo, divisórias e os seis itens com a moldura vermelha de seleção.
 */
public class TitleScreen {

    private static final Font VERSION = new Font(Font.MONOSPACED, Font.PLAIN, 11);
    private static final float DISABLED_ALPHA = 0.38f;

    private final AssetManager assets;

    public TitleScreen(AssetManager assets) {
        this.assets = assets;
    }

    /** Só o fundo animado (também usado atrás de opções, estatísticas e créditos). */
    public void renderBackground(Graphics2D g, double time) {
        g.drawImage(assets.get("title_bg_" + frame(time, 5, 4)), 0, 0, null);
        Rectangle r = TitleLayout.runes();
        g.drawImage(assets.get("title_runes_" + frame(time, 6, 4)), r.x, r.y, null);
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
                g.drawImage(assets.get("title_arrow"), a.x + nudge, a.y, null);
            } else if (TitleLayout.icon(i) != null) {
                draw(g, "title_icon_" + TitleLayout.KEYS[i], TitleLayout.icon(i));
            } else {
                draw(g, "title_arrow", TitleLayout.arrow(i));
            }
            draw(g, "title_label_" + TitleLayout.KEYS[i], TitleLayout.label(i));
            g.setComposite(old);
        }
        g.setFont(VERSION);
        HUD.shadowText(g, "v" + GameConfig.VERSION, 10, GameConfig.SCREEN_HEIGHT - 10, Palette.UI_TEXT_MUTED);
    }

    private void draw(Graphics2D g, String key, Rectangle at) {
        g.drawImage(assets.get(key), at.x, at.y, null);
    }

    private static int frame(double time, double fps, int frames) {
        return Math.floorMod((int) Math.floor(time * fps), frames);
    }
}
