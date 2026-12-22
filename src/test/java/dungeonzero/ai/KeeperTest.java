package dungeonzero.ai;

import dungeonzero.ai.behavior.PlayStyle;
import dungeonzero.ai.behavior.PlayerBehaviorProfile;
import dungeonzero.ai.control.AIController;
import dungeonzero.ai.core.AIConfig;
import dungeonzero.ai.core.CombatRole;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.AIContext;
import dungeonzero.ai.decision.AdaptiveWeightSystem;
import dungeonzero.ai.decision.UtilityEvaluator;
import dungeonzero.ai.enemies.DungeonKeeperAI;
import dungeonzero.ai.memory.StrategyHistory;
import dungeonzero.combat.AttackOutcome;
import dungeonzero.dungeon.RoomLayouts;
import dungeonzero.entities.DungeonKeeper;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.Projectile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static dungeonzero.ai.AITestSupport.Arena;
import static dungeonzero.ai.AITestSupport.px;
import static dungeonzero.ai.AITestSupport.py;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** AI40–AI42: Dungeon Keeper — memória coletiva, prioridades por perfil e fases. */
class KeeperTest {

    private static final PlayerBehaviorProfile AGGRESSIVE = new PlayerBehaviorProfile(0.85, 0.1, 0.1, 0.05, 0, 1);
    private static final PlayerBehaviorProfile CAUTIOUS = new PlayerBehaviorProfile(0.1, 0.15, 0.2, 0.85, 0, 1);

    /** Arena do chefe com a memória coletiva já formada por {@code combats} combates contra o perfil dado. */
    private static Arena bossArena(long seed, PlayerBehaviorProfile observed, int combats) {
        Player player = new Player(px(15), py(15));
        Arena arena = new Arena(seed, RoomLayouts.BOSS_ARENA, player);
        for (int i = 0; i < combats; i++) {
            arena.ai.getDungeonMemory().commit(observed, new StrategyHistory());
        }
        arena.floor(5);
        return arena;
    }

    @Test
    @DisplayName("AI40 — Dungeon Keeper utiliza a memória coletiva")
    void keeperUsesCollectiveMemory() {
        Arena trained = bossArena(40, AGGRESSIVE, 6);
        DungeonKeeper keeper = trained.add(new DungeonKeeper(px(15), py(9)));
        trained.step();
        AIController c = trained.ctl(keeper);
        assertEquals(1.0, c.getPrior().confidence(), 1e-9, "Seis combates: conhecimento completo");
        PlayerBehaviorProfile combined = c.getBehavior().combineProfile(c.getPrior(), c.getWitness().profile());
        assertEquals(PlayStyle.AGGRESSIVE, combined.dominant(),
                "Antes de ver qualquer ação, já espera um jogador agressivo");

        Arena fresh = bossArena(40, AGGRESSIVE, 0);
        DungeonKeeper k2 = fresh.add(new DungeonKeeper(px(15), py(9)));
        fresh.step();
        AIController c2 = fresh.ctl(k2);
        assertEquals(PlayStyle.UNKNOWN,
                c2.getBehavior().combineProfile(c2.getPrior(), c2.getWitness().profile()).dominant(),
                "Sem memória coletiva, não há predisposição");
    }

    /** Termo adaptativo (o que depende do perfil observado) de cada estratégia do Guardião. */
    private static Map<Strategy, Double> scores(PlayerBehaviorProfile profile, double distance) {
        DungeonKeeperAI keeper = new DungeonKeeperAI();
        AIContext ctx = new AIContext(distance, 0.6, true, true, true, distance < 40, true,
                CombatRole.PRIMARY_ATTACKER, 0, profile, null, null, false, distance < 40, false, 0, 0, 0, 0, false,
                false, false, false, false, 0.6, true, false, false, 2);
        Map<Strategy, Double> out = new java.util.EnumMap<>(Strategy.class);
        for (Strategy s : keeper.strategies()) {
            out.put(s, keeper.adaptiveUtility(s, ctx));
        }
        return out;
    }

    @Test
    @DisplayName("AI41 — Dungeon Keeper adapta prioridades conforme o perfil")
    void keeperPrioritiesFollowProfile() {
        Map<Strategy, Double> vsAggressive = scores(AGGRESSIVE, 30);
        Map<Strategy, Double> vsCautious = scores(CAUTIOUS, 30);
        assertTrue(vsAggressive.get(Strategy.DEFEND) > vsCautious.get(Strategy.DEFEND));
        assertTrue(vsAggressive.get(Strategy.SLAM) > vsCautious.get(Strategy.SLAM));
        Map<Strategy, Double> farAggressive = scores(AGGRESSIVE, 200);
        Map<Strategy, Double> farCautious = scores(CAUTIOUS, 200);
        assertTrue(farCautious.get(Strategy.CHARGE) > farAggressive.get(Strategy.CHARGE));
        assertTrue(farCautious.get(Strategy.BOLTS) > farAggressive.get(Strategy.BOLTS));
    }

