package dungeonzero.ai;

import dungeonzero.ai.behavior.PlayStyle;
import dungeonzero.ai.behavior.PlayerBehaviorProfile;
import dungeonzero.ai.control.AIController;
import dungeonzero.ai.core.AIConfig;
import dungeonzero.ai.core.AIState;
import dungeonzero.ai.core.CombatRole;
import dungeonzero.ai.core.Personality;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.AIContext;
import dungeonzero.ai.decision.AIDecision;
import dungeonzero.ai.decision.AdaptiveWeightSystem;
import dungeonzero.ai.decision.UtilityEvaluator;
import dungeonzero.ai.enemies.SkeletonAI;
import dungeonzero.ai.enemies.SlimeAI;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import dungeonzero.entities.Slime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static dungeonzero.ai.AITestSupport.Arena;
import static dungeonzero.ai.AITestSupport.DT;
import static dungeonzero.ai.AITestSupport.px;
import static dungeonzero.ai.AITestSupport.py;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** AI27–AI33, AI47 e AI48: Utility AI, pesos adaptativos, limites de reação e reprodutibilidade. */
class DecisionTest {

    private static final PlayerBehaviorProfile EVASIVE =
            new PlayerBehaviorProfile(0.1, 0.05, 0.8, 0.1, 0, 1);

    /** Contexto de combate corpo a corpo com o jogador ao alcance. */
    static AIContext context(PlayerBehaviorProfile profile, boolean canAttack, boolean canGuard, double adaptation) {
        return new AIContext(30, 1.0, true, canAttack, canGuard, true, true, CombatRole.PRIMARY_ATTACKER, 0,
                profile, null, null, false, false, false, 0, 0, 0, 0, false, false, false, false, false,
                adaptation, true, false, false, 1);
    }

    @Test
    @DisplayName("AI27 — Estratégias bem-sucedidas aumentam sua utilidade")
    void successRaisesUtility() {
        UtilityEvaluator evaluator = new UtilityEvaluator(AITestSupport.NO_NOISE);
        AdaptiveWeightSystem weights = new AdaptiveWeightSystem(AIConfig.DEFAULT);
        SkeletonAI skeleton = new SkeletonAI();
        AIContext ctx = context(EVASIVE, true, true, 0.7); // 5º andar
        double before = evaluator.evaluate(skeleton, ctx, Personality.NEUTRAL, weights, PlayStyle.EVASIVE, null,
                new Random(1)).scores().get(Strategy.FEINT);
        for (int i = 0; i < 4; i++) {
            weights.reward(Strategy.FEINT, PlayStyle.EVASIVE, true, 1);
        }
        AIDecision after = evaluator.evaluate(skeleton, ctx, Personality.NEUTRAL, weights, PlayStyle.EVASIVE, null,
                new Random(1));
        assertTrue(weights.get(Strategy.FEINT, PlayStyle.EVASIVE) > 1.4);
        assertTrue(after.scores().get(Strategy.FEINT) > before + 0.2,
                before + " → " + after.scores().get(Strategy.FEINT));
        assertEquals(Strategy.FEINT, after.strategy(), "A finta bem-sucedida passa a ser a escolha");
        assertTrue(after.adapted(), "Escolha diferente da que seria feita sem aprendizado");
    }

    @Test
    @DisplayName("AI28 — Estratégias malsucedidas reduzem sua utilidade")
    void failureLowersUtility() {
        UtilityEvaluator evaluator = new UtilityEvaluator(AITestSupport.NO_NOISE);
        AdaptiveWeightSystem weights = new AdaptiveWeightSystem(AIConfig.DEFAULT);
        SlimeAI slime = new SlimeAI();
        AIContext ctx = context(EVASIVE, true, false, 0.55);
        double before = evaluator.evaluate(slime, ctx, Personality.NEUTRAL, weights, PlayStyle.EVASIVE, null,
                new Random(2)).scores().get(Strategy.ATTACK);
        for (int i = 0; i < 4; i++) {
            weights.reward(Strategy.ATTACK, PlayStyle.EVASIVE, false, 1);
        }
        double after = evaluator.evaluate(slime, ctx, Personality.NEUTRAL, weights, PlayStyle.EVASIVE, null,
                new Random(2)).scores().get(Strategy.ATTACK);
        assertTrue(weights.get(Strategy.ATTACK, PlayStyle.EVASIVE) < 0.7);
        assertTrue(after < before - 0.2, before + " → " + after);
        // Generalização leve: outros contextos mudam bem menos.
        assertTrue(weights.get(Strategy.ATTACK, PlayStyle.DEFENSIVE) > 0.9);
    }

