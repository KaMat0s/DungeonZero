package dungeonzero.core;

import dungeonzero.dungeon.Door;
import dungeonzero.dungeon.Floor;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomType;
import dungeonzero.dungeon.Tile;
import dungeonzero.entities.Direction;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.GoldCoin;
import dungeonzero.entities.Player;
import dungeonzero.systems.InputHandler;
import dungeonzero.utils.GameConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.awt.event.KeyEvent;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Fluxo completo do M2: iniciar, atravessar portas, ficar preso em sala de combate, derrotar inimigos,
 * coletar ouro, liberar a saída, descer de andar, morrer e reiniciar.
 */
class VerticalSliceTest {

    private static final double DT = 1 / 60.0;

    private InputHandler input;
    private GameManager game;

    @BeforeEach
    void setUp() {
        input = new InputHandler();
        game = new GameManager(input);
    }

    private void run(int frames) {
        for (int i = 0; i < frames; i++) {
            game.update(DT);
        }
    }

    private static int keyFor(Direction d) {
        return switch (d) {
            case UP -> KeyEvent.VK_W;
            case DOWN -> KeyEvent.VK_S;
            case LEFT -> KeyEvent.VK_A;
            case RIGHT -> KeyEvent.VK_D;
        };
    }

    /** Coloca o jogador junto à porta e anda em direção a ela até trocar de sala (ou desistir em 1 s). */
    private void walkThroughDoor(Direction side) {
        Point2D.Double entry = Door.entryPosition(side);
        Room before = game.getCurrentRoom();
        game.placePlayer(before, entry.x, entry.y);
        input.keyPressed(keyFor(side));
        for (int i = 0; i < 60 && game.getCurrentRoom() == before; i++) {
            game.update(DT);
        }
        input.keyReleased(keyFor(side));
    }

    private void press(int key) {
        input.keyPressed(key);
        game.update(DT);
        input.keyReleased(key);
    }

    /** Primeira seed cuja sala inicial tem porta para uma sala de combate. */
    private Map.Entry<Direction, Door> startGameWithCombatNeighbor() {
        for (long seed = 1; seed < 500; seed++) {
            game.newGame(seed);
            for (Map.Entry<Direction, Door> e : game.getCurrentRoom().getDoors().entrySet()) {
                if (e.getValue().getTarget().getType() == RoomType.COMBAT) {
                    return e;
                }
            }
        }
        throw new AssertionError("Nenhuma seed com vizinho de combate");
    }

    private void killAll(Room room) {
        for (Enemy enemy : room.getEnemies()) {
            enemy.takeDamage(10_000);
        }
    }

    @Test
    @DisplayName("Atravessar porta leva à sala vizinha, no lado oposto")
    void doorTransition() {
        Map.Entry<Direction, Door> door = startGameWithCombatNeighbor();
        Room target = door.getValue().getTarget();
        walkThroughDoor(door.getKey());
        assertSame(target, game.getCurrentRoom());
        assertTrue(target.isVisited());
        Point2D.Double expected = Door.entryPosition(door.getKey().opposite());
        assertEquals(expected.x, game.getPlayer().getX(), 1e-9);
        assertEquals(expected.y, game.getPlayer().getY(), 1e-9);
    }

    @Test
    @DisplayName("Sala de combate tranca as portas até os inimigos morrerem")
    void combatRoomLocks() {
        Map.Entry<Direction, Door> door = startGameWithCombatNeighbor();
        walkThroughDoor(door.getKey());
        Room combat = game.getCurrentRoom();
        assertTrue(combat.isLocked());
        assertTrue(game.getMessages().getText().contains("portas"));
        // Tenta voltar pela mesma porta: continua na sala.
        walkThroughDoor(door.getKey().opposite());
        assertSame(combat, game.getCurrentRoom());
    }

    @Test
    @DisplayName("Derrotar todos os inimigos limpa a sala, solta ouro e reabre as portas; ouro é coletado uma vez")
    void clearRoomAndCollectGold() {
        Map.Entry<Direction, Door> door = startGameWithCombatNeighbor();
        walkThroughDoor(door.getKey());
        Room combat = game.getCurrentRoom();
        int enemyCount = combat.getEnemies().size();
        killAll(combat);
        run(1);
        assertTrue(combat.isCleared());
        assertFalse(combat.isLocked());
        assertTrue(combat.getEnemies().isEmpty());
        assertEquals(enemyCount, combat.getCoins().size());

        int expectedGold = 0;
        for (GoldCoin coin : new ArrayList<>(combat.getCoins())) {
            expectedGold += coin.getAmount();
            game.placePlayer(combat, coin.getX(), coin.getY());
            run(1);
        }
        assertEquals(expectedGold, game.getPlayer().getGold());
        assertTrue(combat.getCoins().isEmpty());
        run(5);
        assertEquals(expectedGold, game.getPlayer().getGold(), "Ouro coletado mais de uma vez");

        walkThroughDoor(door.getKey().opposite());
        assertNotSame(combat, game.getCurrentRoom());
    }

    @Test
    @DisplayName("Inimigos derrotados não reaparecem ao voltar para a sala")
    void noRespawn() {
        Map.Entry<Direction, Door> door = startGameWithCombatNeighbor();
        walkThroughDoor(door.getKey());
        Room combat = game.getCurrentRoom();
        killAll(combat);
        run(1);
        walkThroughDoor(door.getKey().opposite());
        walkThroughDoor(door.getKey());
        assertSame(combat, game.getCurrentRoom());
        assertTrue(combat.getEnemies().isEmpty());
        assertFalse(combat.isLocked());
    }

