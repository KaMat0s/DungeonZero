package dungeonzero.core;

import dungeonzero.combat.ResonanceConfig;
import dungeonzero.entities.Enemy;
import dungeonzero.items.Equipment;
import dungeonzero.items.ItemCatalog;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.OptionsStore;
import dungeonzero.systems.SoundSystem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.event.KeyEvent;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AU01–AU03 (1.4.4, §8) — Sincronia dos efeitos sonoros existentes com o que aparece na tela, medida pelos pedidos de
 * som do jogo (funciona sem saída de áudio). Não valida a qualidade do som: isso só com escuta humana.
 */
class Audio144Test {
    private static final double DT = 1 / 60.0;

    private static GameManager game(InputHandler input) throws Exception {
        Path dir = Files.createTempDirectory("dz-au144");
        GameManager g = new GameManager(input, ResonanceConfig.DEFAULT, new OptionsStore(dir.resolve("options.properties")));
        g.newGame(4404);
        for (int i = 0; i < 120; i++) { // passa a transição do andar
            g.update(DT);
        }
        g.forceState(GameState.PLAYING);
        g.getCurrentRoom().getEnemies().clear();
        return g;
    }

    private static void press(GameManager g, InputHandler input, int key) {
        input.keyPressed(key);
        g.update(DT);
        input.keyReleased(key);
    }

    @Test
    @DisplayName("AU01 — Golpe com preparação (martelo) soa quando a arma desce, não no aperto do botão; golpe sem preparação (espada) soa na hora")
    void swingOnRelease() throws Exception {
        InputHandler input = new InputHandler();
        GameManager g = game(input);
        g.getPlayer().getInventory().forceEquip((Equipment) ItemCatalog.create(ItemCatalog.TITANIC_HAMMER));
        SoundSystem s = g.getSound();
        int before = s.requestedOf(SoundSystem.Sound.SWING_HEAVY);
        press(g, input, KeyEvent.VK_SPACE);
        assertTrue(g.getPlayer().isAttackWindingUp(), "martelo preparando");
        assertEquals(before, s.requestedOf(SoundSystem.Sound.SWING_HEAVY), "sem sopro durante a preparação");
        int frames = 0;
        while (g.getPlayer().isAttackWindingUp() && frames < 60) {
            g.update(DT);
            frames++;
        }
        g.update(DT);
        g.update(DT);
        assertEquals(before + 1, s.requestedOf(SoundSystem.Sound.SWING_HEAVY), "um sopro quando a arma desce");
        assertTrue(frames >= 8, "a preparação do martelo dura ~0,18 s: " + frames + " quadros");

        for (int i = 0; i < 90; i++) {
            g.update(DT);
        }
        g.getPlayer().getInventory().forceEquip((Equipment) ItemCatalog.create(ItemCatalog.IRON_SWORD));
        int blade = s.requestedOf(SoundSystem.Sound.SWING_BLADE);
        press(g, input, KeyEvent.VK_SPACE);
        assertEquals(blade + 1, s.requestedOf(SoundSystem.Sound.SWING_BLADE), "espada: soa no mesmo quadro");
    }

    @Test
    @DisplayName("AU02 — O herói ferido por um inimigo tem som de impacto no mesmo quadro do dano")
    void playerHurtSound() throws Exception {
        InputHandler input = new InputHandler();
        GameManager g = game(input);
        SoundSystem s = g.getSound();
        int before = s.requestedOf(SoundSystem.Sound.HIT_FLESH);
        int hp = g.getPlayer().getHp();
        g.getCombatEvents().onPlayerDamaged(5, g.getPlayer().getCenterX(), g.getPlayer().getCenterY());
        assertEquals(before + 1, s.requestedOf(SoundSystem.Sound.HIT_FLESH));
        assertEquals(hp, g.getPlayer().getHp(), "o som não mexe na vida");
    }

    @Test
    @DisplayName("AU03 — Golpe pesado e golpe no chão de chefe soam no impacto; golpe comum de chefe não repete o estrondo")
    void bossHeavySound() throws Exception {
        InputHandler input = new InputHandler();
        GameManager g = game(input);
        SoundSystem s = g.getSound();
        Enemy knight = new dungeonzero.entities.caverns.DesecratedKnight(100, 100);
        int before = s.requestedOf(SoundSystem.Sound.HIT_HEAVY);
        g.getCombatEvents().bossImpact(knight, Enemy.StrikeKind.SLAM);
        assertEquals(before + 1, s.requestedOf(SoundSystem.Sound.HIT_HEAVY));
        g.getCombatEvents().bossImpact(knight, Enemy.StrikeKind.NORMAL);
        assertEquals(before + 1, s.requestedOf(SoundSystem.Sound.HIT_HEAVY));
    }
}
