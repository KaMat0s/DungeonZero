package dungeonzero.ui;

import dungeonzero.systems.gamepad.PadBindings;
import dungeonzero.systems.gamepad.PadState;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;

/**
 * Ícones gráficos dos botões do controle (1.4.1), no padrão de cores Xbox: A verde, B vermelho, X azul, Y amarelo
 * (círculos); ombros e gatilhos em cápsula; Back/Start em cápsula pequena; analógicos em círculo com anel.
 * Desenhados no código (formas simples, sem arte de terceiros).
 */
public final class ButtonGlyphs {

    private static final Color A = new Color(96, 176, 72);
    private static final Color B = new Color(206, 64, 56);
    private static final Color X = new Color(64, 120, 214);
    private static final Color Y = new Color(224, 180, 52);
    private static final Color SHOULDER = new Color(86, 84, 96);
    private static final Color EDGE = new Color(18, 11, 19);
    private static final Font LETTER = new Font(Font.SANS_SERIF, Font.BOLD, 11);
    private static final Font SMALL = new Font(Font.SANS_SERIF, Font.BOLD, 9);

    private ButtonGlyphs() {
    }

    /** Largura do ícone do botão (px). */
    public static int width(PadState.Button b) {
        return switch (b) {
            case A, B, X, Y, LS, RS -> 16;
            case LB, RB -> 22;
            case BACK, START -> 28;
            default -> 16;
        };
    }

    /** Largura do ícone pelo nome ("A", "LB", "Start"...), ou -1 se o nome não for de botão. */
    public static int width(String label) {
        PadState.Button b = fromLabel(label);
        return b == null ? -1 : width(b);
    }

    public static PadState.Button fromLabel(String label) {
        if (label == null) {
            return null;
        }
        for (PadState.Button b : PadState.Button.values()) {
            if (PadBindings.label(b).equalsIgnoreCase(label) || b.name().equalsIgnoreCase(label)) {
                return b;
            }
        }
        return null;
    }

    /**
     * Desenha o ícone com o canto esquerdo em {@code x} e a linha de base do texto em {@code baseline} (alinha com
     * o texto em volta). Devolve a largura usada.
     */
    public static int draw(Graphics2D g, PadState.Button b, int x, int baseline) {
        Object aa = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Stroke oldStroke = g.getStroke();
        Font oldFont = g.getFont();
        int w = width(b);
        int h = 16;
        int y = baseline - 12;
        switch (b) {
            case A, B, X, Y -> {
                Color c = b == PadState.Button.A ? A : b == PadState.Button.B ? B : b == PadState.Button.X ? X : Y;
                g.setColor(EDGE);
                g.fillOval(x - 1, y - 1, h + 2, h + 2);
                g.setColor(c);
                g.fillOval(x, y, h, h);
                label(g, b.name(), x, y, w, h, LETTER, Color.WHITE);
            }
            case LS, RS -> {
                g.setColor(EDGE);
                g.fillOval(x - 1, y - 1, h + 2, h + 2);
                g.setColor(SHOULDER);
                g.fillOval(x, y, h, h);
                g.setColor(new Color(150, 148, 160));
                g.setStroke(new BasicStroke(1.5f));
                g.drawOval(x + 3, y + 3, h - 6, h - 6);
                label(g, b == PadState.Button.LS ? "L" : "R", x, y, w, h, SMALL, Color.WHITE);
            }
            default -> {
                int ch = b == PadState.Button.BACK || b == PadState.Button.START ? 12 : 14;
                int cy = y + (h - ch) / 2;
                g.setColor(EDGE);
                g.fillRoundRect(x - 1, cy - 1, w + 2, ch + 2, ch, ch);
                g.setColor(SHOULDER);
                g.fillRoundRect(x, cy, w, ch, ch, ch);
                label(g, PadBindings.label(b), x, cy, w, ch, SMALL, Color.WHITE);
            }
        }
        g.setStroke(oldStroke);
        g.setFont(oldFont);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, aa);
        return w;
    }

    private static void label(Graphics2D g, String text, int x, int y, int w, int h, Font font, Color color) {
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        g.setColor(color);
        g.drawString(text, x + (w - fm.stringWidth(text)) / 2, y + (h + fm.getAscent()) / 2 - 2);
    }
}
