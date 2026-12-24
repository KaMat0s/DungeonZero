package dungeonzero.ai;

import dungeonzero.ai.control.AIController;
import dungeonzero.ai.core.AIState;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.enemies.DungeonKeeperAI;
import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.RoomLayouts;
import dungeonzero.entities.DungeonKeeper;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static dungeonzero.ai.AITestSupport.Arena;
import static dungeonzero.ai.AITestSupport.DT;
import static dungeonzero.ai.AITestSupport.px;
import static dungeonzero.ai.AITestSupport.py;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * K03–K09: Dungeon Keeper da 1.3 — defesa direcional, placas da carapaça, réplica contra quem golpeia sem parar,
 * sequência com tempos diferentes, estacas de osso, investida contra a parede e estado salvo no meio da luta.
 */
class KeeperDesignTest {

    private static Arena arena(long seed) {
        Player player = new Player(px(15), py(15));
        Arena arena = new Arena(seed, RoomLayouts.BOSS_ARENA, player);
        arena.floor(5);
        return arena;
    }

    @Test
    @DisplayName("K03 — Defesa direcional: a frente é a mais dura, lados e costas protegem menos; brecha vale mais")
    void directional() {
        DungeonKeeper k = new DungeonKeeper(200, 200);
        k.faceToward(400, k.getCenterY());
        double cx = k.getCenterX();
        double cy = k.getCenterY();
        double front = k.incomingDamageFactor(cx + 40, cy);
        double side = k.incomingDamageFactor(cx, cy + 40);
        double back = k.incomingDamageFactor(cx - 40, cy);
        assertEquals(DungeonKeeper.ARMORED_FACTOR, front, 1e-9);
        assertEquals(DungeonKeeper.REAR_FACTOR, side, 1e-9);
        assertEquals(DungeonKeeper.REAR_FACTOR, back, 1e-9);
        assertTrue(front < back && back < DungeonKeeper.OPENING_FACTOR);
        k.stun(0.5);
        assertEquals(DungeonKeeper.OPENING_FACTOR, k.incomingDamageFactor(cx + 40, cy), 1e-9);
    }

    @Test
    @DisplayName("K04 — Placas: cada quebra de postura arranca uma, abre uma brecha e afina a frente; no máximo 3")
    void plates() {
        DungeonKeeper k = new DungeonKeeper(200, 200);
        k.faceToward(400, k.getCenterY());
        for (int i = 1; i <= DungeonKeeper.PLATES + 1; i++) {
            for (int t = 0; t < 10 && !k.isPostureBroken(); t++) {
                k.addPosture(k.getMaxPosture());
            }
            assertTrue(k.isPostureBroken());
            k.update(DT);
            int expected = Math.min(i, DungeonKeeper.PLATES);
            assertEquals(expected, k.getPlatesLost());
            assertTrue(k.getShatterTimer() > 0 || i > DungeonKeeper.PLATES);
            for (int f = 0; f < 60 * 20 && (k.isPostureBroken() || k.getShatterTimer() > 0
                    || k.isPostureImmune()); f++) {
                k.update(DT);
            }
            assertFalse(k.isOpen(), "a brecha fecha depois");
            assertEquals(DungeonKeeper.ARMORED_FACTOR + DungeonKeeper.PLATE_STEP * expected,
                    k.incomingDamageFactor(k.getCenterX() + 40, k.getCenterY()), 1e-9);
        }
    }

    @Test
    @DisplayName("K05 — Golpear a carapaça sem parar prepara a réplica; espaçar os golpes não")
    void mashingRiposte() {
        DungeonKeeper k = new DungeonKeeper(200, 200);
        k.faceToward(400, k.getCenterY());
        double fx = k.getCenterX() + 40;
        double fy = k.getCenterY();
        for (int i = 0; i < 3; i++) {
            k.incomingDamageFactor(fx, fy);
            k.update(0.9);
        }
        assertFalse(k.isRiposteReady(), "golpes espaçados (0,9 s) não contam como insistência");
        k.update(2);
        for (int i = 0; i < 3; i++) {
            k.incomingDamageFactor(fx, fy);
            k.update(0.2);
        }
        assertTrue(k.isRiposteReady());
        assertTrue(k.consumeRiposte());
        assertFalse(k.consumeRiposte(), "uma vez só");
        // pelas costas não é insistir na carapaça
        for (int i = 0; i < 4; i++) {
            k.incomingDamageFactor(k.getCenterX() - 40, fy);
            k.update(0.1);
        }
        assertFalse(k.isRiposteReady());
    }

