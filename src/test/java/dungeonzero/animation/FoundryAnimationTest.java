package dungeonzero.animation;

import dungeonzero.dungeon.FoundryRoster;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.foundry.Axioma;
import dungeonzero.entities.foundry.Varkos;
import dungeonzero.utils.AssetManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** AF01–AF04: animações da Fundição (8 espécies e 2 chefes) — estados, direções, eventos e sincronia com o combate. */
class FoundryAnimationTest {

    private static final List<String> STATES = List.of("idle", "walk", "run", "windup", "attack", "windup_up",
            "attack_up", "windup_down", "attack_down", "recovery", "hurt", "stagger", "death", "special");

    private static int opaque(BufferedImage img) {
        int n = 0;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                n += (img.getRGB(x, y) >>> 24) > 0 ? 1 : 0;
            }
        }
        return n;
    }

    @Test
    @DisplayName("AF01 — Todas as folhas da Fundição têm os estados nas 3 direções (cima, baixo, lado; o jogo espelha)")
    void allStates() {
        assertEquals(10, AnimationLibrary.FOUNDRY_SETS.size());
        for (String name : AnimationLibrary.FOUNDRY_SETS) {
            AnimationSet set = AnimationLibrary.get(name);
            for (String s : STATES) {
                assertTrue(set.has(s), name + " sem " + s);
            }
            assertEquals(AnimationEvent.IMPACT, set.clip("attack").eventAt(0), name + ": dano no quadro 0 do ataque");
            assertEquals(AnimationEvent.IMPACT, set.clip("attack_up").eventAt(0));
            assertEquals(AnimationEvent.IMPACT, set.clip("attack_down").eventAt(0));
            assertFalse(set.clip("death").loop());
            assertTrue(set.clip("idle").loop());
        }
        for (String boss : List.of("fdy_varkos", "fdy_axioma")) {
            AnimationSet set = AnimationLibrary.get(boss);
            assertTrue(set.has("entry") && set.has("phase") && set.has("exposed"), boss + ": entrada, fase, exposto");
        }
    }

    @Test
    @DisplayName("AF02 — Quadros com arte, cache de quadros e espelho; a arte oficial aparece no repouso")
    void framesAndCache() {
        AssetManager assets = new AssetManager();
        for (String name : AnimationLibrary.FOUNDRY_SETS) {
            AnimationSet set = AnimationLibrary.get(name);
            AnimationClip idle = set.clip("idle");
            BufferedImage a = assets.animationFrame(set, idle.row(), 0, false, false);
            assertTrue(opaque(a) > 100, name);
            assertSame(a, assets.animationFrame(set, idle.row(), 0, false, false), "cache: a mesma imagem");
            BufferedImage left = assets.animationFrame(set, idle.row(), 0, true, false);
            assertEquals(a.getWidth(), left.getWidth());
            AnimationClip death = set.clip("death");
            assertTrue(opaque(assets.animationFrame(set, death.row(), 0, false, false)) > 100);
        }
    }

    @Test
    @DisplayName("AF03 — Sincronia: a preparação segue o progresso real do golpe e o ataque começa no quadro do dano")
    void syncWithCombat() {
        for (FoundryRoster.Species sp : FoundryRoster.Species.values()) {
            Enemy e = FoundryRoster.create(sp, 100, 100, new Difficulty(1, 1));
            AnimationController anim = e.getAnimation();
            assertNotNull(anim, sp.name());
            e.setAggro(true);
            for (int i = 0; i < 40; i++) {
                e.update(1 / 60.0); // deixa a reação de alerta (clipe especial) terminar
            }
            if (!e.beginWindup(Enemy.StrikeKind.NORMAL, 0.5)) {
                continue; // espécies que só atacam com habilidade própria (Sino, Fole, atiradores)
            }
            e.update(1 / 60.0);
            assertEquals(AnimationState.WINDUP, anim.getState(), sp.name());
            boolean attacked = false;
            for (int i = 0; i < 60 && !attacked; i++) {
                e.update(1 / 60.0);
                if (anim.getState() == AnimationState.ATTACK) {
                    attacked = true;
                    assertTrue(e.consumeStrike() || !e.isAlive(), sp.name() + ": golpe liberado no quadro do ataque");
                }
            }
            assertTrue(attacked, sp.name());
        }
    }

    @Test
    @DisplayName("AF04 — Chefes: clipes de entrada e de núcleo/armadura exposta tocam quando o jogo pede; morte sem dano")
    void bossClips() {
        Axioma x = new Axioma(0, 0);
        x.playClipAnimation("entry");
        x.update(1 / 60.0);
        assertEquals(AnimationState.SPECIAL, x.getAnimation().getState());
        assertEquals("entry", x.getAnimation().getClip().name());
        x.exposeCore(3);
        x.update(1 / 60.0);
        assertEquals("exposed", x.getAnimation().getClip().name());
        Varkos v = new Varkos(0, 0);
        v.takeDamage(v.getMaxHp() * 2);
        v.update(1 / 60.0);
        assertEquals(AnimationState.DEATH, v.getAnimation().getState());
        assertEquals(0, v.takeDamage(50), "sem dano depois da morte");
    }
}
