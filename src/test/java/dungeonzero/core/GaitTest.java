package dungeonzero.core;

import dungeonzero.animation.AnimationController;
import dungeonzero.animation.AnimationInput;
import dungeonzero.animation.AnimationLibrary;
import dungeonzero.animation.AnimationState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** GA01–GA02: o passo acompanha o deslocamento (1.3), sem patinar. */
class GaitTest {

    private static int framesAdvanced(double gait) {
        AnimationController c = new AnimationController(AnimationLibrary.get("fdy_warden"));
        int changes = 0;
        int last = -1;
        for (int i = 0; i < 120; i++) {
            c.update(1 / 60.0, new AnimationInput(true, true, false, false, 0, false, false, false, false, 1, 0,
                    gait));
            if (c.getFrame() != last) {
                changes++;
                last = c.getFrame();
            }
        }
        assertEquals(AnimationState.WALK, c.getState());
        return changes;
    }

    @Test
    @DisplayName("GA01 — Andando devagar, o ciclo de passos desacelera; rápido, acelera")
    void gaitFollowsSpeed() {
        int slow = framesAdvanced(0.5);
        int normal = framesAdvanced(1.0);
        int fast = framesAdvanced(1.6);
        assertTrue(slow < normal && normal < fast, slow + " < " + normal + " < " + fast);
    }

    @Test
    @DisplayName("GA02 — Passo limitado (sem congelar nem disparar); valor inválido volta ao normal")
    void clamped() {
        assertEquals(AnimationInput.MIN_GAIT, new AnimationInput(true, true, false, false, 0, false, false, false,
                false, 1, 0, 0.01).gait(), 1e-12);
        assertEquals(AnimationInput.MAX_GAIT, new AnimationInput(true, true, false, false, 0, false, false, false,
                false, 1, 0, 9).gait(), 1e-12);
        assertEquals(1.0, new AnimationInput(true, true, false, false, 0, false, false, false, false, 1, 0,
                Double.NaN).gait(), 1e-12);
    }
}
