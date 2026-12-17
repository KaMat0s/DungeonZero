package dungeonzero.ai;

import dungeonzero.ai.behavior.ActionToken;
import dungeonzero.ai.behavior.BehaviorEvent;
import dungeonzero.ai.behavior.BehaviorPattern;
import dungeonzero.ai.behavior.PlayStyle;
import dungeonzero.ai.behavior.PlayerBehaviorProfile;
import dungeonzero.ai.behavior.PlayerBehaviorTracker;
import dungeonzero.ai.core.AIConfig;
import dungeonzero.combat.ResonanceCombination;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Direction;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static dungeonzero.ai.AITestSupport.Ids;
import static dungeonzero.ai.AITestSupport.Style;
import static dungeonzero.ai.AITestSupport.simulate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** AI01–AI11: observação do jogador, padrões e perfil comportamental. */
class BehaviorObservationTest {

    private final PlayerBehaviorTracker tracker = new PlayerBehaviorTracker(AIConfig.DEFAULT);
    private final Ids ids = new Ids();

    @Test
    @DisplayName("AI01 — Ações reais do jogador são registradas corretamente (estado do jogador e eventos de combate)")
    void realActionsRecorded() {
        Player player = new Player(AITestSupport.px(5), AITestSupport.py(8));
        AITestSupport.Arena arena = new AITestSupport.Arena(1, AITestSupport.OPEN, player);
        arena.add(new Skeleton(AITestSupport.px(9), AITestSupport.py(8), Difficulty.NORMAL));
        arena.combatEnabled = false;
        AITestSupport.face(player, 1, 0);
        arena.step();

        assertTrue(player.beginAttack());
        arena.run(0.5);
        player.startDodge(0, -1, false);
        arena.run(0.6);
        player.setBlocking(true);
        arena.run(0.5);
        player.setBlocking(false);
        arena.run(0.2);
        arena.ai.onPerfectDodge();
        arena.ai.onSpecialUsed(ResonanceCombination.CRIMSON_RUPTURE);

        PlayerBehaviorTracker t = arena.ai.getTracker();
        assertEquals(1, t.getAttacks());
        assertEquals(1, t.getDodges());
        assertEquals(1, t.getBlocks());
        assertEquals(0.5, t.getAverageBlockTime(), 0.05);
        assertEquals(1, t.getPerfectDodges());
        assertEquals(1, t.getSpecials());
        assertEquals(1, t.getSpecialUses(ResonanceCombination.CRIMSON_RUPTURE));
        assertEquals(1, (int) t.getDodgeDirections().get(Direction.UP));
        assertTrue(t.getAverageAttackDistance() > 0, "Distância do ataque ao inimigo mais próximo registrada");
    }

    @Test
    @DisplayName("AI02 — Eventos duplicados não são contabilizados")
    void duplicatesIgnored() {
        assertTrue(tracker.record(BehaviorEvent.of(BehaviorEvent.Type.BLOCK_SUCCESS, 77, 1.0)));
        assertFalse(tracker.record(BehaviorEvent.of(BehaviorEvent.Type.BLOCK_SUCCESS, 77, 1.1)));
        assertTrue(tracker.record(BehaviorEvent.of(BehaviorEvent.Type.BLOCK_SUCCESS, 78, 1.2)));
        assertEquals(2, tracker.getBlockSuccesses());

        // Golpe segurado por vários quadros conta uma vez; vários inimigos atingidos pelo mesmo golpe, um acerto.
        Player player = new Player(AITestSupport.px(5), AITestSupport.py(8));
        AITestSupport.Arena arena = new AITestSupport.Arena(1, AITestSupport.OPEN, player);
        Skeleton a = arena.add(new Skeleton(AITestSupport.px(6), AITestSupport.py(8), Difficulty.NORMAL));
        Skeleton b = arena.add(new Skeleton(AITestSupport.px(6), AITestSupport.py(9), Difficulty.NORMAL));
        arena.combatEnabled = false;
        arena.step();
        player.beginAttack();
        arena.run(0.3);
        arena.ai.onPlayerAttackLanded(a);
        arena.ai.onPlayerAttackLanded(b);
        arena.ai.onBlockSuccess(500);
        arena.ai.onBlockSuccess(500);
        assertEquals(1, arena.ai.getTracker().getAttacks());
        assertEquals(1, arena.ai.getTracker().getAttacksLanded());
        assertEquals(1, arena.ai.getTracker().getBlockSuccesses());
    }

