package dungeonzero.systems;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** H01–H02 — Hitstop e redução de tremor. */
class FeedbackTest {

    @Test
    @DisplayName("H01 — Hitstop: o mundo anda a 8% pelo tempo pedido (em tempo real) e depois volta ao normal")
    void hitstop() {
        EffectSystem e = new EffectSystem();
        assertEquals(1 / 60.0, e.worldDelta(1 / 60.0), 1e-12);
        e.hitstop(0.049);
        e.hitstop(0.02); // o maior vence
        double world = 0;
        int frames = 0;
        while (e.isHitstop()) {
            world += e.worldDelta(1 / 60.0);
            frames++;
        }
        assertEquals(3, frames);
        assertEquals(3 / 60.0 * EffectSystem.HITSTOP_TIME_SCALE, world, 1e-12);
        assertFalse(e.isHitstop());
    }

    @Test
    @DisplayName("H02 — Reduzir tremor: a mesma pancada treme 25% do normal")
    void reducedShake() {
        EffectSystem normal = new EffectSystem();
        EffectSystem reduced = new EffectSystem();
        reduced.setShakeScale(0.25);
        normal.shake(8, 1);
        reduced.shake(8, 1);
        normal.update(0.006);
        reduced.update(0.006);
        assertTrue(Math.abs(reduced.getShakeOffsetX()) <= Math.abs(normal.getShakeOffsetX()) / 4 + 1);
    }
}
