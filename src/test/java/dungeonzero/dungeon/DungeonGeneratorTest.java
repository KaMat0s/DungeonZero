package dungeonzero.dungeon;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Direction;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Skeleton;
import dungeonzero.utils.GameConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DungeonGeneratorTest {

    private static final int SEEDS = 300;
    private final DungeonGenerator generator = new DungeonGenerator();

    private Floor floor(int number, long seed) {
        return generator.generate(number, new Random(seed), Difficulty.NORMAL);
    }

    /** Salas alcançáveis a partir da inicial seguindo as portas. */
    private static Set<Room> reachable(Floor floor) {
        Set<Room> seen = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        Deque<Room> queue = new ArrayDeque<>();
        queue.add(floor.getStartRoom());
        seen.add(floor.getStartRoom());
        while (!queue.isEmpty()) {
            Room room = queue.poll();
            for (Door door : room.getDoors().values()) {
                if (seen.add(door.getTarget())) {
                    queue.add(door.getTarget());
                }
            }
        }
        return seen;
    }

    @Test
    @DisplayName("Andares 1–4 têm de 5 a 7 salas; o andar 5 tem 5 (mais o Santuário em todos)")
    void roomCounts() {
        for (long seed = 0; seed < SEEDS; seed++) {
            for (int n = 1; n <= 4; n++) {
                int count = floor(n, seed).getRooms().size() - 1;
                assertTrue(count >= 5 && count <= 7, "Andar " + n + " seed " + seed + ": " + count);
            }
            assertEquals(5 + 1, floor(5, seed).getRooms().size());
        }
    }

    @Test
    @DisplayName("T04 — Todas as salas e a saída são alcançáveis a partir da sala inicial")
    void everythingReachable() {
        for (long seed = 0; seed < SEEDS; seed++) {
            for (int n = 1; n <= GameConfig.FINAL_FLOOR; n++) {
                Floor f = floor(n, seed);
                Set<Room> seen = reachable(f);
                assertEquals(f.getRooms().size(), seen.size(), "Sala inacessível, seed " + seed);
                if (f.hasExit()) {
                    assertTrue(seen.contains(f.getExitRoom()));
                }
            }
        }
    }

    @Test
    @DisplayName("Saída existe nos andares 1–4 (EXIT); no 5 a saída é a arena do chefe; no 20 também; no 30 (fim) não há saída")
    void exitRules() {
        assertTrue(floor(20, 1).hasExit());
        assertFalse(floor(30, 1).hasExit());
        for (long seed = 0; seed < SEEDS; seed++) {
            for (int n = 1; n <= 4; n++) {
                Floor f = floor(n, seed);
                assertNotNull(f.getExitRoom());
                assertEquals(RoomType.EXIT, f.getExitRoom().getType());
                assertNotSame(f.getStartRoom(), f.getExitRoom());
            }
            assertEquals(RoomType.BOSS, floor(5, seed).getExitRoom().getType());
        }
    }

    @Test
    @DisplayName("Toda porta tem destino e uma porta de volta no lado oposto")
    void doorsAreReciprocal() {
        for (long seed = 0; seed < SEEDS; seed++) {
            Floor f = floor(1 + (int) (seed % 5), seed);
            for (Room room : f.getRooms()) {
                assertFalse(room.getDoors().isEmpty(), "Sala sem portas");
                for (Map.Entry<Direction, Door> e : room.getDoors().entrySet()) {
                    Room target = e.getValue().getTarget();
                    Door back = target.getDoor(e.getKey().opposite());
                    assertNotNull(back, "Porta sem retorno");
                    assertSame(room, back.getTarget());
                    for (Point p : Door.tilesFor(e.getKey())) {
                        assertEquals(Tile.DOOR, room.getTile(p.x, p.y));
                    }
                }
            }
        }
    }

    @Test
    @DisplayName("Salas de combate têm inimigos; a arena do 5º andar tem só o Guardião; inicial e saída não têm")
    void enemyPlacement() {
        for (long seed = 0; seed < SEEDS; seed++) {
            Floor f = floor(1 + (int) (seed % 5), seed);
            assertEquals(f.getNumber() == 5, f.getBossRoom() != null);
            for (Room room : f.getRooms()) {
                if (room.getType() == RoomType.COMBAT) {
                    assertTrue(room.getEnemies().size() >= 2);
                    assertTrue(room.isLocked());
                } else if (room.getType() == RoomType.BOSS) {
                    assertEquals(1, room.getEnemies().size());
                    assertTrue(room.getEnemies().get(0) instanceof dungeonzero.entities.DungeonKeeper);
                    assertTrue(room.isLocked());
                } else {
                    assertTrue(room.getEnemies().isEmpty());
                    assertFalse(room.isLocked());
                }
                for (Enemy enemy : room.getEnemies()) {
                    assertFalse(new dungeonzero.systems.CollisionSystem().overlapsSolid(
                            enemy.getX(), enemy.getY(), enemy.getWidth(), enemy.getHeight(), room));
                }
            }
        }
    }

    @Test
    @DisplayName("Os três tipos de inimigos aparecem já no andar 1")
    void allEnemyTypesOnFirstFloor() {
        Set<String> names = new HashSet<>();
        for (long seed = 0; seed < 50; seed++) {
            for (Room room : floor(1, seed).getRooms()) {
                for (Enemy enemy : room.getEnemies()) {
                    names.add(enemy.getName());
                }
            }
        }
        assertEquals(Set.of("Slime", "Skeleton", "Goblin Archer"), names);
    }

    @Test
    @DisplayName("Mesma seed gera o mesmo andar; seeds diferentes variam")
    void seedDeterminism() {
        assertEquals(signature(floor(2, 42)), signature(floor(2, 42)));
        Set<String> distinct = new HashSet<>();
        for (long seed = 0; seed < 30; seed++) {
            distinct.add(signature(floor(1, seed)));
        }
        assertTrue(distinct.size() > 10, "Pouca variação entre seeds: " + distinct.size());
    }

    @Test
    @DisplayName("Multiplicadores do andar alteram os atributos reais dos inimigos")
    void difficultyScalesEnemies() {
        Difficulty floor3 = new Difficulty(1.5, 1.3);
        Skeleton skeleton = new Skeleton(0, 0, floor3);
        assertEquals(75, skeleton.getMaxHp());
        assertEquals(13, skeleton.getAttack());
    }

    @Test
    @DisplayName("Andar fora do intervalo é rejeitado (0 e acima do último andar previsto)")
    void invalidFloor() {
        assertThrows(IllegalArgumentException.class, () -> floor(0, 1));
        assertThrows(IllegalArgumentException.class, () -> floor(31, 1));
    }

    private static String signature(Floor f) {
        StringBuilder sb = new StringBuilder();
        for (Room room : f.getRooms()) {
            sb.append(room.getGridX()).append(',').append(room.getGridY()).append(room.getType())
                    .append(room.getDoors().keySet()).append(room.getEnemies().size()).append(';');
        }
        return sb.toString();
    }
}
