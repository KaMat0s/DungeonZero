package dungeonzero.ui;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;

/**
 * Texto de dica com ícones dos botões (1.4.1): trechos {@code ⟦A⟧} viram o ícone gráfico do botão
 * ({@link ButtonGlyphs}); o resto é texto com sombra. Sem controle em uso, as dicas continuam só texto.
 */
public final class PromptText {

    public static final char OPEN = '⟦';
    public static final char CLOSE = '⟧';

    private PromptText() {
    }

    /** Largura do texto com os ícones. */
    public static int width(Graphics2D g, String text) {
        FontMetrics fm = g.getFontMetrics();
        int w = 0;
        int i = 0;
        while (i < text.length()) {
            int open = text.indexOf(OPEN, i);
            int close = open < 0 ? -1 : text.indexOf(CLOSE, open);
            if (open < 0 || close < 0) {
                w += fm.stringWidth(text.substring(i));
                break;
            }
            w += fm.stringWidth(text.substring(i, open));
            int gw = ButtonGlyphs.width(text.substring(open + 1, close));
            w += gw > 0 ? gw + 2 : fm.stringWidth(text.substring(open + 1, close));
            i = close + 1;
        }
        return w;
    }

    /** Desenha a partir de {@code x} na linha de base {@code baseline}; devolve a largura usada. */
    public static int draw(Graphics2D g, String text, int x, int baseline, Color color) {
        int cx = x;
        int i = 0;
        FontMetrics fm = g.getFontMetrics();
        while (i < text.length()) {
            int open = text.indexOf(OPEN, i);
            int close = open < 0 ? -1 : text.indexOf(CLOSE, open);
            String plain = open < 0 || close < 0 ? text.substring(i) : text.substring(i, open);
            if (!plain.isEmpty()) {
                HUD.shadowText(g, plain, cx, baseline, color);
                cx += fm.stringWidth(plain);
            }
            if (open < 0 || close < 0) {
                break;
            }
            String label = text.substring(open + 1, close);
            dungeonzero.systems.gamepad.PadState.Button b = ButtonGlyphs.fromLabel(label);
            if (b != null) {
                cx += ButtonGlyphs.draw(g, b, cx, baseline) + 2;
                g.setFont(g.getFont());
            } else {
                HUD.shadowText(g, label, cx, baseline, color);
                cx += fm.stringWidth(label);
            }
            i = close + 1;
        }
        return cx - x;
    }
}
