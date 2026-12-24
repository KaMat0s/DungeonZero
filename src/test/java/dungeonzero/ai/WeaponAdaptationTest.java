package dungeonzero.ai;

import dungeonzero.ai.behavior.BehaviorEvent;
import dungeonzero.ai.behavior.PlayStyle;
import dungeonzero.ai.behavior.PlayerBehaviorProfile;
import dungeonzero.ai.behavior.WeaponStyle;
import dungeonzero.ai.control.AIController;
import dungeonzero.ai.core.AIConfig;
import dungeonzero.ai.core.CombatRole;
import dungeonzero.ai.core.Personality;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.AIContext;
import dungeonzero.ai.decision.AdaptiveWeightSystem;
import dungeonzero.ai.decision.UtilityEvaluator;
import dungeonzero.ai.decision.WeaponAdaptation;
import dungeonzero.ai.enemies.SkeletonAI;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.WeaponCategory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static dungeonzero.ai.AITestSupport.Arena;
import static dungeonzero.ai.AITestSupport.px;
import static dungeonzero.ai.AITestSupport.py;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * WA01–WA07: inimigos reconhecem a arma do jogador (1.3) sem ler comandos e sem reagir no mesmo instante.
 * WA10–WA11 (1.4): hábito de esquivar sempre para o mesmo lado.
 */
class WeaponAdaptationTest {

    private static final PlayerBehaviorProfile NEUTRAL = new PlayerBehaviorProfile(0.3, 0.3, 0.3, 0.3, 0, 1);
    private static final PlayerBehaviorProfile DEFENSIVE = new PlayerBehaviorProfile(0.1, 0.8, 0.1, 0.2, 0, 1);

    private static AIContext ctx(PlayerBehaviorProfile profile, double distance, boolean recovering,
                                 boolean attackingTowardMe, boolean canGuard, double adaptation, WeaponStyle style,
                                 boolean reloading, boolean guardBreakRecent) {
        return new AIContext(distance, 1.0, true, true, canGuard, distance < 40, true, CombatRole.PRIMARY_ATTACKER,
                0, profile, null, null, false, attackingTowardMe, recovering, 0, 0, 0, 0, false, false, false,
                false, false, adaptation, true, false, false, 1, style, reloading, guardBreakRecent);
    }

    @Test
    @DisplayName("WA01 — Cada categoria tem um estilo; espada é equilibrada")
    void styles() {
        for (WeaponCategory c : WeaponCategory.values()) {
            assertTrue(WeaponStyle.of(c) != WeaponStyle.UNKNOWN, c.name());
        }
        assertEquals(WeaponStyle.HEAVY, WeaponStyle.of(WeaponCategory.HAMMER));
        assertEquals(WeaponStyle.FAST, WeaponStyle.of(WeaponCategory.DAGGER));
        assertEquals(WeaponStyle.REACH, WeaponStyle.of(WeaponCategory.HALBERD));
        assertEquals(WeaponStyle.RANGED, WeaponStyle.of(WeaponCategory.CROSSBOW));
        assertEquals(WeaponStyle.BALANCED, WeaponStyle.of(WeaponCategory.SWORD));
    }

    @Test
    @DisplayName("WA02 — Reconhecer pede dois golpes vistos com a mesma arma; trocar de arma zera a leitura")
    void recognitionNeedsSwings() {
        Player player = new Player(px(10), py(5));
        Arena arena = new Arena(3, AITestSupport.OPEN, player).floor(8);
        Skeleton s = arena.add(new Skeleton(px(14), py(5), Difficulty.NORMAL));
        arena.alert(s);
        AIController ctl = arena.ctl(s);
        int hammer = WeaponCategory.HAMMER.ordinal();
        ctl.witness(BehaviorEvent.directional(BehaviorEvent.Type.WEAPON_SEEN, 1, 1, 0, 0, hammer));
        assertEquals(WeaponStyle.UNKNOWN, ctl.getWeaponStyle(), "um golpe só não basta");
        ctl.witness(BehaviorEvent.directional(BehaviorEvent.Type.WEAPON_SEEN, 2, 2, 0, 0, hammer));
        assertEquals(WeaponStyle.HEAVY, ctl.getWeaponStyle());
        assertEquals(1, ctl.getWeaponReads());
        ctl.witness(BehaviorEvent.directional(BehaviorEvent.Type.WEAPON_SEEN, 3, 3, 0, 0,
                WeaponCategory.DAGGER.ordinal()));
        assertEquals(WeaponStyle.UNKNOWN, ctl.getWeaponStyle(), "arma nova: precisa ver de novo");
    }