    @Test
    @DisplayName("K06 — Réplica na IA: onda curta com aviso (≥ 0,3 s), não instantânea")
    void riposteInAi() {
        Arena a = arena(61);
        DungeonKeeper k = a.add(new DungeonKeeper(px(15), py(10)));
        a.alert(k);
        a.run(0.5);
        for (int i = 0; i < 3; i++) {
            k.incomingDamageFactor(k.getCenterX() + k.getFacingX() * 40, k.getCenterY() + k.getFacingY() * 40);
        }
        assertTrue(k.isRiposteReady() || k.isOpen());
        boolean seen = false;
        for (int f = 0; f < 60 * 4 && !seen; f++) {
            a.player.heal(10000);
            a.step();
            if (k.getRipostes() > 0) {
                seen = true;
                assertTrue(k.isWindingUp(), "réplica anunciada");
                assertEquals(Enemy.StrikeKind.SLAM, k.getWindupKind());
                assertEquals(DungeonKeeperAI.RIPOSTE_RADIUS, k.getSlamRadius(), 1e-9);
                assertTrue(DungeonKeeperAI.RIPOSTE_WINDUP >= Enemy.MIN_WINDUP_SECONDS);
            }
        }
        assertTrue(seen || k.isOpen(), "a réplica saiu (ou ele estava em brecha, quando não conta)");
    }

    @Test
    @DisplayName("K07 — Sequência do Guardião: golpe rápido emenda no vertical, de preparo mais longo")
    void sequence() {
        Arena a = arena(62);
        DungeonKeeper k = a.add(new DungeonKeeper(px(15), py(13)));
        a.alert(k);
        DungeonKeeperAI ai = (DungeonKeeperAI) a.ctl(k).getBehavior();
        double quick = ai.windupSeconds(Strategy.ATTACK, a.ctl(k));
        assertTrue(DungeonKeeperAI.SEQUENCE_HEAVY_WINDUP > quick + 0.2, "ritmos diferentes");
        boolean checked = false;
        for (int f = 0; f < 60 * 40 && !checked; f++) {
            a.player.heal(10000);
            a.step();
            if (ai.getSequences() > 0) {
                assertTrue(k.isWindingUp());
                assertEquals(Enemy.StrikeKind.HEAVY, k.getWindupKind());
                assertEquals(Strategy.HEAVY_ATTACK, a.ctl(k).getStrikeStrategy());
                assertEquals(AIState.WINDUP, a.ctl(k).getState());
                checked = true;
            }
        }
        assertTrue(checked, "a sequência aconteceu");
    }

    private static dungeonzero.ai.control.AIWorld world(Arena arena) {
        return new dungeonzero.ai.control.AIWorld(arena.room, arena.player, arena.ai.getTime(), 5,
                dungeonzero.ai.core.AIConfig.DEFAULT, arena.areas, arena.collision, arena.ai.getPerception(),
                arena.ai.getNavigation(), arena.ai.getReservations(), arena.ai.getCoordinator(),
                new dungeonzero.ai.decision.UtilityEvaluator(dungeonzero.ai.core.AIConfig.DEFAULT),
                arena.ai.getStatistics(), null);
    }

    /** Espera o chefe ficar livre (sem golpe, recarga pronta) e manda começar o ataque especial. */
    private static boolean force(Arena a, DungeonKeeper k, Strategy s) {
        DungeonKeeperAI ai = (DungeonKeeperAI) a.ctl(k).getBehavior();
        for (int f = 0; f < 60 * 10; f++) {
            a.player.heal(10000);
            if (k.canAttack() && a.ctl(k).getState() != AIState.WINDUP && !ai.isCharging()
                    && !ai.isTelegraphingCharge()) {
                a.ai.getReservations().release(k);
                if (ai.startSpecial(s, a.ctl(k), world(a))) {
                    return true;
                }
            }
            a.step();
        }
        return false;
    }

