package dungeonzero.core;

import dungeonzero.audio.MusicManager;
import dungeonzero.audio.MusicState;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomType;
import dungeonzero.entities.Player;
import dungeonzero.systems.InputHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Point;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** MU09: a música segue o jogo (menu, exploração, combate, Santuário, chefes da Fundição, derrota). */
class MusicIntegrationTest {

    private static final double DT = 1 / 60.0;

    private static void enter(GameManager g, Room room) {
        Point s = room.getSpawnTile();
        Player at = Player.atTile(s.x, s.y);
        g.placePlayer(room, at.getX(), at.getY());
        g.update(DT);
    }

    @Test
    @DisplayName("MU09 — Estados e temas no jogo: menu, exploração, combate, Santuário, Varkos, Axioma e derrota")
    void followsGame() {
        GameManager g = new GameManager(new InputHandler());
        g.update(DT);
        assertEquals(MusicState.MENU, g.getMusic().getState());
        g.newGame(41);
        while (g.getFloorNumber() < 21) {
            g.advanceFloor();
        }
        g.forceState(GameState.PLAYING);
        g.update(DT);
        assertEquals(MusicManager.Theme.FOUNDRY, g.getMusic().getTheme());
        assertEquals(MusicState.EXPLORATION, g.getMusic().getState());
        for (Room r : g.getFloor().getRooms()) {
            if (r.getType() == RoomType.COMBAT && !r.getEnemies().isEmpty()) {
                enter(g, r);
                break;
            }
        }
        g.update(DT);
        MusicState combat = g.getMusic().getState();
        assertEquals(true, combat == MusicState.COMBAT || combat == MusicState.INTENSE, combat.name());
        for (Room r : g.getFloor().getRooms()) {
            if (r.isSafeZone()) {
                enter(g, r);
                break;
            }
        }
        assertEquals(MusicState.SAFE, g.getMusic().getState());
        while (g.getFloorNumber() < 25) {
            g.advanceFloor();
        }
        g.forceState(GameState.PLAYING);
        enter(g, g.getFloor().getBossRoom());
        assertEquals(MusicManager.Theme.VARKOS, g.getMusic().getTheme());
        assertEquals(MusicState.MINIBOSS, g.getMusic().getState());
        while (g.getFloorNumber() < 30) {
            g.advanceFloor();
        }
        g.forceState(GameState.PLAYING);
        enter(g, g.getFloor().getBossRoom());
        assertEquals(MusicManager.Theme.AXIOMA, g.getMusic().getTheme());
        assertEquals(MusicState.BOSS, g.getMusic().getState());
        g.getPlayer().takeDamage(1_000_000);
        for (int i = 0; i < 600 && g.getState() != GameState.GAME_OVER; i++) {
            g.update(DT);
        }
        g.update(DT);
        assertEquals(MusicState.DEFEAT, g.getMusic().getState());
        assertFalse(g.getMusic().isPlaying(), "sem tela (testes), nenhuma linha de áudio é aberta");
    }
}
