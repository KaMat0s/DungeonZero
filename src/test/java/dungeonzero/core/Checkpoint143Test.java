package dungeonzero.core;

import dungeonzero.dungeon.Room;
import dungeonzero.items.Attribute;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.items.EquipmentSlot;
import dungeonzero.items.ItemStack;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 1.4.3 §10 — checkpoints com progressão real (o bot de balanceamento joga até o andar, como a ferramenta de
 * diagnóstico): retorno ao começo do andar, inventário, equipamentos, atributos e ouro intactos, sem duplicação, e o
 * mesmo estado depois de fechar e abrir o jogo de novo (pasta temporária — nunca a pasta do jogador).
 */
class Checkpoint143Test {
    private static final double DT = 1 / 60.0;

    /** Retrato do que o jogador carrega: deve ser igual no começo do andar, depois de morrer e depois de reabrir. */
    private static List<String> snapshot(GameManager g) {
        Player p = g.getPlayer();
        List<String> s = new ArrayList<>();
        s.add("andar=" + g.getFloorNumber());
        s.add("ouro=" + p.getGold());
        s.add("nivel=" + p.getProgress().getLevel());
        s.add("vidaMax=" + p.getMaxHp());
        s.add("arma=" + (p.getWeapon() == null ? "-" : p.getWeapon().getId() + "/" + p.getWeapon().getName()));
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            var eq = p.getInventory().getEquipped(slot);
            s.add(slot + "=" + (eq == null ? "-" : eq.getId() + "/" + eq.getName()));
        }
        for (int i = 0; i < dungeonzero.items.Inventory.SIZE; i++) {
            ItemStack st = p.getInventory().get(i);
            s.add("slot" + i + "=" + (st == null ? "-" : st.getItem().getId() + "x" + st.getCount()));
        }
        for (Attribute a : Attribute.values()) {
            s.add(a + "=" + p.getAttributes().value(a));
        }
        return s;
    }

    private static void die(GameManager g) {
        g.getPlayer().takeDamage(1_000_000);
        for (int i = 0; i < 600 && g.getState() != GameState.GAME_OVER; i++) {
            g.update(DT);
        }
        assertEquals(GameState.GAME_OVER, g.getState());
    }

    @Test
    @DisplayName("CK01 — Progressão real até o andar 7: morrer e retomar devolve inventário, equipamentos, atributos e ouro do começo do andar")
    void resumeRestoresEverything() throws Exception {
        Path dir = Files.createTempDirectory("dz-ck143");
        GameManager g = DevDiagnostics.prepare(new DevDiagnostics.Choice(7, false, "BALANCED", "", 1001), dir).game();
        List<String> start = snapshot(g);
        g.getPlayer().addGold(555);                                   // ganhos depois do checkpoint
        g.getPlayer().getInventory().add(dungeonzero.items.ItemCatalog.create(dungeonzero.items.ItemCatalog.POTION_SMALL));
        die(g);
        assertTrue(g.resumeFromCheckpoint());
        assertEquals(start.subList(0, 1), snapshot(g).subList(0, 1), "volta ao mesmo andar");
        assertEquals(start, snapshot(g), "tudo igual ao começo do andar (sem os ganhos perdidos, sem duplicar)");
        assertFalse(g.resumeFromCheckpoint(), "a mesma derrota não retoma duas vezes");
    }

    @Test
    @DisplayName("CK02 — Fechar e abrir de novo: a partida gravada volta com o mesmo andar, ouro, itens e equipamentos")
    void reopenKeepsProgress() throws Exception {
        Path dir = Files.createTempDirectory("dz-ck143b");
        GameManager g = DevDiagnostics.prepare(new DevDiagnostics.Choice(6, false, "BALANCED", "", 1002), dir).game();
        assertTrue(g.saveNow(true), "gravação síncrona (como ao fechar o jogo)");
        List<String> before = snapshot(g);
        GameManager reopened = new GameManager(new dungeonzero.systems.InputHandler(),
                dungeonzero.combat.ResonanceConfig.DEFAULT, new dungeonzero.systems.OptionsStore(dir.resolve("options.properties")));
        assertTrue(reopened.hasSavedRun());
        assertTrue(reopened.loadSavedRun(), "continuar a partida gravada");
        assertEquals(before, snapshot(reopened));
    }

    @Test
    @DisplayName("CK03 — Chefe com folha articulada (1.4.3): morrer na arena do Cavaleiro e retomar traz o chefe inteiro e animado")
    void bossResumeWithNewSheets() throws Exception {
        Path dir = Files.createTempDirectory("dz-ck143c");
        GameManager g = DevDiagnostics.prepare(new DevDiagnostics.Choice(10, true, "HIGH_RARITY", "", 1001), dir).game();
        Room arena = g.getFloor().getBossRoom();
        Enemy boss = arena.getEnemies().stream().filter(Enemy::isBoss).findFirst().orElseThrow();
        boss.takeDamage(boss.getMaxHp() / 2);
        die(g);
        assertTrue(g.resumeFromCheckpoint());
        Enemy again = g.getFloor().getBossRoom().getEnemies().stream().filter(Enemy::isBoss).findFirst().orElseThrow();
        assertEquals(again.getMaxHp(), again.getHp(), "chefe inteiro ao retentar");
        assertNotNull(again.getAnimation(), "folha articulada do Cavaleiro");
        assertEquals("boss_dknight", again.getAnimation().getSet().getName());
    }
}