    @Test
    @DisplayName("AI29 — Pesos adaptativos respeitam limites (e voltam gradualmente ao neutro)")
    void weightsBounded() {
        AdaptiveWeightSystem weights = new AdaptiveWeightSystem(AIConfig.DEFAULT);
        for (int i = 0; i < 100; i++) {
            weights.reward(Strategy.FLANK, PlayStyle.DEFENSIVE, true, 1);
            weights.reward(Strategy.ATTACK, PlayStyle.DEFENSIVE, false, 1);
        }
        assertEquals(AIConfig.DEFAULT.weightMax(), weights.get(Strategy.FLANK, PlayStyle.DEFENSIVE), 1e-9);
        assertEquals(AIConfig.DEFAULT.weightMin(), weights.get(Strategy.ATTACK, PlayStyle.DEFENSIVE), 1e-9);
        // Mudança gradual: uma única atualização move no máximo o passo configurado.
        AdaptiveWeightSystem fresh = new AdaptiveWeightSystem(AIConfig.DEFAULT);
        fresh.reward(Strategy.FLANK, PlayStyle.DEFENSIVE, true, 1);
        assertEquals(1 + AIConfig.DEFAULT.weightReward(), fresh.get(Strategy.FLANK, PlayStyle.DEFENSIVE), 1e-9);
        // Recuperável: sem novos resultados os pesos retornam ao neutro.
        for (int i = 0; i < 60 * 180; i++) {
            weights.decay(DT);
        }
        assertEquals(1.0, weights.get(Strategy.FLANK, PlayStyle.DEFENSIVE), 0.02);
        assertEquals(1.0, weights.get(Strategy.ATTACK, PlayStyle.DEFENSIVE), 0.02);
        // O termo aprendido é limitado também na utilidade (adaptação × [-1,5; 1,5]).
        UtilityEvaluator evaluator = new UtilityEvaluator(AITestSupport.NO_NOISE);
        AdaptiveWeightSystem extreme = new AdaptiveWeightSystem(AIConfig.DEFAULT);
        for (int i = 0; i < 100; i++) {
            extreme.reward(Strategy.ATTACK, PlayStyle.EVASIVE, true, 1);
        }
        AIContext ctx = context(EVASIVE, true, false, 0.10);
        AIDecision d = evaluator.evaluate(new SlimeAI(), ctx, Personality.NEUTRAL, extreme, PlayStyle.EVASIVE, null,
                new Random(3));
        AIDecision base = evaluator.evaluate(new SlimeAI(), ctx, Personality.NEUTRAL,
                new AdaptiveWeightSystem(AIConfig.DEFAULT), PlayStyle.EVASIVE, null, new Random(3));
        assertTrue(d.scores().get(Strategy.ATTACK) - base.scores().get(Strategy.ATTACK) <= 0.10 * 1.5 + 1e-9,
                "No 1º andar a influência máxima é 10%");
    }

    @Test
    @DisplayName("AI30 — Inimigos não selecionam ações indisponíveis")
    void unavailableNeverChosen() {
        UtilityEvaluator evaluator = new UtilityEvaluator(AIConfig.DEFAULT);
        AdaptiveWeightSystem weights = new AdaptiveWeightSystem(AIConfig.DEFAULT);
        for (int i = 0; i < 50; i++) {
            weights.reward(Strategy.ATTACK, PlayStyle.UNKNOWN, true, 1);
            weights.reward(Strategy.DEFEND, PlayStyle.UNKNOWN, true, 1);
            weights.reward(Strategy.COUNTER, PlayStyle.UNKNOWN, true, 1);
        }
        AIContext ctx = context(PlayerBehaviorProfile.UNKNOWN, false, false, 0.7);
        Random random = new Random(4);
        for (int i = 0; i < 500; i++) {
            Strategy s = evaluator.evaluate(new SkeletonAI(), ctx, Personality.NEUTRAL, weights, PlayStyle.UNKNOWN,
                    null, random).strategy();
            assertFalse(s == Strategy.ATTACK || s == Strategy.HEAVY_ATTACK || s == Strategy.FEINT
                    || s == Strategy.COUNTER || s == Strategy.DEFEND, "Escolheu " + s);
        }
        // O Slime não possui guarda: DEFEND nunca aparece, mesmo com guarda "disponível" no contexto.
        AIContext guard = context(PlayerBehaviorProfile.UNKNOWN, true, true, 0.7);
        for (int i = 0; i < 300; i++) {
            AIDecision d = evaluator.evaluate(new SlimeAI(), guard, Personality.NEUTRAL, weights, PlayStyle.UNKNOWN,
                    null, random);
            assertFalse(d.scores().containsKey(Strategy.DEFEND));
        }
    }

