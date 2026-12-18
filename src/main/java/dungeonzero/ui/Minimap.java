package dungeonzero.ui;

import dungeonzero.dungeon.Floor;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomType;
import dungeonzero.entities.Direction;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.HashSet;
import java.util.Set;

/**
 * Minimapa do andar (canto superior direito, sob o painel do andar). Mostra as salas visitadas e, em contorno,
 * as vizinhas já conhecidas pelas portas. Cores: sala atual dourada, limpa cinza, com inimigos vermelha, chefe
 * vermelho-escuro, Santuário verde e a saída com um ponto claro.
 */
final class Minimap {

    static final int WIDTH = 120;
    static final int HEIGHT = 84;
    private static final int CELL = 14;
    private static final int GAP = 4;

    private static final Color CURRENT = new Color(236, 190, 92);
    private static final Color CLEARED = new Color(120, 112, 136);
    private static final Color HOSTILE = new Color(170, 60, 72);
    private static final Color BOSS = new Color(120, 20, 40);
    private static final Color SAFE = new Color(86, 170, 110);
    private static final Color UNKNOWN = new Color(70, 62, 86);
    private static final Color LINK = new Color(96, 86, 112);

    void render(Graphics2D g, Floor floor, Room current, int x, int y) {
        if (floor == null) {
            return;
        }
        HUD.drawPanel(g, x, y, WIDTH, HEIGHT);
        Set<Room> known = new HashSet<>();
        for (Room r : floor.getRooms()) {
            if (r.isVisited() || r == current) {
                known.add(r);
                for (Direction d : r.getDoors().keySet()) {
                    known.add(r.getDoors().get(d).getTarget());
                }
            }
        }
        if (current == null || known.isEmpty()) {
            return;
        }
        int cx = x + WIDTH / 2 - CELL / 2;
        int cy = y + HEIGHT / 2 - CELL / 2;
        java.awt.Shape oldClip = g.getClip();
        g.clipRect(x + 3, y + 3, WIDTH - 6, HEIGHT - 6);
        int step = CELL + GAP;
        for (Room r : known) {
            int rx = cx + (r.getGridX() - current.getGridX()) * step;
            int ry = cy + (r.getGridY() - current.getGridY()) * step;
            if (r.isVisited() || r == current) {
                g.setColor(LINK);
                for (Direction d : r.getDoors().keySet()) {
                    g.fillRect(rx + CELL / 2 - 1 + d.getDx() * (CELL / 2), ry + CELL / 2 - 1 + d.getDy() * (CELL / 2),
                            2 + Math.abs(d.getDx()) * GAP, 2 + Math.abs(d.getDy()) * GAP);
                }
            }
            boolean seen = r.isVisited() || r == current;
            Color c;
            if (r == current) {
                c = CURRENT;
            } else if (!seen) {
                c = null;
            } else if (r.getType() == RoomType.SAFE_ZONE) {
                c = SAFE;
            } else if (r.getType() == RoomType.BOSS) {
                c = r.isCleared() ? CLEARED : BOSS;
            } else {
                c = r.getType().isHostile() && !r.isCleared() ? HOSTILE : CLEARED;
            }
            if (c == null) {
                g.setColor(UNKNOWN);
                g.drawRect(rx, ry, CELL - 1, CELL - 1);
            } else {
                g.setColor(c);
                g.fillRect(rx, ry, CELL, CELL);
            }
            if (seen && r == floor.getExitRoom()) {
                g.setColor(Color.WHITE);
                g.fillRect(rx + CELL / 2 - 2, ry + CELL / 2 - 2, 4, 4);
            }
        }
        g.setClip(oldClip);
    }
}
