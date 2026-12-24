package dungeonzero.dungeon;

import dungeonzero.ai.navigation.NavigationPath;
import dungeonzero.ai.navigation.NavigationSystem;
import dungeonzero.entities.Direction;
import dungeonzero.entities.Enemy;
import dungeonzero.items.Chest;
import dungeonzero.systems.LevelSystem;
import dungeonzero.utils.GameConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * LR01–LR05 — Layouts novos da 1.4.1: regras de geometria, assimetria e diferença dos antigos, e geração procedural
 * com várias sementes (conectividade, recompensas, inimigos navegáveis, cada layout só no próprio bioma).
 */
class RoomLayouts141Test {

    private static final int T = GameConfig.TILE_SIZE;
    private static final long[] SEEDS = {1, 7, 42, 141, 2026, 9001, 31337, 77777};

    private static boolean[][] solidMask(String[] layout) {
        Room room = Room.fromLayout(RoomType.COMBAT, layout);
        boolean[][] m = new boolean[room.getRows()][room.getCols()];
        for (int r = 0; r < room.getRows(); r++) {
            for (int c = 0; c < room.getCols(); c++) {
                m[r][c] = room.isSolid(c, r);
            }
        }
        return m;
    }

    private static Room withAllDoors(String[] layout) {
        Room room = Room.fromLayout(RoomType.COMBAT, layout);
        for (Direction side : Direction.values()) {
            room.addDoor(side, Room.fromLayout(RoomType.START, RoomLayouts.START_HALL));
        }
        return room;
    }

