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
 * Tela de derrota sobre o mundo congelado (1.3): andar, bioma, causa, tentativas e checkpoint, com "Retentar andar"
 * como opção principal; estatísticas da tentativa, da Ressonância e o que a masmorra aprendeu sobre o jogador.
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
        g.setColor(OVERLAY);
        ScreenBounds.fill(g);
        g.setFont(TITLE);
        centered(g, "GAME OVER", 100, TITLE_COLOR);
        if (!view.isCommerceReportVisible() && !view.isGameOverDetail()) {
            renderSummary(g, view);
            return;
        }
        CombatStatistics stats = view.getStatistics();
        int lx = 60;
        int top = 150;
        HUD.drawPanel(g, lx, top, 360, 190);
        g.setFont(HEADER);
        HUD.shadowText(g, "TENTATIVA", lx + 20, top + 28, Palette.UI_TEXT_GOLD);
        g.setFont(STATS);
        row(g, lx + 20, top + 60, "Andar alcançado", String.valueOf(view.getFloorNumber()));
        row(g, lx + 20, top + 88, "Inimigos derrotados", String.valueOf(stats.getEnemiesDefeated()));
        row(g, lx + 20, top + 116, "Tempo de jogo", HUD.formatTime(view.getPlayTimeSeconds()));
        row(g, lx + 20, top + 144, "Ouro", String.valueOf(view.getPlayer().getGold()));
        g.setFont(HINT);
        if (view.isCommerceReportVisible()) {
            CommerceReportPanel.render(g, view, lx, top, 840, 400);
            centered(g, "[I] Relatório da IA · [ESC] Voltar", 612, Palette.UI_TEXT_GOLD);
            return;
        }
        AIReportPanel.render(g, view, lx, top + 205, 360, 245);
        int rx = 450;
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
        centered(g, "[I] Comércio · [ESC] Voltar", 612, Palette.UI_TEXT_GOLD);
    }

    /**
     * Resumo da derrota: andar, bioma, causa, tentativas e checkpoint; opções com "Retentar andar" em destaque.
     */
    private void renderSummary(Graphics2D g, GameView view) {
        int pw = 680;
        int px = (GameConfig.SCREEN_WIDTH - pw) / 2;
        int top = 128;
        int floor = view.getFloorNumber();
        String[] checkpoint = view.getCheckpointLines();
        HUD.drawPanel(g, px, top, pw, 178);
        g.setFont(HEADER);
        HUD.shadowText(g, "ANDAR " + floor + " · " + biomeName(floor).toUpperCase(), px + 24, top + 28,
                Palette.UI_TEXT_GOLD);
        g.setFont(STATS);
        String cause = view.getLastDeathCause();
        row(g, px + 24, top + 58, "Derrotado por", cause == null ? "não identificado" : cause);
        row(g, px + 24, top + 82, "Região", GameConfig.floorName(floor));
        if (checkpoint != null) {
            int failed = Math.max(1, view.getFloorAttempt() - 1);
            row(g, px + 24, top + 106, "Derrotas neste andar", failed + "  (próxima tentativa: "
                    + view.getFloorAttempt() + ")");
            row(g, px + 24, top + 130, "Derrotas na expedição", String.valueOf(view.getExpeditionDeaths()));
        } else {
            row(g, px + 24, top + 106, "Inimigos derrotados", String.valueOf(view.getStatistics().getEnemiesDefeated()));
            row(g, px + 24, top + 130, "Tempo de jogo", HUD.formatTime(view.getPlayTimeSeconds()));
        }
        row(g, px + 24, top + 154, "Ouro", String.valueOf(view.getPlayer().getGold()));

        int cy = top + 190;
        HUD.drawPanel(g, px, cy, pw, 112);
        g.setFont(HEADER);
        g.setFont(SMALL);
        int y = cy + 26;
        if (checkpoint != null) {
            g.setFont(HEADER);
            HUD.shadowText(g, view.getExpeditionModeName().toUpperCase() + " · CHECKPOINT DISPONÍVEL", px + 24, y,
                    Palette.UI_TEXT_GOLD);
            g.setFont(SMALL);
            y += 24;
            for (String text : checkpoint) {
                for (String part : wrap(g, text, pw - 48)) {
                    HUD.shadowText(g, part, px + 24, y, Palette.UI_TEXT);
                    y += 18;
                }
            }
        } else {
            g.setFont(HEADER);
            HUD.shadowText(g, view.getExpeditionModeName().toUpperCase() + " · SEM CHECKPOINT", px + 24, y,
                    Palette.UI_TEXT_GOLD);
            g.setFont(SMALL);
            HUD.shadowText(g, "Morte permanente: a expedição termina aqui.", px + 24, y + 26, Palette.UI_TEXT);
            HUD.shadowText(g, "Desbloqueios permanentes conquistados continuam valendo.", px + 24, y + 46,
                    Palette.UI_TEXT_MUTED);
        }

        java.util.List<String> options = view.getGameOverOptionLabels();
        int selected = view.getGameOverSelection();
        Font optionFont = new Font(Font.MONOSPACED, Font.BOLD, 12);
        g.setFont(optionFont);
        int bw = 150;
        for (String label : options) {
            bw = Math.max(bw, g.getFontMetrics().stringWidth(label) + 28);
        }
        int gap = 10;
        int total = options.size() * bw + (options.size() - 1) * gap;
        int bx = (GameConfig.SCREEN_WIDTH - total) / 2;
        int by = cy + 128;
        for (int i = 0; i < options.size(); i++) {
            int x = bx + i * (bw + gap);
            boolean sel = i == selected;
            g.setColor(sel ? new Color(70, 22, 28, 235) : new Color(18, 12, 20, 220));
            g.fillRoundRect(x, by, bw, 40, 8, 8);
            g.setColor(sel ? Palette.UI_TEXT_GOLD : new Color(90, 80, 96));
            g.setStroke(new java.awt.BasicStroke(sel ? 2f : 1f));
            g.drawRoundRect(x, by, bw, 40, 8, 8);
            String label = options.get(i);
            g.setFont(optionFont);
            FontMetrics fm = g.getFontMetrics();
            HUD.shadowText(g, label, x + (bw - fm.stringWidth(label)) / 2, by + 25,
                    sel ? Palette.UI_TEXT_GOLD : Palette.UI_TEXT);
        }
        g.setStroke(new java.awt.BasicStroke(1f));

        if (view.isConfirmingNewCampaign()) {
            int cw = 560;
            int cx = (GameConfig.SCREEN_WIDTH - cw) / 2;
            int ch = 120;
            int cyy = 250;
            HUD.drawPanel(g, cx, cyy, cw, ch);
            g.setFont(HEADER);
            HUD.shadowText(g, "COMEÇAR UMA NOVA CAMPANHA?", cx + 24, cyy + 32, Palette.UI_TEXT_GOLD);
            g.setFont(SMALL);
            HUD.shadowText(g, "A expedição atual e o checkpoint do andar " + floor + " serão abandonados.", cx + 24,
                    cyy + 60, Palette.UI_TEXT);
            HUD.shadowText(g, "[ENTER] Confirmar · [ESC] Cancelar", cx + 24, cyy + 90, Palette.UI_TEXT_GOLD);
            return;
        }
        g.setFont(HINT);
        double pulse = 0.6 + 0.4 * Math.sin(System.nanoTime() / 2.5e8);
        centered(g, "↑↓ escolher · ENTER confirmar · ESC menu (o progresso fica salvo)", 612,
                HUDColors.withAlpha(Palette.UI_TEXT_GOLD, (int) (255 * pulse)));
    }

    private static String biomeName(int floor) {
        try {
            return dungeonzero.dungeon.Biome.of(floor).getDisplayName();
        } catch (IllegalArgumentException e) {
            return "";
        }
    }

    private static java.util.List<String> wrap(Graphics2D g, String text, int width) {
        java.util.List<String> out = new java.util.ArrayList<>();
        FontMetrics fm = g.getFontMetrics();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (fm.stringWidth(candidate) > width && line.length() > 0) {
                out.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (line.length() > 0) {
            out.add(line.toString());
        }
        return out;
    }

    private static void row(Graphics2D g, int x, int y, String label, String value) {
        HUD.shadowText(g, label, x, y, Palette.UI_TEXT_MUTED);
        HUD.shadowText(g, value, x + 230, y, Palette.UI_TEXT);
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