    @Test
    @DisplayName("AI42 — Dungeon Keeper: 2 fases (Guardião 100–50%, Fúria abaixo de 50%), repertório e abandono")
    void keeperPhases() {
        Arena arena = bossArena(41, AGGRESSIVE, 3);
        List<Integer> phases = new ArrayList<>();
        List<String> notices = new ArrayList<>();
        arena.ai.setPhaseListener((k, phase) -> phases.add(phase));
        arena.ai.setNoticeSink((notice, subtitle) -> notices.add(notice.getText()));
        arena.combatEnabled = false;
        DungeonKeeper keeper = arena.add(new DungeonKeeper(px(15), py(9)));
        arena.alert(keeper);
        AIController c = arena.ctl(keeper);
        DungeonKeeperAI ai = (DungeonKeeperAI) c.getBehavior();
        assertEquals(1, keeper.getPhase());
        AIContext full = new AIContext(200, 1, true, true, true, false, true, CombatRole.PRIMARY_ATTACKER, 0,
                PlayerBehaviorProfile.UNKNOWN, null, null, false, false, false, 0, 0, 0, 0, false, false, false,
                false, false, 0.3, true, false, false, 1);
        arena.run(7);
        assertFalse(ai.isAvailable(Strategy.BOLTS, full), "Fase 1 (O Guardião): sem rajadas");
        assertFalse(ai.isAvailable(Strategy.FEINT, full), "Fase 1: sem fintas");

        keeper.takeDamage((int) (keeper.getMaxHp() * 0.33) + keeper.getDefense());
        arena.run(0.1);
        assertEquals(1, keeper.getPhase(), "67% de vida ainda é a fase 1");
        keeper.takeDamage((int) (keeper.getMaxHp() * 0.20) + keeper.getDefense());
        arena.run(0.1);
        assertEquals(2, keeper.getPhase());
        assertEquals(List.of(2), phases);
        assertTrue(notices.contains(AINotices.Notice.KEEPER.getText()));
        arena.run(4);
        AIContext phase2 = new AIContext(200, 0.45, true, true, true, false, true, CombatRole.PRIMARY_ATTACKER, 0,
                PlayerBehaviorProfile.UNKNOWN, null, null, false, false, false, 0, 0, 0, 0, false, false, false,
                false, false, 0.6, true, false, false, 2);
        assertTrue(ai.isAvailable(Strategy.CHARGE, phase2) || ai.isAvailable(Strategy.BOLTS, phase2),
                "Fase 2 libera rajadas (respeitando recargas)");

        // Abandono: três falhas sem acerto nesta fase.
        c.setStrikeStrategy(Strategy.SLAM);
        for (int i = 0; i < 3; i++) {
            c.onAttackOutcome(AttackOutcome.DODGED, worldless(arena));
        }
        assertTrue(ai.isAbandoned(Strategy.SLAM));
        assertFalse(ai.isAbandoned(Strategy.ATTACK));

        // Fase 2: rajada de cinco projéteis, em duas levas.
        Arena bolts = bossArena(42, CAUTIOUS, 6);
        bolts.combatEnabled = false;
        DungeonKeeper k = bolts.add(new DungeonKeeper(px(15), py(5)));
        bolts.alert(k);
        k.takeDamage((int) (k.getMaxHp() * 0.6) + k.getDefense());
        int maxVolley = 0;
        int volleys = 0;
        for (int f = 0; f < 60 * 20; f++) {
            int before = bolts.room.getProjectiles().size();
            bolts.step();
            int fired = bolts.room.getProjectiles().size() - before;
            maxVolley = Math.max(maxVolley, fired);
            volleys += fired >= 5 ? 1 : 0;
        }
        assertEquals(2, k.getPhase());
        assertEquals(5, maxVolley, "Rajada de cinco projéteis na fase 2");
        assertTrue(volleys >= 2, "duas levas");
        for (Projectile p : bolts.room.getProjectiles()) {
            assertNotNull(p.getOwner());
        }
    }

    private static dungeonzero.ai.control.AIWorld worldless(Arena arena) {
        return new dungeonzero.ai.control.AIWorld(arena.room, arena.player, arena.ai.getTime(), 5, AIConfig.DEFAULT,
                arena.areas, arena.collision, arena.ai.getPerception(), arena.ai.getNavigation(),
                arena.ai.getReservations(), arena.ai.getCoordinator(), new UtilityEvaluator(AIConfig.DEFAULT),
                arena.ai.getStatistics(), null);
    }

