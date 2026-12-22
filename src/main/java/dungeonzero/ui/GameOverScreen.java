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
        ScreenBounds.fill(g);
        g.setFont(TITLE);
        centered(g, "GAME OVER", 110, TITLE_COLOR);

        CombatStatistics stats = view.getStatistics();
        boolean summary = !view.isCommerceReportVisible() && !view.isGameOverDetail();
        // No resumo, o painel da partida fica centralizado acima do checkpoint (sem sobrepor); no detalhe, à esquerda.
        int lx = summary ? (GameConfig.SCREEN_WIDTH - 640) / 2 : 60;
        int top = 150;
        int panelW = summary ? 640 : 360;
        HUD.drawPanel(g, lx, top, panelW, summary ? 172 : 190);
        g.setFont(HEADER);
        HUD.shadowText(g, "PARTIDA", lx + 20, top + 28, Palette.UI_TEXT_GOLD);
        g.setFont(STATS);
        int floor = view.getFloorNumber();
        String reached = summary ? floor + " (" + GameConfig.floorName(floor) + ")" : String.valueOf(floor);
        row(g, lx + 20, top + 60, "Andar alcançado", reached);
        row(g, lx + 20, top + 88, "Inimigos derrotados", String.valueOf(stats.getEnemiesDefeated()));
        row(g, lx + 20, top + 116, "Tempo de sobrevivência", HUD.formatTime(view.getPlayTimeSeconds()));
        row(g, lx + 20, top + 144, "Ouro", String.valueOf(view.getPlayer().getGold()));

        int rx = 450;
        String[] checkpoint = view.getCheckpointLines();
        if (!view.isCommerceReportVisible() && !view.isGameOverDetail()) {
            renderSummary(g, view, checkpoint);
            return;
        }
        if (view.isCommerceReportVisible()) {
            CommerceReportPanel.render(g, view, lx, top, 840, 400);
            g.setFont(HINT);
            centered(g, footer(checkpoint), 612, Palette.UI_TEXT_GOLD);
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
        centered(g, footer(checkpoint), 612, HUDColors.withAlpha(Palette.UI_TEXT_GOLD, (int) (255 * pulse)));
    }

    private static String footer(String[] checkpoint) {
        return checkpoint != null ? "[ENTER] Retomar checkpoint · [N] Nova expedição · [S] Estatísticas · [ESC] Menu"
                : "[ENTER] Nova expedição · [S] Estatísticas · [ESC] Menu";
    }

    /** Resumo da derrota: retomada do checkpoint em destaque e números principais da tentativa. */
    private void renderSummary(Graphics2D g, GameView view, String[] checkpoint) {
        int pw = 640;
        int px = (GameConfig.SCREEN_WIDTH - pw) / 2;
        int top = 340;
        HUD.drawPanel(g, px, top, pw, 190);
        g.setFont(HEADER);
        if (checkpoint != null) {
            HUD.shadowText(g, "RETOMAR DO CHECKPOINT", px + 24, top + 30, Palette.UI_TEXT_GOLD);
            g.setFont(SMALL);
            int y = top + 58;
            for (String line : checkpoint) {
                HUD.shadowText(g, line, px + 24, y, Palette.UI_TEXT);
                y += 22;
            }
            HUD.shadowText(g, view.getExpeditionModeName() + " · derrotas nesta expedição: "
                    + (view.getExpeditionDeaths() + 1), px + 24, y + 10, Palette.UI_TEXT_MUTED);
        } else {
            HUD.shadowText(g, view.getExpeditionModeName().toUpperCase(), px + 24, top + 30, Palette.UI_TEXT_GOLD);
            g.setFont(SMALL);
            HUD.shadowText(g, "Morte permanente: a expedição termina aqui.", px + 24, top + 58, Palette.UI_TEXT);
            HUD.shadowText(g, "Desbloqueios permanentes conquistados continuam valendo.", px + 24, top + 80,
                    Palette.UI_TEXT_MUTED);
        }
        g.setFont(HINT);
        double pulse = 0.6 + 0.4 * Math.sin(System.nanoTime() / 2.5e8);
        centered(g, footer(checkpoint), 612, HUDColors.withAlpha(Palette.UI_TEXT_GOLD, (int) (255 * pulse)));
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
