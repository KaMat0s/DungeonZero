package dungeonzero.ui;

import dungeonzero.dungeon.Biome;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomType;
import dungeonzero.dungeon.Tile;
import dungeonzero.entities.Enemy;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.Random;

/**
 * Chão das arenas de chefe (1.4.2): círculo gravado no piso, runas, rachaduras (Criptas e Cavernas) ou condutos
 * (Fundição) e escurecimento das bordas, para a arena não parecer uma sala comum maior. Os chefes dos andares 10, 20
 * e 30 recebem o círculo maior, um selo no centro e uma aura no chão sob o chefe.
 *
 * <p>Tudo o que é estático é pintado uma vez na imagem da sala (WorldRenderer.buildRoomImage), recortado aos ladrilhos
 * de chão — as gravuras não passam por cima de pilares e obstáculos. A aura do chefe é a única parte desenhada a cada
 * quadro (uma elipse). Nada muda a mecânica, a colisão ou a leitura dos ataques: as gravuras são escuras e de baixo
 * contraste, abaixo dos avisos de perigo.</p>
 */
final class ArenaRenderer {
    private static final int T = 32;

    private ArenaRenderer() {
    }

    /** Andares com chefe principal (fim de cada terço da campanha): mais ênfase visual. */
    static boolean isMajor(int floor) {
        return floor > 0 && floor % 10 == 0;
    }

    /** Cor de destaque das gravuras por bioma. */
    static Color accent(Biome biome) {
        return switch (biome) {
            case CRYPTS -> new Color(150, 140, 190);
            case CAVERNS -> new Color(176, 96, 232);
            case FOUNDRY -> new Color(220, 156, 72);
        };
    }