    @Test
    @DisplayName("AI31 — Estados não alternam excessivamente (intervalo de decisão e permanência mínima)")
    void noExcessiveSwitching() {
        Player player = new Player(px(8), py(8));
        Arena arena = new Arena(7, AITestSupport.OPEN, player);
        List<Enemy> enemies = new ArrayList<>();
        enemies.add(arena.add(new Skeleton(px(14), py(6), Difficulty.NORMAL)));
        enemies.add(arena.add(new Slime(px(14), py(10), Difficulty.NORMAL)));
        enemies.add(arena.add(new Skeleton(px(4), py(12), Difficulty.NORMAL)));
        for (Enemy e : enemies) {
            arena.alert(e);
        }
        arena.floor(5);
        for (Enemy e : enemies) {
            arena.alert(e);
        }
        int[] changes = new int[enemies.size()];
        Strategy[] last = new Strategy[enemies.size()];
        double seconds = 15;
        for (int f = 0; f < seconds * 60; f++) {
            // O jogador alterna ataque, esquiva e bloqueio para provocar mudanças.
            if (f % 40 == 0) {
                player.beginAttack();
            } else if (f % 97 == 0) {
                player.startDodge(f % 2 == 0 ? 1 : -1, 0, false);
            }
            player.setBlocking(f % 300 > 220);
            arena.step();
            for (int i = 0; i < enemies.size(); i++) {
                AIController c = arena.ctl(enemies.get(i));
                if (c == null) {
                    continue;
                }
                if (last[i] != null && c.getStrategy() != last[i]) {
                    changes[i]++;
                }
                last[i] = c.getStrategy();
            }
        }
        for (int i = 0; i < changes.length; i++) {
            double perSecond = changes[i] / seconds;
            assertTrue(perSecond <= 1.0 / AIConfig.DEFAULT.minDecisionInterval(), "Trocas por segundo: " + perSecond);
            assertTrue(perSecond < 2.5, "Inimigo " + i + " trocou " + changes[i] + " vezes");
        }
    }

    @Test
    @DisplayName("AI32 — Inimigos respeitam tempos mínimos de reação")
    void reactionTime() {
        Player player = new Player(px(10), py(8));
        Arena arena = new Arena(8, AITestSupport.OPEN, player);
        Skeleton skeleton = arena.add(new Skeleton(px(11), py(8), Difficulty.NORMAL));
        skeleton.setFacingLeft(true);
        arena.step();
        AIController c = arena.ctl(skeleton);
        assertTrue(c.isVisible(), "Viu o jogador no primeiro quadro");
        assertFalse(c.isAware(), "Mas ainda não reagiu");
        double reacted = -1;
        double windup = -1;
        for (int f = 1; f < 120; f++) {
            arena.step();
            double t = f * DT;
            if (reacted < 0 && c.isAware()) {
                reacted = t;
            }
            if (windup < 0 && skeleton.isWindingUp()) {
                windup = t;
            }
        }
        assertTrue(reacted >= AIConfig.DEFAULT.reactionTime() - DT, "Reagiu em " + reacted);
        assertTrue(windup >= AIConfig.DEFAULT.reactionTime() - DT, "Primeiro golpe em " + windup);
        assertEquals(AIState.ALERT == c.getState(), false);

        // Eventos presenciados chegam à memória individual só depois do tempo de reação.
        player.startDodge(0, 1, false);
        arena.step();
        int dodgesNow = c.getWitness().getDodges();
        assertEquals(0, dodgesNow, "Ainda não percebido");
        arena.run(AIConfig.DEFAULT.reactionTime() + 2 * DT);
        assertEquals(1, c.getWitness().getDodges());
    }

    @Test
    @DisplayName("AI33 — Inimigos respeitam cooldowns (intervalo de golpes e recarga da guarda)")
    void cooldownsRespected() {
        Player player = new Player(px(10), py(8));
        Arena arena = new Arena(9, AITestSupport.OPEN, player);
        arena.floor(5);
        Skeleton skeleton = arena.add(new Skeleton(px(11), py(8), Difficulty.NORMAL));
        skeleton.setFacingLeft(true);
        AITestSupport.face(player, 1, 0);
        double lastStrikeStart = -10;
        double minGap = Double.MAX_VALUE;
        double lastGuardStart = -10;
        double minGuardGap = Double.MAX_VALUE;
        boolean wasWinding = false;
        boolean wasGuarding = false;
        for (int f = 0; f < 60 * 25; f++) {
            if (f % 35 == 0) {
                player.beginAttack(); // pressão frontal para provocar a guarda
            }
            arena.step();
            double t = f * DT;
            boolean winding = skeleton.isWindingUp() && skeleton.getWindupKind() != Enemy.StrikeKind.FEINT;
            if (winding && !wasWinding) {
                minGap = Math.min(minGap, t - lastStrikeStart);
                lastStrikeStart = t;
            }
            if (skeleton.isGuarding() && !wasGuarding) {
                minGuardGap = Math.min(minGuardGap, t - lastGuardStart);
                lastGuardStart = t;
            }
            wasWinding = winding;
            wasGuarding = skeleton.isGuarding();
        }
        assertTrue(minGap >= skeleton.getAttackInterval() - 0.05, "Menor intervalo entre golpes: " + minGap);
        if (lastGuardStart > 0) {
            assertTrue(minGuardGap >= 3.0 - 0.05, "Guarda respeita a recarga: " + minGuardGap);
        }
        assertTrue(arena.listener.playerDamage + arena.listener.blocks > 0, "O inimigo atacou durante o teste");
    }

