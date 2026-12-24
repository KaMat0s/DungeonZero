package dungeonzero.ui;

import dungeonzero.systems.AreaEffectSystem;
import dungeonzero.systems.EffectSystem;
import dungeonzero.systems.ParticleSystem;
import dungeonzero.utils.AssetManager;
import dungeonzero.utils.Palette;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * Desenha os efeitos visuais em camadas:
 * <ul>
 *   <li>chão (iluminado pela cena): Véu Glacial, rachaduras e imagens residuais da esquiva;</li>
 *   <li>emissivos (após a iluminação): ondas de choque, feixe da Ruptura, clarões e partículas;</li>
 *   <li>textos flutuantes.</li>
 * </ul>
 */
public class EffectRenderer {

    private static final Font DAMAGE_FONT = new Font(Font.MONOSPACED, Font.BOLD, 15);
    private static final Font LABEL_FONT = new Font(Font.MONOSPACED, Font.BOLD, 12);
    private static final int RUNES_PER_RING = 8;

    private final AssetManager assets;

    public EffectRenderer(AssetManager assets) {
        this.assets = assets;
    }

    // ---------- Camada do chão ----------

    public void renderGround(Graphics2D g, GameView view, double time) {
        for (AreaEffectSystem.AreaEffect area : view.getAreaEffects().getAreas()) {
            drawVeil(g, area, time);
        }
        for (EffectSystem.VisualEffect v : view.getEffects().getVisuals()) {
            if (v.getKind() == EffectSystem.VisualKind.CRACKS) {
                drawCracks(g, v);
            } else if (v.getKind() == EffectSystem.VisualKind.AFTERIMAGE) {
                drawAfterimage(g, v);
            } else if (v.getKind() == EffectSystem.VisualKind.CORPSE) {
                drawCorpse(g, v);
            }
        }
    }

