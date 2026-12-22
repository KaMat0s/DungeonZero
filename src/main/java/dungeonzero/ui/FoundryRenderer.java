package dungeonzero.ui;

import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.ResonanceCircuit;
import dungeonzero.dungeon.ResonanceRelay;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.Tile;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Projectile;
import dungeonzero.utils.AssetManager;
import dungeonzero.utils.GameConfig;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Desenho dos mecanismos e perigos da Fundição das Frequências. Tudo é desenhado dentro do laço único de
 * renderização, a partir do estado do jogo (sem threads nem timers próprios).
 * <ul>
 *   <li>Relés: caixa acesa/apagada da arte oficial + símbolo da frequência (triângulo, círculo, quadrado) na cor;
 *       recarga em arco; interferência do Sino Rachado pisca com um X.</li>
 *   <li>Prensas: cabeçote de ferro sobre a marca listrada; desce durante o aviso.</li>
 *   <li>Metal fundido: segundo quadro da arte cintilando sobre a base desenhada no cenário.</li>
 *   <li>Calor, correntes, impacto de prensa e ecos: aviso no chão antes do efeito, cada um com forma e cor
 *       próprias (forma + cor, nunca só cor).</li>
 * </ul>
 */
final class FoundryRenderer {

    private static final int T = GameConfig.TILE_SIZE;
    private static final Color RED = new Color(235, 80, 60);
    private static final Color BLUE = new Color(80, 160, 255);
    private static final Color GRAY = new Color(200, 205, 215);
    private static final Color IRON = new Color(52, 48, 50);
    private static final Color IRON_LIGHT = new Color(104, 92, 84);
    private static final Color GOLD = new Color(214, 160, 72);
    private static final Color COPPER = new Color(196, 118, 64);
    private static final Color MERCURY = new Color(190, 235, 235);

    private final AssetManager assets;
    private Room moltenRoom;
    private final List<Point> molten = new ArrayList<>();

    FoundryRenderer(AssetManager assets) {
        this.assets = assets;
    }

    static Color colorOf(ResonanceRelay.Frequency f) {
        return switch (f) {
            case OFFENSIVE -> RED;
            case DODGE -> BLUE;
            case DEFENSIVE -> GRAY;
        };
    }

    void drawMechanisms(Graphics2D g, Room room, double time) {
        drawMolten(g, room, time);
        if (room.getEvent() != null) {
            drawEvent(g, room.getEvent(), time);
        }
        ResonanceCircuit circuit = room.getCircuit();
        if (circuit == null) {
            return;
        }
        for (ResonanceCircuit.Press press : circuit.getPresses()) {
            drawPress(g, room, press, time);
        }
        for (ResonanceRelay relay : circuit.getRelays()) {
            drawRelay(g, relay, time);
        }
    }

