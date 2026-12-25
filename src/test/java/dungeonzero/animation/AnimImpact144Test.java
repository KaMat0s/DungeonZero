package dungeonzero.animation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * AI01–AI02 (1.4.4, §2) — O quadro de impacto não é cortado por uma habilidade pedida no mesmo quadro. Achado com o
 * BS01: o Varkos começava a descarga de pressão no quadro em que o martelo acertava, e a tela mostrava o começo da
 * descarga enquanto o dano era resolvido.
 */
class AnimImpact144Test {
    private static final double DT = 1 / 60.0;

    private static AnimationInput idle() {
        return new AnimationInput(true, false, false, false, 0, false, false, false, false, 1, 0, 1);
    }

    private static AnimationInput windup(double progress) {
        return new AnimationInput(true, false, false, true, progress, false, false, false, false, 1, 0, 1);
    }

    private static AnimationController striking(String set) {
        AnimationController c = new AnimationController(AnimationLibrary.get(set));
        for (int i = 0; i <= 30; i++) {
            c.update(DT, windup(i / 30.0));
        }
        c.update(DT, idle()); // fim da preparação: quadro 0 do ataque (impacto)
        assertEquals(AnimationState.ATTACK, c.getState());
        assertEquals(0, c.getFrame());
        return c;
    }

    @Test
    @DisplayName("AI01 — Habilidade pedida no impacto espera: o impacto e o seguimento aparecem e só depois a habilidade toca")
    void specialWaitsForImpact() {
        AnimationController c = striking("fdy_varkos");
        c.playSpecial();
        assertEquals(AnimationState.ATTACK, c.getState(), "o impacto continua na tela");
        double hold = c.getClip().frameSeconds() * AnimationController.IMPACT_HOLD_FRAMES;
        double t = 0;
        while (c.getState() == AnimationState.ATTACK && t < 1) {
            c.update(DT, idle());
            t += DT;
        }
        assertEquals(AnimationState.SPECIAL, c.getState(), "a habilidade tocou depois");
        assertEquals(hold, t, DT * 1.5, "esperou só o impacto e o seguimento");
    }

    @Test
    @DisplayName("AI02 — Clipe nomeado (troca de fase) também espera o impacto; um golpe novo cancela o pedido")
    void namedClipWaitsAndWindupCancels() {
        AnimationController c = striking("boss_dknight");
        c.playClip("phase");
        assertEquals(AnimationState.ATTACK, c.getState());
        for (int i = 0; i < 20 && c.getState() == AnimationState.ATTACK; i++) {
            c.update(DT, idle());
        }
        assertEquals("phase", c.getClip().name());
        AnimationController d = striking("skeleton");
        d.playSpecial();
        d.update(DT, windup(0.1)); // golpe novo antes do fim do impacto
        for (int i = 0; i < 30; i++) {
            d.update(DT, windup(0.1 + i / 40.0));
        }
        assertEquals(AnimationState.WINDUP, d.getState(), "o pedido antigo não interrompe a nova preparação");
    }
}
