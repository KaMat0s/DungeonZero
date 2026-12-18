package dungeonzero.ui;

import dungeonzero.ai.AISystem;
import dungeonzero.ai.control.AIController;
import dungeonzero.ai.enemies.BossBehavior;
import dungeonzero.ai.enemies.CrawlerAI;
import dungeonzero.ai.enemies.DungeonKeeperAI;
import dungeonzero.ai.enemies.VoidCasterAI;
import dungeonzero.entities.DungeonKeeper;
import dungeonzero.entities.caverns.CrystalCrawler;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Projectile;
import dungeonzero.utils.AssetManager;
import dungeonzero.utils.Palette;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;

/**
 * Retorno visual discreto da IA: avisos de ataques especiais (área, golpe pesado, investida, rajada),
 * ícones de estado (investigando, observando, em guarda) e projéteis arcanos do Guardião.
 * Não decide nada; apenas mostra o que os controladores já estão fazendo.
 */
public final class AIIndicatorRenderer {

    private static final Color HEAVY = new Color(236, 96, 72);
    private static final float[] DASH = {6f, 5f};

    private final AssetManager assets;

    public AIIndicatorRenderer(AssetManager assets) {
        this.assets = assets;
    }

    /** Avisos no chão, desenhados antes das entidades. */
    public void drawTelegraphs(Graphics2D g, Iterable<Enemy> enemies, AISystem ai) {
        Stroke oldStroke = g.getStroke();
        Composite oldComposite = g.getComposite();
        for (Enemy enemy : enemies) {
            if (!enemy.isAlive()) {
                continue;
            }
            if (enemy.isWindingUp() && enemy.getWindupKind() == Enemy.StrikeKind.SLAM) {
                drawSlam(g, enemy);
            } else if (enemy.isWindingUp() && enemy.getWindupKind() == Enemy.StrikeKind.HEAVY) {
                drawHeavy(g, enemy);
            }
            AIController controller = ai == null ? null : ai.getController(enemy);
            if (controller != null && controller.getBehavior() instanceof DungeonKeeperAI keeper) {
                if (keeper.isTelegraphingCharge()) {
                    drawChargeLine(g, enemy, keeper);
                } else if (keeper.isCastingBolts()) {
                    drawCastGlow(g, enemy, keeper.getTelegraphProgress());
                }
            } else if (controller != null && controller.getBehavior() instanceof BossBehavior boss) {
                if (boss.isTelegraphingCharge()) {
                    drawDashLine(g, enemy, boss.getChargeDirX(), boss.getChargeDirY(), boss.getChargeLength());
                } else if (boss.isCasting()) {
                    drawCastGlow(g, enemy, 0.7);
                }
            } else if (controller != null && controller.getBehavior() instanceof CrawlerAI crawler
                    && crawler.isTelegraphing()) {
                drawDashLine(g, enemy, crawler.getDirX(), crawler.getDirY(),
                        CrystalCrawler.DASH_SPEED * CrystalCrawler.DASH_SECONDS);
            } else if (controller != null && controller.getBehavior() instanceof VoidCasterAI caster
                    && caster.isCasting()) {
                drawCastGlow(g, enemy, 0.6);
            }
        }
        g.setStroke(oldStroke);
        g.setComposite(oldComposite);
    }

    /** Linha da investida de uma criatura menor (direção travada no aviso). */
    private static void drawDashLine(Graphics2D g, Enemy enemy, double dx, double dy, double length) {
        double x0 = enemy.getCenterX();
        double y0 = enemy.getCenterY();
        g.setComposite(AlphaComposite.SrcOver.derive(0.45f));
        g.setColor(Palette.AI_VIOLET);
        g.setStroke(new BasicStroke(Math.max(6, enemy.getHeight()), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine((int) x0, (int) y0, (int) (x0 + dx * length), (int) (y0 + dy * length));
    }

    private static void drawSlam(Graphics2D g, Enemy enemy) {
        double r = enemy.getSlamRadius();
        double p = enemy.getWindupProgress();
        Ellipse2D.Double outer = new Ellipse2D.Double(enemy.getCenterX() - r, enemy.getCenterY() - r * 0.75,
                r * 2, r * 1.5);
        Ellipse2D.Double inner = new Ellipse2D.Double(enemy.getCenterX() - r * p, enemy.getCenterY() - r * 0.75 * p,
                r * 2 * p, r * 1.5 * p);
        g.setComposite(AlphaComposite.SrcOver.derive(0.22f));
        g.setColor(Palette.AI_VIOLET);
        g.fill(inner);
        g.setComposite(AlphaComposite.SrcOver.derive(0.85f));
        g.setStroke(new BasicStroke(2f));
        g.draw(outer);
    }

    private static void drawHeavy(Graphics2D g, Enemy enemy) {
        Shape area = enemy.getStrikeArea();
        g.setComposite(AlphaComposite.SrcOver.derive(0.18f + 0.25f * (float) enemy.getWindupProgress()));
        g.setColor(HEAVY);
        g.fill(area);
        g.setComposite(AlphaComposite.SrcOver.derive(0.7f));
        g.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, DASH, 0f));
        g.draw(area);
    }