    @Test
    @DisplayName("AI03 — Padrões ofensivos repetitivos são identificados (n-gramas com confiança)")
    void offensivePattern() {
        double t = 0;
        for (int i = 0; i < 5; i++) {
            tracker.record(BehaviorEvent.directional(BehaviorEvent.Type.ATTACK, ids.get(), t, 1, 0, 40));
            tracker.record(BehaviorEvent.directional(BehaviorEvent.Type.ATTACK, ids.get(), t + 0.4, 1, 0, 40));
            tracker.record(BehaviorEvent.directional(BehaviorEvent.Type.DODGE, ids.get(), t + 0.8, -1, 0, 0));
            t += 1.2;
        }
        tracker.update(0.01, t);
        BehaviorPattern pattern = tracker.currentPattern();
        assertNotNull(pattern);
        assertTrue(pattern.tokens().contains(ActionToken.ATTACK));
        assertTrue(pattern.confidence() >= 0.5, "Confiança: " + pattern.confidence());
        assertTrue(pattern.describe().contains("ataque"));
        assertEquals(ActionToken.ATTACK, tracker.getPatterns().predictNext().token(),
                "Depois de uma esquiva, o próximo passo previsto é um ataque");
    }

    @Test
    @DisplayName("AI04 — Padrões defensivos repetitivos são identificados")
    void defensivePattern() {
        double t = 0;
        for (int i = 0; i < 5; i++) {
            tracker.record(BehaviorEvent.of(BehaviorEvent.Type.BLOCK_START, ids.get(), t));
            tracker.record(BehaviorEvent.of(BehaviorEvent.Type.BLOCK_END, ids.get(), t + 0.6));
            tracker.record(BehaviorEvent.directional(BehaviorEvent.Type.ATTACK, ids.get(), t + 0.8, 1, 0, 40));
            t += 1.5;
        }
        tracker.update(0.01, t);
        BehaviorPattern pattern = tracker.currentPattern();
        assertNotNull(pattern);
        assertTrue(pattern.tokens().contains(ActionToken.BLOCK), pattern.describe());
        assertTrue(pattern.confidence() >= 0.5);
    }

    @Test
    @DisplayName("AI05 — Direções recorrentes de esquiva são identificadas")
    void dodgeDirection() {
        double t = 0;
        for (int i = 0; i < 8; i++) {
            double dx = i % 4 == 3 ? 1 : -1;
            tracker.record(BehaviorEvent.directional(BehaviorEvent.Type.DODGE, ids.get(), t, dx, 0, 0));
            t += 0.9;
        }
        PlayerBehaviorTracker.DirectionTendency tendency = tracker.dodgeTendency();
        assertNotNull(tendency);
        assertEquals(Direction.LEFT, tendency.direction());
        assertEquals(0.75, tendency.share(), 0.02);

        PlayerBehaviorTracker balanced = new PlayerBehaviorTracker(AIConfig.DEFAULT);
        Direction[] dirs = {Direction.LEFT, Direction.RIGHT, Direction.UP, Direction.DOWN};
        for (int i = 0; i < 8; i++) {
            balanced.record(BehaviorEvent.directional(BehaviorEvent.Type.DODGE, ids.get(), i, dirs[i % 4].getDx(),
                    dirs[i % 4].getDy(), 0));
        }
        assertNull(balanced.dodgeTendency(), "Esquivas variadas não geram tendência");
    }

