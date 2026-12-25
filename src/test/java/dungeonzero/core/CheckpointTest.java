package dungeonzero.core;

import dungeonzero.combat.ResonanceConfig;
import dungeonzero.dungeon.Biome;
import dungeonzero.items.ItemCatalog;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.OptionsStore;
import dungeonzero.systems.RunRecords;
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

/**
 * CP01–CP18: checkpoints por andar (1.3), modos de expedição, retomada sem duplicação, tela de derrota, tentativas,
 * migração de saves anteriores e estatísticas separadas.
 */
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
        DefeatReveal.await(manager); // 1.4.3: a queda do herói antes da tela de derrota
    }

    private int potions() {
        return manager.getPlayer().getInventory().count(ItemCatalog.POTION_SMALL);
    }

    @Test
    @DisplayName("CP01 — Expedição registra checkpoint ao entrar em cada um dos 30 andares")
    void recordsEveryFloor() {
        manager.newGame(11);
        assertEquals(ExpeditionMode.EXPEDITION, manager.getExpeditionMode());
        assertEquals(1, manager.getCheckpointSummary().floor());
        for (int f = 2; f <= 30; f++) {
            manager.advanceFloor();
            assertEquals(f, manager.getCheckpointSummary().floor(), "andar " + f);
            assertTrue(CheckpointManager.isCheckpointFloor(f));
        }
        assertFalse(CheckpointManager.isCheckpointFloor(31), "não há andar 31");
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
    @DisplayName("CP03 — Retomar restaura o começo do andar (ouro, itens, nível) e conta a derrota")
    void resumeRestores() {
        manager.newGame(13);
        advanceTo(6);
        int gold = manager.getPlayer().getGold();
        int potions = potions();
        int level = manager.getPlayer().getProgress().getLevel();
        manager.getPlayer().addGold(777);
        manager.getPlayer().getInventory().add(ItemCatalog.create(ItemCatalog.POTION_SMALL));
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
    @DisplayName("CP08 — ENTER no Game Over retenta o andar; N pede confirmação antes de uma nova campanha")
    void gameOverKeys() {
        manager.newGame(18);
        advanceTo(11);
        die();
        tap(KeyEvent.VK_ENTER);
        assertEquals(GameState.PLAYING, manager.getState());
        assertEquals(11, manager.getFloorNumber());
        String id = manager.getExpeditionId();
        die();
        tap(KeyEvent.VK_N);
        assertTrue(manager.isConfirmingNewCampaign(), "há uma expedição para retomar: pede confirmação");
        tap(KeyEvent.VK_ESCAPE);
        assertFalse(manager.isConfirmingNewCampaign());
        assertEquals(GameState.GAME_OVER, manager.getState(), "cancelar não sai da tela");
        tap(KeyEvent.VK_N);
        tap(KeyEvent.VK_ENTER);
        assertEquals(GameState.PLAYING, manager.getState());
        assertEquals(1, manager.getFloorNumber());
        assertNotEquals(id, manager.getExpeditionId());
    }

    private void tap(int key) {
        input.keyPressed(key);
        manager.update(DT);
        input.keyReleased(key);
    }

    @Test
    @DisplayName("CP09 — Checkpoint adulterado é recusado: vale a reserva verificada (anterior), nunca o valor alterado")
    void tamperedRejected() throws Exception {
        manager.newGame(19);
        advanceTo(6);
        manager.flushSaves();
        Path file = dir.resolve("checkpoint.properties");
        tamper(file);
        die();
        assertTrue(manager.resumeFromCheckpoint(), "a reserva verificada (checkpoint anterior) ainda vale");
        assertTrue(manager.getFloorNumber() < 6, "volta a um checkpoint anterior verificado, da mesma expedição: "
                + manager.getFloorNumber());
        assertTrue(manager.getPlayer().getGold() < 999_999, "o valor adulterado nunca é carregado");
        advanceTo(6);
        manager.flushSaves();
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

    @Test
    @DisplayName("CP11 — Morrer em qualquer um dos 30 andares volta ao começo daquele andar")
    void everyFloorRetry() {
        manager.newGame(31);
        for (int f = 1; f <= 30; f++) {
            if (f > 1) {
                manager.advanceFloor();
                manager.forceState(GameState.PLAYING);
            }
            int gold = manager.getPlayer().getGold();
            manager.getPlayer().addGold(50);
            die();
            assertTrue(manager.resumeFromCheckpoint(), "andar " + f);
            assertEquals(f, manager.getFloorNumber(), "volta ao andar " + f + ", não a um marco anterior");
            assertEquals(gold, manager.getPlayer().getGold(), "andar " + f);
        }
        assertEquals(30, manager.getExpeditionDeaths());
    }

    @Test
    @DisplayName("CP12 — Tela de derrota: causa identificada, tentativas por andar e opções na ordem pedida")
    void deathScreen() {
        manager.newGame(32);
        advanceTo(3);
        manager.getPlayer().setDamageSource("Esqueleto");
        manager.getPlayer().takeDamage(1_000_000);
        manager.getPlayer().setDamageSource(null);
        die();
        assertEquals("Esqueleto", manager.getLastDeathCause());
        assertEquals(2, manager.getFloorAttempt(), "próxima tentativa no andar 3");
        assertEquals(java.util.List.of("Retentar andar", "Estatísticas da tentativa", "Menu principal",
                "Nova campanha"), manager.getGameOverOptionLabels());
        assertEquals(0, manager.getGameOverSelection(), "\"Retentar andar\" é a opção principal");
        String[] lines = manager.getCheckpointLines();
        assertTrue(lines[0].contains("andar 3"), lines[0]);
        tap(KeyEvent.VK_DOWN);
        tap(KeyEvent.VK_ENTER);
        assertTrue(manager.isGameOverDetail(), "estatísticas da tentativa");
        tap(KeyEvent.VK_ESCAPE);
        assertFalse(manager.isGameOverDetail(), "ESC volta ao resumo, sem sair");
        assertEquals(GameState.GAME_OVER, manager.getState());
        assertTrue(manager.resumeFromCheckpoint());
        die();
        assertEquals(3, manager.getFloorAttempt());
        assertNull(manager.getLastDeathCause(), "dano sem origem anotada: não identificado");
        manager.resumeFromCheckpoint();
        manager.advanceFloor();
        assertEquals(1, manager.getFloorAttempt(), "andar novo, primeira tentativa");
    }

    @Test
    @DisplayName("CP13 — Fechar o jogo depois de morrer: derrotas, tentativas e retomada ficam no disco")
    void deathSurvivesRestart() {
        manager.newGame(33);
        advanceTo(4);
        int gold = manager.getPlayer().getGold();
        die();
        die2();
        manager.prepareExit();
        GameManager reopened = newManager();
        assertTrue(reopened.getMenu().isContinueAvailable());
        assertTrue(reopened.hasPendingRetry());
        assertTrue(reopened.resumePendingCheckpoint());
        assertEquals(4, reopened.getFloorNumber());
        assertEquals(gold, reopened.getPlayer().getGold());
        assertEquals(2, reopened.getExpeditionDeaths(), "as derrotas não somem ao fechar o jogo");
        assertEquals(3, reopened.getFloorAttempt());
        assertFalse(reopened.hasPendingRetry(), "a retomada pendente foi usada");
        assertEquals(2, reopened.getRecords().getDeaths());
    }

    /** Segunda derrota no mesmo andar (retenta e morre de novo). */
    private void die2() {
        assertTrue(manager.resumeFromCheckpoint());
        die();
    }

    @Test
    @DisplayName("CP14 — Voltar ao menu depois de morrer não apaga nada; nova campanha no menu pede confirmação")
    void menuKeepsProgress() {
        manager.newGame(34);
        advanceTo(2);
        die();
        String id = manager.getExpeditionId();
        tap(KeyEvent.VK_ESCAPE);
        assertEquals(GameState.MENU, manager.getState());
        assertTrue(manager.getMenu().isContinueAvailable());
        int abandoned = manager.getRecords().getAbandoned();
        manager.getMenu().openMain();
        tap(KeyEvent.VK_UP); // Novo jogo
        tap(KeyEvent.VK_ENTER);
        assertEquals(MenuController.Screen.CONFIRM_NEW_GAME, manager.getMenu().getScreen(),
                "existe uma expedição para retomar: confirma antes");
        tap(KeyEvent.VK_ESCAPE);
        assertTrue(manager.getMenu().isContinueAvailable());
        manager.startNewGameFromMenu();
        assertNotEquals(id, manager.getExpeditionId());
        assertFalse(manager.hasPendingRetry());
        assertEquals(abandoned + 1, manager.getRecords().getAbandoned(), "a expedição deixada conta como abandonada");
    }

    @Test
    @DisplayName("CP15 — Save sem checkpoint do andar (versão anterior): migração marcada, sem inventar o começo do andar")
    void migration() throws Exception {
        manager.newGame(35);
        advanceTo(6);
        manager.flushSaves();
        Path cp = dir.resolve("checkpoint.properties");
        byte[] floor6 = java.nio.file.Files.readAllBytes(cp);
        advanceTo(8);
        manager.getPlayer().addGold(123);
        manager.prepareExit();
        manager.flushSaves();
        // como na 1.2: o último checkpoint é o do andar 6 (marcos a cada cinco andares)
        java.nio.file.Files.write(cp, floor6);
        java.nio.file.Files.deleteIfExists(cp.resolveSibling(cp.getFileName() + ".bak"));
        GameManager old = newManager();
        assertTrue(old.loadSavedRun());
        int gold = old.getPlayer().getGold();
        assertEquals(8, old.getFloorNumber());
        assertTrue(old.isMigratedCheckpoint(), "o checkpoint do andar 6 não serve para o 8: vira migração");
        assertEquals(8, old.getCheckpointSummary().floor());
        assertTrue(old.getCheckpointLines()[0].contains("migração"), old.getCheckpointLines()[0]);
        old.getPlayer().takeDamage(1_000_000);
        for (int i = 0; i < 600 && old.getState() != GameState.GAME_OVER; i++) {
            old.update(DT);
        }
        assertTrue(old.resumeFromCheckpoint());
        assertEquals(8, old.getFloorNumber(), "o progresso disponível (andar 8) é preservado");
        assertEquals(gold, old.getPlayer().getGold(), "estado do save carregado, nada inventado");
        old.advanceFloor();
        assertFalse(old.isMigratedCheckpoint(), "do andar 9 em diante, cada andar tem o seu começo");
        assertEquals(9, old.getCheckpointSummary().floor());

        // save antigo sem checkpoint nenhum
        manager = newManager();
        manager.newGame(36);
        advanceTo(3);
        manager.prepareExit();
        manager.flushSaves();
        java.nio.file.Files.deleteIfExists(cp);
        java.nio.file.Files.deleteIfExists(cp.resolveSibling(cp.getFileName() + ".bak"));
        GameManager none = newManager();
        assertTrue(none.loadSavedRun());
        assertTrue(none.isMigratedCheckpoint());
        assertEquals(3, none.getCheckpointSummary().floor());
    }

    @Test
    @DisplayName("CP16 — Chefe volta inteiro ao retentar; recompensas não se repetem (só existem no andar seguinte)")
    void bossRestored() {
        manager.newGame(37);
        advanceTo(5);
        dungeonzero.dungeon.Room boss = manager.getFloor().getBossRoom();
        dungeonzero.entities.Enemy keeper = boss.getEnemies().get(0);
        int full = keeper.getHp();
        keeper.takeDamage(full / 2);
        assertTrue(keeper.getHp() < full);
        int items = manager.getPlayer().getInventory().usedSlots();
        die();
        assertTrue(manager.resumeFromCheckpoint());
        dungeonzero.entities.Enemy again = manager.getFloor().getBossRoom().getEnemies().get(0);
        assertEquals(full, again.getHp(), "o chefe recomeça do estado inicial");
        assertEquals(items, manager.getPlayer().getInventory().usedSlots());
        manager.advanceFloor();
        assertEquals(6, manager.getCheckpointSummary().floor());
    }

    @Test
    @DisplayName("CP17 — Autosave ao entrar em sala, sem travar: a captura do estado é rápida e a escrita é em outra thread")
    void autosaveTriggers() {
        manager.newGame(38);
        manager.update(DT);
        int before = manager.getSaveCount();
        manager.advanceFloor(); // troca de andar entra numa sala
        manager.forceState(GameState.PLAYING);
        manager.update(DT);
        assertTrue(manager.getSaveCount() > before, "entrar numa sala grava");
        long worst = 0;
        for (int i = 0; i < 20; i++) {
            manager.requestSaveForTest();
            manager.update(DT);
            worst = Math.max(worst, manager.getLastCaptureNanos());
        }
        // A escrita em disco fica na thread de gravação; aqui só a captura do estado acontece no quadro.
        assertTrue(worst < 40_000_000L, "captura do estado: " + worst / 1e6 + " ms");
    }

    @Test
    @DisplayName("CP18 — Estatísticas da Expedição: derrota não encerra partida; vitória limpa × com retomadas")
    void expeditionRecords() {
        RunRecords r = new RunRecords();
        r.recordExpeditionDeath(7, 5, 40, 120);
        assertEquals(0, r.getRuns());
        assertEquals(1, r.getDeaths());
        assertEquals(7, r.getDeepestFloor());
        r.record(RunRecords.Outcome.VICTORY, 30, 100, 900, 3600);
        r.recordVictoryKind(false);
        assertEquals(1, r.getRuns());
        assertEquals(1, r.getCheckpointVictories());
        assertEquals(0, r.getCleanVictories());
    }

    @Test
    @DisplayName("CP19 — Os seis chefes recomeçam do zero ao retentar: vida, fase, invocações e arena limpas (1.3)")
    void everyBossRestarts() {
        for (int floor : new int[]{5, 10, 15, 20, 25, 30}) {
            manager = newManager();
            manager.newGame(900 + floor);
            advanceTo(floor);
            dungeonzero.dungeon.Room boss = manager.getFloor().getBossRoom();
            int count = boss.getEnemies().size();
            dungeonzero.entities.Enemy chief = boss.getEnemies().stream()
                    .filter(dungeonzero.entities.Enemy::isBoss).findFirst().orElseThrow();
            int full = chief.getHp();
            String type = chief.getClass().getSimpleName();
            manager.placePlayer(boss, boss.getSpawnTile().x * 32 + 4, boss.getSpawnTile().y * 32 + 4);
            chief.takeDamage((int) (full * 0.6)); // fase seguinte: invocações, cristais, mecanismos
            for (int i = 0; i < 60 * 5; i++) {
                manager.update(DT);
                manager.getPlayer().heal(10000);
            }
            die();
            assertTrue(manager.resumeFromCheckpoint(), "andar " + floor);
            dungeonzero.dungeon.Room again = manager.getFloor().getBossRoom();
            dungeonzero.entities.Enemy back = again.getEnemies().stream()
                    .filter(dungeonzero.entities.Enemy::isBoss).findFirst().orElseThrow();
            assertEquals(type, back.getClass().getSimpleName());
            assertEquals(full, back.getHp(), type + ": vida cheia");
            assertEquals(count, again.getEnemies().size(), type + ": sem invocações sobrando");
            assertTrue(again.getHazards().isEmpty(), type + ": arena sem perigos");
            assertTrue(again.getProjectiles().isEmpty(), type + ": sem projéteis");
            assertFalse(back.isPostureBroken());
            if (back instanceof dungeonzero.entities.DungeonKeeper k) {
                assertEquals(1, k.getPhase());
                assertEquals(0, k.getPlatesLost(), "placas inteiras");
            }
            assertEquals(floor, manager.getFloorNumber());
        }
    }
}
