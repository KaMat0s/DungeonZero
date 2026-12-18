package dungeonzero.core;

import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomType;
import dungeonzero.entities.Enemy;
import dungeonzero.systems.InputHandler;
import dungeonzero.ui.LevelUpLayout;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Rectangle;
import java.awt.event.KeyEvent;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** X08–X10, X13 — Experiência e evolução dentro da partida. */
class LevelUpIntegrationTest {

    private static final double DT = 1 / 60.0;
    private InputHandler input;
    private GameManager game;

    @BeforeEach
    void setUp() {
        input = new InputHandler();
        game = new GameManager(input);
        game.newGame(21);
    }

    private void run(int frames) {
        for (int i = 0; i < frames; i++) {
            game.update(DT);
        }
    }

    private void press(int key) {
        input.keyPressed(key);
        game.update(DT);
        input.keyReleased(key);
    }

    private Room combatRoomWithEnemies() {
        for (Room room : game.getFloor().getRooms()) {
            if (room.getType() == RoomType.COMBAT && room.getEnemies().size() >= 2) {
                game.placePlayer(room, 15 * 32 + 6, 10 * 32 + 9);
                return room;
            }
        }
        throw new AssertionError("sem sala de combate com inimigos");
    }

    private void killAll(Room room) {
        for (Enemy e : room.getEnemies()) {
            e.takeDamage(100_000);
        }
    }

    @Test
    @DisplayName("X08 — Derrotar inimigos e limpar a sala sem dano dá XP (inimigos + sala + desafio)")
    void xpFromRoom() {
        Room room = combatRoomWithEnemies();
        int expected = 0;
        for (Enemy e : room.getEnemies()) {
            expected += game.getExperience().forEnemy(e, 1, false);
        }
        expected += game.getExperience().forRoomClear(1) + game.getExperience().forNoDamageChallenge(1);
        killAll(room);
        game.update(DT);
        assertEquals(expected, game.getPlayer().getProgress().getTotalXp());
        assertTrue(game.getPlayer().getProgress().getLevel() >= 2);
    }

    @Test
    @DisplayName("X13 — Levar dano na sala tira o bônus do desafio")
    void noChallengeAfterDamage() {
        Room room = combatRoomWithEnemies();
        int expected = game.getExperience().forRoomClear(1);
        for (Enemy e : room.getEnemies()) {
            expected += game.getExperience().forEnemy(e, 1, false);
        }
        game.getPlayer().takeDamage(5);
        killAll(room);
        game.update(DT);
        assertEquals(expected, game.getPlayer().getProgress().getTotalXp());
    }

    @Test
    @DisplayName("X09 — A escolha só abre sem inimigos vivos; congela o mundo; teclado e mouse escolhem")
    void levelUpFlow() {
        Room room = combatRoomWithEnemies();
        game.getExperience().grant(game.getPlayer().getProgress(), 200);
        int pending = game.getPlayer().getProgress().getPendingLevelUps();
        assertTrue(pending >= 2);
        run(30);
        assertEquals(GameState.PLAYING, game.getState(), "com inimigos vivos a escolha espera");
        killAll(room);
        for (int i = 0; i < 120 && game.getState() != GameState.LEVEL_UP; i++) {
            game.update(DT);
        }
        assertEquals(GameState.LEVEL_UP, game.getState());
        int pendingAtOpen = game.getPlayer().getProgress().getPendingLevelUps();
        double time = game.getPlayTimeSeconds();
        press(KeyEvent.VK_ENTER);
        assertEquals(GameState.LEVEL_UP, game.getState(), "confirmação imediata é ignorada");
        assertEquals(pendingAtOpen, game.getPlayer().getProgress().getPendingLevelUps());
        run(30);
        assertEquals(time, game.getPlayTimeSeconds(), 1e-12, "mundo congelado");
        press(KeyEvent.VK_RIGHT);
        assertEquals(1, game.getLevelUp().getSelected());
        int before = game.getPlayer().getProgress().getPendingLevelUps();
        press(KeyEvent.VK_ENTER);
        game.update(DT);
        assertEquals(before - 1, game.getPlayer().getProgress().getPendingLevelUps());
        assertEquals(GameState.LEVEL_UP, game.getState(), "próximo nível pendente abre em seguida");
        run(30);
        Rectangle card = LevelUpLayout.card(2, game.getLevelUp().getChoices().size());
        input.mouseClicked(card.x + 10, card.y + 10);
        game.update(DT);
        assertEquals(before - 2, game.getPlayer().getProgress().getPendingLevelUps());
    }

    @Test
    @DisplayName("X10 — Nova partida recomeça nível, XP e melhorias")
    void resetOnNewGame() {
        game.getExperience().grant(game.getPlayer().getProgress(), 500);
        game.getPlayer().getAttributes().addLevelBonus(dungeonzero.items.Attribute.ATTACK, 4, 0);
        game.newGame(22);
        assertEquals(1, game.getPlayer().getProgress().getLevel());
        assertEquals(0, game.getPlayer().getProgress().getTotalXp());
        assertEquals(10, game.getPlayer().getAttack());
    }

    @Test
    @DisplayName("X14 — A tela de evolução é desenhada")
    void renders() {
        Room room = combatRoomWithEnemies();
        game.getExperience().grant(game.getPlayer().getProgress(), 60);
        killAll(room);
        run(60); // passa a transição de entrada no andar
        assertEquals(GameState.LEVEL_UP, game.getState());
        GamePanel panel = new GamePanel(game, new dungeonzero.utils.AssetManager());
        assertDoesNotThrow(panel::renderFrame);
    }
}