    /** Pedestais do evento de decisão: coluna de bronze com o símbolo da opção; a escolhida brilha, as outras apagam. */
    private void drawEvent(Graphics2D g, dungeonzero.dungeon.DecisionEvent event, double time) {
        for (int i = 0; i < event.getOptions().size(); i++) {
            dungeonzero.dungeon.DecisionEvent.Option o = event.getOptions().get(i);
            int x = o.pedestal().x * T;
            int y = o.pedestal().y * T;
            boolean dim = event.isChosen() && event.getChosen() != i;
            boolean lit = event.isChosen() && event.getChosen() == i;
            g.setColor(new Color(0, 0, 0, 90));
            g.fillOval(x + 3, y + 22, 26, 9);
            g.setColor(dim ? new Color(60, 48, 40) : IRON);
            g.fillRect(x + 9, y + 6, 14, 22);
            g.setColor(dim ? new Color(90, 70, 50) : GOLD);
            g.fillRect(x + 6, y + 2, 20, 5);
            g.fillRect(x + 7, y + 26, 18, 3);
            Color c = optionColor(o.effect());
            double pulse = dim ? 0.25 : lit ? 1.0 : 0.6 + 0.4 * Math.sin(time * 3 + i);
            g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (255 * pulse)));
            int sx = x + 16;
            int sy = y - 6;
            switch (o.effect()) {
                case NEXT_EXPOSED -> drawSymbol(g, ResonanceRelay.Frequency.OFFENSIVE, sx, sy);
                case NEXT_SLOW -> drawSymbol(g, ResonanceRelay.Frequency.DODGE, sx, sy);
                case NEXT_STABLE -> drawSymbol(g, ResonanceRelay.Frequency.DEFENSIVE, sx, sy);
                case TRIAL_BLOCKS, TRIAL_DODGES, TRIAL_BREAKS, TRIAL_COMBOS -> // estrela: desafio
                        g.fillPolygon(new Polygon(new int[]{sx, sx + 2, sx + 6, sx + 3, sx + 4, sx, sx - 4, sx - 3,
                                sx - 6, sx - 2}, new int[]{sy - 6, sy - 2, sy - 2, sy + 1, sy + 6, sy + 3, sy + 6,
                                sy + 1, sy - 2, sy - 2}, 10));
                case TREASURE_FURY, TREASURE_LOCK -> { // baú com risco
                    g.fillRect(sx - 6, sy - 3, 12, 8);
                    g.setColor(new Color(255, 70, 50, (int) (255 * pulse)));
                    g.fillRect(sx - 1, sy - 6, 2, 4);
                }
                default -> g.fillOval(sx - 5, sy - 5, 10, 10); // moeda: troca
            }
        }
    }

    private static Color optionColor(dungeonzero.dungeon.DecisionEvent.Effect e) {
        return switch (e) {
            case NEXT_EXPOSED -> RED;
            case NEXT_SLOW -> BLUE;
            case NEXT_STABLE -> GRAY;
            case TREASURE_FURY, TREASURE_LOCK -> new Color(255, 120, 60);
            case TRIAL_BLOCKS, TRIAL_DODGES, TRIAL_BREAKS, TRIAL_COMBOS -> new Color(150, 230, 230);
            default -> GOLD;
        };
    }

    private void drawMolten(Graphics2D g, Room room, double time) {
        if (room != moltenRoom) {
            moltenRoom = room;
            molten.clear();
            for (int r = 0; r < room.getRows(); r++) {
                for (int c = 0; c < room.getCols(); c++) {
                    if (room.getTile(c, r) == Tile.MOLTEN) {
                        molten.add(new Point(c, r));
                    }
                }
            }
        }
        if (molten.isEmpty()) {
            return;
        }
        Composite old = g.getComposite();
        for (Point p : molten) {
            double a = 0.5 + 0.5 * Math.sin(time * 2.2 + (p.x * 0.9 + p.y * 1.3));
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) (0.25 + 0.5 * a)));
            g.drawImage(assets.get("foundry_molten_" + ((p.x + p.y + 1) % 2)), p.x * T, p.y * T, null);
        }
        g.setComposite(old);
    }

    private void drawPress(Graphics2D g, Room room, ResonanceCircuit.Press press, double time) {
        double cx = press.centerX();
        double cy = press.centerY();
        double drop = 0;
        for (Hazard h : room.getHazards()) {
            if (h.getKind() == Hazard.Kind.PRESS && Math.abs(h.getX() - cx) < 4 && Math.abs(h.getY() - cy) < 4) {
                drop = h.isWarning() ? h.getWarningProgress(h.getTotalWarning()) : 1;
            }
        }
        int w = 26;
        int head = 14;
        int lift = (int) Math.round(22 * (1 - drop));
        int x = (int) Math.round(cx - w / 2.0);
        int y = (int) Math.round(cy - head / 2.0 - lift);
        g.setColor(new Color(0, 0, 0, (int) (60 + 90 * drop)));
        g.fillOval(x - 2, (int) Math.round(cy - 4), w + 4, 10);
        g.setColor(IRON);
        g.fillRect(x + w / 2 - 3, y - 18, 6, 18); // pistão
        g.setColor(IRON_LIGHT);
        g.fillRect(x + w / 2 - 1, y - 18, 2, 18);
        g.setColor(IRON);
        g.fillRect(x, y, w, head);
        g.setColor(GOLD);
        g.fillRect(x, y, w, 2);
        g.fillRect(x, y + head - 2, w, 2);
        if (drop > 0 && drop < 1) {
            g.setColor(new Color(255, 90, 40, (int) (120 + 120 * VisualComfort.blink(time, 14))));
            g.fillRect(x + 3, y + 5, w - 6, 4);
        }
    }

    private void drawRelay(Graphics2D g, ResonanceRelay relay, double time) {
        boolean on = relay.isReady() && !relay.isJammed();
        BufferedImage img = assets.get(relay.spriteKey());
        int x = (int) Math.round(relay.getCenterX() - img.getWidth() / 2.0);
        int y = (int) Math.round(relay.getCenterY() + T / 2.0 - img.getHeight());
        g.drawImage(img, x, y, null);
        Color c = colorOf(relay.getFrequency());
        int sx = (int) Math.round(relay.getCenterX());
        int sy = y - 8;
        double pulse = on ? 0.6 + 0.4 * Math.sin(time * 4) : 0.35;
        g.setColor(new Color(10, 8, 8, 200));
        g.fillRect(sx - 7, sy - 7, 15, 14);
        g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (255 * pulse)));
        drawSymbol(g, relay.getFrequency(), sx, sy);
        if (!relay.isReady() && !relay.isJammed()) {
            double frac = 1 - relay.getCooldown() / ResonanceRelay.COOLDOWN;
            g.setStroke(new BasicStroke(2f));
            g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 200));
            g.drawArc(sx - 9, sy - 9, 18, 18, 90, (int) Math.round(-360 * Math.max(0, Math.min(1, frac))));
            g.setStroke(new BasicStroke(1f));
        }
        if (relay.isJammed() && ((int) (time * (VisualComfort.isReduceFlashes() ? 2 : 8))) % 2 == 0) {
            g.setColor(new Color(255, 230, 120));
            g.drawLine(sx - 6, sy - 6, sx + 6, sy + 6);
            g.drawLine(sx - 6, sy + 6, sx + 6, sy - 6);
        }
    }

    /** Símbolo da frequência: triângulo (ofensiva), círculo (esquiva), quadrado (defensiva). */
    static void drawSymbol(Graphics2D g, ResonanceRelay.Frequency f, int x, int y) {
        switch (f) {
            case OFFENSIVE -> g.fillPolygon(new Polygon(new int[]{x - 5, x, x + 5}, new int[]{y + 4, y - 5, y + 4}, 3));
            case DODGE -> g.fillOval(x - 5, y - 5, 10, 10);
            case DEFENSIVE -> g.fillRect(x - 4, y - 4, 9, 9);
        }
    }

    void drawHazard(Graphics2D g, Hazard h, Ellipse2D.Double shape, double time) {
        Stroke old = g.getStroke();
        double r = h.getRadius();
        double p = h.isWarning() ? h.getWarningProgress(h.getTotalWarning()) : 1;
        Ellipse2D.Double grow = new Ellipse2D.Double(h.getX() - r * p, h.getY() - r * p / 1.35, r * 2 * p,
                r * 2 * p / 1.35);
        switch (h.getKind()) {
            case HEAT -> {
                if (h.isWarning()) {
                    g.setColor(new Color(255, 140, 40, (int) (30 + 60 * p)));
                    g.fill(grow);
                    g.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 4f,
                            new float[]{4f, 3f}, (float) (time * 10)));
                    g.setColor(new Color(255, 190, 90, (int) (120 + 120 * VisualComfort.blink(time, 10))));
                    g.draw(shape);
                } else {
                    double life = Math.min(1, h.getLifeFraction() * 3);
                    g.setColor(new Color(255, 96, 30, (int) (90 * life)));
                    g.fill(shape);
                    g.setColor(new Color(255, 200, 90, (int) (140 * life)));
                    for (int i = 0; i < 4; i++) { // tremor de calor: brasas subindo
                        double a = i * 1.7 + time * 0.8;
                        int ex = (int) Math.round(h.getX() + Math.cos(a) * r * 0.5);
                        int ey = (int) Math.round(h.getY() - ((time * 18 + i * 7) % (r * 0.8)));
                        g.fillRect(ex, ey, 2, 2);
                    }
                }
            }
            case SNARE -> {
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 4f,
                        new float[]{5f, 3f}, 0f));
                if (h.isWarning()) {
                    g.setColor(new Color(170, 175, 185, (int) (40 + 60 * p)));
                    g.fill(grow);
                    g.setColor(new Color(220, 225, 235, (int) (120 + 120 * VisualComfort.blink(time, 9))));
                    g.draw(shape);
                } else {
                    double life = Math.min(1, h.getLifeFraction() * 3);
                    g.setColor(new Color(90, 92, 100, (int) (110 * life)));
                    g.fill(shape);
                    g.setColor(new Color(200, 204, 214, (int) (220 * life)));
                    g.draw(shape);
                    for (int i = 0; i < 4; i++) { // correntes cruzadas
                        double a = Math.PI * i / 4;
                        int dx = (int) Math.round(Math.cos(a) * r * 0.8);
                        int dy = (int) Math.round(Math.sin(a) * r * 0.6);
                        g.drawLine((int) h.getX() - dx, (int) h.getY() - dy, (int) h.getX() + dx, (int) h.getY() + dy);
                    }
                }
            }
            case PRESS -> {
                if (h.isWarning()) {
                    g.setColor(new Color(0, 0, 0, (int) (50 + 110 * p)));
                    g.fill(grow);
                    g.setStroke(new BasicStroke(2f));
                    g.setColor(new Color(255, 70, 40, (int) (140 + 110 * VisualComfort.blink(time, (10 + 10 * p)))));
                    g.draw(shape);
                } else {
                    g.setColor(new Color(255, 220, 170, (int) (200 * h.getLifeFraction() + 40)));
                    g.fill(shape);
                }
            }
            case ECHO -> {
                if (h.isWarning()) {
                    g.setColor(new Color(150, 230, 230, (int) (30 + 70 * p)));
                    g.fill(grow);
                    g.setStroke(new BasicStroke(2f));
                    g.setColor(new Color(MERCURY.getRed(), MERCURY.getGreen(), MERCURY.getBlue(),
                            (int) (130 + 120 * VisualComfort.blink(time, 11))));
                    g.draw(shape);
                    g.drawLine((int) h.getX() - 3, (int) h.getY(), (int) h.getX() + 3, (int) h.getY());
                    g.drawLine((int) h.getX(), (int) h.getY() - 3, (int) h.getX(), (int) h.getY() + 3);
                } else {
                    g.setColor(new Color(230, 255, 255, (int) (200 * h.getLifeFraction() + 40)));
                    g.fill(shape);
                }
            }
            default -> {
            }
        }
        g.setStroke(old);
    }

    /** Arpão (com a corrente até o Arpoador) e elos de corrente do Tecelão. */
    void drawProjectile(Graphics2D g, Projectile p) {
        Enemy owner = p.getOwner();
        if (p.isHarpoon() && owner != null && owner.isAlive()) {
            Stroke old = g.getStroke();
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 4f,
                    new float[]{3f, 2f}, 0f));
            g.setColor(COPPER);
            g.drawLine((int) owner.getCenterX(), (int) owner.getCenterY() - 6, (int) p.getCenterX(),
                    (int) p.getCenterY());
            g.setStroke(old);
        }
        AffineTransform old = g.getTransform();
        g.translate(p.getCenterX(), p.getCenterY());
        g.rotate(p.getAngle());
        if (p.isHarpoon()) {
            g.setColor(new Color(60, 34, 20));
            g.fillPolygon(new Polygon(new int[]{-8, 6, 10, 6}, new int[]{-2, -4, 0, 4}, 4));
            g.setColor(COPPER);
            g.fillPolygon(new Polygon(new int[]{-6, 5, 8, 5}, new int[]{-1, -3, 0, 3}, 4));
        } else {
            g.setColor(GRAY);
            g.drawOval(-5, -3, 6, 5);
            g.drawOval(0, -3, 6, 5);
        }
        g.setTransform(old);
    }

    /** Cone do Fole de Escória: escória incandescente crescendo no aviso, jato de brasas no golpe. */
    public void drawSlagBlast(Graphics2D g, Hazard h, java.awt.geom.Ellipse2D.Double shape, double time) {
        double r = h.getRadius();
        if (h.isWarning()) {
            double p = h.getWarningProgress(h.getTotalWarning());
            g.setColor(new Color(255, 120, 30, (int) (30 + 70 * p)));
            g.fill(new java.awt.geom.Ellipse2D.Double(h.getX() - r * p, h.getY() - r * p / 1.35, r * 2 * p,
                    r * 2 * p / 1.35));
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 4f, new float[]{6f, 3f},
                    (float) (time * 12)));
            g.setColor(new Color(255, 170, 60, (int) (130 + 110 * VisualComfort.blink(time, 8 + 12 * p))));
            g.draw(shape);
            return;
        }
        double life = h.getLifeFraction();
        g.setColor(new Color(255, 200, 110, (int) (200 * life + 40)));
        g.fill(shape);
        g.setColor(new Color(150, 50, 20, (int) (150 * life + 30)));
        g.fill(new java.awt.geom.Ellipse2D.Double(h.getX() - r * 0.6, h.getY() - r * 0.45, r * 1.2, r * 0.9));
    }
}
