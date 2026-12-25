package dungeonzero.ui;

import dungeonzero.dungeon.DungeonGenerator;
import dungeonzero.dungeon.Floor;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomType;
import dungeonzero.entities.Difficulty;
import dungeonzero.utils.GameConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** AG01 (1.4.4, §3) — Brilhos coloridos das peças das arenas: poucos, só nas arenas de chefe e longe do miolo. */
class Arena144Test {

    @Test
    @DisplayName("AG01 — Brilhos das arenas: só nas salas de chefe, no máximo 12, todos rente às paredes (o miolo e os avisos ficam limpos)")
    void glowsNearWalls() {
        DungeonGenerator gen = new DungeonGenerator();
        int t = GameConfig.TILE_SIZE;
        for (int floor = 1; floor <= 30; floor++) {
            Floor f = gen.generate(floor, new Random(1001), Difficulty.NORMAL);
            for (Room r : f.getRooms()) {
                List<ArenaRenderer.Glow> glows = ArenaRenderer.glows(r, floor, 1.0);
                if (r.getType() != RoomType.BOSS || floor % 5 != 0) {
                    assertTrue(glows.isEmpty());
                    continue;
                }
                assertFalse(glows.isEmpty(), "andar " + floor);
                assertTrue(glows.size() <= ArenaRenderer.MAX_GLOWS, "andar " + floor + ": " + glows.size());
                for (ArenaRenderer.Glow g : glows) {
                    double wall = Math.min(Math.min(g.x(), r.getWidthPx() - g.x()), Math.min(g.y(), r.getHeightPx() - g.y()));
                    assertTrue(wall <= 3.5 * t, "andar " + floor + ": brilho a " + wall + " px da parede");
                    assertTrue(g.radius() <= 80 && g.color().getAlpha() <= 110, "brilho forte demais");
                }
                assertTrue(ArenaRenderer.lights(r, floor, 1.0).size() <= 12);
            }
        }
    }
}