    @Test
    @DisplayName("AI06 — O perfil agressivo é calculado corretamente")
    void aggressiveProfile() {
        simulate(tracker, Style.AGGRESSIVE, 0, 30, ids);
        PlayerBehaviorProfile p = tracker.profile();
        assertEquals(PlayStyle.AGGRESSIVE, p.dominant());
        assertTrue(p.aggression() > 0.6, "agressividade " + p.aggression());
        assertTrue(p.defense() < 0.2 && p.evasion() < 0.35);
    }

    @Test
    @DisplayName("AI07 — O perfil defensivo é calculado corretamente")
    void defensiveProfile() {
        simulate(tracker, Style.DEFENSIVE, 0, 30, ids);
        PlayerBehaviorProfile p = tracker.profile();
        assertEquals(PlayStyle.DEFENSIVE, p.dominant());
        assertTrue(p.defense() > 0.6, "defesa " + p.defense());
        assertTrue(p.aggression() < p.defense());
    }

    @Test
    @DisplayName("AI08 — O perfil evasivo é calculado corretamente")
    void evasiveProfile() {
        simulate(tracker, Style.EVASIVE, 0, 30, ids);
        PlayerBehaviorProfile p = tracker.profile();
        assertEquals(PlayStyle.EVASIVE, p.dominant());
        assertTrue(p.evasion() > 0.6, "evasão " + p.evasion());
    }

    @Test
    @DisplayName("AI09 — O perfil muda quando o jogador altera sua estratégia")
    void profileChanges() {
        double t = simulate(tracker, Style.AGGRESSIVE, 0, 30, ids);
        double aggressionBefore = tracker.profile().aggression();
        assertEquals(PlayStyle.AGGRESSIVE, tracker.profile().dominant());
        simulate(tracker, Style.DEFENSIVE, t, 60, ids);
        PlayerBehaviorProfile p = tracker.profile();
        assertEquals(PlayStyle.DEFENSIVE, p.dominant());
        assertTrue(p.aggression() < aggressionBefore * 0.75 && p.aggression() < p.defense(),
                "A agressividade antiga perdeu peso: " + aggressionBefore + " → " + p.aggression());
    }

    @Test
    @DisplayName("AI10 — Observações insuficientes não geram conclusões precipitadas")
    void insufficientObservations() {
        for (int i = 0; i < 4; i++) {
            tracker.record(BehaviorEvent.directional(BehaviorEvent.Type.ATTACK, ids.get(), i * 0.5, 1, 0, 30));
        }
        PlayerBehaviorProfile p = tracker.profile();
        assertTrue(p.confidence() < 1);
        assertEquals(PlayStyle.UNKNOWN, p.dominant());
        assertTrue(p.aggression() < 0.5, "Pontuação atenuada pela confiança: " + p.aggression());
    }

    @Test
    @DisplayName("AI11 — Memórias antigas perdem influência (decaimento e memória imediata de 10 s)")
    void oldMemoriesFade() {
        double t = simulate(tracker, Style.AGGRESSIVE, 0, 20, ids);
        double before = tracker.profile().aggression();
        assertNotNull(tracker.currentPattern());
        for (int i = 0; i < 60 * 60; i++) {
            tracker.update(1 / 60.0, t + i / 60.0);
        }
        PlayerBehaviorProfile after = tracker.profile();
        assertTrue(after.aggression() < before * 0.5, before + " → " + after.aggression());
        assertTrue(after.confidence() < 1, "Sem novas observações a confiança cai");
        assertNull(tracker.currentPattern(), "Padrões com mais de 10 s saem da memória imediata");
        assertEquals(0, tracker.getPatterns().size());
        assertNotEquals(0, tracker.getAttacks(), "Os totais da partida (estatísticas) são preservados");
    }
}
