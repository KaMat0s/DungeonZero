package dungeonzero.ui;

import dungeonzero.systems.TutorialSystem;
import dungeonzero.utils.Palette;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Dica contextual do tutorial, no topo da tela, abaixo do HUD. Não bloqueia o jogo.
 */
public class TutorialOverlay {

    private static final Font FONT = new Font(Font.MONOSPACED, Font.BOLD, 13);
    private static final Font TAG = new Font(Font.MONOSPACED, Font.BOLD, 10);
    private static final int MAX_WIDTH = 800;
    private static final int TOP = 132; // abaixo dos efeitos ativos e da barra do chefe // abaixo dos painéis de status e de poções

    private boolean pad;

    /** Dicas com os botões do controle (1.4). */
    public void setPadActive(boolean pad) {
        this.pad = pad;
    }

    public void render(Graphics2D g, TutorialSystem tutorial) {
        TutorialSystem.Tip tip = tutorial.getCurrent();
        if (tip == null) {
            return;
        }
        int alpha = (int) Math.round(255 * tutorial.getAlpha());
        g.setFont(VisualComfort.font(FONT));
        FontMetrics fm = g.getFontMetrics();
        List<String> lines = wrap(ControlPrompts.tokens(tip.getText(), pad), fm, MAX_WIDTH - 32);
        int width = 0;
        for (String line : lines) {
            width = Math.max(width, PromptText.width(g, line));
        }
        int boxW = width + 32;
        // 1.4.4 (§9): a altura da linha acompanha a fonte — com texto 150% as linhas de 17 px se sobrepunham
        int lh = lineHeight(fm);
        int boxH = 26 + lines.size() * lh;
        int x = (HudFrame.width() - boxW) / 2;
        g.setColor(new Color(16, 11, 22, Math.min(alpha, 225)));
        g.fillRect(x, TOP, boxW, boxH);
        g.setColor(HUDColors.withAlpha(Palette.UI_BORDER_GOLD, alpha));
        g.drawRect(x, TOP, boxW - 1, boxH - 1);
        g.setFont(VisualComfort.font(TAG));
        g.setColor(HUDColors.withAlpha(Palette.UI_TEXT_GOLD, alpha));
        g.drawString("DICA", x + 16, TOP + 14);
        g.setFont(VisualComfort.font(FONT));
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).indexOf(PromptText.OPEN) >= 0) {
                PromptText.draw(g, lines.get(i), x + 16, TOP + 30 + i * lh, HUDColors.withAlpha(Palette.UI_TEXT, alpha));
                continue;
            }
            g.setColor(new Color(0, 0, 0, alpha));
            g.drawString(lines.get(i), x + 17, TOP + 31 + i * lh);
            g.setColor(HUDColors.withAlpha(Palette.UI_TEXT, alpha));
            g.drawString(lines.get(i), x + 16, TOP + 30 + i * lh);
        }
    }

    /** Altura de cada linha da dica: 17 px ou a altura da fonte, se for maior (texto ampliado; fonte do Windows) (1.4.4). */
    static int lineHeight(FontMetrics fm) {
        return Math.max(17, fm.getAscent() + fm.getDescent());
    }

    /** Quebra o texto em linhas que cabem na largura indicada. */
    static List<String> wrap(String text, FontMetrics fm, int maxWidth) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (fm.stringWidth(candidate) > maxWidth && line.length() > 0) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (line.length() > 0) {
            lines.add(line.toString());
        }
        return lines;
    }
}
