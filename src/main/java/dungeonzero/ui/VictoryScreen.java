package dungeonzero.ui;

import dungeonzero.combat.CombatStatistics;
import dungeonzero.combat.ResonanceCombination;
import dungeonzero.utils.GameConfig;
import dungeonzero.utils.Palette;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;

/**
 * Tela de vitória (Axioma derrotado no 30º andar): modo da expedição, vitória limpa ou com retomadas de checkpoint,
 * resumo da partida, Ressonância e o relatório de aprendizado da IA.
 */
public class VictoryScreen {

    private static final Font TITLE = new Font(Font.SERIF, Font.BOLD, 58);
    private static final Font SUBTITLE = new Font(Font.SERIF, Font.ITALIC, 18);
    private static final Font HEADER = new Font(Font.MONOSPACED, Font.BOLD, 14);
    private static final Font STATS = new Font(Font.MONOSPACED, Font.BOLD, 13);
    private static final Font HINT = new Font(Font.MONOSPACED, Font.BOLD, 16);
    private static final Color OVERLAY = new Color(6, 4, 14, 215);

    public void render(Graphics2D g, GameView view) {
        g.setColor(OVERLAY);
        ScreenBounds.fill(g);
        g.setFont(TITLE);
        centered(g, "VITÓRIA", 96, Palette.UI_TEXT_GOLD);
        g.setFont(SUBTITLE);
        centered(g, "Axioma silenciou. A Fundição das Frequências se cala.", 128, Palette.AI_EYE);
        int deaths = view.getExpeditionDeaths();
        String kind = view.getExpeditionModeName() + " · " + (deaths == 0 ? "vitória limpa (sem retomadas)"
                : "vitória com " + deaths + (deaths == 1 ? " retomada" : " retomadas") + " de checkpoint");
        g.setFont(HEADER);
        centered(g, kind, 146, deaths == 0 ? Palette.UI_TEXT_GOLD : Palette.UI_TEXT_MUTED);

        CombatStatistics stats = view.getStatistics();
        int lx = 60;
        int top = 160;
        HUD.drawPanel(g, lx, top, 360, 210);
        g.setFont(HEADER);
        HUD.shadowText(g, "PARTIDA", lx + 20, top + 28, Palette.UI_TEXT_GOLD);
        g.setFont(STATS);
        row(g, lx + 20, top + 58, "Andares concluídos", String.valueOf(view.getFloorNumber()));
        row(g, lx + 20, top + 82, "Inimigos derrotados", String.valueOf(stats.getEnemiesDefeated()));
        row(g, lx + 20, top + 106, "Tempo total", HUD.formatTime(view.getPlayTimeSeconds()));
        row(g, lx + 20, top + 130, "Ouro", String.valueOf(view.getPlayer().getGold()));
        row(g, lx + 20, top + 154, "Esquivas perfeitas", String.valueOf(stats.getPerfectDodges()));
        ResonanceCombination most = stats.getMostUsedCombination();
        row(g, lx + 20, top + 178, "Habilidade favorita", most == null ? "—" : most.getDisplayName());

        if (view.isCommerceReportVisible()) {
            CommerceReportPanel.render(g, view, 450, top, 450, 380);
        } else {
            AIReportPanel.render(g, view, 450, top, 450, 380);
        }

        g.setFont(HINT);
        double pulse = 0.6 + 0.4 * Math.sin(System.nanoTime() / 2.5e8);
        centered(g, "[ENTER]  Nova partida   ·   [I] Comércio / IA   ·   [ESC] Menu", 600, HUDColors.withAlpha(Palette.UI_TEXT_GOLD, (int) (255 * pulse)));
    }

    private static void row(Graphics2D g, int x, int y, String label, String value) {
        HUD.shadowText(g, label, x, y, Palette.UI_TEXT_MUTED);
        HUD.shadowText(g, value, x + 200, y, Palette.UI_TEXT);
    }

    private static void centered(Graphics2D g, String text, int y, Color color) {
        FontMetrics fm = g.getFontMetrics();
        HUD.shadowText(g, text, (GameConfig.SCREEN_WIDTH - fm.stringWidth(text)) / 2, y, color);
    }
}
