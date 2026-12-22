package dungeonzero.core;

import dungeonzero.combat.ResonanceConfig;
import dungeonzero.dungeon.Biome;
import dungeonzero.items.ItemCatalog;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.OptionsStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.event.KeyEvent;
import java.nio.file.Path;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** CP01–CP10: checkpoints, modos de expedição, retomada sem duplicação e estatísticas separadas (1.2). */
class CheckpointTest {

    private static final double DT = 1 / 60.0;

    private Path dir;
    private InputHandler input;
    private GameManager manager;

    @BeforeEach
    void setUp() throws java.io.IOException {
        dir = java.nio.file.Files.createTempDirectory("dz-checkpoint");
        dungeonzero.items.ItemCatalog.setLegacyLocked(java.util.Set.of());
        input = new InputHandler();
        manager = newManager();
    }

    private GameManager newManager() {
        return new GameManager(input, ResonanceConfig.DEFAULT, new OptionsStore(dir.resolve("options.properties")));
    }

    private void advanceTo(int floor) {
        while (manager.getFloorNumber() < floor) {
            manager.advanceFloor();
        }
        manager.forceState(GameState.PLAYING);
    }

    private void die() {
        manager.getPlayer().takeDamage(1_000_000);
        for (int i = 0; i < 600 && manager.getState() != GameState.GAME_OVER; i++) {
            manager.update(DT);
        }
        assertEquals(GameState.GAME_OVER, manager.getState());
    }

    private int potions() {
        return manager.getPlayer().getInventory().count(ItemCatalog.POTION_SMALL);
    }

    @Test
    @DisplayName("CP01 — Expedição registra checkpoint no início e nos andares 6, 11, 16, 21 e 26")
    void recordsMilestones() {
        manager.newGame(11);
        assertEquals(ExpeditionMode.EXPEDITION, manager.getExpeditionMode());
        assertEquals(1, manager.getCheckpointSummary().floor());
        for (int f = 2; f <= 27; f++) {
            manager.advanceFloor();
            int expected = CheckpointManager.lastCheckpointUpTo(f);
            assertEquals(expected, manager.getCheckpointSummary().floor(), "andar " + f);
        }
        assertEquals(26, manager.getCheckpointSummary().floor());
    }

    @Test
    @DisplayName("CP02 — Transição 20→21: entra na Fundição e grava o checkpoint do andar 21")
    void transitionToFoundry() {
        manager.newGame(12);
        advanceTo(20);
        assertEquals(Biome.CAVERNS, Biome.of(manager.getFloorNumber()));
        manager.advanceFloor();
        assertEquals(21, manager.getFloorNumber());
        assertEquals(Biome.FOUNDRY, Biome.of(manager.getFloorNumber()));
        assertEquals(21, manager.getCheckpointSummary().floor());
    }

    @Test
    @DisplayName("CP03 — Retomar restaura o estado do checkpoint (andar, ouro, itens) e conta a derrota")
    void resumeRestores() {
        manager.newGame(13);
        advanceTo(6);
        int gold = manager.getPlayer().getGold();
        int potions = potions();
        int level = manager.getPlayer().getProgress().getLevel();
        manager.getPlayer().addGold(777);
        manager.getPlayer().getInventory().add(ItemCatalog.create(ItemCatalog.POTION_SMALL));
        advanceTo(8);
        die();
        assertTrue(manager.hasCheckpoint());
        assertTrue(manager.resumeFromCheckpoint());
        assertEquals(GameState.PLAYING, manager.getState());
        assertEquals(6, manager.getFloorNumber());
        assertEquals(gold, manager.getPlayer().getGold(), "ouro ganho depois do checkpoint não volta");
        assertEquals(potions, potions(), "itens ganhos depois do checkpoint não voltam");
        assertEquals(level, manager.getPlayer().getProgress().getLevel());
        assertEquals(1, manager.getExpeditionDeaths());
        assertTrue(manager.getPlayer().isAlive());
    }

    @Test
    @DisplayName("CP04 — Sem duplicação: retomar só vale depois de uma derrota e não multiplica ouro")
    void noDuplication() {
        manager.newGame(14);
        advanceTo(6);
        int gold = manager.getPlayer().getGold();
        assertFalse(manager.resumeFromCheckpoint(), "fora do Game Over não há retomada");
        die();
        assertTrue(manager.resumeFromCheckpoint());
        assertFalse(manager.resumeFromCheckpoint(), "a mesma derrota não retoma duas vezes");
        die();
        assertTrue(manager.resumeFromCheckpoint());
        assertEquals(gold, manager.getPlayer().getGold(), "retomadas repetidas não somam ouro");
        assertEquals(2, manager.getExpeditionDeaths());
    }

