package dungeonzero.dungeon;

import dungeonzero.entities.EliteModifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** EL09–EL10 — Sorteio de elites por andar. */
class EliteRollTest {

    private static Set<EliteModifier> seen(int floor, boolean commanderTaken) {
        Set<EliteModifier> seen = EnumSet.noneOf(EliteModifier.class);
        Random random = new Random(7);
        for (int i = 0; i < 400; i++) {
            EliteModifier m = DungeonGenerator.rollElite(floor, random, commanderTaken);
            if (m != null) {
                seen.add(m);
            }
        }
        return seen;
    }

    @Test
    @DisplayName("EL09 — Modificadores liberados aos poucos: 6 Guardião/Frenético, 7 Corrompido, 8 Comandante, 9 todos")
    void unlockByFloor() {
        assertNull(DungeonGenerator.rollElite(5, new Random(1), false));
        assertEquals(EnumSet.of(EliteModifier.GUARDIAN, EliteModifier.FRENZIED), seen(6, false));
        assertTrue(seen(7, false).contains(EliteModifier.CORRUPTED));
        assertFalse(seen(7, false).contains(EliteModifier.COMMANDER));
        assertTrue(seen(8, false).contains(EliteModifier.COMMANDER));
        assertEquals(EnumSet.complementOf(EnumSet.of(EliteModifier.TEMPERED)), seen(9, false));
        // 1.2: o Temperado é exclusivo da Fundição (21+).
        assertFalse(seen(20, false).contains(EliteModifier.TEMPERED));
        assertEquals(EnumSet.allOf(EliteModifier.class), seen(21, false));
    }

    @Test
    @DisplayName("EL10 — No máximo um Comandante por sala")
    void singleCommander() {
        assertFalse(seen(12, true).contains(EliteModifier.COMMANDER));
    }
}
