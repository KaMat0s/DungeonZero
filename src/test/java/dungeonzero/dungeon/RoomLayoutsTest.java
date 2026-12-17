package dungeonzero.dungeon;

import dungeonzero.entities.Direction;
import dungeonzero.utils.GameConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoomLayoutsTest {

    private static List<String[]> all() {
        List<String[]> layouts = new ArrayList<>(RoomLayouts.COMBAT_LAYOUTS);
        layouts.add(RoomLayouts.START_HALL);
        layouts.add(RoomLayouts.EXIT_HALL);
        layouts.add(RoomLayouts.TREASURE_VAULT);
        layouts.add(RoomLayouts.SPECIAL_SHRINE);
        layouts.add(RoomLayouts.BOSS_ARENA);
        return layouts;
    }

    /** Sala com portas nos 4 lados, para validar qualquer combinação de conexões. */
    private static Room withAllDoors(String[] layout) {
        Room room = Room.fromLayout(RoomType.START, layout);
        for (Direction side : Direction.values()) {
            room.addDoor(side, Room.fromLayout(RoomType.START, RoomLayouts.START_HALL));
        }
        return room;
    }

    @Test
    @DisplayName("Todos os layouts têm 30x20 e bordas sólidas fora das portas")
    void dimensions() {
        for (String[] layout : all()) {
            Room room = Room.fromLayout(RoomType.START, layout);
            assertEquals(GameConfig.ROOM_COLS, room.getCols());
            assertEquals(GameConfig.ROOM_ROWS, room.getRows());
            for (int c = 0; c < room.getCols(); c++) {
                assertTrue(room.getTile(c, 0).isWall() && room.getTile(c, room.getRows() - 1).isWall());
            }
        }
    }

    @Test
    @DisplayName("A entrada de cada porta é piso livre em todos os layouts")
    void doorApproachesAreFloor() {
        for (String[] layout : all()) {
            Room room = Room.fromLayout(RoomType.START, layout);
            for (Direction side : Direction.values()) {
                for (Point p : Door.approachTilesFor(side)) {
                    assertEquals(Tile.FLOOR, room.getTile(p.x, p.y), "Entrada bloqueada em " + p);
                }
                for (Point p : Door.tilesFor(side)) {
                    assertEquals(Tile.WALL, room.getTile(p.x, p.y), "Porta sobre tocha/obstáculo em " + p);
                }
            }
        }
    }

    @Test
    @DisplayName("Com portas nos 4 lados, todo piso e toda porta são alcançáveis")
    void everythingReachableWithAllDoors() {
        for (String[] layout : all()) {
            Room room = withAllDoors(layout);
            Point start = Door.approachTilesFor(Direction.UP).get(0);
            boolean[][] seen = new boolean[room.getRows()][room.getCols()];
            Deque<Point> queue = new ArrayDeque<>();
            queue.add(start);
            seen[start.y][start.x] = true;
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            while (!queue.isEmpty()) {
                Point p = queue.poll();
                for (int[] d : dirs) {
                    int c = p.x + d[0];
                    int r = p.y + d[1];
                    if (c >= 0 && r >= 0 && c < room.getCols() && r < room.getRows()
                            && !room.isSolid(c, r) && !seen[r][c]) {
                        seen[r][c] = true;
                        queue.add(new Point(c, r));
                    }
                }
            }
            for (int r = 0; r < room.getRows(); r++) {
                for (int c = 0; c < room.getCols(); c++) {
                    if (!room.isSolid(c, r)) {
                        assertTrue(seen[r][c], "Tile inalcançável " + c + "," + r);
                    }
                }
            }
        }
    }

    @Test
    @DisplayName("Layouts de combate têm pontos de inimigo longe das portas")
    void enemySpawnsAwayFromDoors() {
        for (String[] layout : RoomLayouts.COMBAT_LAYOUTS) {
            Room room = Room.fromLayout(RoomType.COMBAT, layout);
            assertTrue(room.getEnemySpawnTiles().size() >= 4);
            for (Point spawn : room.getEnemySpawnTiles()) {
                assertFalse(room.isSolid(spawn.x, spawn.y));
                for (Direction side : Direction.values()) {
                    for (Point door : Door.tilesFor(side)) {
                        double distance = Math.hypot(spawn.x - door.x, spawn.y - door.y);
                        assertTrue(distance >= 3, "Inimigo perto demais da porta: " + spawn);
                    }
                }
            }
        }
    }

    @Test
    @DisplayName("A sala de saída tem escadaria")
    void exitHasStairs() {
        Room exit = RoomLayouts.createExitRoom();
        boolean found = false;
        for (int r = 0; r < exit.getRows(); r++) {
            for (int c = 0; c < exit.getCols(); c++) {
                found |= exit.getTile(c, r) == Tile.STAIRS;
            }
        }
        assertTrue(found);
    }
}