    private void drawVeil(Graphics2D g, AreaEffectSystem.AreaEffect area, double time) {
        double r = area.getRadius();
        // Some suavemente no último quarto da duração.
        float fade = (float) Math.min(1, (1 - area.getProgress()) * 4);
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, fade));
        g.setColor(Palette.VEIL_FILL);
        g.fill(new Ellipse2D.Double(area.getX() - r, area.getY() - r * 0.75, r * 2, r * 1.5));
        Stroke oldStroke = g.getStroke();
        g.setStroke(new BasicStroke(2f));
        g.setColor(Palette.VEIL_RING);
        g.draw(new Ellipse2D.Double(area.getX() - r, area.getY() - r * 0.75, r * 2, r * 1.5));
        g.setColor(new Color(160, 200, 255, 90));
        g.draw(new Ellipse2D.Double(area.getX() - r * 0.7, area.getY() - r * 0.52, r * 1.4, r * 1.05));
        g.setStroke(oldStroke);
        BufferedImage rune = assets.get("rune");
        for (int i = 0; i < RUNES_PER_RING; i++) {
            double angle = time * 0.9 + i * Math.PI * 2 / RUNES_PER_RING;
            int rx = (int) Math.round(area.getX() + Math.cos(angle) * r * 0.85 - rune.getWidth() / 2.0);
            int ry = (int) Math.round(area.getY() + Math.sin(angle) * r * 0.64 - rune.getHeight() / 2.0);
            g.drawImage(rune, rx, ry, null);
        }
        g.setComposite(old);
    }

    private void drawCracks(Graphics2D g, EffectSystem.VisualEffect v) {
        Random rnd = new Random(v.getSeed());
        int alpha = (int) Math.round(200 * (1 - v.getProgress()));
        g.setColor(new Color(14, 8, 18, alpha));
        int cracks = 7;
        for (int i = 0; i < cracks; i++) {
            double angle = i * Math.PI * 2 / cracks + rnd.nextDouble() * 0.5;
            double x = v.getX();
            double y = v.getY();
            int segments = 4 + rnd.nextInt(3);
            double length = v.getRadius() / segments;
            for (int s = 0; s < segments; s++) {
                angle += (rnd.nextDouble() - 0.5) * 0.8;
                double nx = x + Math.cos(angle) * length;
                double ny = y + Math.sin(angle) * length * 0.75;
                drawPixelLine(g, x, y, nx, ny);
                x = nx;
                y = ny;
            }
        }
    }

    /** Linha "pixelada": quadrados de 2 px ao longo do segmento. */
    private static void drawPixelLine(Graphics2D g, double x0, double y0, double x1, double y1) {
        double length = Math.hypot(x1 - x0, y1 - y0);
        int steps = Math.max(1, (int) Math.ceil(length / 2));
        for (int i = 0; i <= steps; i++) {
            int px = (int) Math.round(x0 + (x1 - x0) * i / steps) & ~1;
            int py = (int) Math.round(y0 + (y1 - y0) * i / steps) & ~1;
            g.fillRect(px, py, 2, 2);
        }
    }

    /** Clipe de morte da espécie (dissolver, desmontar, fragmentar...), um quadro por fração da duração. */
    private void drawCorpse(Graphics2D g, EffectSystem.VisualEffect v) {
        dungeonzero.animation.AnimationSet set = dungeonzero.animation.AnimationLibrary.get(v.getSpriteKey());
        dungeonzero.animation.AnimationClip death = set.clip("death");
        boolean left = v.getX2() > 0.5;
        int frame = death.frameAt(v.getProgress() * death.duration());
        dungeonzero.utils.AssetManager.AnimFrame image = assets.animationSprite(set, death.row(), frame, left, false);
        int ax = left ? set.getMirroredAnchorX() : set.getAnchorX();
        g.drawImage(image.image(), (int) Math.round(v.getX()) - ax + image.offX(),
                (int) Math.round(v.getY()) - set.getAnchorY() + image.offY(), null);
    }

    private void drawAfterimage(Graphics2D g, EffectSystem.VisualEffect v) {
        BufferedImage ghost = assets.get(v.getSpriteKey());
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (0.45 * (1 - v.getProgress()))));
        int px = (int) Math.round(v.getX());
        int py = (int) Math.round(v.getY());
        g.drawImage(ghost, px + (dungeonzero.entities.Player.HITBOX_WIDTH - ghost.getWidth()) / 2,
                py + dungeonzero.entities.Player.HITBOX_HEIGHT - ghost.getHeight() + 1, null);
        g.setComposite(old);
    }

    // ---------- Camada emissiva ----------

    public void renderEmissive(Graphics2D g, GameView view) {
        Stroke oldStroke = g.getStroke();
        for (EffectSystem.VisualEffect v : view.getEffects().getVisuals()) {
            switch (v.getKind()) {
                case SHOCKWAVE -> drawShockwave(g, v);
                case RUPTURE_BEAM -> drawRuptureBeam(g, v);
                case PERFECT_FLASH -> drawRing(g, v, Palette.RES_BLUE, 3f);
                case BLOCK_FLASH -> drawRing(g, v, Palette.RES_GRAY, 2f);
                default -> {
                    // Rachaduras e imagens residuais pertencem à camada do chão.
                }
            }
        }
        g.setStroke(oldStroke);
        for (ParticleSystem.Particle p : view.getParticles().getParticles()) {
            int alpha = (int) Math.round(((p.getArgb() >>> 24) & 0xFF) * p.getAlpha());
            g.setColor(new Color((alpha << 24) | (p.getArgb() & 0xFFFFFF), true));
            int s = p.getSize();
            g.fillRect((int) Math.round(p.getX()) - s / 2, (int) Math.round(p.getY()) - s / 2, s, s);
        }
    }

    private static void drawShockwave(Graphics2D g, EffectSystem.VisualEffect v) {
        double t = v.getProgress();
        double r = v.getRadius() * (0.2 + 0.8 * Math.sqrt(t));
        int alpha = (int) Math.round(230 * (1 - t));
        g.setStroke(new BasicStroke((float) (6 * (1 - t) + 1)));
        g.setColor(new Color(226, 52, 52, alpha));
        g.draw(new Ellipse2D.Double(v.getX() - r, v.getY() - r * 0.75, r * 2, r * 1.5));
        g.setStroke(new BasicStroke(2f));
        g.setColor(new Color(216, 220, 230, alpha));
        double inner = r * 0.82;
        g.draw(new Ellipse2D.Double(v.getX() - inner, v.getY() - inner * 0.75, inner * 2, inner * 1.5));
    }

    private static void drawRuptureBeam(Graphics2D g, EffectSystem.VisualEffect v) {
        double t = v.getProgress();
        int alpha = (int) Math.round(255 * (1 - t));
        float width = (float) (v.getRadius() * (1 - t * 0.6));
        g.setStroke(new BasicStroke(width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g.setColor(new Color(200, 30, 50, alpha * 3 / 4));
        g.drawLine((int) v.getX(), (int) v.getY(), (int) v.getX2(), (int) v.getY2());
        g.setStroke(new BasicStroke(width * 0.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g.setColor(new Color(84, 170, 255, alpha));
        g.drawLine((int) v.getX(), (int) v.getY(), (int) v.getX2(), (int) v.getY2());
        g.setStroke(new BasicStroke(Math.max(1f, width * 0.15f)));
        g.setColor(new Color(255, 250, 240, alpha));
        g.drawLine((int) v.getX(), (int) v.getY(), (int) v.getX2(), (int) v.getY2());
    }

    private static void drawRing(Graphics2D g, EffectSystem.VisualEffect v, Color color, float stroke) {
        double t = v.getProgress();
        double r = v.getRadius() * (0.4 + 0.6 * t);
        g.setStroke(new BasicStroke(stroke));
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), (int) Math.round(255 * (1 - t))));
        g.draw(new Ellipse2D.Double(v.getX() - r, v.getY() - r, r * 2, r * 2));
    }

    // ---------- Textos ----------

    public void renderTexts(Graphics2D g, EffectSystem effects) {
        FontMetrics damageMetrics = g.getFontMetrics(DAMAGE_FONT);
        FontMetrics labelMetrics = g.getFontMetrics(LABEL_FONT);
        for (EffectSystem.FloatingText text : effects.getTexts()) {
            Color base = switch (text.getKind()) {
                case ENEMY_DAMAGE -> Palette.DAMAGE_TO_ENEMY;
                case PLAYER_DAMAGE -> Palette.DAMAGE_TO_PLAYER;
                case GOLD -> Palette.GOLD_TEXT;
                case BLOCK -> Palette.RES_GRAY;
                case PERFECT -> Palette.RES_BLUE;
                case HEAL -> Palette.HEAL_TEXT;
                case ITEM -> Palette.UI_TEXT_GOLD;
                case CRITICAL -> Palette.CRITICAL_TEXT;
                case XP -> Palette.XP_TEXT;
            };
            boolean label = text.getKind() == EffectSystem.Kind.BLOCK || text.getKind() == EffectSystem.Kind.PERFECT
                    || text.getKind() == EffectSystem.Kind.ITEM || text.getKind() == EffectSystem.Kind.XP;
            g.setFont(VisualComfort.font(label ? LABEL_FONT : DAMAGE_FONT));
            FontMetrics fm = label ? labelMetrics : damageMetrics;
            int alpha = (int) Math.round(255 * text.getAlpha());
            int x = (int) Math.round(text.getX() - fm.stringWidth(text.getText()) / 2.0);
            int y = (int) Math.round(text.getY());
            g.setColor(new Color(0, 0, 0, alpha));
            g.drawString(text.getText(), x + 1, y + 1);
            g.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), alpha));
            g.drawString(text.getText(), x, y);
        }
    }
}
