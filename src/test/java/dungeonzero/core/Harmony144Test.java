package dungeonzero.core;

import dungeonzero.combat.ResonanceCombination;
import dungeonzero.combat.ResonanceConfig;
import dungeonzero.combat.ResonanceSystem;
import dungeonzero.combat.ResonanceType;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Skeleton;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.OptionsStore;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.event.KeyEvent;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * HM01–HM03 (1.4.4, §4) — Habilidade harmonizada: preparada com uma frequência estável (esquiva perfeita precisa ou
 * bloqueio perfeito), abre a guarda de quem acerta. Nenhum multiplicador mudou (ResonanceTuning142Test RS01).
 */
class Harmony144Test {
    private static final double DT = 1 / 60.0;

    private static ResonanceSystem system() {
        return new ResonanceSystem(ResonanceConfig.DEFAULT, new dungeonzero.combat.ResonanceListener() {
            @Override
            public void onFrequencyGenerated(ResonanceType type, boolean renewed) {
            }

            @Override
            public void onFrequencyExpired(ResonanceType type) {
            }

            @Override
            public void onCombined(ResonanceCombination combination) {
            }

            @Override
            public void onAbilityExpired(ResonanceCombination combination) {
            }

            @Override
            public void onAbilityConsumed(ResonanceCombination combination) {
            }
        });
    }

    private static void red(ResonanceSystem r) {
        for (int i = 0; i < ResonanceConfig.DEFAULT.redHitsRequired(); i++) {
            r.onValidAttack();
            r.update(0.3);
        }
    }

    @Test
    @DisplayName("HM01 — Esquiva precisa e depois a sequência de golpes: a Ruptura sai harmonizada; a esquiva perfeita comum não harmoniza")
    void preciseMakesHarmonized() {
        ResonanceSystem r = system();
        r.markNextStable();
        r.onPerfectDodge();          // azul estável
        red(r);                      // vermelho comum: forma a Ruptura com o azul estável
        assertEquals(ResonanceCombination.CRIMSON_RUPTURE, r.getState().getPrepared());
        assertTrue(r.isPreparedHarmonized());
        ResonanceSystem.PreparedAbility used = r.consumePrepared(dungeonzero.combat.CombatAction.ATTACK);
        assertTrue(used.harmonized());
        assertFalse(r.isPreparedHarmonized(), "consumida: o próximo preparo começa do zero");

        ResonanceSystem plain = system();
        plain.onPerfectDodge();
        red(plain);
        assertEquals(ResonanceCombination.CRIMSON_RUPTURE, plain.getState().getPrepared());
        assertFalse(plain.isPreparedHarmonized());
        assertEquals(0, plain.getHarmonizedPrepared());
    }

    @Test
    @DisplayName("HM02 — Bloqueio perfeito (cinza estável) com a Fúria ativa: Colapso harmonizado; frequência estável que expira não harmoniza depois")
    void perfectBlockAndExpiry() {
        ResonanceSystem r = system();
        red(r);
        r.onPerfectBlock(9L);
        assertEquals(ResonanceCombination.TITANIC_COLLAPSE, r.getState().getPrepared());
        assertTrue(r.isPreparedHarmonized());

        ResonanceSystem e = system();
        e.markNextStable();
        e.onPerfectDodge();
        e.update(ResonanceConfig.DEFAULT.frequencyDuration() * 3); // o azul estável expira
        e.onPerfectDodge();
        red(e);
        assertFalse(e.isPreparedHarmonized(), "a estabilidade não sobrevive à frequência");
    }

    @Test
    @DisplayName("HM03 — No jogo: a Ruptura harmonizada abre a guarda (postura exposta) do inimigo atingido, sem dano a mais")
    void openingInGame() throws Exception {
        Path dir = Files.createTempDirectory("dz-hm144");
        InputHandler input = new InputHandler();
        GameManager g = new GameManager(input, ResonanceConfig.DEFAULT, new OptionsStore(dir.resolve("options.properties")));
        g.newGame(4405);
        for (int i = 0; i < 120; i++) {
            g.update(DT);
        }
        g.forceState(GameState.PLAYING);
        g.getCurrentRoom().getEnemies().clear();
        double px = g.getPlayer().getCenterX();
        double py = g.getPlayer().getCenterY();
        Enemy target = new Skeleton(px + 30, py - 10, Difficulty.NORMAL);
        g.getCurrentRoom().addEnemy(target);
        input.keyPressed(KeyEvent.VK_RIGHT);
        g.update(DT);
        input.keyReleased(KeyEvent.VK_RIGHT);
        g.update(DT);
        ResonanceSystem r = g.getResonance();
        r.markNextStable();
        r.onPerfectDodge();
        red(r);
        assertTrue(r.isPreparedHarmonized());
        assertFalse(target.isPostureExposed());
        int hp = target.getHp();
        input.keyPressed(KeyEvent.VK_SPACE);
        g.update(DT);
        input.keyReleased(KeyEvent.VK_SPACE);
        g.update(DT);
        assertTrue(target.getHp() < hp, "a Ruptura acertou");
        assertTrue(target.isPostureExposed(), "guarda aberta pela habilidade harmonizada");
    }
}
