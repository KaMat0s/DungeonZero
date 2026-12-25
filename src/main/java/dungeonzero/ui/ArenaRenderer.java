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
import java.util.ArrayList;
import java.util.List;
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

    // =============================================================================================================
    // 1.4.3 — composição própria de cada arena (paredes, estruturas, iluminação, elementos do chefe)
    // =============================================================================================================

    /** Chefe de cada andar de chefe (para a composição da arena). */
    enum Theme { KEEPER, KNIGHT, FUNGAL, MALAKAR, VARKOS, AXIOMA }

    static Theme themeOf(Room room, int floor) {
        if (room == null || room.getType() != RoomType.BOSS) {
            return null;
        }
        return switch (floor) {
            case 5 -> Theme.KEEPER;
            case 10 -> Theme.KNIGHT;
            case 15 -> Theme.FUNGAL;
            case 20 -> Theme.MALAKAR;
            case 25 -> Theme.VARKOS;
            case 30 -> Theme.AXIOMA;
            default -> null;
        };
    }

    /**
     * Estruturas da arena pintadas uma vez na imagem da sala, depois das gravuras do piso: tudo fica nas paredes ou
     * rente a elas (no máximo 2 ladrilhos para dentro, sem colisão nova) — não atrapalha o movimento, e os avisos de
     * ataque, desenhados depois, ficam sempre por cima.
     */
    static void paintArchitecture(Graphics2D g, Room room, int floor) {
        Theme theme = themeOf(room, floor);
        if (theme == null) {
            return;
        }
        Object oldAa = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        int w = room.getWidthPx();
        int h = room.getHeightPx();
        Random r = new Random(floor * 131L);
        switch (theme) {
            case KEEPER -> keeper(g, w, h, r);
            case KNIGHT -> knight(g, w, h, r);
            case FUNGAL -> fungal(g, room, w, h, r);
            case MALAKAR -> malakar(g, w, h, r);
            case VARKOS -> varkos(g, w, h, r);
            case AXIOMA -> axioma(g, w, h, r);
        }
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, oldAa);
    }

    /**
     * Escuridão própria de cada arena (1.4.3): mesma opacidade do bioma (o jogo não fica mais claro), com a cor
     * puxada para a identidade do chefe — cripta fria, juramento vermelho, jardim doentio, coração violeta, forja
     * quente, motor de frequências azul-esverdeado.
     */
    static java.awt.Color darkness(Room room, int floor, java.awt.Color base) {
        Theme theme = themeOf(room, floor);
        if (theme == null) {
            return base;
        }
        int[] rgb = switch (theme) {
            case KEEPER -> new int[]{6, 8, 18};
            case KNIGHT -> new int[]{20, 4, 14};
            case FUNGAL -> new int[]{16, 8, 14};
            case MALAKAR -> new int[]{16, 4, 28};
            case VARKOS -> new int[]{22, 9, 2};
            case AXIOMA -> new int[]{4, 12, 14};
        };
        return new java.awt.Color(rgb[0], rgb[1], rgb[2], base.getAlpha());
    }

    /** Tom da paleta da arena, pintado de leve sobre o piso (concentrado no centro, onde o chefe luta). */
    static void paintGrade(Graphics2D g, Room room, int floor) {
        Theme theme = themeOf(room, floor);
        if (theme == null) {
            return;
        }
        java.awt.Color c = switch (theme) {
            case KEEPER -> new java.awt.Color(90, 110, 160);
            case KNIGHT -> new java.awt.Color(160, 30, 60);
            case FUNGAL -> new java.awt.Color(150, 90, 160);
            case MALAKAR -> new java.awt.Color(150, 60, 220);
            case VARKOS -> new java.awt.Color(220, 110, 40);
            case AXIOMA -> new java.awt.Color(60, 190, 180);
        };
        float cx = room.getWidthPx() / 2f;
        float cy = room.getHeightPx() / 2f;
        g.setPaint(new RadialGradientPaint(cx, cy, room.getWidthPx() * 0.55f, new float[]{0f, 1f},
                new java.awt.Color[]{new java.awt.Color(c.getRed(), c.getGreen(), c.getBlue(), 34),
                        new java.awt.Color(c.getRed(), c.getGreen(), c.getBlue(), 8)},
                MultipleGradientPaint.CycleMethod.NO_CYCLE));
        Shape old = g.getClip();
        g.clip(floorArea(room));
        g.fillRect(0, 0, room.getWidthPx(), room.getHeightPx());
        g.setClip(old);
    }

    /** Luzes fixas das estruturas da arena (velas, cristais, canais de metal, pilares de runas). */
    static List<LightSource> lights(Room room, int floor, double time) {
        Theme theme = themeOf(room, floor);
        List<LightSource> out = new ArrayList<>();
        if (theme == null) {
            return out;
        }
        int w = room.getWidthPx();
        int h = room.getHeightPx();
        double f = Math.sin(time * 6.0) * 4;
        switch (theme) {
            case KEEPER -> {
                for (int i = 0; i < 4; i++) {
                    out.add(new LightSource(nicheX(w, i) - 14, 52, 46 + f, 0.6));
                    out.add(new LightSource(nicheX(w, i) + 14, 52, 46 - f, 0.6));
                }
            }
            case KNIGHT -> {
                out.add(new LightSource(w / 2.0 - 70, 70, 80 + f, 0.6));
                out.add(new LightSource(w / 2.0 + 70, 70, 80 - f, 0.6));
            }
            case FUNGAL -> {
                for (int i = 0; i < 6; i++) {
                    double y = 120 + i * (h - 200) / 5.0;
                    out.add(new LightSource(26, y, 44, 0.45));
                    out.add(new LightSource(w - 26, y + 30, 44, 0.45));
                }
            }
            case MALAKAR -> {
                out.add(new LightSource(w / 2.0, 46, 120 + f, 0.6));
                for (int i = 0; i < 4; i++) {
                    double y = 130 + i * (h - 220) / 3.0;
                    out.add(new LightSource(18, y, 70, 0.5));
                    out.add(new LightSource(w - 18, y, 70, 0.5));
                }
            }
            case VARKOS -> {
                for (int i = 0; i < 4; i++) {
                    out.add(new LightSource(w * (0.2 + 0.2 * i), 54, 60 + f, 0.55));
                }
                for (int y = 120; y < h - 60; y += 120) {
                    out.add(new LightSource(44, y, 60, 0.5));
                    out.add(new LightSource(w - 44, y, 60, 0.5));
                }
            }
            case AXIOMA -> {
                int[][] corners = {{70, 90}, {w - 70, 90}, {70, h - 70}, {w - 70, h - 70}};
                for (int[] c : corners) {
                    out.add(new LightSource(c[0], c[1], 70 + f, 0.55));
                }
                out.add(new LightSource(w / 2.0, 40, 90, 0.5));
            }
        }
        return out;
    }

    private static int nicheX(int w, int i) {
        return (int) (w * (0.17 + 0.22 * i));
    }

    private static void px(Graphics2D g, Color c, int x, int y, int w, int h) {
        g.setColor(c);
        g.fillRect(x, y, w, h);
    }

    /** Keeper (Criptas): nichos de túmulo na parede com urna e velas; lajes de sarcófago rente às laterais. */
    private static void keeper(Graphics2D g, int w, int h, Random r) {
        Color stone = new Color(70, 64, 82);
        Color dark = new Color(14, 10, 20);
        Color edge = new Color(112, 104, 128);
        for (int i = 0; i < 4; i++) {
            int cx = nicheX(w, i);
            px(g, edge, cx - 15, 12, 30, 52);           // moldura
            px(g, dark, cx - 12, 16, 24, 46);           // nicho
            px(g, dark, cx - 9, 13, 18, 4);             // arco
            px(g, new Color(96, 84, 74), cx - 5, 40, 10, 16); // urna
            px(g, new Color(130, 116, 100), cx - 6, 38, 12, 3);
            for (int s = -1; s <= 1; s += 2) {          // velas
                int vx = cx + s * 14;
                px(g, new Color(214, 206, 180), vx - 1, 50, 3, 10);
                px(g, new Color(255, 196, 96), vx - 1, 46, 3, 4);
                px(g, new Color(255, 240, 180), vx, 47, 1, 2);
            }
        }
        for (int i = 0; i < 2; i++) {                    // lajes no chão, rente às paredes (decalque plano)
            int y = 160 + i * 260;
            for (int side = 0; side < 2; side++) {
                int x = side == 0 ? 34 : w - 34 - 30;
                px(g, new Color(0, 0, 0, 90), x + 2, y + 3, 30, 58);
                px(g, stone, x, y, 30, 58);
                px(g, edge, x, y, 30, 2);
                px(g, new Color(52, 46, 62), x + 13, y + 8, 4, 40);
                px(g, new Color(52, 46, 62), x + 7, y + 18, 16, 4);
            }
        }
    }

    /** Cavaleiro (Cavernas): estandartes rasgados, altar partido com a relíquia, campo de espadas fincadas. */
    private static void knight(Graphics2D g, int w, int h, Random r) {
        int cx = w / 2;
        Color cloth = new Color(110, 22, 34);
        Color clothDark = new Color(64, 12, 22);
        for (int s = -1; s <= 1; s += 2) {               // estandartes
            int x = cx + s * 150 - 12;
            px(g, new Color(150, 130, 90), x - 2, 8, 28, 3);
            px(g, cloth, x, 11, 24, 44);
            px(g, clothDark, x + 9, 11, 6, 44);
            for (int k = 0; k < 24; k += 4) {
                px(g, cloth, x + k, 55, 3, 3 + (k * 7) % 6);
            }
        }
        px(g, new Color(60, 54, 70), cx - 46, 34, 92, 30);  // altar
        px(g, new Color(96, 88, 110), cx - 46, 34, 92, 3);
        px(g, new Color(30, 24, 36), cx - 10, 40, 4, 24);   // racha
        px(g, new Color(190, 140, 255), cx + 8, 10, 3, 30);  // relíquia: lâmina cravada
        px(g, new Color(110, 70, 170), cx + 2, 30, 15, 3);
        px(g, new Color(40, 24, 54), cx - 70, 50, 10, 14);   // braseiros
        px(g, new Color(40, 24, 54), cx + 60, 50, 10, 14);
        px(g, new Color(190, 120, 255), cx - 68, 46, 6, 4);
        px(g, new Color(190, 120, 255), cx + 62, 46, 6, 4);
        for (int i = 0; i < 12; i++) {                    // espadas fincadas rente às laterais
            int side = i % 2;
            int x = side == 0 ? 40 + r.nextInt(30) : w - 70 + r.nextInt(30);
            int y = 110 + i * (h - 200) / 12;
            int tilt = r.nextInt(5) - 2;
            px(g, new Color(0, 0, 0, 80), x - 4, y + 18, 10, 3);
            for (int k = 0; k < 16; k++) {
                px(g, new Color(150, 146, 168), x + (tilt * k) / 16, y + k, 2, 1);
            }
            px(g, new Color(90, 70, 50), x - 3 + tilt, y - 1, 8, 2);
            px(g, new Color(90, 70, 50), x + tilt, y - 5, 2, 4);
        }
    }

    /** Mantenedor (Cavernas): raízes pendendo da parede, cogumelos luminosos nas laterais, micélio no chão. */
    private static void fungal(Graphics2D g, Room room, int w, int h, Random r) {
        Color root = new Color(76, 54, 46);
        for (int x = 40; x < w - 40; x += 34 + r.nextInt(20)) {   // raízes na parede de cima
            int len = 10 + r.nextInt(30);
            for (int k = 0; k < len; k++) {
                px(g, root, x + (int) (Math.sin(k * 0.4 + x) * 2), 30 + k, 2, 1);
            }
        }
        Shape old = g.getClip();
        g.clip(floorArea(room));
        Color vein = new Color(150, 70, 170, 70);
        for (int i = 0; i < 18; i++) {                    // micélio: veios orgânicos partindo das bordas
            double x = r.nextBoolean() ? 34 : w - 34;
            double y = 90 + r.nextInt(h - 160);
            double a = x < w / 2.0 ? r.nextDouble() * 0.8 - 0.4 : Math.PI + r.nextDouble() * 0.8 - 0.4;
            for (int k = 0; k < 40; k++) {
                px(g, vein, (int) x, (int) y, 2, 2);
                a += (r.nextDouble() - 0.5) * 0.5;
                x += Math.cos(a) * 3;
                y += Math.sin(a) * 3;
            }
        }
        g.setClip(old);
        for (int i = 0; i < 6; i++) {                      // cogumelos rente às paredes laterais
            for (int side = 0; side < 2; side++) {
                int x = side == 0 ? 34 : w - 50;
                int y = 110 + i * (h - 200) / 5 + side * 30;
                px(g, new Color(110, 90, 80), x + 6, y + 6, 4, 10);
                px(g, new Color(176, 70, 200), x, y, 16, 7);
                px(g, new Color(230, 140, 240), x + 3, y + 1, 4, 2);
                px(g, new Color(110, 90, 80), x + 18, y + 12, 3, 6);
                px(g, new Color(150, 60, 180), x + 15, y + 9, 9, 4);
            }
        }
    }

    /** Malakar (Cavernas): trono de cristal na parede de cima e pilares de cristal ao longo das laterais. */
    private static void malakar(Graphics2D g, int w, int h, Random r) {
        int cx = w / 2;
        Color c1 = new Color(120, 50, 180);
        Color c2 = new Color(190, 120, 255);
        Color c3 = new Color(60, 24, 96);
        px(g, c3, cx - 60, 40, 120, 24);                  // dais
        px(g, new Color(90, 50, 130), cx - 60, 40, 120, 3);
        int[][] shards = {{-40, 22, 8}, {-22, 34, 10}, {0, 46, 12}, {22, 34, 10}, {40, 22, 8}};
        for (int[] s : shards) {                           // trono de cristais
            Path2D.Double p = new Path2D.Double();
            p.moveTo(cx + s[0] - s[2], 44);
            p.lineTo(cx + s[0], 44 - s[1]);
            p.lineTo(cx + s[0] + s[2], 44);
            p.closePath();
            g.setColor(c1);
            g.fill(p);
            px(g, c2, cx + s[0] - 1, 44 - s[1] + 4, 2, s[1] - 8);
        }
        for (int i = 0; i < 4; i++) {                      // pilares de cristal nas laterais
            int y = 110 + i * (h - 220) / 3;
            for (int side = 0; side < 2; side++) {
                int x = side == 0 ? 6 : w - 30;
                Path2D.Double p = new Path2D.Double();
                p.moveTo(x, y + 40);
                p.lineTo(x + 12, y);
                p.lineTo(x + 24, y + 40);
                p.closePath();
                g.setColor(c1);
                g.fill(p);
                px(g, c2, x + 11, y + 8, 2, 28);
                px(g, c3, x + 2, y + 38, 20, 4);
            }
        }
    }

    /** Varkos (Fundição): chaminés e respiros acesos na parede, bigornas nos cantos, canais de metal nas laterais. */
    private static void varkos(Graphics2D g, int w, int h, Random r) {
        Color iron = new Color(66, 60, 58);
        Color rust = new Color(120, 70, 40);
        Color glow = new Color(255, 150, 50);
        for (int i = 0; i < 4; i++) {                      // chaminés com respiro aceso
            int x = (int) (w * (0.2 + 0.2 * i)) - 12;
            px(g, iron, x, 4, 24, 58);
            px(g, rust, x, 4, 3, 58);
            px(g, new Color(30, 24, 22), x + 5, 40, 14, 12);
            px(g, glow, x + 7, 44, 10, 6);
            px(g, new Color(255, 220, 140), x + 9, 46, 6, 2);
        }
        for (int y = 90; y < h - 50; y += 4) {             // canais de metal derretido rente às paredes
            for (int side = 0; side < 2; side++) {
                int x = side == 0 ? 38 : w - 50;
                px(g, new Color(30, 22, 20), x - 2, y, 16, 4);
                px(g, ((y / 4) % 3 == 0) ? new Color(255, 190, 90) : glow, x + 2, y, 8, 4);
            }
        }
        int[][] anvils = {{70, 76}, {w - 110, 76}};
        for (int[] a : anvils) {                           // bigornas
            px(g, new Color(0, 0, 0, 90), a[0] + 2, a[1] + 20, 40, 4);
            px(g, iron, a[0], a[1], 40, 8);
            px(g, iron, a[0] + 12, a[1] + 8, 16, 12);
            px(g, new Color(110, 104, 100), a[0], a[1], 40, 2);
        }
    }

    /** Axioma (Fundição, final): engrenagens de latão embutidas, pilares de runas nos cantos, emissor no alto. */
    private static void axioma(Graphics2D g, int w, int h, Random r) {
        Color brass = new Color(170, 120, 60);
        Color brassDark = new Color(96, 64, 34);
        Color teal = new Color(120, 235, 225);
        for (int i = 0; i < 5; i++) {                      // engrenagens na parede de cima
            int cx = (int) (w * (0.12 + 0.19 * i));
            int rr = 18 + (i % 2) * 6;
            for (int t = 0; t < 12; t++) {
                double a = t * Math.PI / 6;
                px(g, brassDark, cx + (int) (Math.cos(a) * rr) - 3, 34 + (int) (Math.sin(a) * rr * 0.6) - 2, 6, 4);
            }
            g.setColor(brass);
            g.fillOval(cx - rr + 3, 34 - (int) (rr * 0.6) + 2, (rr - 3) * 2, (int) ((rr - 3) * 1.2));
            g.setColor(brassDark);
            g.fillOval(cx - 4, 32, 8, 5);
        }
        px(g, brassDark, w / 2 - 20, 4, 40, 52);           // emissor
        px(g, teal, w / 2 - 3, 12, 6, 36);
        int[][] corners = {{56, 76}, {w - 84, 76}, {56, h - 94}, {w - 84, h - 94}};
        for (int[] c : corners) {                          // pilares de runas (decalque no chão, rente às paredes)
            px(g, new Color(0, 0, 0, 100), c[0] + 2, c[1] + 22, 28, 4);
            px(g, brassDark, c[0], c[1], 28, 24);
            px(g, brass, c[0], c[1], 28, 3);
            px(g, teal, c[0] + 12, c[1] + 6, 4, 12);
            px(g, teal, c[0] + 8, c[1] + 10, 12, 3);
        }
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
