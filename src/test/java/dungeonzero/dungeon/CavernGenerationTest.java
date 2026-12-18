package dungeonzero.dungeon;

import dungeonzero.entities.DungeonKeeper;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.GoblinArcher;
import dungeonzero.entities.Skeleton;
import dungeonzero.entities.Slime;
import dungeonzero.entities.caverns.CrystalBug;
import dungeonzero.systems.LevelSystem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Z06–Z08 — Geração das Cavernas: espécies, bandos, perigos e Criptas intactas. */
class CavernGenerationTest {

    private final DungeonGenerator generator = new DungeonGenerator();
    private final LevelSystem levels = new LevelSystem();

    private Floor floor(int n, long seed) {
        return generator.generate(n, new Random(seed), levels.difficultyFor(n));
    }

    private static boolean isCrypt(Enemy e) {
        return e.getClass() == Slime.class || e.getClass() == Skeleton.class || e.getClass() == GoblinArcher.class
                || e instanceof DungeonKeeper;
    }

    @Test
    @DisplayName("Z06 — Andares 6 a 9: só inimigos das Cavernas, regiões contaminadas e Crystal Bugs em bando")
    void cavernFloors() {
        Set<String> species = new HashSet<>();
        for (int n = 6; n <= 9; n++) {
            for (long seed = 1; seed <= 6; seed++) {
                for (Room room : floor(n, seed).getRooms()) {
                    if (room.getType() != RoomType.COMBAT) {
                        continue;
                    }
                    assertFalse(room.getHazards().isEmpty(), "sala de combate sem corrupção no andar " + n);
                    int bugs = 0;
                    for (Enemy e : room.getEnemies()) {
                        assertFalse(isCrypt(e), e.getName() + " no andar " + n);
                        species.add(e.getClass().getSimpleName());
                        bugs += e instanceof CrystalBug ? 1 : 0;
                    }
                    assertEquals(0, bugs % CrystalBug.GROUP_SIZE, "bugs em bandos de três");
                }
            }
        }
        assertTrue(species.size() >= 9, "quase todas as espécies aparecem: " + species);
    }

    @Test
    @DisplayName("Z07 — Criptas (1 a 5): nenhuma corrupção nem inimigo das Cavernas")
    void cryptsUntouched() {
        for (int n = 1; n <= 5; n++) {
            for (Room room : floor(n, 3).getRooms()) {
                assertTrue(room.getHazards().isEmpty());
                for (Enemy e : room.getEnemies()) {
                    assertTrue(isCrypt(e), e.getName());
                }
            }
        }
    }

    @Test
    @DisplayName("Z08 — Inimigos importantes entram aos poucos: sem Sentinel antes do 9º, sem Stalker antes do 8º")
    void progressiveRoster() {
        assertEquals(0, CavernRoster.weight("sentinel", 8), 1e-9);
        assertTrue(CavernRoster.weight("sentinel", 9) > 0);
        assertEquals(0, CavernRoster.weight("stalker", 7), 1e-9);
        assertTrue(CavernRoster.weight("knight", 15) > CavernRoster.weight("knight", 7));
        assertTrue(CavernRoster.weight("slime", 20) < CavernRoster.weight("slime", 6));
    }
}
