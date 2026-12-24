package dungeonzero.ui;

import dungeonzero.entities.Enemy;
import dungeonzero.utils.Palette;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.util.Map;

/**
 * Apresentação dos chefes (1.4.1). Quando um chefe entra em combate pela primeira vez no andar, aparece um cartão com
 * o nome, o epíteto e uma dica da mecânica central. Os chefes principais (andares 10, 20 e 30) ganham a versão
 * ampliada: faixas de cinema, andar e nome grande. Sem thread nem timer: o tempo vem do relógio da partida.
 */
public final class BossIntro {

    /** Texto de cada chefe: epíteto e dica (a dica descreve o que se vê, nunca o comando que o chefe vai ler). */
    public record Card(String epithet, String hint, boolean grand) {
    }

    public static final double MINI_SECONDS = 3.2;
    public static final double GRAND_SECONDS = 4.2;

    private static final Map<String, Card> CARDS = Map.of(
            "DungeonKeeper", new Card("O Guardião da Masmorra",
                    "Golpe rápido, depois o vertical: aprenda o ritmo e puna a brecha.", false),
            "DesecratedKnight", new Card("Duelista da Guarda Partida",
                    "Muda de postura, varia o ritmo e pune golpes no vazio.", true),
            "FungalKeeper", new Card("Zelador da Infestação",
                    "Quebre os esporângios: o micélio seca e o elo se rompe.", false),
            "Malakar", new Card("Coração da Corrupção",
                    "Os cristais resistem à lâmina e cedem às ressonâncias.", true),
            "Varkos", new Card("Mestre das Prensas",
                    "Quando o manômetro enche, vem o vapor — e a armadura se abre.", false),
            "Axioma", new Card("O Motor de Mil Ecos",
                    "Tudo o que a masmorra ensinou será cobrado aqui.", true));

    private static final Font FONT_GRAND = new Font(Font.SERIF, Font.BOLD, 32);
    private static final Font FONT_NAME = new Font(Font.SERIF, Font.BOLD, 20);
    private static final Font FONT_EPITHET = new Font(Font.SERIF, Font.ITALIC, 16);
    private static final Font FONT_HINT = new Font(Font.MONOSPACED, Font.BOLD, 12);

    private Enemy current;
    private double start = -1;

    /** Cartão do chefe (ou {@code null} se não houver texto para ele). */
    public static Card cardFor(Enemy boss) {
        return boss == null ? null : CARDS.get(boss.getClass().getSimpleName());
    }

    /** Duração do cartão deste chefe. */
    public static double durationOf(Card card) {
        return card.grand() ? GRAND_SECONDS : MINI_SECONDS;
    }

    /**
     * Atualiza com o chefe em combate (ou {@code null}) e o relógio da partida. Devolve o progresso do cartão
     * (0 a 1) ou um valor negativo quando não há cartão a mostrar.
     */
    public double update(Enemy aggroBoss, double now) {
        if (aggroBoss == null) {
            return -1;
        }
        if (aggroBoss != current) {
            current = aggroBoss;
            start = now;
        }
        Card card = cardFor(aggroBoss);
        if (card == null) {
            return -1;
        }
        double t = (now - start) / durationOf(card);
        return t >= 0 && t < 1 ? t : -1;
    }

    /**
     * Desenha o cartão no progresso dado (tela do HUD). O texto fica dentro de faixas de cinema no alto e no pé da
     * tela — nunca sobre a arena, o jogador ou um aviso de ataque. Chefes principais: faixas mais altas, andar e nome
     * maior.
     */
    public void render(Graphics2D g, Enemy boss, int floor, double t) {
        Card card = cardFor(boss);
        if (card == null || t < 0 || t >= 1) {
            return;
        }
        int w = HudFrame.width();
        int h = HudFrame.height();
        double in = Math.min(1, t / 0.12);
        double out = Math.min(1, (1 - t) / 0.18);
        double slide = Math.min(in, out);
        int full = card.grand() ? 60 : 46;
        int bar = (int) Math.round(full * slide);
        boolean covers = HudFrame.hidesTelegraph(0, 0, w, bar) || HudFrame.hidesTelegraph(0, h - bar, w, bar);
        Composite old = g.getComposite();
        if (covers) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f)); // aviso por baixo: translúcida
        }
        g.setColor(new Color(6, 4, 10, 235));
        g.fillRect(0, 0, w, bar);
        g.fillRect(0, h - bar, w, bar);
        g.setColor(Palette.UI_BORDER_GOLD);
        int rule = (int) Math.round(w * 0.6 * Math.min(1, t / 0.35));
        g.fillRect((w - rule) / 2, bar - 2, rule, 1);
        g.fillRect((w - rule) / 2, h - bar + 1, rule, 1);
        double alpha = Math.max(0, Math.min(1, Math.min((t - 0.08) / 0.12, out))) * (covers ? 0.6 : 1);
        if (alpha > 0) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) alpha));
            int top = bar - full; // texto desliza junto com a faixa
            if (card.grand()) {
                g.setFont(VisualComfort.font(FONT_HINT));
                FontMetrics fm = g.getFontMetrics();
                shadow(g, "ANDAR " + floor, 24, top + 34, Palette.UI_TEXT_MUTED);
                g.setFont(VisualComfort.font(FONT_GRAND));
                centered(g, boss.getName(), w, top + 44, Palette.UI_TEXT_GOLD);
                g.setFont(VisualComfort.font(FONT_EPITHET));
                centered(g, card.epithet(), w, h - bar + 24, Palette.UI_TEXT);
                if (t > 0.22) {
                    g.setFont(VisualComfort.font(FONT_HINT));
                    centered(g, card.hint(), w, h - bar + 46, Palette.CORRUPTION_TEXT);
                }
            } else {
                g.setFont(VisualComfort.font(FONT_NAME));
                centered(g, boss.getName() + "  ·  " + card.epithet(), w, top + 31, Palette.UI_TEXT_GOLD);
                if (t > 0.22) {
                    g.setFont(VisualComfort.font(FONT_HINT));
                    centered(g, card.hint(), w, h - bar + 28, Palette.CORRUPTION_TEXT);
                }
            }
        }
        g.setComposite(old);
    }

    private static void shadow(Graphics2D g, String text, int x, int y, Color color) {
        g.setColor(new Color(0, 0, 0, 200));
        g.drawString(text, x + 1, y + 1);
        g.setColor(color);
        g.drawString(text, x, y);
    }

    private static void centered(Graphics2D g, String text, int w, int y, Color color) {
        FontMetrics fm = g.getFontMetrics();
        int x = (w - fm.stringWidth(text)) / 2;
        g.setColor(new Color(0, 0, 0, 200));
        g.drawString(text, x + 2, y + 2);
        g.setColor(color);
        g.drawString(text, x, y);
    }
}