    @Test
    @DisplayName("Saída selada até o andar ser limpo; T11 — depois desce mantendo HP e ouro")
    void stairsAndDescend() {
        game.newGame(7);
        Floor floor1 = game.getFloor();
        Room exit = floor1.getExitRoom();
        Point stairs = findStairs(exit);
        double sx = stairs.x * GameConfig.TILE_SIZE + 6;
        double sy = stairs.y * GameConfig.TILE_SIZE + 9;

        game.placePlayer(exit, sx, sy);
        press(KeyEvent.VK_E);
        assertEquals(1, game.getFloorNumber());
        assertTrue(game.getMessages().getText().contains("selada"));
        assertFalse(game.isExitUnlocked());

        for (Room room : floor1.getRooms()) {
            killAll(room);
            room.updateClearedState();
        }
        assertTrue(game.isExitUnlocked());
        game.getPlayer().takeDamage(30);
        game.getPlayer().addGold(12);

        game.placePlayer(exit, sx, sy);
        press(KeyEvent.VK_E);
        assertEquals(2, game.getFloorNumber());
        assertNotSame(floor1, game.getFloor());
        assertSame(game.getFloor().getStartRoom(), game.getCurrentRoom());
        assertEquals(70, game.getPlayer().getHp());
        assertEquals(12, game.getPlayer().getGold());
        assertEquals(GameState.PLAYING, game.getState());
    }

    @Test
    @DisplayName("O andar final (30) não tem escadaria: a descida termina nele")
    void finalFloorHasNoExit() {
        game.newGame(3);
        for (int n = 1; n < GameConfig.FINAL_FLOOR; n++) {
            Floor floor = game.getFloor();
            for (Room room : floor.getRooms()) {
                killAll(room);
                room.updateClearedState();
            }
            Point stairs = findStairs(floor.getExitRoom());
            game.placePlayer(floor.getExitRoom(), stairs.x * 32 + 6, stairs.y * 32 + 9);
            press(KeyEvent.VK_E);
        }
        assertEquals(GameConfig.FINAL_FLOOR, game.getFloorNumber());
        assertFalse(game.getFloor().hasExit());
        assertFalse(game.isExitUnlocked());
    }

    @Test
    @DisplayName("T10 — Morte: Game Over e simulação interrompida")
    void deathStopsSimulation() {
        Map.Entry<Direction, Door> door = startGameWithCombatNeighbor();
        walkThroughDoor(door.getKey());
        Room combat = game.getCurrentRoom();
        game.getPlayer().takeDamage(1000);
        run(1);
        assertEquals(GameState.GAME_OVER, game.getState());
        List<double[]> positions = new ArrayList<>();
        for (Enemy e : combat.getEnemies()) {
            positions.add(new double[]{e.getX(), e.getY()});
        }
        double time = game.getPlayTimeSeconds();
        run(60);
        for (int i = 0; i < positions.size(); i++) {
            assertEquals(positions.get(i)[0], combat.getEnemies().get(i).getX(), 1e-12);
        }
        assertEquals(time, game.getPlayTimeSeconds(), 1e-12);
    }

    @Test
    @DisplayName("T14 — Nova partida após morrer não herda estado anterior")
    void restartAfterDeath() {
        Map.Entry<Direction, Door> door = startGameWithCombatNeighbor();
        long oldSeed = game.getSeed();
        Floor oldFloor = game.getFloor();
        game.getPlayer().addGold(50);
        walkThroughDoor(door.getKey());
        game.getPlayer().takeDamage(1000);
        run(1);
        DefeatReveal.await(game);
        press(KeyEvent.VK_ENTER);
        assertEquals(GameState.PLAYING, game.getState());
        assertEquals(1, game.getFloorNumber());
        assertEquals(100, game.getPlayer().getHp());
        assertEquals(0, game.getPlayer().getGold());
        assertEquals(0, game.getEnemiesDefeated());
        assertNotSame(oldFloor, game.getFloor());
        assertNotEquals(oldSeed, game.getSeed());
        assertSame(game.getFloor().getStartRoom(), game.getCurrentRoom());
    }

    @Test
    @DisplayName("Mesma seed gera a mesma masmorra")
    void sameSeedSameDungeon() {
        game.newGame(99);
        String first = describe(game.getFloor());
        game.newGame(99);
        assertEquals(first, describe(game.getFloor()));
    }

    @Test
    @DisplayName("Golpe real pelo teclado: Espaço causa dano a um inimigo à frente")
    void attackWithKeyboard() {
        Map.Entry<Direction, Door> door = startGameWithCombatNeighbor();
        walkThroughDoor(door.getKey());
        Room combat = game.getCurrentRoom();
        Enemy target = combat.getEnemies().get(0);
        Player p = game.getPlayer();
        game.placePlayer(combat, target.getX() - p.getWidth() - 4, target.getY());
        input.keyPressed(KeyEvent.VK_D);
        game.update(DT);
        input.keyReleased(KeyEvent.VK_D);
        int before = target.getHp();
        press(KeyEvent.VK_SPACE);
        run(3);
        assertTrue(target.getHp() < before || !target.isAlive());
    }

    private static Point findStairs(Room room) {
        assertNotNull(room);
        for (int r = 0; r < room.getRows(); r++) {
            for (int c = 0; c < room.getCols(); c++) {
                if (room.getTile(c, r) == Tile.STAIRS) {
                    return new Point(c, r);
                }
            }
        }
        throw new AssertionError("Sala de saída sem escadaria");
    }

    private static String describe(Floor floor) {
        StringBuilder sb = new StringBuilder();
        for (Room room : floor.getRooms()) {
            sb.append(room.getGridX()).append(room.getGridY()).append(room.getType())
                    .append(room.getEnemies().size()).append(room.getDoors().keySet());
        }
        return sb.toString();
    }
}
