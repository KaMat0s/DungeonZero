package dungeonzero.core;

import dungeonzero.combat.ResonanceConfig;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.Enemy;
import dungeonzero.items.ItemCatalog;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.OptionsStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SS01–SS08 (1.4): segurança dos salvamentos e dos checkpoints — reserva que não é apagada por um principal
 * danificado, nova tentativa depois de falha de disco, checkpoint no disco antes do salvo do andar novo, gravação
 * depois de qualquer mudança consolidada, golpe derradeiro (chefe e herói no mesmo quadro) e auxílio da forja sem
 * exploração.
 */
class SaveSafetyTest {

    private static final double DT = 1 / 60.0;

    private Path dir;
    private InputHandler input;
    private GameManager manager;

    @BeforeEach
    void setUp() throws java.io.IOException {
        dir = Files.createTempDirectory("dz-safety");
        ItemCatalog.setLegacyLocked(java.util.Set.of());
        input = new InputHandler();
        manager = new GameManager(input, ResonanceConfig.DEFAULT, new OptionsStore(dir.resolve("options.properties")));
    }

    private static Properties props(String value) {
        Properties p = new Properties();
        p.setProperty("format", String.valueOf(RunSave.FORMAT));
        p.setProperty("value", value);
        return p;
    }

    private void die() {
        manager.getPlayer().takeDamage(1_000_000);
        for (int i = 0; i < 600 && manager.getState() != GameState.GAME_OVER; i++) {
            manager.update(DT);
        }
        assertEquals(GameState.GAME_OVER, manager.getState());
    }

    @Test
    @DisplayName("SS01 — Principal danificado não apaga a reserva boa na próxima gravação")
    void backupSurvivesCorruptMain() throws Exception {
        Path file = dir.resolve("run.properties");
        assertTrue(RunSave.write(file, props("A")));
        assertTrue(RunSave.write(file, props("B"))); // reserva = A
        Files.writeString(file, "lixo"); // queda de energia no meio de uma cópia externa, etc.
        assertTrue(RunSave.write(file, props("C")));
        assertEquals("C", RunSave.read(file).getProperty("value"));
        Properties backup = new Properties();
        try (var in = Files.newInputStream(RunSave.backupOf(file))) {
            backup.load(in);
        }
        // antes da 1.4 a cópia do principal danificado substituía a reserva e as duas ficavam ruins
        assertEquals("A", backup.getProperty("value"), "a reserva boa não foi trocada pelo principal danificado");
        assertFalse(Files.exists(file.resolveSibling("run.properties.tmp")), "sem temporário sobrando");
    }

    @Test
    @DisplayName("SS02 — Arquivo que não carrega é guardado de lado com nome próprio (também o checkpoint)")
    void quarantineNames() throws Exception {
        assertEquals("checkpoint.falhou-X.properties",
                RunSave.quarantineName(dir.resolve("checkpoint.properties"), "X", false));
        assertEquals("run.falhou-X.bak.properties", RunSave.quarantineName(dir.resolve("run.properties"), "X", true));
        Path cp = dir.resolve("checkpoint.properties");
        Files.writeString(cp, "lixo");
        RunSave.quarantine(cp, "teste");
        assertFalse(Files.exists(cp));
        try (var files = Files.list(dir)) {
            assertTrue(files.anyMatch(f -> f.getFileName().toString().startsWith("checkpoint.falhou-")));
        }
    }

    @Test
    @DisplayName("SS03 — Falha de disco: a gravação fica guardada e entra na próxima tentativa")
    void retryAfterFailure() throws Exception {
        Path blocker = dir.resolve("saves");
        Files.writeString(blocker, "um arquivo onde deveria haver uma pasta");
        Path file = blocker.resolve("run.properties");
        SaveWriter writer = new SaveWriter(file);
        writer.submit(props("X"));
        writer.flush();
        assertFalse(writer.isLastWriteOk());
        assertTrue(writer.hasFailedWrite(), "o dado não foi descartado");
        assertEquals(1, writer.getFailures());
        Files.delete(blocker); // o disco voltou
        assertTrue(writer.retryFailed());
        writer.flush();
        assertTrue(writer.isLastWriteOk());
        assertFalse(writer.hasFailedWrite());
        assertEquals("X", RunSave.read(file).getProperty("value"));
    }

    @Test
    @DisplayName("SS04 — Checkpoint do andar novo já está no disco quando o andar começa (fechar na troca não o perde)")
    void checkpointWrittenBeforeFloorStarts() {
        manager.newGame(ExpeditionMode.EXPEDITION);
        manager.newGame(77);
        manager.advanceFloor();
        // lido direto do arquivo, sem esperar a thread de gravação
        Properties p = RunSave.read(dir.resolve("checkpoint.properties"));
        assertNotNull(p, "checkpoint no disco");
        assertEquals("2", p.getProperty("checkpoint.floor"));
    }