    @Test
    @DisplayName("AI47 — Personalidades apresentam variações controladas")
    void personalities() {
        Personality bias = new SkeletonAI().speciesBias();
        Random random = new Random(10);
        double minAggression = 1;
        double maxAggression = 0;
        for (int i = 0; i < 300; i++) {
            Personality p = Personality.generate(bias, random);
            for (double[] pair : new double[][]{{p.aggression(), bias.aggression()}, {p.courage(), bias.courage()},
                    {p.patience(), bias.patience()}, {p.precision(), bias.precision()},
                    {p.defensiveness(), bias.defensiveness()}, {p.flanking(), bias.flanking()},
                    {p.adaptability(), bias.adaptability()}}) {
                assertTrue(Math.abs(pair[0] - pair[1]) <= 0.2 + 1e-9);
                assertTrue(pair[0] >= 0 && pair[0] <= 1);
            }
            assertTrue(p.adaptationFactor() >= 0.8 - 1e-9 && p.adaptationFactor() <= 1.2 + 1e-9);
            minAggression = Math.min(minAggression, p.aggression());
            maxAggression = Math.max(maxAggression, p.aggression());
        }
        assertTrue(maxAggression - minAggression > 0.25, "Há variação real entre indivíduos");
        // A personalidade muda a escolha: o mais agressivo ataca, o mais paciente espera.
        UtilityEvaluator evaluator = new UtilityEvaluator(AITestSupport.NO_NOISE);
        AIContext waiting = new AIContext(60, 1.0, true, true, false, false, true, CombatRole.PRIMARY_ATTACKER, 1,
                PlayerBehaviorProfile.UNKNOWN, null, null, false, false, false, 0, 0, 0, 0, false, false, false,
                false, false, 0.1, true, false, false, 1);
        Personality brave = new Personality(0.95, 0.9, 0.1, 0.5, 0.2, 0.2, 0.5);
        Personality patient = new Personality(0.1, 0.3, 0.95, 0.5, 0.5, 0.2, 0.5);
        AdaptiveWeightSystem w = new AdaptiveWeightSystem(AIConfig.DEFAULT);
        double braveGap = gap(evaluator, waiting, brave, w);
        double patientGap = gap(evaluator, waiting, patient, w);
        assertTrue(braveGap > patientGap, braveGap + " vs " + patientGap);
    }

    private static double gap(UtilityEvaluator e, AIContext ctx, Personality p, AdaptiveWeightSystem w) {
        AIDecision d = e.evaluate(new SlimeAI(), ctx, p, w, PlayStyle.UNKNOWN, null, new Random(0));
        return d.scores().get(Strategy.ATTACK) - d.scores().get(Strategy.WAIT);
    }

    @Test
    @DisplayName("AI48 — Seeds iguais permitem reproduzir decisões em condições equivalentes")
    void reproducibleWithSeed() {
        List<String> a = trace(42);
        List<String> b = trace(42);
        List<String> c = trace(43);
        assertEquals(a, b);
        assertNotEquals(a, c, "Outra seed gera outras personalidades e decisões");
    }

    private static List<String> trace(long seed) {
        Player player = new Player(px(8), py(8));
        Arena arena = new Arena(seed, AITestSupport.OPEN, player);
        arena.floor(3);
        Skeleton s = arena.add(new Skeleton(px(14), py(8), Difficulty.NORMAL));
        Slime m = arena.add(new Slime(px(13), py(11), Difficulty.NORMAL));
        s.setFacingLeft(true);
        m.setFacingLeft(true);
        List<String> out = new ArrayList<>();
        for (int f = 0; f < 60 * 8; f++) {
            if (f % 45 == 0) {
                player.beginAttack();
            }
            arena.step();
            if (f % 10 == 0) {
                AIController cs = arena.ctl(s);
                AIController cm = arena.ctl(m);
                out.add(cs.getStrategy() + ":" + Math.round(s.getX()) + "," + Math.round(s.getY()) + "|"
                        + (cm == null ? "-" : cm.getStrategy() + ":" + Math.round(m.getX())) + "|" + player.getHp()
                        + "|" + cs.getPersonality().label());
            }
        }
        return out;
    }
}
