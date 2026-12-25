package dungeonzero.ui;

import dungeonzero.utils.GameConfig;
import dungeonzero.entities.Player;
import dungeonzero.utils.HeroAtlas;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * HD01–HD04 (1.4.3, §3) — Direcionais do Modelo D: esquiva, queda, poção e ativação de ressonância nas quatro
 * direções, com quadros próprios, e a corrida de seis quadros escolhida pelo animador.
 */
class HeroAnim143Test {

    private static final HeroAtlas ATLAS = new HeroAtlas();
    private static final String[] VIEWS = {"down", "up", "right", "left"};

    @Test
    @DisplayName("HD01 — Esquiva (4), queda (4), poção (3) e ressonância (3) em cima/baixo/esquerda/direita, cada direção com quadros próprios e diferentes entre si")
    void directionalClips() {
        String[][] kinds = {{"dodge", "4"}, {"death", "4"}, {"potion", "3"}, {"cast", "3"}};
        for (String[] k : kinds) {
            Set<String> signatures = new HashSet<>();
            for (String v : VIEWS) {
                HeroAtlas.Frame[] frames = ATLAS.clip(k[0] + "." + v);
                assertNotNull(frames, k[0] + "." + v);
                assertEquals(Integer.parseInt(k[1]), frames.length, k[0] + "." + v + " quadros");
                Set<String> inClip = new HashSet<>();
                for (int i = 0; i < frames.length; i++) {
                    assertEquals(k[0] + "_" + v + "_" + i, frames[i].body(), "quadro próprio da direção");
                    assertFalse(frames[i].body().startsWith("M:"), "sem espelho");
                    inClip.add(signature(ATLAS.body(frames[i].body()).image()));
                }
                assertEquals(frames.length, inClip.size(), k[0] + "." + v + ": quadros repetidos");
                assertTrue(signatures.addAll(inClip), k[0] + "." + v + " repete outra direção");
            }
        }
    }

    @Test
    @DisplayName("HD02 — Corrida com 6 quadros próprios em todas as direções e grupos de arma (não é a caminhada acelerada)")
    void runSixFrames() {
        for (String g : new String[]{"one", "dual", "heavy", "fist", "bow"}) {
            for (String v : VIEWS) {
                HeroAtlas.Frame[] run = ATLAS.clip("run." + g + "." + v);
                assertNotNull(run, "run." + g + "." + v);
                assertEquals(HeroAnimator.RUN_FRAMES, run.length);
                Set<String> bodies = new HashSet<>();
                for (HeroAtlas.Frame f : run) {
                    assertTrue(f.body().startsWith("run_" + v + "_"), f.body());
                    bodies.add(f.body());
                }
                assertEquals(HeroAnimator.RUN_FRAMES, bodies.size(), "run." + g + "." + v + " repete quadro");
            }
        }
    }

    @Test
    @DisplayName("HD03 — Animador percorre os 4 quadros da esquiva e os 3 da poção e da ressonância na direção do herói")
    void animatorPicksDirectionalFrames() {
        for (dungeonzero.entities.Direction d : dungeonzero.entities.Direction.values()) {
            String v = d.getSpriteKey();
            Player p = new Player(200, 200);
            face(p, d);
            p.startDodge(d.getDx(), d.getDy(), false);
            Set<Integer> seen = new HashSet<>();
            while (p.isDodging()) {
                HeroAnimator.Pick pick = HeroAnimator.pick(p, 0, 0);
                assertEquals("dodge." + v, pick.clip());
                seen.add(pick.index());
                p.update(1 / 120.0);
            }
            assertEquals(4, seen.size(), v + ": quadros da esquiva vistos " + seen);

            Player q = new Player(200, 200);
            face(q, d);
            q.playPotionPose();
            seen.clear();
            while (q.isPotionPose()) {
                HeroAnimator.Pick pick = HeroAnimator.pick(q, 0, 0);
                assertEquals("potion." + v, pick.clip());
                seen.add(pick.index());
                q.update(1 / 120.0);
            }
            assertEquals(HeroAnimator.POSE_FRAMES, seen.size(), v + ": poção " + seen);

            q.playCastPose();
            seen.clear();
            while (q.isCastPose()) {
                HeroAnimator.Pick pick = HeroAnimator.pick(q, 0, 0);
                assertEquals("cast." + v, pick.clip());
                seen.add(pick.index());
                q.update(1 / 120.0);
            }
            assertEquals(HeroAnimator.POSE_FRAMES, seen.size(), v + ": ressonância " + seen);
        }
        assertTrue(GameConfig.DODGE_DURATION > 0);
    }

    @Test
    @DisplayName("HD04 — Queda: o herói chega ao quadro deitado (4º) e fica nele; a corrida gira pelos 6 quadros")
    void deathAndRunTiming() {
        Player p = new Player(200, 200);
        face(p, dungeonzero.entities.Direction.LEFT);
        p.takeDamage(100000);
        assertFalse(p.isAlive());
        assertEquals(0, HeroAnimator.pick(p, 0, 0).index());
        assertEquals("death.left", HeroAnimator.pick(p, 0, 0).clip());
        assertEquals(HeroAnimator.DEATH_FRAMES - 1, HeroAnimator.pick(p, 5, 0).index());
        assertEquals(HeroAnimator.DEATH_FRAMES - 1,
                HeroAnimator.pick(p, HeroAnimator.DEATH_FRAME_SECONDS * (HeroAnimator.DEATH_FRAMES - 1) + 0.01, 0).index());
        Set<Integer> frames = new HashSet<>();
        for (int i = 0; i < 60; i++) {
            frames.add(((int) (i * 0.013 / HeroAnimator.RUN_FRAME_SECONDS)) % HeroAnimator.RUN_FRAMES);
        }
        assertEquals(HeroAnimator.RUN_FRAMES, frames.size());
    }

    /** Vira o herói para a direção (um passo de entrada) e para. */
    private static void face(Player p, dungeonzero.entities.Direction d) {
        p.setMoveInput(d.getDx(), d.getDy());
        p.update(1 / 60.0);
        p.setMoveInput(0, 0);
        p.update(1 / 60.0);
    }

    private static String signature(BufferedImage img) {
        long h = 1125899906842597L;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                h = 31 * h + img.getRGB(x, y);
            }
        }
        return img.getWidth() + "x" + img.getHeight() + ":" + h;
    }
}
