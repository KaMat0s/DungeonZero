package dungeonzero.systems;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Entity;
import dungeonzero.utils.GameConfig;

/**
 * Detecta e resolve colisões entre entidades e tiles sólidos.
 * O movimento é aplicado por eixo (X depois Y), o que permite deslizar ao longo das paredes,
 * e subdividido em passos menores que um tile, o que impede atravessar paredes com delta alto.
 */
public class CollisionSystem {

    private static final double MAX_STEP = 8.0;
    private static final double EPSILON = 1e-6;

    /**
     * Move a entidade em (dx, dy) pixels respeitando os tiles sólidos da sala.
     *
     * @return verdadeiro se o movimento foi bloqueado em algum eixo
     */
    public boolean move(Entity entity, double dx, double dy, Room room) {
        if (Double.isNaN(dx) || Double.isNaN(dy)) {
            throw new IllegalArgumentException("Deslocamento inválido (NaN)");
        }
        double largest = Math.max(Math.abs(dx), Math.abs(dy));
        if (largest == 0) {
            return false;
        }
        int steps = (int) Math.ceil(largest / MAX_STEP);
        double stepX = dx / steps;
        double stepY = dy / steps;
        boolean blocked = false;
        for (int i = 0; i < steps; i++) {
            blocked |= moveAxisX(entity, stepX, room);
            blocked |= moveAxisY(entity, stepY, room);
        }
        return blocked;
    }

    /** Verifica se o retângulo sobrepõe algum tile sólido. */
    public boolean overlapsSolid(double x, double y, double width, double height, Room room) {
        int t = GameConfig.TILE_SIZE;
        int firstCol = (int) Math.floor(x / t);
        int lastCol = (int) Math.floor((x + width - EPSILON) / t);
        int firstRow = (int) Math.floor(y / t);
        int lastRow = (int) Math.floor((y + height - EPSILON) / t);
        for (int row = firstRow; row <= lastRow; row++) {
            for (int col = firstCol; col <= lastCol; col++) {
                if (room.isSolid(col, row)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean moveAxisX(Entity e, double d, Room room) {
        if (d == 0) {
            return false;
        }
        e.setX(e.getX() + d);
        if (!overlapsSolid(e.getX(), e.getY(), e.getWidth(), e.getHeight(), room)) {
            return false;
        }
        int t = GameConfig.TILE_SIZE;
        if (d > 0) {
            int col = (int) Math.floor((e.getX() + e.getWidth() - EPSILON) / t);
            e.setX(col * t - e.getWidth());
        } else {
            int col = (int) Math.floor(e.getX() / t);
            e.setX((col + 1) * t);
        }
        return true;
    }

    private boolean moveAxisY(Entity e, double d, Room room) {
        if (d == 0) {
            return false;
        }
        e.setY(e.getY() + d);
        if (!overlapsSolid(e.getX(), e.getY(), e.getWidth(), e.getHeight(), room)) {
            return false;
        }
        int t = GameConfig.TILE_SIZE;
        if (d > 0) {
            int row = (int) Math.floor((e.getY() + e.getHeight() - EPSILON) / t);
            e.setY(row * t - e.getHeight());
        } else {
            int row = (int) Math.floor(e.getY() / t);
            e.setY((row + 1) * t);
        }
        return true;
    }
}
