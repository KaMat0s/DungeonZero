package dungeonzero.ui;

import dungeonzero.ai.AIReport;
import dungeonzero.utils.Palette;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Painel "O que a masmorra aprendeu sobre você", usado nas telas de derrota e de vitória.
 * Mostra as linhas do {@link AIReport} com quebra automática; o que não couber é omitido no fim.
 */
public final class AIReportPanel {

    private static final Font HEADER = new Font(Font.MONOSPACED, Font.BOLD, 13);
    private static final Font BODY = new Font(Font.MONOSPACED, Font.PLAIN, 12);
    private static final int LINE = 16;

    private AIReportPanel() {
    }

    public static void render(Graphics2D g, GameView view, int x, int y, int width, int height) {
        HUD.drawPanel(g, x, y, width, height);
        g.setFont(HEADER);
        HUD.shadowText(g, AIReport.TITLE, x + 16, y + 24, Palette.AI_VIOLET);
        g.setFont(BODY);
        FontMetrics fm = g.getFontMetrics();
        int maxWidth = width - 32;
        int cy = y + 48;
        int bottom = y + height - 10;
        for (String line : view.getAI().buildReport()) {
            for (String part : wrap(line, fm, maxWidth)) {
                if (cy > bottom) {
                    return;
                }
                HUD.shadowText(g, part, x + 16, cy, Palette.UI_TEXT);
                cy += LINE;
            }
        }
    }

    /** Quebra o texto em palavras para caber na largura. */
    static List<String> wrap(String text, FontMetrics fm, int maxWidth) {
        List<String> out = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = current.isEmpty() ? word : current + " " + word;
            if (fm.stringWidth(candidate) > maxWidth && !current.isEmpty()) {
                out.add(current.toString());
                current = new StringBuilder("  " + word);
            } else {
                current = new StringBuilder(candidate);
            }
        }
        if (!current.isEmpty()) {
            out.add(current.toString());
        }
        return out;
    }
}
