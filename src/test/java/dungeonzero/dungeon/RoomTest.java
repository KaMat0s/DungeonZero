package dungeonzero.dungeon;

import dungeonzero.utils.GameConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.util.ArrayDeque;
import java.util.Deque;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoomTest {

    @Test
    @DisplayName("Sala inicial tem 30x20 tiles e ocupa a tela de referência")
    void startRoomDimensions() {
        Room room = RoomLayouts.createStartRoom();
        assertEquals(GameConfig.ROOM_COLS, room.getCols());
        assertEquals(GameConfig.ROOM_ROWS, room.getRows());
        assertEquals(GameConfig.SCREEN_WIDTH, room.getWidthPx());
        assertEquals(GameConfig.SCREEN_HEIGHT, room.getHeightPx());
        assertEquals(RoomType.START, room.getType());
    }

    @Test
    @DisplayName("Borda da sala inicial é toda sólida")
    void borderIsSolid() {
        Room room = RoomLayouts.createStartRoom();
        for (int c = 0; c < room.getCols(); c++) {
            assertTrue(room.isSolid(c, 0));
            assertTrue(room.isSolid(c, room.getRows() - 1));
        }
        for (int r = 0; r < room.getRows(); r++) {
            assertTrue(room.isSolid(0, r));
            assertTrue(room.isSolid(room.getCols() - 1, r));
        }
    }

    @Test
    @DisplayName("Posição inicial é piso e tochas são detectadas")
    void spawnAndTorches() {
        Room room = RoomLayouts.createStartRoom();
        Point spawn = room.getSpawnTile();
        assertEquals(Tile.FLOOR, room.getTile(spawn.x, spawn.y));
        assertEquals(2, room.getTorchTiles().size());
    }

    @Test
    @DisplayName("Todo piso da sala inicial é alcançável a partir da posição inicial")
    void allFloorReachable() {
        Room room = RoomLayouts.createStartRoom();
        boolean[][] seen = new boolean[room.getRows()][room.getCols()];
        Deque<Point> queue = new ArrayDeque<>();
        Point spawn = room.getSpawnTile();
        queue.add(spawn);
        seen[spawn.y][spawn.x] = true;
        while (!queue.isEmpty()) {
            Point p = queue.poll();
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] d : dirs) {
                int c = p.x + d[0];
                int r = p.y + d[1];
                if (!room.isSolid(c, r) && !seen[r][c]) {
                    seen[r][c] = true;
                    queue.add(new Point(c, r));
                }
            }
        }
        for (int r = 0; r < room.getRows(); r++) {
            for (int c = 0; c < room.getCols(); c++) {
                if (!room.isSolid(c, r)) {
                    assertTrue(seen[r][c], "Piso inalcançável em " + c + "," + r);
                }
            }
        }
    }

    @Test
    @DisplayName("Fora dos limites retorna parede")
    void outOfBoundsIsWall() {
        Room room = RoomLayouts.createStartRoom();
        assertEquals(Tile.WALL, room.getTile(-1, 5));
        assertEquals(Tile.WALL, room.getTile(5, 99));
    }

    @Test
    @DisplayName("Layouts inválidos são rejeitados")
    void invalidLayouts() {
        assertThrows(IllegalArgumentException.class,
                () -> Room.fromLayout(RoomType.START, new String[]{"###", "#P", "###"}));
        assertThrows(IllegalArgumentException.class,
                () -> Room.fromLayout(RoomType.START, new String[]{"####", "#PP#", "####"}));
        assertThrows(IllegalArgumentException.class,
                () -> Room.fromLayout(RoomType.START, new String[]{"###", "#PX", "###"}));
        assertThrows(IllegalArgumentException.class,
                () -> Room.fromLayout(RoomType.START, new String[]{}));
    }

    @Test
    @DisplayName("Sem 'P', a posição inicial padrão é o centro da sala")
    void defaultSpawnIsCenter() {
        Room room = Room.fromLayout(RoomType.COMBAT, new String[]{"#####", "#...#", "#...#", "#...#", "#####"});
        assertEquals(new Point(2, 2), room.getSpawnTile());
    }

    @Test
    @DisplayName("Porta trancada é sólida; destrancada é passável")
    void doorSolidityFollowsLock() {
        Room combat = RoomLayouts.createCombatRoom(new java.util.Random(1));
        Room other = RoomLayouts.createStartRoom();
        Room.connect(combat, dungeonzero.entities.Direction.LEFT, other);
        combat.addEnemy(new dungeonzero.entities.Slime(400, 300, dungeonzero.entities.Difficulty.NORMAL));
        assertTrue(combat.isLocked());
        assertTrue(combat.isSolid(0, 9));
        combat.getEnemies().get(0).takeDamage(999);
        assertTrue(combat.updateClearedState());
        assertFalse(combat.isLocked());
        assertFalse(combat.isSolid(0, 9));
        assertFalse(other.isSolid(29, 10), "Sala inicial nunca tranca");
    }

    @Test
    @DisplayName("Tile: símbolos e solidez")
    void tileSymbols() {
        assertFalse(Tile.fromSymbol('.').isSolid());
        assertFalse(Tile.fromSymbol('P').isSolid());
        assertTrue(Tile.fromSymbol('#').isWall());
        assertTrue(Tile.fromSymbol('T').isWall());
        assertTrue(Tile.fromSymbol('O').isSolid());
        assertFalse(Tile.PILLAR.isWall());
    }
}
