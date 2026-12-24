package dungeonzero.ai;

import dungeonzero.ai.behavior.ActionToken;
import dungeonzero.ai.behavior.BehaviorEvent;
import dungeonzero.ai.behavior.PlayStyle;
import dungeonzero.ai.behavior.PlayerBehaviorTracker;
import dungeonzero.ai.control.AIController;
import dungeonzero.ai.core.AIConfig;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.memory.DungeonMemory;
import dungeonzero.ai.memory.StrategyHistory;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import dungeonzero.entities.Slime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static dungeonzero.ai.AITestSupport.Arena;
import static dungeonzero.ai.AITestSupport.Ids;
import static dungeonzero.ai.AITestSupport.Style;
import static dungeonzero.ai.AITestSupport.px;
import static dungeonzero.ai.AITestSupport.py;
import static dungeonzero.ai.AITestSupport.simulate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** AI12–AI14 e AI46: memória individual, coletiva, reinício e limites de armazenamento. */
class MemoryTest {

    /** Combate curto em que o jogador ataca de forma agressiva perto de inimigos atentos. */
    private static void aggressiveCombat(Arena arena, double seconds) {
        AITestSupport.face(arena.player, 1, 0);
        int frames = (int) (seconds * 60);
        int next = 0;
        for (int i = 0; i < frames; i++) {
            // um golpe a cada meio segundo; se a recuperação do fim da sequência (1.3) ainda corre, tenta no quadro
            // seguinte
            if (i >= next && arena.player.beginAttack()) {
                next = i + 30;
            }
            arena.step();
        }
    }

    @Test
    @DisplayName("AI12 — Memória individual é removida após a morte do inimigo")
    void individualMemoryRemovedOnDeath() {
        Player player = new Player(px(10), py(8));
        Arena arena = new Arena(3, AITestSupport.OPEN, player);
        arena.combatEnabled = false;
        Skeleton a = arena.add(new Skeleton(px(14), py(8), Difficulty.NORMAL));
        Skeleton b = arena.add(new Skeleton(px(14), py(11), Difficulty.NORMAL));
        arena.alert(a);
        arena.alert(b);
        AIController ca = arena.ctl(a);
        ca.getMemory().getHistory().record(Strategy.ATTACK, true);
        ca.getMemory().recordHitReceived(5, true);
        assertNotNull(ca);

        a.takeDamage(10_000);
        arena.step();
        assertNull(arena.ctl(a), "Controlador (memória individual) descartado");
        assertNotNull(arena.ctl(b));
        assertFalse(arena.ai.getReservations().holds(a));
        assertEquals(1, arena.ai.getControllers().size());

        // O resultado do inimigo morto entra no histórico do combate (memória coletiva), não fica preso nele.
        b.takeDamage(10_000);
        arena.step();
        assertEquals(1, arena.ai.getDungeonMemory().getStrategies().successes(Strategy.ATTACK));
        assertTrue(arena.ai.getControllers().isEmpty());
    }

    @Test
    @DisplayName("AI13 — Memória coletiva é preservada entre andares (e só é atualizada no fim do combate)")
    void collectiveMemoryAcrossFloors() {
        Player player = new Player(px(10), py(8));
        Arena arena = new Arena(4, AITestSupport.OPEN, player);
        arena.combatEnabled = false;
        Slime slime = arena.add(new Slime(px(13), py(8), Difficulty.NORMAL));
        arena.alert(slime);
        aggressiveCombat(arena, 12);
        assertTrue(arena.ai.getTracker().getAttacks() >= 20);
        assertEquals(0, arena.ai.getDungeonMemory().getCombatsObserved(),
                "Durante o combate nada é compartilhado instantaneamente");

        arena.ai.setFloor(2);
        DungeonMemory memory = arena.ai.getDungeonMemory();
        assertEquals(1, memory.getCombatsObserved());
        assertTrue(memory.getProfile().aggression() > 0.3, "Perfil do combate consolidado");
        double aggression = memory.getProfile().aggression();

        arena.ai.setFloor(3);
        assertEquals(1, arena.ai.getDungeonMemory().getCombatsObserved());
        assertEquals(aggression, arena.ai.getDungeonMemory().getProfile().aggression(), 1e-12);

        // Um inimigo novo nasce com a predisposição coletiva (atenuada pelo pouco conhecimento).
        Arena next = arena;
        Slime fresh = new Slime(px(20), py(8), Difficulty.NORMAL);
        next.room.addEnemy(fresh);
        next.step();
        AIController c = next.ctl(fresh);
        assertTrue(c.getPrior().confidence() > 0);
        assertEquals(memory.knowledge(), c.getPrior().confidence(), 1e-9);
    }

    @Test
    @DisplayName("AI14 — Nova partida reinicia todas as memórias")
    void newGameResets() {
        Player player = new Player(px(10), py(8));
        Arena arena = new Arena(5, AITestSupport.OPEN, player);
        arena.combatEnabled = false;
        Slime slime = arena.add(new Slime(px(13), py(8), Difficulty.NORMAL));
        arena.alert(slime);
        aggressiveCombat(arena, 6);
        arena.ai.setFloor(2);
        assertTrue(arena.ai.getDungeonMemory().getCombatsObserved() > 0);
        assertTrue(arena.ai.getStatistics().getDecisions() > 0);

        arena.ai.newGame(99);
        assertEquals(0, arena.ai.getDungeonMemory().getCombatsObserved());
        assertEquals(PlayStyle.UNKNOWN, arena.ai.getDungeonMemory().getProfile().dominant());
        assertEquals(0, arena.ai.getTracker().getAttacks());
        assertEquals(0, arena.ai.getStatistics().getDecisions());
        assertTrue(arena.ai.getControllers().isEmpty());
        assertEquals(1, arena.ai.getFloor());
        assertEquals(0, arena.ai.getTime(), 0);
        assertEquals(0, arena.ai.getPendingObservations());
    }

    @Test
    @DisplayName("AI46 — Históricos respeitam limites de armazenamento")
    void historyLimits() {
        PlayerBehaviorTracker tracker = new PlayerBehaviorTracker(AIConfig.DEFAULT);
        Ids ids = new Ids();
        for (int i = 0; i < 2000; i++) {
            tracker.record(BehaviorEvent.directional(BehaviorEvent.Type.ATTACK, ids.get(), i * 0.01, 1, 0, 30));
        }
        assertTrue(tracker.getPatterns().size() <= AIConfig.DEFAULT.historyLimit());
        assertEquals(2000, tracker.getAttacks(), "Totais continuam corretos");
        // Identificadores antigos saem da janela de deduplicação (memória limitada).
        assertTrue(tracker.record(BehaviorEvent.directional(BehaviorEvent.Type.ATTACK, 1, 30, 1, 0, 30)));

        StrategyHistory history = new StrategyHistory();
        for (int i = 0; i < 500; i++) {
            history.record(Strategy.FLANK, i % 3 == 0);
        }
        assertTrue(history.attempts(Strategy.FLANK) <= StrategyHistory.CAP);
        assertEquals(1 / 3.0, history.successRate(Strategy.FLANK), 0.12);

        // Memória imediata: a janela também é limitada no tempo.
        double t = simulate(tracker, Style.EVASIVE, 40, 30, ids);
        for (ActionToken token : tracker.getPatterns().tokens()) {
            assertTrue(token.isDodge() || token == ActionToken.APPROACH || token == ActionToken.RETREAT, token.name());
        }
        tracker.update(0.01, t + 20);
        assertEquals(0, tracker.getPatterns().size());
    }
}
