package dungeonzero.combat;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.Slime;
import dungeonzero.items.Attribute;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static dungeonzero.combat.CombatTestSupport.DT;
import static dungeonzero.combat.CombatTestSupport.face;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** X11 — Acerto crítico vindo do atributo do jogador. */
class CriticalHitTest {

    private CombatSystem combat;
    private Room room;
    private Player player;
    private CombatTestSupport.Recorder events;

    /** Gerador que conta os sorteios e devolve sempre o mesmo valor. */
    private static final class FixedRandom extends Random {
        private final double value;
        int draws;

        FixedRandom(double value) {
            this.value = value;
        }

        @Override
        public double nextDouble() {
            draws++;
            return value;
        }
    }

    @BeforeEach
    void setUp() {
        combat = CombatTestSupport.combat(ResonanceConfig.DEFAULT);
        room = CombatTestSupport.arena();
        player = new Player(100, 180);
        events = new CombatTestSupport.Recorder();
        face(player, 1, 0);
    }

    private void swingAtSlime() {
        Enemy slime = new Slime(player.getX() + player.getWidth() + 6, player.getY(), Difficulty.NORMAL);
        room.addEnemy(slime);
        assertTrue(combat.tryPlayerAttack(player));
        for (int i = 0; i < 12; i++) {
            player.update(DT);
            combat.update(DT, player, room, events);
        }
    }

    @Test
    @DisplayName("X11a — Sem chance de crítico (base): nenhum crítico e o gerador nem é usado")
    void noChanceNoDraw() {
        FixedRandom random = new FixedRandom(0.0);
        combat.setCritRandom(random);
        swingAtSlime();
        assertEquals(List.of(10), events.enemyDamage);
        assertTrue(events.criticalDamage.isEmpty());
        assertEquals(0, random.draws);
    }

    @Test
    @DisplayName("X11b — Golpe crítico multiplica o dano pelo dano crítico e avisa o ouvinte")
    void criticalMultiplies() {
        player.getAttributes().addLevelBonus(Attribute.CRIT_CHANCE, 0.2, 0);
        FixedRandom random = new FixedRandom(0.1);
        combat.setCritRandom(random);
        swingAtSlime();
        assertEquals(1, random.draws, "um sorteio por golpe");
        assertEquals(List.of(15), events.enemyDamage, "10 × 1,5");
        assertEquals(List.of(15), events.criticalDamage);
    }

    @Test
    @DisplayName("X11c — Sorteio acima da chance não é crítico")
    void missedRoll() {
        player.getAttributes().addLevelBonus(Attribute.CRIT_CHANCE, 0.2, 0);
        combat.setCritRandom(new FixedRandom(0.5));
        swingAtSlime();
        assertEquals(List.of(10), events.enemyDamage);
        assertTrue(events.criticalDamage.isEmpty());
    }
}