    @Test
    @DisplayName("K08 — As ondas erguem estacas de osso com aviso no anel (fase 1: 3; fúria: 5)")
    void spikes() {
        Arena a = arena(63);
        DungeonKeeper k = a.add(new DungeonKeeper(px(15), py(9)));
        a.alert(k);
        k.takeDamage((int) (k.getMaxHp() * 0.6) + k.getDefense());
        a.player.setPosition(k.getX() + 70, k.getY());
        a.run(0.2);
        DungeonKeeperAI ai = (DungeonKeeperAI) a.ctl(k).getBehavior();
        assertEquals(2, k.getPhase());
        assertTrue(force(a, k, Strategy.SLAM), "onda começou");
        assertEquals(DungeonKeeperAI.FURY_SLAM_RADIUS, k.getSlamRadius(), 1e-9);
        boolean checked = false;
        for (int f = 0; f < 60 * 3 && !checked; f++) {
            a.player.heal(10000);
            a.step();
            if (ai.getSpikeWaves() > 0) {
                long spikes = a.room.getHazards().stream().filter(h -> h.getKind() == Hazard.Kind.SPIKE).count();
                assertTrue(spikes >= 1, "estacas no chão");
                for (Hazard h : a.room.getHazards()) {
                    if (h.getKind() == Hazard.Kind.SPIKE) {
                        assertTrue(h.isWarning(), "com aviso antes de ferir");
                        double d = Math.hypot(h.getX() - k.getCenterX(), h.getY() - k.getCenterY());
                        assertEquals(DungeonKeeperAI.SPIKE_RING, d, 2.0, "no anel");
                    }
                }
                checked = true;
            }
        }
        assertTrue(checked, "a onda da fúria ergueu estacas");
        // 1.4: a fase 1 também ergue estacas (pressão territorial desde o começo), mas só 3 — a fúria ergue 5
        Arena b = arena(65);
        DungeonKeeper k1 = b.add(new DungeonKeeper(px(15), py(9)));
        b.alert(k1);
        b.player.setPosition(k1.getX() + 70, k1.getY());
        assertTrue(force(b, k1, Strategy.SLAM));
        long most = 0;
        for (int f = 0; f < 120; f++) {
            b.player.heal(10000);
            b.step();
            most = Math.max(most, b.room.getHazards().stream().filter(h -> h.getKind() == Hazard.Kind.SPIKE).count());
        }
        assertEquals(1, ((DungeonKeeperAI) b.ctl(k1).getBehavior()).getSpikeWaves());
        assertTrue(most <= DungeonKeeperAI.PHASE_ONE_SPIKES, "fase 1: no máximo " + DungeonKeeperAI.PHASE_ONE_SPIKES);
    }

    @Test
    @DisplayName("K09 — Investida contra a parede: atordoado e aberto para punir")
    void wallStun() {
        Arena a = arena(64);
        DungeonKeeper k = a.add(new DungeonKeeper(px(6), py(9)));
        a.alert(k);
        DungeonKeeperAI ai = (DungeonKeeperAI) a.ctl(k).getBehavior();
        a.player.setPosition(px(2), py(9)); // a oeste: a investida vai para a parede oeste
        assertTrue(force(a, k, Strategy.CHARGE), "investida começou");
        a.player.setPosition(px(15), py(15)); // sai da linha durante o aviso
        boolean checked = false;
        for (int f = 0; f < 60 * 3 && !checked; f++) {
            a.player.heal(10000);
            a.step();
            if (ai.getWallStuns() > 0) {
                assertTrue(k.isStunned());
                assertTrue(k.isOpen(), "atordoado: brecha");
                checked = true;
            }
        }
        assertTrue(checked, "investida bateu na parede");
    }
}
