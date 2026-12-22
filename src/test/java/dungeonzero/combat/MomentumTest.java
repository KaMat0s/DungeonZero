package dungeonzero.combat;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import dungeonzero.items.ItemCatalog;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** MO01–MO02: ímpeto de esquiva (1.2) — golpe logo depois da esquiva, mais forte com velocidade extra. */
class MomentumTest {

    private static final double DT = CombatTestSupport.DT;

    private static int hit(Player p, boolean dodgeFirst, double waitAfterDodge) {
        CombatTestSupport.face(p, 1, 0);
        if (dodgeFirst) {
            p.startDodge(0, 1, false);
            for (int i = 0; i < 60 && p.isDodging(); i++) {
                p.update(DT);
            }
            for (double t = 0; t < waitAfterDodge; t += DT) {
                p.update(DT);
            }
            CombatTestSupport.face(p, 1, 0);
        }
        var room = CombatTestSupport.arena();
        Skeleton s = new Skeleton(0, 0, Difficulty.NORMAL);
        s.setPosition(p.getCenterX() + 30 - s.getWidth() / 2.0, p.getCenterY() - 8 - s.getHeight() / 2.0);
        room.addEnemy(s);
        CombatSystem combat = CombatTestSupport.combat(ResonanceConfig.DEFAULT);
        CombatTestSupport.Recorder r = new CombatTestSupport.Recorder();
        assertTrue(combat.tryPlayerAttack(p));
        for (int i = 0; i < 30; i++) {
            combat.update(DT, p, room, r);
            p.update(DT);
        }
        return r.enemyDamage.get(0);
    }

    private static Player fresh() {
        Player p = new Player(3 * 32 + 6, 5 * 32 + 9);
        p.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.IRON_SWORD));
        return p;
    }

    @Test
    @DisplayName("MO01 — Golpe até 0,8 s depois da esquiva: +15%; depois da janela, normal")
    void window() {
        int normal = hit(fresh(), false, 0);
        int boosted = hit(fresh(), true, 0.1);
        int late = hit(fresh(), true, Player.MOMENTUM_WINDOW + 0.3);
        assertEquals(Math.round(normal * (1 + Player.MOMENTUM_BASE)), boosted, 1);
        assertEquals(normal, late);
    }

    @Test
    @DisplayName("MO02 — Velocidade acima da base aumenta o ímpeto (mobilidade), até +45%")
    void mobility() {
        int normal = hit(fresh(), false, 0);
        Player fast = fresh();
        fast.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.PISTON_GREAVES)); // +14 de velocidade
        double expected = 1 + Math.min(Player.MOMENTUM_MAX, Player.MOMENTUM_BASE + 0.14);
        int boosted = hit(fast, true, 0.1);
        assertEquals(Math.round(normal * expected), boosted, 1);
    }
}
