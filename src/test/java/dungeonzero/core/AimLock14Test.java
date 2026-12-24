package dungeonzero.core;

import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomType;
import dungeonzero.entities.Direction;
import dungeonzero.entities.Player;
import dungeonzero.items.ItemCatalog;
import dungeonzero.systems.InputHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.event.KeyEvent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 1.4 — mira travada da besta: segurar o golpe mantém a direção e dispara sozinho quando a besta fica pronta. */
class AimLock14Test {

    private static final double DT = 1 / 60.0;

    private static GameManager arena(InputHandler input, String weapon) {
        GameManager game = new GameManager(input);
        game.newGame(9);
        Room room = game.getFloor().getRooms().stream().filter(r -> r.getType() == RoomType.COMBAT)
                .findFirst().orElseThrow();
        game.placePlayer(room, room.getWidthPx() / 2.0, room.getHeightPx() / 2.0);
        room.getEnemies().clear();
        room.addEnemy(new ResonanceIntegrationTest.TrainingDummy(70, 70)); // sala não se dá por limpa
        Player p = game.getPlayer();
        p.getInventory().forceEquip(ItemCatalog.equipment(weapon));
        p.onEquipmentChanged();
        p.setMoveInput(1, 0);
        p.setMoveInput(0, 0);
        game.update(DT);
        return game;
    }

    private static void run(GameManager game, double seconds) {
        for (double t = 0; t < seconds; t += DT) {
            game.update(DT);
        }
    }

    @Test
    @DisplayName("AL01 — Besta: segurando o golpe e andando para trás, o herói continua mirando e atira sozinho")
    void crossbowHoldKeepsAimAndFires() {
        InputHandler input = new InputHandler();
        GameManager game = arena(input, ItemCatalog.VOID_CROSSBOW);
        Player p = game.getPlayer();
        assertEquals(Direction.RIGHT, p.getFacing());
        int bolts = p.getBolts();
        double x = p.getX();
        input.keyPressed(KeyEvent.VK_SPACE);
        input.keyPressed(KeyEvent.VK_A);
        run(game, 1.3);
        assertEquals(GameState.PLAYING, game.getState());
        assertEquals(Direction.RIGHT, p.getFacing(), "mira travada: andar para a esquerda não vira o herói");
        assertTrue(p.isAimLocked());
        assertTrue(p.getX() < x - 20, "andou de costas");
        assertTrue(bolts - p.getBolts() >= 2 || p.isReloading(), "disparou sozinho mais de uma vez");
        input.keyReleased(KeyEvent.VK_SPACE);
        run(game, 0.2);
        assertEquals(GameState.PLAYING, game.getState());
        assertFalse(p.isAimLocked(), "soltar o golpe libera a mira");
        assertEquals(Direction.LEFT, p.getFacing(), "sem a trava, volta a olhar para onde anda");
        input.keyReleased(KeyEvent.VK_A);
    }

    @Test
    @DisplayName("AL02 — Armas corpo a corpo não travam a mira nem repetem o golpe ao segurar")
    void meleeUnaffected() {
        InputHandler input = new InputHandler();
        GameManager game = arena(input, ItemCatalog.IRON_SWORD);
        Player p = game.getPlayer();
        input.keyPressed(KeyEvent.VK_SPACE);
        input.keyPressed(KeyEvent.VK_A);
        run(game, 1.3);
        assertFalse(p.isAimLocked());
        assertEquals(Direction.LEFT, p.getFacing());
        assertFalse(p.isAttacking(), "segurar não encadeia golpes: só o primeiro quadro conta");
        input.keyReleased(KeyEvent.VK_SPACE);
        input.keyReleased(KeyEvent.VK_A);
    }
}
