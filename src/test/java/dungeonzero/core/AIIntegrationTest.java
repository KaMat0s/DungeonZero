package dungeonzero.core;

import dungeonzero.ai.AIReport;
import dungeonzero.ai.AISystem;
import dungeonzero.ai.control.AIController;
import dungeonzero.dungeon.Floor;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomType;
import dungeonzero.entities.DungeonKeeper;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.systems.InputHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** AI43–AI45, AI49 e AI50: IA integrada ao jogo (pausa, salas inativas, estatísticas e partida completa). */
class AIIntegrationTest {

    private static final double DT = 1 / 60.0;
    private InputHandler input;
    private GameManager manager;

    @BeforeEach
    void setUp() {
        input = new InputHandler();
        manager = new GameManager(input);
        manager.newGame(2024);
    }

    /** Entra na primeira sala de combate do andar, no centro dela. */
    private Room enterCombatRoom() {
        for (Room room : manager.getFloor().getRooms()) {
            if (room.getType() == RoomType.COMBAT) {
                Point spawn = room.getSpawnTile();
                Player at = Player.atTile(spawn.x, spawn.y);
                manager.placePlayer(room, at.getX(), at.getY());
                return room;
            }
        }
        throw new IllegalStateException("Andar sem sala de combate");
    }

    private void run(double seconds) {
        for (int i = 0; i < Math.round(seconds / DT); i++) {
            manager.update(DT);
        }
    }

    private static List<double[]> snapshot(Room room, AISystem ai) {
        List<double[]> out = new ArrayList<>();
        for (Enemy e : room.getEnemies()) {
            AIController c = ai.getController(e);
            out.add(new double[]{e.getX(), e.getY(), e.getHp(), e.getAttackCooldown(), e.getWindupProgress(),
                    c == null ? -1 : c.getState().ordinal(), c == null ? -1 : c.getStrategy().ordinal()});
        }
        return out;
    }

    private static void assertSame(List<double[]> a, List<double[]> b) {
        assertEquals(a.size(), b.size());
        for (int i = 0; i < a.size(); i++) {
            for (int j = 0; j < a.get(i).length; j++) {
                assertEquals(a.get(i)[j], b.get(i)[j], 0, "valor " + j + " do inimigo " + i);
            }
        }
    }

    @Test
    @DisplayName("AI43 — Pausa congela a inteligência artificial")
    void frozenWhilePaused() {
        Room room = enterCombatRoom();
        run(1.5);
        AISystem ai = manager.getAI();
        assertFalse(ai.getControllers().isEmpty());
        input.keyPressed(KeyEvent.VK_ESCAPE);
        manager.update(DT);
        input.keyReleased(KeyEvent.VK_ESCAPE);
        assertEquals(GameState.PAUSED, manager.getState());
        List<double[]> before = snapshot(room, ai);
        double time = ai.getTime();
        int decisions = ai.getStatistics().getDecisions();
        int projectiles = room.getProjectiles().size();
        run(5);
        assertSame(before, snapshot(room, ai));
        assertEquals(time, ai.getTime(), 0);
        assertEquals(decisions, ai.getStatistics().getDecisions());
        assertEquals(projectiles, room.getProjectiles().size());
    }

    @Test
    @DisplayName("AI44 — Inventário congela a inteligência artificial (estado INVENTORY)")
    void frozenInInventory() {
        Room room = enterCombatRoom();
        run(1.5);
        AISystem ai = manager.getAI();
        manager.forceState(GameState.INVENTORY);
        List<double[]> before = snapshot(room, ai);
        double time = ai.getTime();
        run(5);
        assertSame(before, snapshot(room, ai));
        assertEquals(time, ai.getTime(), 0);
        manager.forceState(GameState.PLAYING);
        run(0.5);
        assertTrue(ai.getTime() > time, "Volta a funcionar ao retomar");
    }