    private static void drawChargeLine(Graphics2D g, Enemy enemy, DungeonKeeperAI keeper) {
        double length = DungeonKeeperAI.chargeLength();
        double x0 = enemy.getCenterX();
        double y0 = enemy.getCenterY();
        double x1 = x0 + keeper.getChargeDirX() * length;
        double y1 = y0 + keeper.getChargeDirY() * length;
        float p = (float) keeper.getTelegraphProgress();
        g.setComposite(AlphaComposite.SrcOver.derive(0.25f + 0.35f * p));
        g.setColor(Palette.AI_VIOLET);
        g.setStroke(new BasicStroke(enemy.getWidth(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine((int) x0, (int) y0, (int) x1, (int) y1);
        g.setComposite(AlphaComposite.SrcOver.derive(0.9f));
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 1f, DASH, 0f));
        g.setColor(Palette.AI_EYE);
        g.drawLine((int) x0, (int) y0, (int) x1, (int) y1);
    }

    private static void drawCastGlow(Graphics2D g, Enemy enemy, double progress) {
        double r = 14 + 10 * progress;
        g.setComposite(AlphaComposite.SrcOver.derive((float) (0.25 + 0.4 * progress)));
        g.setColor(Palette.AI_VIOLET);
        g.fill(new Ellipse2D.Double(enemy.getCenterX() - r, enemy.getCenterY() - 14 - r, r * 2, r * 2));
    }

    /** Ícones acima do inimigo e o arco da guarda, desenhados depois das entidades. */
    public void drawIndicators(Graphics2D g, Iterable<Enemy> enemies, AISystem ai, double time) {
        if (ai == null) {
            return;
        }
        Stroke oldStroke = g.getStroke();
        Composite oldComposite = g.getComposite();
        for (Enemy enemy : enemies) {
            AIController c = ai.getController(enemy);
            if (c == null || !enemy.isAlive()) {
                continue;
            }
            if (enemy.isGuarding()) {
                drawGuardArc(g, enemy, time);
            }
            String icon = switch (c.getIndicator()) {
                case INVESTIGATING -> "icon_question";
                case OBSERVING -> "icon_eye";
                case GUARDING -> "icon_guard";
                default -> null;
            };
            if (icon != null && !enemy.isWindingUp()) {
                BufferedImage image = assets.get(icon);
                double bob = Math.sin(time * 5 + enemy.getCenterX()) * 1.5;
                g.setComposite(AlphaComposite.SrcOver.derive(0.9f));
                g.drawImage(image, (int) Math.round(enemy.getCenterX() - image.getWidth() / 2.0),
                        (int) Math.round(enemy.getY() - 34 - image.getHeight() / 2.0 + bob), null);
            }
        }
        g.setStroke(oldStroke);
        g.setComposite(oldComposite);
    }

    private static void drawGuardArc(Graphics2D g, Enemy enemy, double time) {
        double angle = Math.toDegrees(Math.atan2(-enemy.getGuardDirY(), enemy.getGuardDirX()));
        double r = Math.max(enemy.getWidth(), enemy.getHeight()) * 0.5 + 9;
        Arc2D.Double arc = new Arc2D.Double(enemy.getCenterX() - r, enemy.getCenterY() - 6 - r, r * 2, r * 2,
                angle - 60, 120, Arc2D.OPEN);
        g.setComposite(AlphaComposite.SrcOver.derive((float) (0.65 + 0.2 * Math.sin(time * 10))));
        g.setColor(Palette.UI_TEXT);
        g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(arc);
    }

    /** Projétil arcano do Guardião: orbe violeta com rastro (as flechas seguem com o sprite normal). */
    public static boolean isArcane(Projectile projectile) {
        return projectile.getOwner() instanceof DungeonKeeper && !projectile.isCrystal();
    }

    public void drawArcaneBolt(Graphics2D g, Projectile projectile) {
        Composite old = g.getComposite();
        double cx = projectile.getCenterX();
        double cy = projectile.getCenterY();
        double angle = projectile.getAngle();
        for (int i = 3; i >= 1; i--) {
            double tx = cx - Math.cos(angle) * i * 5;
            double ty = cy - Math.sin(angle) * i * 5;
            g.setComposite(AlphaComposite.SrcOver.derive(0.18f * (4 - i)));
            g.setColor(Palette.AI_VIOLET);
            g.fill(new Ellipse2D.Double(tx - 3, ty - 3, 6, 6));
        }
        g.setComposite(old);
        g.setColor(Palette.AI_VIOLET);
        g.fill(new Ellipse2D.Double(cx - 5, cy - 5, 10, 10));
        g.setColor(Palette.AI_EYE);
        g.fill(new Ellipse2D.Double(cx - 2.5, cy - 2.5, 5, 5));
    }
}
