package dungeonzero.ui;

import dungeonzero.combat.CombatStatistics;
import dungeonzero.combat.ResonanceCombination;
import dungeonzero.combat.ResonanceType;
import dungeonzero.utils.GameConfig;
import dungeonzero.utils.Palette;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;

/**
 * Tela de derrota sobre o mundo congelado: estatísticas da partida, da Ressonância e o que a masmorra
 * aprendeu sobre o jogador; nova partida com Enter.
 */
public class GameOverScreen {

    private static final Font TITLE = new Font(Font.SERIF, Font.BOLD, 60);
    private static final Font HEADER = new Font(Font.MONOSPACED, Font.BOLD, 14);
    private static final Font STATS = new Font(Font.MONOSPACED, Font.BOLD, 14);
    private static final Font SMALL = new Font(Font.MONOSPACED, Font.PLAIN, 12);
    private static final Font HINT = new Font(Font.MONOSPACED, Font.BOLD, 16);
    private static final Color OVERLAY = new Color(8, 2, 6, 210);
    private static final Color TITLE_COLOR = new Color(196, 36, 48);

    public void render(Graphics2D g, GameView view) {
        int w = GameConfig.SCREEN_WIDTH;
        g.setColor(OVERLAY);
        g.fillRect(0, 0, w, GameConfig.SCREEN_HEIGHT);
        g.setFont(TITLE);
        centered(g, "GAME OVER", 110, TITLE_COLOR);

        CombatStatistics stats = view.getStatistics();
        int lx = 60;
        int top = 150;
        HUD.drawPanel(g, lx, top, 360, 190);
        g.setFont(HEADER);
        HUD.shadowText(g, "PARTIDA", lx + 20, top + 28, Palette.UI_TEXT_GOLD);
        g.setFont(STATS);
        int floor = view.getFloorNumber();
        row(g, lx + 20, top + 60, "Andar alcançado", floor + " (" + GameConfig.floorName(floor) + ")");
        row(g, lx + 20, top + 88, "Inimigos derrotados", String.valueOf(stats.getEnemiesDefeated()));
        row(g, lx + 20, top + 116, "Tempo de sobrevivência", HUD.formatTime(view.getPlayTimeSeconds()));
        row(g, lx + 20, top + 144, "Ouro", String.valueOf(view.getPlayer().getGold()));

        int rx = 450;
        if (view.isCommerceReportVisible()) {
            CommerceReportPanel.render(g, view, lx, top, 840, 400);
            g.setFont(HINT);
            centered(g, "[ENTER]  Tentar novamente   ·   [ESC] Menu", 612, Palette.UI_TEXT_GOLD);
            return;
        }
        AIReportPanel.render(g, view, lx, top + 205, 360, 245);

        HUD.drawPanel(g, rx, top, 450, 340);
        g.setFont(HEADER);
        HUD.shadowText(g, "RESSONÂNCIA", rx + 20, top + 28, Palette.UI_TEXT_GOLD);
        g.setFont(SMALL);
        int y = top + 54;
        y = line(g, rx, y, "Ataques válidos", stats.getValidAttacks());
        y = line(g, rx, y, "Esquivas perfeitas", stats.getPerfectDodges());
        y = line(g, rx, y, "Ataques bloqueados", stats.getBlockedAttacks());
        for (ResonanceType type : ResonanceType.values()) {
            y = line(g, rx, y, type.getDisplayName() + " gerada", stats.getGenerated(type), HUDColors.of(type));
        }
        y = line(g, rx, y, "Combinações realizadas", stats.getCombinations());
        for (ResonanceCombination c : ResonanceCombination.values()) {
            y = line(g, rx, y, "Usos: " + c.getDisplayName(), stats.getAbilityUses(c));
        }
        y = line(g, rx, y, "Derrotados por habilidades", stats.getSpecialKills());
        y = line(g, rx, y, "Dano de habilidades", stats.getSpecialDamage());
        ResonanceCombination most = stats.getMostUsedCombination();
        HUD.shadowText(g, "Mais utilizada", rx + 20, y, Palette.UI_TEXT_MUTED);
        HUD.shadowText(g, most == null ? "—" : most.getDisplayName(), rx + 270, y, Palette.RES_COMBO);

        g.setFont(HINT);
        double pulse = 0.6 + 0.4 * Math.sin(System.nanoTime() / 2.5e8);
        centered(g, "[ENTER]  Tentar novamente   ·   [I] Comércio   ·   [ESC] Menu", 612,
                HUDColors.withAlpha(Palette.UI_TEXT_GOLD, (int) (255 * pulse)));
    }

    private static void row(Graphics2D g, int x, int y, String label, String value) {
        HUD.shadowText(g, label, x, y, Palette.UI_TEXT_MUTED);
        HUD.shadowText(g, value, x + 210, y, Palette.UI_TEXT);
    }

    private static int line(Graphics2D g, int panelX, int y, String label, int value) {
        return line(g, panelX, y, label, value, Palette.UI_TEXT_MUTED);
    }

    private static int line(Graphics2D g, int panelX, int y, String label, int value, Color labelColor) {
        HUD.shadowText(g, label, panelX + 20, y, labelColor);
        HUD.shadowText(g, String.valueOf(value), panelX + 270, y, Palette.UI_TEXT);
        return y + 20;
    }

    private static void centered(Graphics2D g, String text, int y, Color color) {
        FontMetrics fm = g.getFontMetrics();
        HUD.shadowText(g, text, (GameConfig.SCREEN_WIDTH - fm.stringWidth(text)) / 2, y, color);
    }
}