    @Test
    @DisplayName("AI45 — Salas inativas não executam decisões desnecessárias")
    void inactiveRoomsNotProcessed() {
        Room active = enterCombatRoom();
        List<Room> others = new ArrayList<>();
        List<double[]> positions = new ArrayList<>();
        for (Room room : manager.getFloor().getRooms()) {
            if (room != active && room.getType() == RoomType.COMBAT) {
                others.add(room);
                for (Enemy e : room.getEnemies()) {
                    positions.add(new double[]{e.getX(), e.getY(), e.getAttackCooldown()});
                }
            }
        }
        assertFalse(others.isEmpty());
        run(4);
        AISystem ai = manager.getAI();
        int i = 0;
        for (Room room : others) {
            for (Enemy e : room.getEnemies()) {
                assertNull(ai.getController(e), "Sem cérebro para inimigos de outra sala");
                assertEquals(positions.get(i)[0], e.getX(), 0);
                assertEquals(positions.get(i)[1], e.getY(), 0);
                assertEquals(positions.get(i)[2], e.getAttackCooldown(), 0);
                i++;
            }
        }
        for (AIController c : ai.getControllers()) {
            assertTrue(active.getEnemies().contains(c.getEnemy()));
        }
    }

    @Test
    @DisplayName("AI49 — Estatísticas apresentam informações reais")
    void statisticsFromRealData() {
        assertTrue(manager.getAI().buildReport().get(0).contains("dados insuficientes"),
                "Sem dados, o relatório não inventa conclusões");
        Room room = enterCombatRoom();
        Enemy first = room.getEnemies().get(0);
        manager.getPlayer().setPosition(first.getX() - 26, first.getY()); // perto de um inimigo: combate real
        int attacks = 0;
        for (int f = 0; f < 60 * 12 && manager.getState() == GameState.PLAYING; f++) {
            if (f % 30 == 0) {
                input.keyPressed(KeyEvent.VK_SPACE);
                attacks++;
            } else if (f % 30 == 2) {
                input.keyReleased(KeyEvent.VK_SPACE);
            }
            manager.update(DT);
        }
        AISystem ai = manager.getAI();
        assertEquals(manager.getStatistics().getValidAttacks() > 0, ai.getTracker().getAttacksLanded() > 0);
        assertTrue(ai.getTracker().getAttacks() <= attacks && ai.getTracker().getAttacks() >= attacks / 2,
                "Ataques observados " + ai.getTracker().getAttacks() + " de " + attacks + " teclas");
        int strategyTotal = 0;
        for (dungeonzero.ai.core.Strategy s : dungeonzero.ai.core.Strategy.values()) {
            strategyTotal += ai.getStatistics().getStrategyUses(s);
        }
        assertTrue(strategyTotal > 0 && strategyTotal <= ai.getStatistics().getDecisions(),
                "Usos contam as estratégias adotadas (no máximo uma por decisão): " + strategyTotal);
        List<String> report = ai.buildReport();
        String counts = report.stream().filter(l -> l.startsWith("Ataques:")).findFirst().orElseThrow();
        assertTrue(counts.contains("Ataques: " + ai.getTracker().getAttacks() + " "), counts);
        assertEquals(AIReport.TITLE, "O QUE A MASMORRA APRENDEU SOBRE VOCÊ");

        // Fim da partida: o combate em andamento é consolidado para o relatório.
        for (int f = 0; f < 120 && manager.getState() == GameState.PLAYING; f++) {
            manager.getPlayer().takeDamage(10_000);
            manager.update(DT);
        }
        assertEquals(GameState.GAME_OVER, manager.getState());
        assertTrue(ai.getDungeonMemory().getCombatsObserved() >= 1);
        assertTrue(ai.buildReport().stream().anyMatch(l -> l.startsWith("Combates registrados pela masmorra: ")
                && !l.endsWith(": 0")));
    }

