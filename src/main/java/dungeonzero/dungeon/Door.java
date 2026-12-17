package dungeonzero.dungeon;

import dungeonzero.entities.Direction;
import dungeonzero.entities.Player;
import dungeonzero.utils.GameConfig;

import java.awt.Point;
import java.awt.geom.Point2D;
import java.util.List;

/**
 * Passagem em um lado da sala que leva a uma sala vizinha.
 * As posições das portas são fixas por lado, o que permite conectar qualquer layout a qualquer vizinho.
 */
public final class Door {

    private static final int T = GameConfig.TILE_SIZE;
    private static final int MID_COL = GameConfig.ROOM_COLS / 2;     // 15
    private static final int MID_ROW = GameConfig.ROOM_ROWS / 2;     // 10
    private static final int LAST_COL = GameConfig.ROOM_COLS - 1;
    private static final int LAST_ROW = GameConfig.ROOM_ROWS - 1;
    /** Profundidade, em pixels, que o jogador precisa avançar na porta para trocar de sala. */
    private static final int TRIGGER_DEPTH = 8;

    private final Direction side;
    private final Room target;

    public Door(Direction side, Room target) {
        if (side == null || target == null) {
            throw new IllegalArgumentException("Porta precisa de lado e destino");
        }
        this.side = side;
        this.target = target;
    }

    public Direction getSide() {
        return side;
    }

    public Room getTarget() {
        return target;
    }

    /** Tiles ocupados pela porta em um lado da sala (a porta superior atravessa as duas linhas de parede). */
    public static List<Point> tilesFor(Direction side) {
        return switch (side) {
            case UP -> List.of(new Point(MID_COL - 1, 0), new Point(MID_COL, 0),
                    new Point(MID_COL - 1, 1), new Point(MID_COL, 1));
            case DOWN -> List.of(new Point(MID_COL - 1, LAST_ROW), new Point(MID_COL, LAST_ROW));
            case LEFT -> List.of(new Point(0, MID_ROW - 1), new Point(0, MID_ROW));
            case RIGHT -> List.of(new Point(LAST_COL, MID_ROW - 1), new Point(LAST_COL, MID_ROW));
        };
    }

    /** Tiles de piso logo dentro da porta; os layouts devem mantê-los livres. */
    public static List<Point> approachTilesFor(Direction side) {
        return switch (side) {
            case UP -> List.of(new Point(MID_COL - 1, 2), new Point(MID_COL, 2));
            case DOWN -> List.of(new Point(MID_COL - 1, LAST_ROW - 1), new Point(MID_COL, LAST_ROW - 1));
            case LEFT -> List.of(new Point(1, MID_ROW - 1), new Point(1, MID_ROW));
            case RIGHT -> List.of(new Point(LAST_COL - 1, MID_ROW - 1), new Point(LAST_COL - 1, MID_ROW));
        };
    }

    /** Posição (canto da caixa de colisão) onde o jogador aparece ao entrar pela porta deste lado. */
    public static Point2D.Double entryPosition(Direction side) {
        double centeredX = MID_COL * T - Player.HITBOX_WIDTH / 2.0;
        double centeredY = MID_ROW * T - Player.HITBOX_HEIGHT / 2.0;
        return switch (side) {
            case UP -> new Point2D.Double(centeredX, 2 * T + 6);
            case DOWN -> new Point2D.Double(centeredX, (LAST_ROW - 1) * T + T - Player.HITBOX_HEIGHT - 6);
            case LEFT -> new Point2D.Double(T + 6, centeredY);
            case RIGHT -> new Point2D.Double((LAST_COL - 1) * T + T - Player.HITBOX_WIDTH - 6, centeredY);
        };
    }

    /**
     * Verifica se o jogador avançou o suficiente na porta do lado indicado para trocar de sala.
     * Como os limites da sala são sólidos, só é possível chegar a essas coordenadas por uma porta aberta.
     */
    public static boolean isCrossing(Direction side, Player player) {
        return switch (side) {
            case UP -> player.getY() < T + TRIGGER_DEPTH;
            case DOWN -> player.getY() + player.getHeight() > LAST_ROW * T + TRIGGER_DEPTH;
            case LEFT -> player.getX() < TRIGGER_DEPTH;
            case RIGHT -> player.getX() + player.getWidth() > LAST_COL * T + T - TRIGGER_DEPTH;
        };
    }
}