    @Test
    @DisplayName("SS05 — Beber poção, descartar, forjar com crédito: cada mudança consolidada pede gravação")
    void consolidatedChangesSave() {
        manager.newGame(91);
        manager.forceState(GameState.PLAYING);
        for (int i = 0; i < 5; i++) {
            manager.update(DT);
        }
        int before = manager.getSaveCount();
        manager.getPlayer().getWallet().addForgeCredit(50);
        manager.update(DT);
        manager.update(DT);
        assertTrue(manager.getSaveCount() > before, "crédito da forja");
        int afterCredit = manager.getSaveCount();
        int slot = -1;
        for (int i = 0; i < dungeonzero.items.Inventory.SIZE; i++) {
            if (manager.getPlayer().getInventory().get(i) != null) {
                slot = i;
                break;
            }
        }
        assertTrue(slot >= 0, "a partida começa com poções");
        manager.getPlayer().getInventory().takeOne(slot);
        manager.update(DT);
        manager.update(DT);
        assertTrue(manager.getSaveCount() > afterCredit, "item consumido/descartado");
        int idle = manager.getSaveCount();
        for (int i = 0; i < 30; i++) {
            manager.update(DT);
        }
        assertEquals(idle, manager.getSaveCount(), "sem mudança, sem gravação extra (até o salvamento por tempo)");
    }

    @Test
    @DisplayName("SS06 — Golpe derradeiro: chefe e herói caem no mesmo quadro → herói fica com 1 de vida")
    void bossAndHeroSameFrame() {
        manager.newGame(ExpeditionMode.EXPEDITION);
        manager.newGame(5005);
        while (manager.getFloorNumber() < 5) {
            manager.advanceFloor();
        }
        manager.forceState(GameState.PLAYING);
        Room arena = manager.getFloor().getBossRoom();
        manager.placePlayer(arena, arena.getSpawnTile().x * 32 + 4, arena.getSpawnTile().y * 32 + 4);
        manager.update(DT);
        Enemy boss = arena.getEnemies().stream().filter(Enemy::isBoss).findFirst().orElseThrow();
        boss.takeDamage(1_000_000);
        manager.getPlayer().takeDamage(1_000_000);
        manager.update(DT);
        assertEquals(GameState.PLAYING, manager.getState());
        assertEquals(1, manager.getPlayer().getHp());
        assertEquals(0, manager.getExpeditionDeaths(), "não conta derrota");
    }

    @Test
    @DisplayName("SS07 — Auxílio da forja: na 3ª tentativa do mesmo andar, uma vez só, gravado no checkpoint")
    void recoveryAidOnce() {
        manager.newGame(ExpeditionMode.EXPEDITION);
        manager.newGame(4242);
        manager.advanceFloor();
        manager.advanceFloor();
        manager.forceState(GameState.PLAYING);
        int base = manager.getPlayer().getWallet().getForgeCredit();
        die();
        assertTrue(manager.resumeFromCheckpoint());
        assertEquals(base, manager.getPlayer().getWallet().getForgeCredit(), "1ª derrota: nada");
        die();
        assertTrue(manager.resumeFromCheckpoint());
        int aid = manager.getPlayer().getWallet().getForgeCredit() - base;
        assertTrue(aid > 0, "2ª derrota no mesmo andar: auxílio");
        assertTrue(manager.getAidGiven().contains(3));
        die();
        assertTrue(manager.resumeFromCheckpoint());
        assertEquals(base + aid, manager.getPlayer().getWallet().getForgeCredit(),
                "morrer de novo não repete nem perde o auxílio");
        assertTrue(aid <= dungeonzero.items.Wallet.MAX_FORGE_CREDIT);
    }

    @Test
    @DisplayName("SS08 — Clássica não recebe auxílio; nova expedição zera os andares auxiliados")
    void noAidInClassic() {
        manager.newGame(ExpeditionMode.EXPEDITION);
        manager.newGame(4242);
        manager.advanceFloor();
        manager.advanceFloor();
        manager.forceState(GameState.PLAYING);
        die();
        assertTrue(manager.resumeFromCheckpoint());
        die();
        assertTrue(manager.resumeFromCheckpoint());
        assertFalse(manager.getAidGiven().isEmpty());
        manager.newGame(ExpeditionMode.CLASSIC);
        manager.newGame(4243);
        assertTrue(manager.getAidGiven().isEmpty());
        assertEquals(0, manager.grantRecoveryAid());
    }
}
