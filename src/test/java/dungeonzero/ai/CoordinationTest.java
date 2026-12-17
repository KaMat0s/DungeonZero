package dungeonzero.ai;

import dungeonzero.ai.control.AIController;
import dungeonzero.ai.coordination.AttackReservationSystem;
import dungeonzero.ai.coordination.EnemyCoordinator;
import dungeonzero.ai.core.AIConfig;
import dungeonzero.ai.core.CombatRole;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.GoblinArcher;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import dungeonzero.entities.Slime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static dungeonzero.ai.AITestSupport.Arena;
import static dungeonzero.ai.AITestSupport.px;
import static dungeonzero.ai.AITestSupport.py;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** AI25–AI26: limite de atacantes corpo a corpo e liberação das permissões de ataque. */
class CoordinationTest {

    @Test
    @DisplayName("AI25 — Coordenação limita ataques simultâneos (máx. 2 corpo a corpo no 1º andar)")
    void meleeAttackerLimit() {
        Player player = new Player(px(14), py(9));
        Arena arena = new Arena(30, AITestSupport.OPEN, player);
        List<Enemy> melee = new ArrayList<>();
        int[][] spots = {{11, 9}, {17, 9}, {14, 6}, {14, 12}, {11, 6}, {17, 12}};
        for (int i = 0; i < spots.length; i++) {
            Enemy e = i % 2 == 0 ? new Skeleton(px(spots[i][0]), py(spots[i][1]), Difficulty.NORMAL)
                    : new Slime(px(spots[i][0]), py(spots[i][1]), Difficulty.NORMAL);
            melee.add(arena.add(e));
        }
        arena.add(new GoblinArcher(px(24), py(4), Difficulty.NORMAL));
        for (Enemy e : arena.room.getEnemies()) {
            arena.alert(e);
        }
        int limit = AIConfig.DEFAULT.meleeAttackerLimit(1, arena.room.getEnemies().size());
        assertEquals(2, limit);
        int maxSimultaneous = 0;
        boolean sawWaiting = false;
        for (int f = 0; f < 60 * 15 && player.isAlive(); f++) {
            arena.step();
            int attacking = 0;
            for (Enemy e : melee) {
                if (e.isAlive() && (e.isWindingUp() || e.isStrikeReady() || e.isContactAttackActive())) {
                    attacking++;
                }
                AIController c = arena.ctl(e);
                sawWaiting |= c != null && c.getRole() == CombatRole.WAITING;
            }
            maxSimultaneous = Math.max(maxSimultaneous, attacking);
            assertTrue(arena.ai.getReservations().activeCount() <= limit);
        }
        assertTrue(maxSimultaneous <= limit, "Atacando ao mesmo tempo: " + maxSimultaneous);
        assertTrue(maxSimultaneous >= 1, "Houve ataques");
        assertTrue(sawWaiting, "Inimigos excedentes aguardam a vez");
        assertEquals(3, AIConfig.DEFAULT.meleeAttackerLimit(4, 6), "Andares finais com muitos inimigos: +1");

        // Papéis: o arqueiro dá suporte à distância e no máximo dois flanqueiam.
        EnemyCoordinator coordinator = new EnemyCoordinator();
        List<EnemyCoordinator.Participant> participants = new ArrayList<>();
        for (Enemy e : arena.room.getEnemies()) {
            participants.add(new EnemyCoordinator.Participant(e, e.isRanged(), e.distanceTo(player), 1.0, false));
        }
        coordinator.assign(participants, 2);
        int primary = 0;
        int flankers = 0;
        for (Enemy e : arena.room.getEnemies()) {
            CombatRole role = coordinator.get(e).role();
            if (e.isRanged()) {
                assertEquals(CombatRole.RANGED_SUPPORT, role);
            }
            primary += role == CombatRole.PRIMARY_ATTACKER ? 1 : 0;
            flankers += role == CombatRole.FLANKER ? 1 : 0;
        }
        assertEquals(2, primary);
        assertTrue(flankers <= 2);
    }

    @Test
    @DisplayName("AI26 — Reservas de ataque são liberadas corretamente (fim do golpe, interrupção, morte)")
    void reservationsReleased() {
        AttackReservationSystem reservations = new AttackReservationSystem();
        reservations.setLimit(2);
        Skeleton a = new Skeleton(0, 0, Difficulty.NORMAL);
        Skeleton b = new Skeleton(0, 0, Difficulty.NORMAL);
        Skeleton c = new Skeleton(0, 0, Difficulty.NORMAL);
        assertTrue(reservations.tryReserve(a));
        assertTrue(reservations.tryReserve(b));
        assertFalse(reservations.tryReserve(c));
        reservations.release(a);
        assertTrue(reservations.tryReserve(c));
        b.takeDamage(10_000);
        reservations.update(0.1);
        assertFalse(reservations.holds(b), "Morte libera a reserva");
        reservations.update(5);
        assertEquals(0, reservations.activeCount(), "Reservas esquecidas expiram");

        // No jogo: o golpe termina → recuperação → reserva liberada.
        Player player = new Player(px(10), py(8));
        Arena arena = new Arena(31, AITestSupport.OPEN, player);
        Skeleton s = arena.add(new Skeleton(px(11), py(8), Difficulty.NORMAL));
        s.setFacingLeft(true);
        boolean held = false;
        boolean releasedAfterStrike = false;
        for (int f = 0; f < 60 * 4; f++) {
            arena.step();
            boolean holds = arena.ai.getReservations().holds(s);
            if (holds) {
                held = true;
            }
            if (held && !holds && !s.isWindingUp()) {
                releasedAfterStrike = true;
                break;
            }
        }
        assertTrue(held && releasedAfterStrike);

        // Interrupção (atordoamento) durante a preparação libera a reserva.
        for (int f = 0; f < 60 * 4 && !s.isWindingUp(); f++) {
            arena.step();
        }
        assertTrue(s.isWindingUp());
        assertTrue(arena.ai.getReservations().holds(s));
        s.stun(0.3);
        arena.step();
        assertFalse(arena.ai.getReservations().holds(s), "Interrupção libera a reserva");

        // Morte com a reserva ativa.
        for (int f = 0; f < 60 * 4 && !arena.ai.getReservations().holds(s); f++) {
            arena.step();
        }
        assertTrue(arena.ai.getReservations().holds(s));
        s.takeDamage(10_000);
        arena.step();
        assertFalse(arena.ai.getReservations().holds(s));
    }
}