    /** Tiles alcançáveis a partir de um ponto de piso (4 vizinhos). */
    private static boolean[][] reach(Room room, Point start) {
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
                if (c >= 0 && r >= 0 && c < room.getCols() && r < room.getRows() && !room.isSolid(c, r) && !seen[r][c]) {
                    seen[r][c] = true;
                    queue.add(new Point(c, r));
                }
            }
        }
        return seen;
    }

    @Test
    @DisplayName("LR01 — Layouts 1.4.1: 30x20, portas livres, todo piso alcançável, passagens com 2+ blocos, 6+ pontos de inimigo longe das portas")
    void geometryRules() {
        assertEquals(8, RoomLayouts.LAYOUTS_141.size());
        for (String[] layout : RoomLayouts.LAYOUTS_141) {
            Room room = withAllDoors(layout);
            assertEquals(GameConfig.ROOM_COLS, room.getCols());
            assertEquals(GameConfig.ROOM_ROWS, room.getRows());
            Room plain = Room.fromLayout(RoomType.COMBAT, layout);
            for (Direction side : Direction.values()) {
                for (Point p : Door.approachTilesFor(side)) {
                    assertEquals(Tile.FLOOR, plain.getTile(p.x, p.y), "entrada bloqueada em " + p);
                }
                for (Point p : Door.tilesFor(side)) {
                    assertEquals(Tile.WALL, plain.getTile(p.x, p.y), "porta sobre tocha/obstáculo em " + p);
                }
            }
            boolean[][] seen = reach(room, Door.approachTilesFor(Direction.UP).get(0));
            for (int r = 0; r < room.getRows(); r++) {
                for (int c = 0; c < room.getCols(); c++) {
                    if (room.isSolid(c, r)) {
                        continue;
                    }
                    assertTrue(seen[r][c], "inalcançável " + c + "," + r);
                    boolean wide = false;
                    for (int oc = -1; oc <= 0 && !wide; oc++) {
                        for (int or = -1; or <= 0 && !wide; or++) {
                            wide = !room.isSolid(c + oc, r + or) && !room.isSolid(c + oc + 1, r + or)
                                    && !room.isSolid(c + oc, r + or + 1) && !room.isSolid(c + oc + 1, r + or + 1);
                        }
                    }
                    assertTrue(wide, "passagem de um bloco só em " + c + "," + r);
                }
            }
            assertFalse(plain.isSolid(plain.getSpawnTile().x, plain.getSpawnTile().y), "ponto de surgimento no piso");
            assertTrue(plain.getEnemySpawnTiles().size() >= 6);
            for (Point spawn : plain.getEnemySpawnTiles()) {
                for (Direction side : Direction.values()) {
                    for (Point door : Door.tilesFor(side)) {
                        assertTrue(Math.hypot(spawn.x - door.x, spawn.y - door.y) >= 3, "inimigo perto da porta " + spawn);
                    }
                }
            }
        }
    }

    @Test
    @DisplayName("LR02 — Assimetria e identidade: cada layout novo difere do próprio espelho e de todos os outros layouts do jogo")
    void asymmetricAndDistinct() {
        List<String[]> others = new ArrayList<>(RoomLayouts.COMBAT_LAYOUTS);
        others.addAll(RoomLayouts.FOUNDRY_COMBAT_LAYOUTS);
        for (String[] layout : RoomLayouts.LAYOUTS_141) {
            boolean[][] m = solidMask(layout);
            int mirror = 0;
            for (int r = 0; r < m.length; r++) {
                for (int c = 0; c < m[r].length; c++) {
                    mirror += m[r][c] != m[r][m[r].length - 1 - c] ? 1 : 0;
                }
            }
            assertTrue(mirror >= 20, "assimetria " + mirror + " em " + layout[4]);
            for (String[] other : others) {
                if (other == layout) {
                    continue;
                }
                boolean[][] o = solidMask(other);
                int diff = 0;
                for (int r = 0; r < m.length; r++) {
                    for (int c = 0; c < m[r].length; c++) {
                        diff += m[r][c] != o[r][c] ? 1 : 0;
                    }
                }
                assertTrue(diff >= 20, "parecido demais com outro layout: " + diff);
            }
        }
    }

    @Test
    @DisplayName("LR03 — Geração com várias sementes (30 andares): salas conectadas, saída alcançável, baús e inimigos em piso alcançável")
    void proceduralGeneration() {
        DungeonGenerator generator = new DungeonGenerator();
        LevelSystem levels = new LevelSystem();
        Map<String, Set<Biome>> seenIn = new HashMap<>();
        for (long seed : SEEDS) {
            for (int n = 1; n <= GameConfig.FINAL_FLOOR; n++) {
                Floor floor = generator.generate(n, new Random(seed * 31 + n), levels.difficultyFor(n));
                Biome biome = Biome.of(n);
                // Grafo de salas: todas alcançáveis a partir da inicial.
                Set<Room> visited = new HashSet<>();
                Deque<Room> queue = new ArrayDeque<>();
                queue.add(floor.getStartRoom());
                visited.add(floor.getStartRoom());
                while (!queue.isEmpty()) {
                    for (Door d : queue.poll().getDoors().values()) {
                        if (visited.add(d.getTarget())) {
                            queue.add(d.getTarget());
                        }
                    }
                }
                assertEquals(floor.getRooms().size(), visited.size(), "sala isolada: semente " + seed + " andar " + n);
                for (Room room : floor.getRooms()) {
                    if (room.getType() == RoomType.COMBAT) {
                        seenIn.computeIfAbsent(room.getLayoutName(), k -> new HashSet<>()).add(biome);
                    }
                    if (room.getDoors().isEmpty()) {
                        continue;
                    }
                    Direction any = room.getDoors().keySet().iterator().next();
                    boolean[][] seen = reach(room, Door.approachTilesFor(any).get(0));
                    for (Direction side : room.getDoors().keySet()) {
                        for (Point p : Door.approachTilesFor(side)) {
                            assertTrue(seen[p.y][p.x], "porta sem caminho: " + room.getLayoutName());
                        }
                    }
                    for (Chest chest : room.getChests()) {
                        assertTrue(seen[chest.getRow()][chest.getCol()] || seen[chest.getRow() + 1][chest.getCol()],
                                "baú inalcançável");
                    }
                    for (Enemy e : room.getEnemies()) {
                        int c = (int) Math.floor(e.getCenterX() / T);
                        int r = (int) Math.floor((e.getY() + e.getHeight() - 1) / T);
                        assertFalse(room.isSolid(c, r), "inimigo dentro de obstáculo em " + room.getLayoutName());
                        assertTrue(seen[r][c] || e.isStructure(), "inimigo isolado em " + room.getLayoutName());
                    }
                    for (int r = 0; r < room.getRows(); r++) {
                        for (int c = 0; c < room.getCols(); c++) {
                            if (room.getTile(c, r) == Tile.STAIRS) {
                                assertTrue(seen[r][c], "escadaria inalcançável");
                            }
                        }
                    }
                }
            }
        }
        // Cada layout novo aparece, e só no próprio bioma.
        Map<String, Biome> home = Map.of("ossuário", Biome.CRYPTS, "galeria de nichos", Biome.CRYPTS,
                "fenda", Biome.CAVERNS, "câmara de cristais", Biome.CAVERNS, "túneis", Biome.CAVERNS,
                "rochedo", Biome.CAVERNS, "linha de montagem", Biome.FOUNDRY, "galpão em L", Biome.FOUNDRY);
        for (Map.Entry<String, Biome> e : home.entrySet()) {
            assertNotNull(seenIn.get(e.getKey()), "layout nunca sorteado: " + e.getKey());
            assertEquals(Set.of(e.getValue()), seenIn.get(e.getKey()), e.getKey());
        }
    }

    @Test
    @DisplayName("LR04 — Navegação dos inimigos: de cada ponto de inimigo há caminho até cada porta nos layouts novos")
    void enemyNavigation() {
        for (String[] layout : RoomLayouts.LAYOUTS_141) {
            Room room = withAllDoors(layout);
            for (Point spawn : room.getEnemySpawnTiles()) {
                for (Direction side : Direction.values()) {
                    Point door = Door.approachTilesFor(side).get(0);
                    NavigationSystem nav = new NavigationSystem(1000);
                    nav.beginFrame();
                    NavigationPath path = nav.findPath(room, spawn.x * T + T / 2.0, spawn.y * T + T / 2.0,
                            door.x * T + T / 2.0, door.y * T + T / 2.0, null);
                    assertNotNull(path);
                    assertTrue(path.isComplete(), "sem caminho de " + spawn + " até a porta " + side);
                }
            }
        }
    }

    @Test
    @DisplayName("LR05 — Sem obstáculo cobrindo a frente das portas: três blocos de corredor livres a partir de cada entrada")
    void doorLanesClear() {
        for (String[] layout : RoomLayouts.LAYOUTS_141) {
            Room room = Room.fromLayout(RoomType.COMBAT, layout);
            for (int k = 0; k < 3; k++) {
                for (int c : new int[]{14, 15}) {
                    assertFalse(room.isSolid(c, 2 + k), "porta de cima");
                    assertFalse(room.isSolid(c, 18 - k), "porta de baixo");
                }
                for (int r : new int[]{9, 10}) {
                    assertFalse(room.isSolid(1 + k, r), "porta da esquerda");
                    assertFalse(room.isSolid(28 - k, r), "porta da direita");
                }
            }
        }
    }
}