    @Test
    @DisplayName("CP05 — Checkpoint de outra expedição é recusado; nova expedição apaga o anterior")
    void crossExpedition() {
        manager.newGame(15);
        advanceTo(6);
        String first = manager.getExpeditionId();
        CheckpointManager cm = new CheckpointManager(dir.resolve("checkpoint.properties"));
        assertNotNull(cm.read(first));
        assertNull(cm.read("outra-expedicao"));
        manager.newGame(16);
        assertNotEquals(first, manager.getExpeditionId());
        assertNull(cm.read(first), "o checkpoint da expedição anterior não pode ser usado");
        assertEquals(1, manager.getCheckpointSummary().floor());
    }

    @Test
    @DisplayName("CP06 — Expedição Clássica: sem checkpoint; a derrota encerra (ENTER começa outra expedição)")
    void classicMode() {
        manager.newGame(ExpeditionMode.CLASSIC);
        advanceTo(7);
        assertFalse(manager.hasCheckpoint());
        assertNull(manager.getCheckpointSummary());
        die();
        assertFalse(manager.resumeFromCheckpoint());
        input.keyPressed(KeyEvent.VK_ENTER);
        manager.update(DT);
        input.keyReleased(KeyEvent.VK_ENTER);
        assertEquals(1, manager.getFloorNumber());
        assertEquals(ExpeditionMode.CLASSIC, manager.getExpeditionMode());
    }

    @Test
    @DisplayName("CP07 — Estatísticas separadas por modo (derrotas e retomadas)")
    void statsPerMode() {
        manager.newGame(17);
        int expDeaths = manager.getRecords().getDeaths();
        int classicDeaths = manager.getClassicRecords().getDeaths();
        advanceTo(6);
        die();
        manager.resumeFromCheckpoint();
        assertEquals(expDeaths + 1, manager.getRecords().getDeaths());
        assertEquals(1, manager.getRecords().getCheckpointResumes());
        assertEquals(classicDeaths, manager.getClassicRecords().getDeaths());
        manager.newGame(ExpeditionMode.CLASSIC);
        die();
        assertEquals(classicDeaths + 1, manager.getClassicRecords().getDeaths());
        GameManager reloaded = newManager();
        assertEquals(classicDeaths + 1, reloaded.getClassicRecords().getDeaths(), "persistido em disco");
        assertEquals(1, reloaded.getRecords().getCheckpointResumes());
    }

    @Test
    @DisplayName("CP08 — ENTER no Game Over retoma o checkpoint; N começa nova expedição")
    void gameOverKeys() {
        manager.newGame(18);
        advanceTo(11);
        die();
        input.keyPressed(KeyEvent.VK_ENTER);
        manager.update(DT);
        input.keyReleased(KeyEvent.VK_ENTER);
        assertEquals(GameState.PLAYING, manager.getState());
        assertEquals(11, manager.getFloorNumber());
        String id = manager.getExpeditionId();
        die();
        input.keyPressed(KeyEvent.VK_N);
        manager.update(DT);
        input.keyReleased(KeyEvent.VK_N);
        assertEquals(1, manager.getFloorNumber());
        assertNotEquals(id, manager.getExpeditionId());
    }

    @Test
    @DisplayName("CP09 — Checkpoint adulterado é recusado: vale a reserva verificada (anterior), nunca o valor alterado")
    void tamperedRejected() throws Exception {
        manager.newGame(19);
        advanceTo(6);
        Path file = dir.resolve("checkpoint.properties");
        tamper(file);
        die();
        assertTrue(manager.resumeFromCheckpoint(), "a reserva verificada (checkpoint anterior) ainda vale");
        assertEquals(1, manager.getFloorNumber(), "volta ao checkpoint anterior, da mesma expedição");
        assertTrue(manager.getPlayer().getGold() < 999_999, "o valor adulterado nunca é carregado");
        advanceTo(6);
        tamper(file);
        tamper(file.resolveSibling(file.getFileName() + ".bak"));
        die();
        assertFalse(manager.resumeFromCheckpoint(), "sem cópia válida não há retomada");
    }

    private static void tamper(Path file) throws Exception {
        if (!java.nio.file.Files.exists(file)) {
            return;
        }
        Properties p = new Properties();
        try (var in = java.nio.file.Files.newInputStream(file)) {
            p.load(in);
        }
        String key = p.stringPropertyNames().stream().filter(k -> k.toLowerCase().contains("wallet")).findFirst()
                .orElse(p.stringPropertyNames().stream().filter(k -> !k.contains("checksum")).findFirst().orElseThrow());
        p.setProperty(key, "999999;0");
        try (var out = java.nio.file.Files.newOutputStream(file)) {
            p.store(out, null);
        }
    }

    @Test
    @DisplayName("CP10 — Saves da 1.1.0 (sem modo nem expedição) carregam como Expedição")
    void legacySave() {
        assertEquals(ExpeditionMode.EXPEDITION, ExpeditionMode.parse(null));
        assertEquals(ExpeditionMode.CLASSIC, ExpeditionMode.parse("CLASSIC"));
        assertEquals(ExpeditionMode.EXPEDITION, ExpeditionMode.parse("lixo"));
    }
}