    @Test
    @DisplayName("WA03 — No jogo: golpes de martelo chegam ao inimigo só depois do tempo de reação")
    void realSwingsWithReactionTime() {
        Player player = new Player(px(10), py(5));
        player.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.TITANIC_HAMMER));
        Arena arena = new Arena(4, AITestSupport.OPEN, player).floor(8);
        arena.combatEnabled = true;
        Skeleton s = arena.add(new Skeleton(px(14), py(5), Difficulty.NORMAL));
        arena.alert(s);
        AIController ctl = arena.ctl(s);
        arena.run(0.3); // ele já está olhando
        assertTrue(ctl.isVisible());
        int swings = 0;
        for (int f = 0; f < 60 * 6 && swings < 2; f++) {
            if (arena.combat.tryPlayerAttack(player)) {
                swings++;
                if (swings == 2) {
                    arena.step();
                    assertEquals(WeaponStyle.UNKNOWN, ctl.getWeaponStyle(), "não reage no mesmo instante");
                    break;
                }
            }
            arena.step();
        }
        assertEquals(2, swings);
        arena.run(AIConfig.DEFAULT.reactionTime() + 0.1);
        assertEquals(WeaponStyle.HEAVY, ctl.getWeaponStyle());
        assertTrue(arena.ai.getStatistics().getWeaponReads() >= 1, "leitura registrada nas estatísticas");
    }

    @Test
    @DisplayName("WA04 — Respostas por estilo: pesada pune a recuperação, rápida defende, alcance entra, besta aproxima")
    void responses() {
        AIContext heavyRec = ctx(NEUTRAL, 30, true, false, true, 1, WeaponStyle.HEAVY, false, false);
        AIContext heavyIdle = ctx(NEUTRAL, 30, false, false, true, 1, WeaponStyle.HEAVY, false, false);
        assertTrue(WeaponAdaptation.term(Strategy.ATTACK, heavyRec) > 0);
        assertEquals(0, WeaponAdaptation.term(Strategy.ATTACK, heavyIdle), 1e-9);
        AIContext heavySwing = ctx(NEUTRAL, 30, false, true, true, 1, WeaponStyle.HEAVY, false, false);
        assertTrue(WeaponAdaptation.term(Strategy.RETREAT, heavySwing) > 0, "sai da frente do golpe lento");

        AIContext fast = ctx(NEUTRAL, 30, false, true, true, 1, WeaponStyle.FAST, false, false);
        assertTrue(WeaponAdaptation.term(Strategy.DEFEND, fast) > 0);
        assertTrue(WeaponAdaptation.term(Strategy.REPOSITION, fast) > 0);
        assertTrue(WeaponAdaptation.term(Strategy.ATTACK, fast) < 0, "não troca golpe com arma rápida");

        AIContext reach = ctx(NEUTRAL, 80, false, false, true, 1, WeaponStyle.REACH, false, false);
        assertTrue(WeaponAdaptation.term(Strategy.CHASE, reach) > 0, "entra por dentro da ponta");
        assertTrue(WeaponAdaptation.term(Strategy.FLANK, reach) > 0);

        AIContext far = ctx(NEUTRAL, 150, false, false, true, 1, WeaponStyle.RANGED, false, false);
        AIContext reloading = ctx(NEUTRAL, 30, false, false, true, 1, WeaponStyle.RANGED, true, false);
        AIContext loaded = ctx(NEUTRAL, 30, false, false, true, 1, WeaponStyle.RANGED, false, false);
        assertTrue(WeaponAdaptation.term(Strategy.CHASE, far) > 0, "aproximação contra a besta");
        assertTrue(WeaponAdaptation.term(Strategy.ATTACK, reloading) > 0, "aproveita a recarga");
        assertEquals(0, WeaponAdaptation.term(Strategy.ATTACK, loaded), 1e-9);
        assertTrue(WeaponAdaptation.term(Strategy.RETREAT, reloading) < 0);

        AIContext unknown = ctx(NEUTRAL, 30, true, true, true, 1, WeaponStyle.UNKNOWN, true, false);
        for (Strategy st : Strategy.values()) {
            assertEquals(0, WeaponAdaptation.term(st, unknown), 1e-9, "sem leitura, sem resposta: " + st);
        }
    }

    @Test
    @DisplayName("WA05 — A resposta passa pelo limite de adaptação do andar: sem adaptação, nada muda")
    void limitedByAdaptation() {
        UtilityEvaluator evaluator = new UtilityEvaluator(AITestSupport.NO_NOISE);
        AdaptiveWeightSystem weights = new AdaptiveWeightSystem(AIConfig.DEFAULT);
        SkeletonAI skeleton = new SkeletonAI();
        AIContext plain = ctx(NEUTRAL, 30, true, false, true, 0, WeaponStyle.UNKNOWN, false, false);
        AIContext read = ctx(NEUTRAL, 30, true, false, true, 0, WeaponStyle.HEAVY, false, false);
        double a = evaluator.evaluate(skeleton, plain, Personality.NEUTRAL, weights, PlayStyle.UNKNOWN, null,
                new Random(1)).scores().get(Strategy.ATTACK);
        double b = evaluator.evaluate(skeleton, read, Personality.NEUTRAL, weights, PlayStyle.UNKNOWN, null,
                new Random(1)).scores().get(Strategy.ATTACK);
        assertEquals(a, b, 1e-9, "1º andar / adaptação zero: a arma não muda a decisão");
        AIContext readFull = ctx(NEUTRAL, 30, true, false, true, 0.7, WeaponStyle.HEAVY, false, false);
        AIContext plainFull = ctx(NEUTRAL, 30, true, false, true, 0.7, WeaponStyle.UNKNOWN, false, false);
        double c = evaluator.evaluate(skeleton, plainFull, Personality.NEUTRAL, weights, PlayStyle.UNKNOWN, null,
                new Random(1)).scores().get(Strategy.ATTACK);
        double d = evaluator.evaluate(skeleton, readFull, Personality.NEUTRAL, weights, PlayStyle.UNKNOWN, null,
                new Random(1)).scores().get(Strategy.ATTACK);
        assertTrue(d > c, "com adaptação, a recuperação da arma pesada é punida");
        assertTrue(d - c <= 0.7 * 1.5 + 1e-9, "influência limitada");
    }

    @Test
    @DisplayName("WA06 — Jogador defensivo: quebra de guarda limitada (uma a cada 4 s por inimigo)")
    void guardBreakLimited() {
        AIContext fresh = ctx(DEFENSIVE, 30, false, false, true, 1, WeaponStyle.BALANCED, false, false);
        AIContext recent = ctx(DEFENSIVE, 30, false, false, true, 1, WeaponStyle.BALANCED, false, true);
        assertEquals(0, WeaponAdaptation.term(Strategy.HEAVY_ATTACK, fresh), 1e-9);
        assertTrue(WeaponAdaptation.term(Strategy.HEAVY_ATTACK, recent) <= -1.0);
        AIContext notDefensive = ctx(NEUTRAL, 30, false, false, true, 1, WeaponStyle.BALANCED, false, true);
        assertEquals(0, WeaponAdaptation.term(Strategy.HEAVY_ATTACK, notDefensive), 1e-9,
                "a limitação é para quem joga na defesa");
    }

    @Test
    @DisplayName("WA07 — Recarga da besta: vista só depois do tempo de reação e esquecida quando termina")
    void crossbowReloadSeen() {
        Player player = new Player(px(10), py(5));
        player.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.VOID_CROSSBOW));
        Arena arena = new Arena(5, AITestSupport.OPEN, player).floor(12);
        arena.combatEnabled = false;
        Skeleton s = arena.add(new Skeleton(px(16), py(5), Difficulty.NORMAL));
        arena.alert(s);
        AIController ctl = arena.ctl(s);
        arena.run(0.3);
        assertTrue(ctl.isVisible());
        while (player.consumeBolt()) {
            // esvazia a besta: a recarga começa (animação visível)
        }
        assertTrue(player.isReloading());
        arena.step();
        assertFalse(ctl.isReloadSeen(), "não percebe no mesmo quadro");
        arena.run(AIConfig.DEFAULT.reactionTime() + 0.05);
        assertTrue(ctl.isReloadSeen(), "percebe depois do tempo de reação");
        arena.run(player.getReloadSeconds() + AIConfig.DEFAULT.reactionTime() + 0.1);
        assertFalse(player.isReloading());
        assertFalse(ctl.isReloadSeen(), "recarga terminada também é percebida");
    }

    @Test
    @DisplayName("WA08 — Memória da masmorra: arma preferida ajusta a Fundição com limite e aviso; estilo decisivo manda")
    void weaponEncounterPlan() {
        dungeonzero.dungeon.EncounterDirector.Plan p = dungeonzero.dungeon.EncounterDirector.plan(0.2, 0.2, 0.2, 0.2,
                0.9, 10, "CROSSBOW");
        assertFalse(p.isNeutral());
        assertTrue(p.notice().contains("besta"), "mudança sinalizada");
        int changed = 0;
        for (double w : p.species()) {
            assertTrue(w >= 1.0 && w <= dungeonzero.dungeon.EncounterDirector.COUNTER, "influência limitada");
            changed += w != 1.0 ? 1 : 0;
        }
        assertEquals(2, changed, "uma contrajogada e uma espécie favorável");
        assertTrue(dungeonzero.dungeon.EncounterDirector.plan(0.2, 0.2, 0.2, 0.2, 0.9, 1, "CROSSBOW").isNeutral(),
                "poucos combates: nada muda");
        assertTrue(dungeonzero.dungeon.EncounterDirector.plan(0.2, 0.2, 0.2, 0.2, 0.9, 10, "SWORD").isNeutral());
        dungeonzero.dungeon.EncounterDirector.Plan style = dungeonzero.dungeon.EncounterDirector.plan(0.1, 0.9, 0.2,
                0.1, 0.9, 10, "CROSSBOW");
        assertTrue(style.notice().contains("guarda"), "estilo decisivo tem prioridade sobre a arma");
    }

    @Test
    @DisplayName("WA09 — Coordenação: seis inimigos se espalham em volta do jogador sem se amontoar")
    void distribution() {
        for (long seed = 1; seed <= 3; seed++) {
            Player player = new Player(px(14), py(9));
            Arena arena = new Arena(seed, AITestSupport.OPEN, player).floor(10);
            java.util.List<Skeleton> list = new java.util.ArrayList<>();
            for (int i = 0; i < 6; i++) {
                list.add(arena.add(new Skeleton(px(6 + i), py(4), Difficulty.NORMAL)));
            }
            for (Skeleton e : list) {
                arena.alert(e);
            }
            int overlapFrames = 0;
            int frames = 0;
            int maxOctants = 0;
            for (int f = 0; f < 60 * 10; f++) {
                player.heal(10000);
                arena.step();
                if (f < 60 * 3) {
                    continue;
                }
                frames++;
                java.util.Set<Integer> octants = new java.util.HashSet<>();
                boolean overlap = false;
                for (int i = 0; i < list.size(); i++) {
                    Skeleton x = list.get(i);
                    double angle = Math.atan2(x.getCenterY() - player.getCenterY(), x.getCenterX()
                            - player.getCenterX());
                    octants.add((int) Math.floor((angle + Math.PI) / (Math.PI / 4)) % 8);
                    for (int j = i + 1; j < list.size(); j++) {
                        overlap |= x.distanceTo(list.get(j)) < 10;
                    }
                }
                overlapFrames += overlap ? 1 : 0;
                maxOctants = Math.max(maxOctants, octants.size());
            }
            assertTrue(overlapFrames <= frames * 0.05, "amontoados em " + overlapFrames + "/" + frames);
            assertTrue(maxOctants >= 3, "espalhados em volta (seed " + seed + "): " + maxOctants);
        }
    }

    @Test
    @DisplayName("WA10 — Hábito de esquiva: 4 das últimas 6 esquivas vistas para o mesmo lado; antes disso, nada")
    void dodgeHabit() {
        Player player = new Player(px(10), py(5));
        Arena arena = new Arena(3, AITestSupport.OPEN, player).floor(8);
        Skeleton s = arena.add(new Skeleton(px(14), py(5), Difficulty.NORMAL));
        arena.alert(s);
        AIController ctl = arena.ctl(s);
        for (int i = 0; i < 3; i++) {
            ctl.witness(BehaviorEvent.directional(BehaviorEvent.Type.DODGE, 10 + i, 1 + i, 0, -1, -1));
        }
        assertEquals(0, ctl.dodgeLean(), "três esquivas ainda não fazem hábito");
        ctl.witness(BehaviorEvent.directional(BehaviorEvent.Type.DODGE, 20, 5, 0, -1, -1));
        assertEquals(-1, ctl.dodgeLean());
        for (int i = 0; i < 3; i++) {
            ctl.witness(BehaviorEvent.directional(BehaviorEvent.Type.DODGE, 30 + i, 6 + i, 0, 1, 1));
        }
        assertEquals(0, ctl.dodgeLean(), "o jogador variou: o hábito some (3 x 3 nas últimas 6)");
        ctl.witness(BehaviorEvent.directional(BehaviorEvent.Type.DODGE, 40, 9, 0, 1, 0));
        assertEquals(0, ctl.dodgeLean(), "esquiva para frente/trás não conta lado");
    }

    @Test
    @DisplayName("WA11 — No jogo: a esquiva chega com o lado em relação à frente do herói (+1/-1)")
    void dodgeSideEvent() {
        Player player = new Player(px(10), py(5));
        Arena arena = new Arena(4, AITestSupport.OPEN, player).floor(8);
        Skeleton s = arena.add(new Skeleton(px(14), py(5), Difficulty.NORMAL));
        arena.alert(s);
        AIController ctl = arena.ctl(s);
        arena.run(0.3);
        int dodges = 0;
        for (int k = 0; k < 4; k++) {
            player.setMoveInput(1, 0); // olhando para a direita
            player.setMoveInput(0, 0);
            if (new dungeonzero.combat.DodgeSystem(new dungeonzero.systems.CollisionSystem())
                    .tryStart(player, 0, -1, false)) {
                dodges++;
            }
            arena.run(1.4);
        }
        assertEquals(4, dodges);
        assertEquals(-1, ctl.dodgeLean(), "quatro esquivas para cima com o herói olhando para a direita");
    }
}
