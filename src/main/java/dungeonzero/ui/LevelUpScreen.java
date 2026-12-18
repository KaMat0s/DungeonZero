package dungeonzero.ui;

import dungeonzero.entities.Player;
import dungeonzero.items.Attribute;
import dungeonzero.systems.Upgrade;
import dungeonzero.utils.Balance;
import dungeonzero.utils.GameConfig;
import dungeonzero.utils.Palette;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Tela de evolução: três cartas de melhoria sobre a partida congelada. */
public class LevelUpScreen {

    private static final Font TITLE = new Font(Font.SERIF, Font.BOLD, 40);
    private static final Font SUB = new Font(Font.MONOSPACED, Font.PLAIN, 13);
    private static final Font NAME = new Font(Font.SERIF, Font.BOLD, 22);
    private static final Font BODY = new Font(Font.MONOSPACED, Font.PLAIN, 13);
    private static final Font SMALL = new Font(Font.MONOSPACED, Font.BOLD, 11);
    private static final Color OVERLAY = new Color(6, 3, 12, 190);
    private static final Color CARD = new Color(24, 16, 34, 240);
    private static final Color CARD_SELECTED = new Color(44, 28, 54, 250);
    private static final Stroke BORDER = new BasicStroke(2f);
    private static final Stroke BORDER_SELECTED = new BasicStroke(3f);

    public void render(Graphics2D g, LevelUpView view, Player player) {
        g.setColor(OVERLAY);
        g.fillRect(0, 0, GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT);
        double t = view.getOpenSeconds();
        g.setFont(TITLE);
        int glow = (int) (200 + 55 * Math.sin(t * 5));
        centered(g, "NÍVEL " + player.getProgress().getLevel() + "!", 130,
                new Color(150, 196, 255, Math.max(0, Math.min(255, glow))));
        g.setFont(SUB);
        int pending = player.getProgress().getPendingLevelUps();
        centered(g, pending > 1 ? "Escolha uma melhoria (" + pending + " níveis para escolher)" : "Escolha uma melhoria",
                160, Palette.UI_TEXT_MUTED);
        List<Upgrade> choices = view.getChoices();
        for (int i = 0; i < choices.size(); i++) {
            Rectangle r = LevelUpLayout.card(i, choices.size());
            double appear = Math.min(1, Math.max(0, (t - i * 0.06) / 0.2));
            int dy = (int) Math.round((1 - appear) * 30);
            drawCard(g, choices.get(i), new Rectangle(r.x, r.y + dy, r.width, r.height), i == view.getSelected(),
                    player);
        }
        g.setFont(SUB);
        int heal = (int) Math.round(Balance.get().number("levelup.heal") * 100);
        centered(g, "←/→ escolher · ENTER confirmar · mouse também · recupera " + heal + "% da vida", 470,
                Palette.UI_TEXT_MUTED);
    }

    private void drawCard(Graphics2D g, Upgrade u, Rectangle r, boolean selected, Player player) {
        Color rarity = HUDColors.of(u.rarity());
        g.setColor(selected ? CARD_SELECTED : CARD);
        g.fillRect(r.x, r.y, r.width, r.height);
        Stroke old = g.getStroke();
        g.setStroke(selected ? BORDER_SELECTED : BORDER);
        g.setColor(selected ? rarity.brighter() : rarity.darker());
        g.drawRect(r.x, r.y, r.width, r.height);
        g.setStroke(old);
        g.setColor(rarity);
        g.fillRect(r.x, r.y, r.width, 6);
        g.setFont(SMALL);
        HUD.shadowText(g, u.rarity().getDisplayName().toUpperCase(Locale.ROOT), r.x + 14, r.y + 26, rarity);
        g.setFont(NAME);
        HUD.shadowText(g, u.name(), r.x + 14, r.y + 56, Palette.UI_TEXT_GOLD);
        g.setFont(BODY);
        int y = r.y + 86;
        for (String line : wrap(g.getFontMetrics(), u.description(), r.width - 28)) {
            HUD.shadowText(g, line, r.x + 14, y, Palette.UI_TEXT);
            y += 18;
        }
        int taken = player.getProgress().stacks(u.id());
        g.setFont(SMALL);
        HUD.shadowText(g, u.attribute().getDisplayName(), r.x + 14, r.y + r.height - 44, Palette.UI_TEXT_MUTED);
        HUD.shadowText(g, "Atual: " + format(u.attribute(), player.getAttributes().value(u.attribute())),
                r.x + 14, r.y + r.height - 28, Palette.UI_TEXT);
        String stacks = taken + "/" + u.maxStacks();
        FontMetrics fm = g.getFontMetrics();
        HUD.shadowText(g, stacks, r.x + r.width - 14 - fm.stringWidth(stacks), r.y + r.height - 28,
                Palette.UI_TEXT_MUTED);
    }

    static String format(Attribute a, double value) {
        return switch (a) {
            case CRIT_CHANCE, STATUS_RESIST, BLOCK_EFFICIENCY -> Math.round(value * 100) + "%";
            case ATTACK_SPEED, CRIT_DAMAGE, RESONANCE_EFFICIENCY -> String.format(Locale.ROOT, "%.0f%%", value * 100);
            case DODGE_RECOVERY -> String.format(Locale.ROOT, "%.2f s", value);
            default -> String.valueOf(Math.round(value));
        };
    }

    private static List<String> wrap(FontMetrics fm, String text, int width) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (fm.stringWidth(candidate) > width && line.length() > 0) {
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

    private static void centered(Graphics2D g, String text, int y, Color color) {
        FontMetrics fm = g.getFontMetrics();
        HUD.shadowText(g, text, (GameConfig.SCREEN_WIDTH - fm.stringWidth(text)) / 2, y, color);
    }
}
