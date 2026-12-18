package dungeonzero.core;

import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomType;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Player;
import dungeonzero.entities.caverns.CorruptedSlime;
import dungeonzero.systems.InputHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Z09–Z10 — Cavernas dentro do jogo: poça do Corrupted Slime e corrupção ao pisar na região contaminada. */
class CavernIntegrationTest {

    private static final double DT = 1 / 60.0;

    @Test
    @DisplayName("Z09 — Corrupted Slime derrotado deixa uma poça de corrupção; pisar nela enche a barra")
    void slimePool() {
        GameManager game = new GameManager(new InputHandler());
        game.newGame(33);
        for (int i = 1; i < 6; i++) {
            game.advanceFloor();
        }
        assertEquals(6, game.getFloorNumber());
        Room room = null;
        for (Room r : game.getFloor().getRooms()) {
            if (r.getType() == RoomType.COMBAT) {
                room = r;
                break;
            }
        }
        Player at = Player.atTile(15, 10);
        game.placePlayer(room, at.getX(), at.getY());
        room.getHazards().clear();
        room.getEnemies().clear();
        CorruptedSlime slime = new CorruptedSlime(at.getX() + 4, at.getY() + 2, Difficulty.NORMAL);
        room.addEnemy(slime);
        CorruptedSlime other = new CorruptedSlime(60, 60, Difficulty.NORMAL);
        room.addEnemy(other); // mantém a sala em combate
        for (int i = 0; i < 40; i++) {
            game.update(DT);
        }
        slime.takeDamage(10_000);
        game.update(DT);
        Hazard pool = room.getHazards().stream().filter(h -> h.getKind() == Hazard.Kind.POOL).findFirst()
                .orElseThrow();
        Player p = game.getPlayer();
        p.setPosition(pool.getX() - p.getWidth() / 2.0, pool.getY() - p.getHeight() + 2);
        for (int i = 0; i < 30; i++) {
            game.update(DT);
            p.heal(100);
        }
        assertTrue(p.getCorruption().getValue() > 0);
    }
}
