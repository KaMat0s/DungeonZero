package dungeonzero.systems;

import dungeonzero.dungeon.Room;
import dungeonzero.utils.GameConfig;

/**
 * Verifica se há visão livre entre dois pontos, amostrando o segmento a cada poucos pixels.
 * Paredes, pilares e portas trancadas bloqueiam a visão.
 */
public final class LineOfSight {

    private static final double STEP = 6.0;

    private LineOfSight() {
    }

    public static boolean isClear(Room room, double x0, double y0, double x1, double y1) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        double length = Math.hypot(dx, dy);
        int steps = Math.max(1, (int) Math.ceil(length / STEP));
        int t = GameConfig.TILE_SIZE;
        for (int i = 0; i <= steps; i++) {
            double px = x0 + dx * i / steps;
            double py = y0 + dy * i / steps;
            if (room.isSolid((int) Math.floor(px / t), (int) Math.floor(py / t))) {
                return false;
            }
        }
        return true;
    }
}
