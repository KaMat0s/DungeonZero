package dungeonzero.ui;

import dungeonzero.ai.AISystem;
import dungeonzero.ai.behavior.BehaviorPattern;
import dungeonzero.ai.behavior.PlayerBehaviorProfile;
import dungeonzero.ai.control.AIController;
import dungeonzero.ai.decision.AIDecision;
import dungeonzero.ai.navigation.NavigationPath;
import dungeonzero.ai.perception.PerceptionSystem;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.utils.GameConfig;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Arc2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Diagnóstico da IA (F3; desligado por padrão). Painel com estado, estratégia, utilidade, papel e adaptação
 * de cada inimigo, perfil e padrão observados e o custo medido da IA por quadro. Com F4, desenha também
 * campo de visão, linha de visão, rotas e última posição conhecida.
 */
public class AIDebugOverlay {

    private static final Font FONT = new Font(Font.MONOSPACED, Font.PLAIN, 11);
    private static final Color BACKGROUND = new Color(0, 0, 0, 175);
    private static final Color TEXT = new Color(222, 214, 255);
    private static final Color FOV = new Color(255, 230, 120, 60);
    private static final Color SEEN = new Color(90, 255, 140, 170);
    private static final Color UNSEEN = new Color(255, 80, 80, 110);
    private static final Color PATH = new Color(120, 190, 255, 200);
    private static final Color LAST_KNOWN = new Color(255, 160, 60);
    private static final int MAX_ENEMY_LINES = 7;

    public void render(Graphics2D g, GameView view, boolean overlays) {
        AISystem ai = view.getAI();
        Room room = view.getCurrentRoom();
        if (ai == null || room == null) {
            return;
        }
        if (overlays) {
            drawOverlays(g, ai, room, view.getPlayer());
        }
        drawPanel(g, ai, room);
    }

    private static void drawOverlays(Graphics2D g, AISystem ai, Room room, Player player) {
        Stroke old = g.getStroke();
        for (Enemy enemy : room.getEnemies()) {
            AIController c = ai.getController(enemy);
            if (c == null || !enemy.isAlive()) {
                continue;
            }
            double ex = enemy.getCenterX();
            double ey = enemy.getCenterY();
            if (!c.isAware()) {
                double r = enemy.getDetectionRange();
                double facing = Math.toDegrees(Math.atan2(-enemy.getFacingY(), enemy.getFacingX()));
                double half = PerceptionSystem.UNAWARE_FIELD_OF_VIEW / 2;
                g.setColor(FOV);
                g.fill(new Arc2D.Double(ex - r, ey - r, r * 2, r * 2, facing - half, half * 2, Arc2D.PIE));
            }
            g.setStroke(new BasicStroke(1f));
            g.setColor(c.isVisible() ? SEEN : UNSEEN);
            g.drawLine((int) ex, (int) ey, (int) player.getCenterX(), (int) player.getCenterY());
            NavigationPath path = c.getPath();
            if (path != null && !path.getPoints().isEmpty()) {
                g.setColor(PATH);
                g.setStroke(new BasicStroke(2f));
                Point2D.Double prev = new Point2D.Double(ex, ey);
                List<Point2D.Double> points = path.getPoints();
                for (int i = path.getIndex(); i < points.size(); i++) {
                    Point2D.Double p = points.get(i);
                    g.drawLine((int) prev.x, (int) prev.y, (int) p.x, (int) p.y);
                    prev = p;
                }
            }
            if (c.getMemory().hasLastKnown() && !c.isVisible()) {
                int lx = (int) c.getMemory().getLastKnownX();
                int ly = (int) c.getMemory().getLastKnownY();
                g.setColor(LAST_KNOWN);
                g.setStroke(new BasicStroke(2f));
                g.drawLine(lx - 5, ly - 5, lx + 5, ly + 5);
                g.drawLine(lx - 5, ly + 5, lx + 5, ly - 5);
            }
            g.setFont(FONT);
            g.setColor(TEXT);
            g.drawString(c.getStrategy().getDisplayName(), (int) enemy.getX() - 8, (int) enemy.getY() - 40);
        }
        g.setStroke(old);
    }

    private static void drawPanel(Graphics2D g, AISystem ai, Room room) {
        List<String> lines = new ArrayList<>();
        lines.add(String.format(Locale.ROOT, "IA %.2f ms/quadro (média %.2f, máx %.2f)  A* %d  reservas %d/%d",
                ai.getLastFrameMillis(), ai.getAverageFrameMillis(), ai.getMaxFrameMillis(),
                ai.getNavigation().getSearchesThisFrame(), ai.getReservations().activeCount(),
                ai.getReservations().getLimit()));
        PlayerBehaviorProfile profile = ai.getTracker().profile();
        lines.add(String.format(Locale.ROOT, "andar %d  limite de adaptação %d%%  estilo %s (confiança %d%%)",
                ai.getFloor(), Math.round(ai.getConfig().adaptationCap(ai.getFloor()) * 100),
                profile.dominant().getDisplayName(), Math.round(profile.confidence() * 100)));
        lines.add(String.format(Locale.ROOT, "agr %.2f def %.2f eva %.2f cau %.2f  memória coletiva: %d combates",
                profile.aggression(), profile.defense(), profile.evasion(), profile.caution(),
                ai.getDungeonMemory().getCombatsObserved()));
        BehaviorPattern pattern = ai.getTracker().currentPattern();
        lines.add("padrão: " + (pattern == null ? "—" : pattern.describe()
                + String.format(Locale.ROOT, " (%.0f%%)", pattern.confidence() * 100)));
        int shown = 0;
        for (Enemy enemy : room.getEnemies()) {
            AIController c = ai.getController(enemy);
            if (c == null || !enemy.isAlive() || shown >= MAX_ENEMY_LINES) {
                continue;
            }
            AIDecision d = c.getLastDecision();
            lines.add(String.format(Locale.ROOT, "%-9s %-11s %-18s u=%5s %-10s adapt %2d%%%s",
                    shorten(enemy.getName(), 9), c.getState(), shorten(c.getStrategy().getDisplayName(), 18),
                    d == null ? "—" : String.format(Locale.ROOT, "%.2f", d.utility()),
                    shorten(c.getRole().getDisplayName(), 10), Math.round(c.getAppliedAdaptation() * 100),
                    d != null && d.adapted() ? " *" : ""));
            shown++;
        }
        int lineHeight = 13;
        int boxW = 520;
        int boxX = GameConfig.SCREEN_WIDTH - boxW - 8;
        int boxH = lines.size() * lineHeight + 8;
        int boxY = GameConfig.SCREEN_HEIGHT - 70 - boxH; // logo acima do painel geral do F3
        g.setColor(BACKGROUND);
        g.fillRect(boxX, boxY, boxW, boxH);
        g.setFont(FONT);
        g.setColor(TEXT);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(lines.get(i), boxX + 6, boxY + 14 + i * lineHeight);
        }
    }

    private static String shorten(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }
}