    @Test
    @DisplayName("AI42 (complemento) — Ataques do Guardião têm aviso mínimo e a investida não persegue o jogador")
    void keeperTelegraphs() {
        Arena arena = bossArena(43, CAUTIOUS, 6);
        arena.combatEnabled = false;
        DungeonKeeper keeper = arena.add(new DungeonKeeper(px(15), py(4)));
        arena.alert(keeper);
        keeper.takeDamage((int) (keeper.getMaxHp() * 0.55) + keeper.getDefense());
        AIController c = arena.ctl(keeper);
        DungeonKeeperAI ai = (DungeonKeeperAI) c.getBehavior();
        boolean sawCharge = false;
        double telegraphStart = -1;
        for (int f = 0; f < 60 * 25 && !sawCharge; f++) {
            arena.step();
            if (ai.isTelegraphingCharge() && telegraphStart < 0) {
                telegraphStart = arena.ai.getTime() - AITestSupport.DT;
                double dx = ai.getChargeDirX();
                double dy = ai.getChargeDirY();
                arena.player.setPosition(arena.player.getX() + 96, arena.player.getY()); // o jogador sai da linha
                for (int g = 0; g < 120 && !ai.isCharging(); g++) {
                    arena.step();
                    assertEquals(dx, ai.getChargeDirX(), 1e-12, "Direção travada durante o aviso");
                }
                assertTrue(arena.ai.getTime() - telegraphStart >= Enemy.MIN_WINDUP_SECONDS - 1e-9, "Aviso da investida");
                sawCharge = true;
            }
        }
        assertTrue(sawCharge, "A investida foi usada contra um jogador cauteloso e distante");
    }

    @Test
    @DisplayName("K01 — Fúria do Guardião: investida termina em onda de impacto maior, com a postura exposta")
    void keeperCombo() {
        Arena arena = bossArena(44, CAUTIOUS, 6);
        arena.combatEnabled = false;
        DungeonKeeper keeper = arena.add(new DungeonKeeper(px(15), py(4)));
        arena.alert(keeper);
        keeper.takeDamage((int) (keeper.getMaxHp() * 0.55) + keeper.getDefense());
        DungeonKeeperAI ai = (DungeonKeeperAI) arena.ctl(keeper).getBehavior();
        boolean checked = false;
        for (int f = 0; f < 60 * 40 && !checked; f++) {
            arena.step();
            if (ai.getCombos() > 0) {
                assertTrue(keeper.isWindingUp(), "a onda do combo é anunciada");
                assertEquals(Enemy.StrikeKind.SLAM, keeper.getWindupKind());
                assertTrue(keeper.getWindupProgress() < 0.1);
                assertEquals(DungeonKeeperAI.FURY_SLAM_RADIUS, keeper.getSlamRadius(), 1e-9);
                assertTrue(keeper.isPostureExposed());
                checked = true;
            }
        }
        assertTrue(checked, "o combo aconteceu");
    }

    @Test
    @DisplayName("K02 — Postura exposta recebe pressão em dobro; a fase 1 já usa investida")
    void exposure() {
        DungeonKeeper a = new DungeonKeeper(0, 0);
        DungeonKeeper b = new DungeonKeeper(0, 0);
        b.exposePosture(1.0);
        a.addPosture(30);
        b.addPosture(30);
        assertEquals(a.getPosture() * 2, b.getPosture(), 1e-9);
        b.update(1.1);
        assertFalse(b.isPostureExposed());
        assertEquals(1, a.getPhase());
        assertEquals(0.5, DungeonKeeper.PHASE_TWO_THRESHOLD, 1e-9);
    }

    @Test
    @DisplayName("R26 (Dungeon Keeper real) — Chefe resiste à lentidão, é imune à repulsão e ao atordoamento do Colapso")
    void keeperResistances() {
        DungeonKeeper keeper = new DungeonKeeper(px(15), py(9));
        keeper.setSlowFactor(0.45);
        assertEquals(0.20, keeper.getSlowFactor(), 1e-9);
        assertEquals(keeper.getSpeed() * 0.8, keeper.getEffectiveSpeed(), 1e-9);
        assertTrue(keeper.isKnockbackImmune());
        assertEquals(DungeonKeeper.BASE_HP, keeper.getMaxHp());
        assertEquals(2, keeper.getDefense());

        Player player = new Player(px(15), py(11));
        Arena arena = new Arena(44, RoomLayouts.BOSS_ARENA, player);
        arena.add(keeper);
        dungeonzero.combat.ResonanceAbilities abilities = new dungeonzero.combat.ResonanceAbilities(
                dungeonzero.combat.ResonanceConfig.DEFAULT, arena.combat);
        double x = keeper.getX();
        double y = keeper.getY();
        abilities.castTitanicCollapse(player, arena.room);
        assertEquals(x, keeper.getX(), 1e-9, "Sem repulsão");
        assertEquals(y, keeper.getY(), 1e-9);
        assertFalse(keeper.isStunned(), "Sem atordoamento");
        assertTrue(keeper.getHp() < keeper.getMaxHp(), "Mas recebe o dano do Colapso");
    }
}
