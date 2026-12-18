package dungeonzero.core;

import dungeonzero.entities.Player;
import dungeonzero.systems.InputHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.event.KeyEvent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameManagerTest {

    private InputHandler input;
    private GameManager manager;

    @BeforeEach
    void setUp() {
        input = new InputHandler();
        manager = new GameManager(input);
        manager.newGame();
    }

    private void run(int frames, double dt) {
        for (int i = 0; i < frames; i++) {
            manager.update(dt);
        }
    }

    @Test
    @DisplayName("T01 — Nova partida inicia em PLAYING, andar 1, jogador na posição inicial")
    void newGameState() {
        assertEquals(GameState.PLAYING, manager.getState());
        assertEquals(1, manager.getFloorNumber());
        assertEquals(0, manager.getPlayTimeSeconds(), 1e-12);
        Player expected = Player.atTile(manager.getCurrentRoom().getSpawnTile().x,
                manager.getCurrentRoom().getSpawnTile().y);
        assertEquals(expected.getX(), manager.getPlayer().getX(), 1e-9);
        assertEquals(expected.getY(), manager.getPlayer().getY(), 1e-9);
    }

    @Test
    @DisplayName("T02 — Move 190 px em 1 s: base 180 + 10 da roupa de aventureiro (armadura leve)")
    void movesAtSpecSpeed() {
        double startX = manager.getPlayer().getX();
        input.keyPressed(KeyEvent.VK_D);
        run(60, 1 / 60.0);
        assertEquals(startX + 190, manager.getPlayer().getX(), 1e-6);
    }

    @Test
    @DisplayName("Movimento independe do FPS (30 vs 60 vs 144)")
    void frameRateIndependent() {
        double[] results = new double[3];
        int[] fpsValues = {30, 60, 144};
        for (int i = 0; i < fpsValues.length; i++) {
            InputHandler in = new InputHandler();
            GameManager gm = new GameManager(in);
            gm.newGame();
            in.keyPressed(KeyEvent.VK_LEFT);
            for (int f = 0; f < fpsValues[i]; f++) {
                gm.update(1.0 / fpsValues[i]);
            }
            results[i] = gm.getPlayer().getX();
        }
        assertEquals(results[0], results[1], 1e-6);
        assertEquals(results[1], results[2], 1e-6);
    }

    @Test
    @DisplayName("Bloco central da sala para o jogador vindo de baixo")
    void innerWallBlocks() {
        input.keyPressed(KeyEvent.VK_W);
        run(180, 1 / 60.0);
        // Bloco ocupa as linhas 7 e 8; a base fica em y = 9 * 32.
        assertEquals(9 * 32, manager.getPlayer().getY(), 1e-9);
    }

    @Test
    @DisplayName("Fora de PLAYING o mundo não é simulado nem o tempo contado")
    void pausedStateFreezesWorld() {
        manager.setState(GameState.PAUSED);
        double x = manager.getPlayer().getX();
        input.keyPressed(KeyEvent.VK_D);
        run(30, 1 / 60.0);
        assertEquals(x, manager.getPlayer().getX(), 1e-12);
        assertEquals(0, manager.getPlayTimeSeconds(), 1e-12);
    }

    @Test
    @DisplayName("Tempo de partida acumula em PLAYING")
    void playTimeAccumulates() {
        run(120, 1 / 60.0);
        assertEquals(2.0, manager.getPlayTimeSeconds(), 1e-9);
    }

    @Test
    @DisplayName("F3 alterna a sobreposição de depuração")
    void debugToggle() {
        assertFalse(manager.isDebugVisible());
        input.keyPressed(KeyEvent.VK_F3);
        manager.update(1 / 60.0);
        assertTrue(manager.isDebugVisible());
        input.keyReleased(KeyEvent.VK_F3);
        input.keyPressed(KeyEvent.VK_F3);
        manager.update(1 / 60.0);
        assertFalse(manager.isDebugVisible());
    }

    @Test
    @DisplayName("Reinício cria um estado novo (jogador, tempo e posição)")
    void restartResetsEverything() {
        Player before = manager.getPlayer();
        input.keyPressed(KeyEvent.VK_D);
        run(30, 1 / 60.0);
        input.releaseAll();
        manager.newGame();
        assertNotSame(before, manager.getPlayer());
        assertEquals(0, manager.getPlayTimeSeconds(), 1e-12);
        assertEquals(Player.atTile(manager.getCurrentRoom().getSpawnTile().x,
                manager.getCurrentRoom().getSpawnTile().y).getX(), manager.getPlayer().getX(), 1e-9);
    }

    @Test
    @DisplayName("Não é possível entrar em PLAYING sem partida iniciada")
    void cannotPlayWithoutGame() {
        GameManager fresh = new GameManager(new InputHandler());
        assertEquals(GameState.MENU, fresh.getState());
        assertThrows(IllegalStateException.class, () -> fresh.setState(GameState.PLAYING));
    }
}