    @Test
    @DisplayName("AI50 — Sistema não compromete funcionalidades anteriores (partida aleatória, chefe e vitória)")
    void fullRun() {
        Random random = new Random(5);
        int[] keys = {KeyEvent.VK_W, KeyEvent.VK_A, KeyEvent.VK_S, KeyEvent.VK_D, KeyEvent.VK_SPACE,
                KeyEvent.VK_Q, KeyEvent.VK_SHIFT, KeyEvent.VK_E};
        assertDoesNotThrow(() -> {
            for (int f = 0; f < 60 * 60; f++) {
                if (f % 12 == 0) {
                    int key = keys[random.nextInt(keys.length)];
                    if (random.nextBoolean()) {
                        input.keyPressed(key);
                    } else {
                        input.keyReleased(key);
                    }
                }
                if (manager.getState() == GameState.GAME_OVER) {
                    input.keyPressed(KeyEvent.VK_ENTER);
                    manager.update(DT);
                    input.keyReleased(KeyEvent.VK_ENTER);
                }
                manager.update(DT);
            }
        });

        // Último andar: a arena do Guardião existe, tranca as portas e a vitória vem da derrota dele.
        manager.newGame(77);
        for (int i = 0; i < 4; i++) {
            manager.advanceFloor();
        }
        Floor floor = manager.getFloor();
        assertEquals(5, floor.getNumber());
        assertEquals(5, manager.getAI().getFloor());
        Room boss = floor.getBossRoom();
        assertNotNull(boss);
        DungeonKeeper keeper = (DungeonKeeper) boss.getEnemies().get(0);
        Point spawn = boss.getSpawnTile();
        Player at = Player.atTile(spawn.x, spawn.y);
        manager.placePlayer(boss, at.getX(), at.getY());
        assertTrue(boss.isLocked());
        run(2);
        assertNotNull(manager.getAI().getController(keeper));
        keeper.takeDamage((int) (keeper.getMaxHp() * 0.55));
        run(0.2);
        assertEquals(2, keeper.getPhase());
        assertTrue(manager.getSound().getRequested() >= 1, "Mudança de fase com retorno sonoro");
        keeper.takeDamage(keeper.getMaxHp() * 2);
        manager.update(DT);
        assertTrue(manager.getState() != GameState.VICTORY, "o Guardião abre o caminho; a campanha segue até o 30");
        assertFalse(boss.getItems().isEmpty(), "recompensa garantida do chefe");
        for (int i = 5; i < 20; i++) {
            manager.advanceFloor();
        }
        manager.forceState(GameState.PLAYING); // a escolha de nível pendente fica para depois
        Room arena = manager.getFloor().getBossRoom();
        dungeonzero.entities.Enemy malakar = arena.getEnemies().get(0);
        assertTrue(malakar instanceof dungeonzero.entities.caverns.Malakar);
        Point s2 = arena.getSpawnTile();
        Player at2 = Player.atTile(s2.x, s2.y);
        manager.placePlayer(arena, at2.getX(), at2.getY());
        run(1);
        malakar.takeDamage(malakar.getMaxHp() * 2);
        for (int i = 0; i < 120 && manager.getState() != GameState.VICTORY; i++) {
            manager.update(DT);
        }
        assertTrue(manager.getState() != GameState.VICTORY, "Malakar não encerra mais a campanha");
        assertTrue(manager.getFloor().hasExit(), "depois de Malakar, a escada leva ao andar 21");
        // 1.2: a vitória final vem de Axioma, no andar 30.
        for (int i = 20; i < 30; i++) {
            manager.advanceFloor();
        }
        manager.forceState(GameState.PLAYING);
        assertEquals(30, manager.getFloorNumber());
        assertFalse(manager.getFloor().hasExit(), "o andar 30 não tem escada: termina em Axioma");
        Room core = manager.getFloor().getBossRoom();
        dungeonzero.entities.Enemy axioma = core.getEnemies().get(0);
        assertTrue(axioma instanceof dungeonzero.entities.foundry.Axioma);
        Point s3 = core.getSpawnTile();
        Player at3 = Player.atTile(s3.x, s3.y);
        manager.placePlayer(core, at3.getX(), at3.getY());
        run(1);
        axioma.takeDamage(axioma.getMaxHp() * 2);
        for (int i = 0; i < 120 && manager.getState() != GameState.VICTORY; i++) {
            manager.update(DT);
        }
        assertEquals(GameState.VICTORY, manager.getState(), "derrotar Axioma encerra a campanha com vitória");
        assertFalse(manager.getAI().buildReport().isEmpty());
        input.keyPressed(KeyEvent.VK_ENTER);
        manager.update(DT);
        assertEquals(GameState.PLAYING, manager.getState());
        assertEquals(1, manager.getFloorNumber());
        assertEquals(0, manager.getAI().getDungeonMemory().getCombatsObserved(), "Nova partida zera a memória");
    }
}