    /** Pinta o círculo gravado sob o chão já desenhado (antes das sombras de contato). */
    static void paintFloor(Graphics2D g, Room room, Biome biome, int floor) {
        if (room == null || room.getType() != RoomType.BOSS) {
            return;
        }
        boolean major = isMajor(floor);
        Shape oldClip = g.getClip();
        Object oldAa = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF); // traço de pixel
        g.clip(floorArea(room));
        double cx = room.getWidthPx() / 2.0;
        double cy = (2 * T + (room.getRows() - 1) * T) / 2.0;
        double rx = room.getWidthPx() * (major ? 0.35 : 0.31);
        double ry = rx * 0.68;
        Color acc = accent(biome);
        Color dark = new Color(6, 4, 10, major ? 150 : 120);
        Color lip = new Color(acc.getRed(), acc.getGreen(), acc.getBlue(), major ? 70 : 48);
        engrave(g, new Ellipse2D.Double(cx - rx, cy - ry, rx * 2, ry * 2), dark, lip, 2);
        double ir = 0.76;
        engrave(g, new Ellipse2D.Double(cx - rx * ir, cy - ry * ir, rx * 2 * ir, ry * 2 * ir), dark, lip, 1);
        Random random = new Random(floor * 7919L + room.getCols() * 31L + room.getRows());
        int runes = major ? 20 : 14;
        for (int i = 0; i < runes; i++) {
            double a = i * Math.PI * 2 / runes;
            int x = (int) Math.round(cx + Math.cos(a) * rx * 0.88);
            int y = (int) Math.round(cy + Math.sin(a) * ry * 0.88);
            rune(g, x, y, random.nextInt(4), dark, lip);
        }
        int spokes = major ? 10 : 8;
        for (int i = 0; i < spokes; i++) {
            double a = (i + 0.5) * Math.PI * 2 / spokes + random.nextDouble() * 0.12;
            if (biome == Biome.FOUNDRY) {
                conduit(g, cx, cy, rx, ry, a, dark, lip);
            } else {
                crack(g, cx, cy, rx, ry, a, random, dark, lip);
            }
        }
        if (major) {
            double sr = 0.2;
            engrave(g, new Ellipse2D.Double(cx - rx * sr, cy - ry * sr, rx * 2 * sr, ry * 2 * sr), dark, lip, 2);
            Path2D.Double diamond = new Path2D.Double();
            diamond.moveTo(cx, cy - ry * 0.13);
            diamond.lineTo(cx + rx * 0.09, cy);
            diamond.lineTo(cx, cy + ry * 0.13);
            diamond.lineTo(cx - rx * 0.09, cy);
            diamond.closePath();
            engrave(g, diamond, dark, lip, 1);
        }
        g.setClip(oldClip);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAa);
    }

    /** Escurece as bordas da arena (profundidade), depois das decorações estáticas. */
    static void paintVignette(Graphics2D g, Room room, int floor) {
        if (room == null || room.getType() != RoomType.BOSS) {
            return;
        }
        float cx = room.getWidthPx() / 2f;
        float cy = room.getHeightPx() / 2f;
        float r = (float) Math.hypot(cx, cy);
        int edge = isMajor(floor) ? 120 : 96;
        g.setPaint(new RadialGradientPaint(cx, cy, r, new float[]{0f, 0.5f, 1f},
                new Color[]{new Color(0, 0, 0, 0), new Color(0, 0, 0, 0), new Color(0, 0, 0, edge)},
                MultipleGradientPaint.CycleMethod.NO_CYCLE));
        g.fillRect(0, 0, room.getWidthPx(), room.getHeightPx());
    }

    /**
     * Aura no chão sob os chefes dos andares 10, 20 e 30 (desenhada antes da sombra do chefe): elipse escura com a
     * borda na cor do bioma, pulsando devagar. Some quando o chefe cai.
     */
    static void drawBossAura(Graphics2D g, Enemy boss, Biome biome, int floor, int spriteWidth, double time) {
        if (!boss.isBoss() || !boss.isAlive() || !isMajor(floor)) {
            return;
        }
        double pulse = 0.5 + 0.5 * Math.sin(time * 2.2);
        double rx = Math.max(boss.getWidth(), spriteWidth * 0.42) + 6 + 2 * pulse;
        double ry = rx * 0.38;
        double fx = boss.getCenterX();
        double fy = boss.getY() + boss.getHeight();
        Color acc = accent(biome);
        g.setColor(new Color(0, 0, 0, 70));
        g.fill(new Ellipse2D.Double(fx - rx, fy - ry, rx * 2, ry * 2));
        g.setColor(new Color(acc.getRed(), acc.getGreen(), acc.getBlue(), (int) (50 + 50 * pulse)));
        java.awt.Stroke old = g.getStroke();
        g.setStroke(new BasicStroke(2f));
        g.draw(new Ellipse2D.Double(fx - rx, fy - ry, rx * 2, ry * 2));
        g.setStroke(old);
    }

    /** União dos ladrilhos de chão (recorte das gravuras). */
    static Area floorArea(Room room) {
        Area area = new Area();
        for (int row = 0; row < room.getRows(); row++) {
            int start = -1;
            for (int col = 0; col <= room.getCols(); col++) {
                boolean floor = col < room.getCols() && room.getTile(col, row) == Tile.FLOOR;
                if (floor && start < 0) {
                    start = col;
                } else if (!floor && start >= 0) {
                    area.add(new Area(new Rectangle2D.Double(start * T, row * T, (col - start) * T, T)));
                    start = -1;
                }
            }
        }
        return area;
    }

    /** Sulco: traço escuro e, 1 px abaixo, a borda clara que pega a luz (leitura de entalhe no piso). */
    private static void engrave(Graphics2D g, Shape s, Color dark, Color lip, int width) {
        java.awt.Stroke old = g.getStroke();
        g.setStroke(new BasicStroke(width));
        g.setColor(lip);
        g.translate(0, width);
        g.draw(s);
        g.translate(0, -width);
        g.setColor(dark);
        g.draw(s);
        g.setStroke(old);
    }

    private static void rune(Graphics2D g, int x, int y, int kind, Color dark, Color lip) {
        Path2D.Double p = new Path2D.Double();
        switch (kind) {
            case 0 -> { // |-
                p.moveTo(x, y - 4);
                p.lineTo(x, y + 4);
                p.moveTo(x, y);
                p.lineTo(x + 3, y);
            }
            case 1 -> { // V
                p.moveTo(x - 3, y - 3);
                p.lineTo(x, y + 3);
                p.lineTo(x + 3, y - 3);
            }
            case 2 -> { // triângulo aberto
                p.moveTo(x - 3, y + 3);
                p.lineTo(x, y - 3);
                p.lineTo(x + 3, y + 3);
                p.moveTo(x - 2, y + 1);
                p.lineTo(x + 2, y + 1);
            }
            default -> { // cruz inclinada
                p.moveTo(x - 3, y - 3);
                p.lineTo(x + 3, y + 3);
                p.moveTo(x + 3, y - 3);
                p.lineTo(x - 3, y + 3);
            }
        }
        engrave(g, p, dark, lip, 1);
    }

    private static void crack(Graphics2D g, double cx, double cy, double rx, double ry, double a, Random random,
                              Color dark, Color lip) {
        Path2D.Double p = new Path2D.Double();
        double r0 = 0.24 + random.nextDouble() * 0.08;
        double r1 = 0.95 + random.nextDouble() * 0.2;
        p.moveTo(cx + Math.cos(a) * rx * r0, cy + Math.sin(a) * ry * r0);
        int steps = 6;
        for (int i = 1; i <= steps; i++) {
            double t = r0 + (r1 - r0) * i / steps;
            double j = (random.nextDouble() - 0.5) * 0.16;
            p.lineTo(cx + Math.cos(a + j) * rx * t, cy + Math.sin(a + j) * ry * t);
        }
        engrave(g, p, dark, lip, 1);
    }

    private static void conduit(Graphics2D g, double cx, double cy, double rx, double ry, double a, Color dark,
                                Color lip) {
        double ux = Math.cos(a);
        double uy = Math.sin(a);
        double nx = -uy * 3;
        double ny = ux * 3;
        for (int side = -1; side <= 1; side += 2) {
            Path2D.Double p = new Path2D.Double();
            p.moveTo(cx + ux * rx * 0.24 + nx * side, cy + uy * ry * 0.24 + ny * side);
            p.lineTo(cx + ux * rx * 1.04 + nx * side, cy + uy * ry * 1.04 + ny * side);
            engrave(g, p, dark, lip, 1);
        }
        for (double t = 0.4; t < 1.0; t += 0.2) { // rebites ao longo do conduto
            int x = (int) Math.round(cx + ux * rx * t);
            int y = (int) Math.round(cy + uy * ry * t);
            g.setColor(lip);
            g.fillRect(x - 1, y, 2, 2);
            g.setColor(dark);
            g.fillRect(x - 1, y - 1, 2, 2);
        }
    }
}
