package dungeonzero.core;

import dungeonzero.combat.ResonanceConfig;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.OptionsStore;
import dungeonzero.ui.HeroAnimator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.event.KeyEvent;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * DF01–DF02 (1.4.3, §3) — A queda do herói aparece antes da tela de derrota. Antes a derrota entrava no mesmo quadro
 * da morte e o relógio da partida parava: a animação de queda nunca passava do primeiro quadro.
 */
class Defeat143Test {
    private static final double DT = 1 / 60.0;

    private GameManager dead(InputHandler input) throws Exception {
        Path dir = Files.createTempDirectory("dz-defeat143");
        GameManager g = new GameManager(input, ResonanceConfig.DEFAULT, new OptionsStore(dir.resolve("options.properties")));
        g.newGame(4301);
        g.forceState(GameState.PLAYING);
        g.getPlayer().takeDamage(1_000_000);
        g.update(DT);
        assertEquals(GameState.GAME_OVER, g.getState());
        return g;
    }

    @Test
    @DisplayName("DF01 — Durante a queda (0,9 s) a tela de derrota não aparece nem aceita teclas; depois aceita normalmente")
    void defeatWaitsForFall() throws Exception {
        InputHandler input = new InputHandler();
        GameManager g = dead(input);
        assertFalse(g.isDefeatScreenVisible());
        input.keyPressed(KeyEvent.VK_ENTER);
        g.update(DT);
        input.keyReleased(KeyEvent.VK_ENTER);
        g.update(DT);
        assertEquals(GameState.GAME_OVER, g.getState(), "ENTER durante a queda é ignorado");
        for (int i = 0; i < 70; i++) {
            g.update(DT);
        }
        assertTrue(g.isDefeatScreenVisible());
        assertTrue(g.getDeathSeconds() >= GameManager.DEATH_REVEAL_SECONDS);
        input.keyPressed(KeyEvent.VK_ENTER);
        g.update(DT);
        input.keyReleased(KeyEvent.VK_ENTER);
        g.update(DT);
        assertEquals(GameState.PLAYING, g.getState(), "depois da queda o ENTER retenta o andar");
        assertEquals(0, g.getDeathSeconds(), 1e-9);
    }

    @Test
    @DisplayName("DF02 — O relógio da queda anda com o da partida parado e leva o herói até o quadro deitado")
    void fallClockAdvances() throws Exception {
        GameManager g = dead(new InputHandler());
        double play = g.getPlayTimeSeconds();
        for (int i = 0; i < 50; i++) {
            g.update(DT);
        }
        assertEquals(play, g.getPlayTimeSeconds(), 1e-12, "a partida continua parada");
        assertTrue(g.getDeathSeconds() > 0.8);
        HeroAnimator.Pick pick = HeroAnimator.pick(g.getPlayer(), g.getDeathSeconds(), 0);
        assertTrue(pick.clip().startsWith("death."));
        assertEquals(HeroAnimator.DEATH_FRAMES - 1, pick.index());
        assertTrue(GameManager.DEATH_REVEAL_SECONDS >= HeroAnimator.DEATH_FRAMES * HeroAnimator.DEATH_FRAME_SECONDS,
                "a tela de derrota espera os 4 quadros da queda");
    }
}
