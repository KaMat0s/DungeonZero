package dungeonzero.core;

import dungeonzero.combat.ResonanceConfig;
import dungeonzero.combat.ResonanceEnchantment;
import dungeonzero.combat.ResonanceModifier;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.DungeonKeeper;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.items.BuffType;
import dungeonzero.items.EquipmentSlot;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.Weapon;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.OptionsStore;
import dungeonzero.systems.Upgrade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** SV01–SV21 — Partida salva: automática, ponto exato, fechar o jogo e continuar depois. */
class RunSaveTest {

    private Path dir;
    private OptionsStore store;

    @BeforeEach
    void setUp() throws IOException {
        dir = Files.createTempDirectory("dz-save");
        store = new OptionsStore(dir.resolve("options.properties"));
    }

    private GameManager open() {
        return new GameManager(new InputHandler(), ResonanceConfig.DEFAULT, store);
    }

    private Path saveFile() {
        return dir.resolve(RunSave.FILE_NAME);
    }

    /** Assinatura do andar: tipo e posição de cada sala, inimigos (classe e posição) e baús. */
    private static List<String> layout(GameManager game) {
        List<String> out = new ArrayList<>();
        for (Room room : game.getFloor().getRooms()) {
            StringBuilder sb = new StringBuilder(room.getType() + "@" + room.getGridX() + "," + room.getGridY());
            for (Enemy e : room.getEnemies()) {
                sb.append(' ').append(e.getClass().getSimpleName()).append((int) e.getX()).append(',')
                        .append((int) e.getY());
            }
            sb.append(" baus=").append(room.getChests().size());
            out.add(sb.toString());
        }
        return out;
    }

    @Test
    @DisplayName("SV01 — Fechar e abrir de novo: Continuar volta ao mesmo andar, igual, com o personagem como estava")
    void continueAfterRestart() {
        GameManager first = open();
        first.newGame(4242);
        first.flushSaves();
        assertTrue(Files.exists(saveFile()), "andar 1 já grava");
        first.advanceFloor();
        Player p = first.getPlayer();
        // Estado para conferir: nível e melhoria, ouro, forja, item na bolsa, efeito, Tecelagem e corrupção.
        p.getProgress().gain(500, level -> 40, 30);
        Upgrade might = null;
        for (Upgrade u : new dungeonzero.systems.LevelUpSystem().getCatalog()) {
            if (u.id().equals("might")) {
                might = u;
            }
        }
        new dungeonzero.systems.LevelUpSystem().apply(p, might);
        p.addGold(321);
        Weapon sword = (Weapon) p.getInventory().getEquipped(EquipmentSlot.WEAPON);
        sword.upgrade();
        sword.upgrade();
        p.getInventory().add(ItemCatalog.create(ItemCatalog.POTION_GREATER));
        p.getBuffs().apply(BuffType.FURY, 20);
        first.getResonanceLoadout().restore(Set.of(ResonanceModifier.RUPTURE_VORACIOUS),
                Set.of(ResonanceEnchantment.values()[0]), Set.of(ResonanceModifier.RUPTURE_VORACIOUS),
                ResonanceEnchantment.values()[0]);
        first.advanceFloor(); // começo do andar 3: ponto de salvamento
        List<String> floor3 = layout(first);
        int attack = p.getAttack();
        int defense = p.getDefense();
        int maxHp = p.getMaxHp();
        int hp = p.getHp();
        int gold = p.getGold();
        int level = p.getProgress().getLevel();
        int potions = p.getInventory().countPotions();
        first.prepareExit(); // fechar o jogo

        GameManager second = open();
        assertTrue(second.getMenu().isContinueAvailable(), "Continuar disponível depois de reabrir");
        assertTrue(second.loadSavedRun());
        Player q = second.getPlayer();
        assertEquals(GameState.PLAYING, second.getState());
        assertEquals(3, second.getFloorNumber());
        assertEquals(floor3, layout(second), "o mesmo andar, refeito igual");
        assertEquals(level, q.getProgress().getLevel());
        assertEquals(1, q.getProgress().stacks("might"));
        assertEquals(attack, q.getAttack(), "melhoria e forja reaplicadas");
        assertEquals(defense, q.getDefense());
        assertEquals(maxHp, q.getMaxHp());
        assertEquals(hp, q.getHp());
        assertEquals(gold, q.getGold());
        assertEquals(potions, q.getInventory().countPotions());
        assertEquals(2, ((Weapon) q.getInventory().getEquipped(EquipmentSlot.WEAPON)).getUpgradeLevel());
        assertTrue(q.getBuffs().has(BuffType.FURY), "efeito ativo mantido");
        assertTrue(second.getResonanceLoadout().owns(ResonanceModifier.RUPTURE_VORACIOUS));
        assertEquals(ResonanceModifier.RUPTURE_VORACIOUS, second.getResonanceLoadout()
                .modifierFor(ResonanceModifier.RUPTURE_VORACIOUS.getCombination()));
        assertEquals(0, second.getRecords().getAbandoned(), "fechar o jogo não conta como abandono");
    }

    @Test
    @DisplayName("SV02 — Morrer apaga o salvamento normal; \"Continuar\" só retenta o andar pelo checkpoint (1.3)")
    void deathDeletesSave() {
        GameManager game = open();
        game.newGame(7);
        game.flushSaves();
        assertTrue(Files.exists(saveFile()));
        Player p = game.getPlayer();
        for (int i = 0; i < 50 && p.isAlive(); i++) {
            p.takeDamage(1000);
            game.update(1 / 60.0);
        }
        for (int i = 0; i < 120 && game.getState() != GameState.GAME_OVER; i++) {
            game.update(1 / 60.0);
        }
        assertEquals(GameState.GAME_OVER, game.getState());
        assertFalse(Files.exists(saveFile()), "o estado da derrota não é continuável");
        GameManager reopened = open();
        assertTrue(reopened.getMenu().isContinueAvailable(), "a retomada pendente fica no checkpoint");
        assertTrue(reopened.resumePendingCheckpoint());
        assertEquals(1, reopened.getFloorNumber());
        assertTrue(reopened.getPlayer().isAlive());
        assertEquals(reopened.getPlayer().getMaxHp(), reopened.getPlayer().getHp(), "vida do começo do andar");
    }

    @Test
    @DisplayName("SV03 — Novo jogo por cima da partida salva: ela conta como abandonada e é substituída")
    void newGameReplacesSave() {
        GameManager first = open();
        first.newGame(11);
        first.advanceFloor();
        first.prepareExit();
        GameManager second = open();
        second.startNewGameFromMenu();
        second.flushSaves();
        assertEquals(1, second.getFloorNumber());
        assertEquals(1, second.getRecords().getAbandoned());
        assertEquals("1", RunSave.read(saveFile()).getProperty("floor"));
    }

    @Test
    @DisplayName("SV04 — Arquivo danificado: aviso no menu, arquivo guardado de lado (não apagado), nada quebra")
    void corruptedSave() throws IOException {
        Files.writeString(saveFile(), "format=1\nseed=abc\nfloor=2\n");
        GameManager game = open();
        assertTrue(game.getMenu().isContinueAvailable());
        assertFalse(game.loadSavedRun());
        assertEquals(GameState.MENU, game.getState());
        assertFalse(Files.exists(saveFile()));
        try (var files = Files.list(dir)) {
            assertTrue(files.anyMatch(f -> f.getFileName().toString().startsWith("run.falhou-")),
                    "o arquivo que não carregou é guardado de lado, não apagado");
        }
    }

    @Test
    @DisplayName("SV05 — Só classes esperadas são aceitas ao ler o arquivo (filtro de desserialização)")
    void deserializationFilter() {
        String list = RunSave.encode(new ArrayList<>(List.of("x")));
        assertThrows(IllegalArgumentException.class, () -> RunSave.decode(list, java.util.Random.class));
        java.util.Random r = new java.util.Random(5);
        r.nextInt();
        java.util.Random copy = RunSave.decode(RunSave.encode(r), java.util.Random.class);
        assertEquals(r.nextLong(), copy.nextLong(), "sorteador continua do mesmo ponto");
    }

    @Test
    @DisplayName("SV06 — Sem pasta de opções (testes, disco sem permissão) o jogo não grava e segue normal")
    void noStoreNoSave() {
        GameManager game = new GameManager(new InputHandler());
        game.newGame(3);
        game.advanceFloor();
        assertFalse(game.hasSavedRun());
        assertEquals(2, game.getFloorNumber());
    }

    @Test
    @DisplayName("SV07 — Cada andar novo sobrescreve o ponto de salvamento com o andar atual")
    void checkpointEachFloor() {
        GameManager game = open();
        game.newGame(99);
        for (int i = 0; i < 6; i++) {
            game.advanceFloor();
        }
        game.flushSaves();
        assertEquals("7", RunSave.read(saveFile()).getProperty("floor"));
        assertTrue(game.hasSavedRun());
    }

    @Test
    @DisplayName("SV08 — Meio do andar: salas limpas, inimigos mortos e feridos, baú aberto, item no chão e posição")
    void exactMidFloorState() {
        GameManager first = open();
        first.newGame(2024);
        for (int i = 0; i < 6; i++) {
            first.advanceFloor(); // andar 7 (Cavernas)
        }
        first.forceState(GameState.PLAYING);
        List<Room> rooms = first.getFloor().getRooms();
        Room fought = null;
        for (Room r : rooms) {
            if (r.getType().isHostile() && r.getEnemies().size() >= 2) {
                fought = r;
                break;
            }
        }
        // Mata o primeiro inimigo e fere o segundo, dentro da sala, e deixa um item e moedas no chão.
        Enemy dead = fought.getEnemies().get(0);
        Enemy hurt = fought.getEnemies().get(1);
        first.placePlayer(fought, fought.getSpawnTile().x * 32 + 4, fought.getSpawnTile().y * 32 + 4);
        dead.takeDamage(100000);
        hurt.takeDamage(Math.max(1, hurt.getHp() / 2));
        hurt.setPosition(hurt.getX() + 7, hurt.getY() + 3);
        for (int i = 0; i < 3; i++) {
            first.update(1 / 60.0); // processa a morte (recompensas) normalmente
        }
        int hurtHp = hurt.getHp();
        double hurtX = hurt.getX();
        first.getPlayer().setPosition(fought.getSpawnTile().x * 32 + 10, fought.getSpawnTile().y * 32 + 12);
        fought.getItems().add(new dungeonzero.entities.ItemDrop(300, 300, ItemCatalog.create(ItemCatalog.IRON_SWORD)));
        fought.getCoins().add(new dungeonzero.entities.GoldCoin(320, 310, 17));
        Room withChest = null;
        for (Room r : rooms) {
            if (!r.getChests().isEmpty()) {
                withChest = r;
            }
        }
        if (withChest != null) {
            withChest.getChests().get(0).open();
        }
        int aliveInFought = (int) fought.getEnemies().stream().filter(Enemy::isAlive).count();
        double px = first.getPlayer().getX();
        double py = first.getPlayer().getY();
        int gold = first.getPlayer().getGold();
        assertTrue(first.getPlayer().isAlive());
        first.prepareExit();

        GameManager second = open();
        assertTrue(second.loadSavedRun());
        Room again = second.getFloor().getRooms().get(rooms.indexOf(fought));
        assertEquals(again, second.getCurrentRoom(), "volta para a mesma sala");
        assertEquals(px, second.getPlayer().getX(), 1e-6, "mesma posição");
        assertEquals(py, second.getPlayer().getY(), 1e-6);
        assertEquals(gold, second.getPlayer().getGold());
        assertEquals(aliveInFought, again.getEnemies().stream().filter(Enemy::isAlive).count(),
                "o inimigo morto não volta");
        Enemy hurtAgain = again.getEnemies().stream().filter(e -> Math.abs(e.getX() - hurtX) < 1e-6)
                .findFirst().orElseThrow();
        assertEquals(hurtHp, hurtAgain.getHp(), "o ferido continua ferido");
        assertTrue(again.getItems().stream().anyMatch(d -> d.getItem().getId().equals(ItemCatalog.IRON_SWORD)));
        assertTrue(again.getCoins().stream().anyMatch(c -> c.getAmount() == 17));
        if (withChest != null) {
            assertTrue(second.getFloor().getRooms().get(rooms.indexOf(withChest)).getChests().get(0).isOpened(),
                    "baú aberto continua aberto (sem repetir o conteúdo)");
        }
    }

    @Test
    @DisplayName("SV09 — Salvamento automático: no máximo a cada 15 s de jogo, sem precisar fazer nada")
    void autosave() throws IOException {
        GameManager game = open();
        game.newGame(55);
        game.flushSaves();
        Files.delete(saveFile());
        for (int i = 0; i < (int) (GameManager.AUTOSAVE_SECONDS * 60) + 120; i++) {
            game.update(1 / 60.0);
            game.getPlayer().heal(1000);
        }
        game.flushSaves();
        assertTrue(Files.exists(saveFile()), "gravou sozinho");
        assertTrue(Double.parseDouble(RunSave.read(saveFile()).getProperty("playTime")) >= 14,
                "com o tempo de jogo atual");
    }

    @Test
    @DisplayName("SV10 — Fechar o jogo grava o ponto exato na hora (mesmo sem esperar o automático)")
    void exitSavesNow() {
        GameManager game = open();
        game.newGame(77);
        game.getPlayer().setPosition(game.getPlayer().getX() + 40, game.getPlayer().getY() + 20);
        game.getPlayer().addGold(55);
        double x = game.getPlayer().getX();
        game.prepareExit();
        java.util.Properties saved = RunSave.read(saveFile());
        assertEquals(x, Double.parseDouble(saved.getProperty("player.x")), 1e-6);
        assertTrue(saved.getProperty("wallet").startsWith("55;"));
    }

    @Test
    @DisplayName("SV11 — Reabrir com partida salva: o menu já vem em \"Continuar\" e mostra o andar salvo")
    void menuDefaultsToContinue() {
        GameManager first = open();
        first.newGame(5);
        first.advanceFloor();
        first.prepareExit();
        GameManager second = open();
        assertEquals(dungeonzero.ui.MenuView.Screen.MAIN, second.getMenu().getScreen());
        assertEquals(MenuController.CONTINUE, second.getMenu().getSelected(), "Enter continua, não recomeça");
        assertTrue(second.getMenu().getSavedRunInfo().startsWith("Partida salva: Andar 2"),
                second.getMenu().getSavedRunInfo());
    }

    @Test
    @DisplayName("SV12 — Arquivo principal estragado: a cópia de reserva do salvamento anterior é usada")
    void backupCopy() throws IOException {
        GameManager first = open();
        first.newGame(6);
        first.flushSaves();
        first.advanceFloor(); // segundo salvamento: o primeiro vira reserva
        first.prepareExit();
        assertTrue(Files.exists(RunSave.backupOf(saveFile())));
        Files.writeString(saveFile(), "lixo sem formato");
        GameManager second = open();
        assertTrue(second.getMenu().isContinueAvailable());
        assertTrue(second.loadSavedRun(), "carrega pela reserva");
        assertTrue(Files.readString(dir.resolve("save.log")).contains("cópia de reserva"));
    }

    @Test
    @DisplayName("SV13 — Partida jogada de verdade (bot, 3 andares, estatísticas cheias) recarrega igual")
    void realPlaythroughReloads() throws Exception {
        BalanceBot bot = new BalanceBot(BalanceBot.Profile.BALANCED, 1001, 0.9);
        java.lang.reflect.Field gameField = BalanceBot.class.getDeclaredField("game");
        java.lang.reflect.Field inputField = BalanceBot.class.getDeclaredField("input");
        gameField.setAccessible(true);
        inputField.setAccessible(true);
        GameManager first = new GameManager((InputHandler) inputField.get(bot), ResonanceConfig.DEFAULT, store);
        gameField.set(bot, first);
        bot.play(3);
        assertTrue(first.getPlayer().isAlive());
        assertTrue(first.getStatistics().getEnemiesDefeated() > 5, "estatísticas preenchidas");
        Player p = first.getPlayer();
        String before = p.getProgress().getLevel() + "/" + p.getAttack() + "/" + p.getDefense() + "/" + p.getMaxHp()
                + "/" + p.getGold() + "/" + p.getHp() + "/" + first.getStatistics().getEnemiesDefeated();
        List<String> floor = layout(first);
        first.prepareExit();

        GameManager second = open();
        assertTrue(second.loadSavedRun(), "carrega; antes falhava no filtro (Map$Entry) e o salvo era apagado");
        Player q = second.getPlayer();
        String after = q.getProgress().getLevel() + "/" + q.getAttack() + "/" + q.getDefense() + "/" + q.getMaxHp()
                + "/" + q.getGold() + "/" + q.getHp() + "/" + second.getStatistics().getEnemiesDefeated();
        assertEquals(before, after);
        assertEquals(floor, layout(second));
    }

    /** Leva a partida ao andar dado e entra na arena do chefe. */
    private static Room bossRoom(GameManager game) {
        for (Room r : game.getFloor().getRooms()) {
            if (r.getType() == dungeonzero.dungeon.RoomType.BOSS) {
                return r;
            }
        }
        throw new AssertionError("sem arena de chefe");
    }

    @Test
    @DisplayName("SV14 — Malakar no meio da luta: vida, fase, cristais quebrados e invocados continuam como estavam")
    void malakarMidFight() {
        GameManager first = open();
        first.newGame(2020);
        while (first.getFloorNumber() < 20) {
            first.advanceFloor();
        }
        first.forceState(GameState.PLAYING);
        Room arena = bossRoom(first);
        first.placePlayer(arena, arena.getSpawnTile().x * 32 + 4, arena.getSpawnTile().y * 32 + 4);
        dungeonzero.entities.caverns.Malakar malakar = (dungeonzero.entities.caverns.Malakar) arena.getEnemies()
                .stream().filter(e -> e instanceof dungeonzero.entities.caverns.Malakar).findFirst().orElseThrow();
        malakar.takeDamage((int) (malakar.getMaxHp() * 0.40)); // fase 2: cristais de corrupção
        for (int i = 0; i < 60 * 6 && arena.getEnemies().stream()
                .noneMatch(e -> e instanceof dungeonzero.entities.caverns.CorruptionCrystal); i++) {
            first.update(1 / 60.0);
            first.getPlayer().heal(10000);
        }
        List<Enemy> crystals = arena.getEnemies().stream()
                .filter(e -> e instanceof dungeonzero.entities.caverns.CorruptionCrystal && e.isAlive()).toList();
        assertTrue(crystals.size() >= 2, "cristais invocados: " + crystals.size());
        crystals.get(0).takeDamage(100000); // quebra um cristal
        for (int i = 0; i < 3; i++) {
            first.update(1 / 60.0);
        }
        long crystalsBefore = arena.getEnemies().stream()
                .filter(e -> e instanceof dungeonzero.entities.caverns.CorruptionCrystal && e.isAlive()).count();
        int hpBefore = malakar.getHp();
        int phaseBefore = malakar.getPhase();
        first.prepareExit();

        GameManager second = open();
        assertTrue(second.loadSavedRun());
        assertEquals(GameState.PAUSED, second.getState(), "no meio da luta, volta pausado");
        second.forceState(GameState.PLAYING);
        Room again = second.getCurrentRoom();
        dungeonzero.entities.caverns.Malakar back = (dungeonzero.entities.caverns.Malakar) again.getEnemies()
                .stream().filter(e -> e instanceof dungeonzero.entities.caverns.Malakar).findFirst().orElseThrow();
        assertEquals(hpBefore, back.getHp(), "vida do chefe");
        assertEquals(phaseBefore, back.getPhase(), "fase do chefe");
        assertEquals(crystalsBefore, again.getEnemies().stream()
                .filter(e -> e instanceof dungeonzero.entities.caverns.CorruptionCrystal && e.isAlive()).count(),
                "cristal quebrado não volta e os outros continuam");
        for (int i = 0; i < 60 * 5; i++) {
            second.update(1 / 60.0);
            second.getPlayer().heal(10000);
        }
        assertTrue(again.getEnemies().stream().filter(e -> e instanceof dungeonzero.entities.caverns.CorruptionCrystal
                && e.isAlive()).count() <= crystalsBefore, "fechar e abrir não renova os cristais");
    }

    @Test
    @DisplayName("SV15 — Memória adaptativa da IA (o que a masmorra aprendeu sobre o jogador) é restaurada")
    void aiMemoryRestored() throws Exception {
        BalanceBot bot = new BalanceBot(BalanceBot.Profile.OFFENSIVE, 1003, 0.9);
        java.lang.reflect.Field gameField = BalanceBot.class.getDeclaredField("game");
        java.lang.reflect.Field inputField = BalanceBot.class.getDeclaredField("input");
        gameField.setAccessible(true);
        inputField.setAccessible(true);
        GameManager first = new GameManager((InputHandler) inputField.get(bot), ResonanceConfig.DEFAULT, store);
        gameField.set(bot, first);
        bot.play(3);
        var memory = first.getAI().getDungeonMemory();
        assertTrue(memory.getCombatsObserved() > 0, "a IA observou combates");
        String profile = memory.getProfile().toString();
        int combats = memory.getCombatsObserved();
        double knowledge = memory.knowledge();
        first.prepareExit();
        GameManager second = open();
        assertTrue(second.loadSavedRun());
        var back = second.getAI().getDungeonMemory();
        assertEquals(combats, back.getCombatsObserved());
        assertEquals(profile, back.getProfile().toString(), "perfil aprendido do jogador");
        assertEquals(knowledge, back.knowledge(), 1e-9);
    }

    @Test
    @DisplayName("SV16 — Recargas e efeitos negativos não somem ao fechar: esquiva, poção, invulnerabilidade, corrupção")
    void cooldownsAndCorruption() throws Exception {
        GameManager first = open();
        first.newGame(31);
        for (int i = 0; i < 5; i++) {
            first.advanceFloor(); // andar 6: corrupção
        }
        first.forceState(GameState.PLAYING);
        Player p = first.getPlayer();
        p.getCorruption().gain(1000); // passa do limite: efeito Corrompido
        assertTrue(p.getCorruption().isCorrupted());
        double corruptedLeft = p.getCorruption().getCorruptedRemaining();
        java.lang.reflect.Field dodge = Player.class.getDeclaredField("dodgeCooldown");
        dodge.setAccessible(true);
        dodge.setDouble(p, 0.75);
        first.getItems().restorePotionCooldown(4.5);
        first.prepareExit();
        GameManager second = open();
        assertTrue(second.loadSavedRun());
        Player q = second.getPlayer();
        assertTrue(q.getCorruption().isCorrupted(), "efeito Corrompido continua");
        assertEquals(corruptedLeft, q.getCorruption().getCorruptedRemaining(), 1e-9);
        assertEquals(0.75, dodge.getDouble(q), 1e-9, "recarga da esquiva");
        assertEquals(4.5, second.getItems().getPotionCooldown(), 1e-9, "recarga da poção");
    }

    @Test
    @DisplayName("SV17 — Ressonâncias acumuladas e combinação preparada continuam depois de carregar")
    void resonancesRestored() throws Exception {
        GameManager first = open();
        first.newGame(41);
        first.forceState(GameState.PLAYING);
        dungeonzero.combat.ResonanceState state = first.getResonanceState();
        java.lang.reflect.Field active = dungeonzero.combat.ResonanceState.class.getDeclaredField("active");
        java.lang.reflect.Field durations = dungeonzero.combat.ResonanceState.class.getDeclaredField("durations");
        java.lang.reflect.Field prepared = dungeonzero.combat.ResonanceState.class.getDeclaredField("prepared");
        java.lang.reflect.Field remaining = dungeonzero.combat.ResonanceState.class.getDeclaredField("preparedRemaining");
        for (java.lang.reflect.Field f : List.of(active, durations, prepared, remaining)) {
            f.setAccessible(true);
        }
        @SuppressWarnings("unchecked")
        java.util.Map<dungeonzero.combat.ResonanceType, Double> a =
                (java.util.Map<dungeonzero.combat.ResonanceType, Double>) active.get(state);
        @SuppressWarnings("unchecked")
        java.util.Map<dungeonzero.combat.ResonanceType, Double> d =
                (java.util.Map<dungeonzero.combat.ResonanceType, Double>) durations.get(state);
        a.put(dungeonzero.combat.ResonanceType.RED, 3.25);
        d.put(dungeonzero.combat.ResonanceType.RED, 6.0);
        prepared.set(state, dungeonzero.combat.ResonanceCombination.values()[0]);
        remaining.setDouble(state, 2.5);
        first.prepareExit();
        GameManager second = open();
        assertTrue(second.loadSavedRun());
        dungeonzero.combat.ResonanceState back = second.getResonanceState();
        assertTrue(back.isActive(dungeonzero.combat.ResonanceType.RED));
        assertEquals(3.25, back.getRemaining(dungeonzero.combat.ResonanceType.RED), 1e-9);
        assertEquals(dungeonzero.combat.ResonanceCombination.values()[0], back.getPrepared());
        assertEquals(2.5, back.getPreparedRemaining(), 1e-9);
    }

    @Test
    @DisplayName("SV18 — Estado dos inimigos vivos: postura acumulada e modificador de elite restaurados")
    void enemyPostureAndElite() {
        GameManager first = open();
        first.newGame(51);
        for (int i = 0; i < 8; i++) {
            first.advanceFloor(); // andar 9
        }
        first.forceState(GameState.PLAYING);
        Enemy target = null;
        for (Room r : first.getFloor().getRooms()) {
            for (Enemy e : r.getEnemies()) {
                if (e.getMaxPosture() > 0 && !e.isBoss()) {
                    target = e;
                }
            }
        }
        target.makeElite(dungeonzero.entities.EliteModifier.GUARDIAN);
        target.addPosture(target.getMaxPosture() * 0.4);
        double posture = target.getPosture();
        int maxHp = target.getMaxHp();
        double x = target.getX();
        first.prepareExit();
        GameManager second = open();
        assertTrue(second.loadSavedRun());
        Enemy back = null;
        for (Room r : second.getFloor().getRooms()) {
            for (Enemy e : r.getEnemies()) {
                if (Math.abs(e.getX() - x) < 1e-6 && e.getElite() == dungeonzero.entities.EliteModifier.GUARDIAN) {
                    back = e;
                }
            }
        }
        assertTrue(back != null, "o elite continua elite");
        assertEquals(posture, back.getPosture(), 1e-9);
        assertEquals(maxHp, back.getMaxHp());
    }

    @Test
    @DisplayName("SV19 — Arquivo alterado ou truncado (soma SHA-256 não confere): usa a reserva e avisa no registro")
    void checksumTamper() throws IOException {
        GameManager first = open();
        first.newGame(61);
        first.flushSaves();
        first.advanceFloor();
        first.getPlayer().addGold(999);
        first.prepareExit();
        String text = Files.readString(saveFile());
        Files.writeString(saveFile(), text.replaceFirst("wallet=\\d+", "wallet=999999"));
        java.util.Properties read = RunSave.read(saveFile());
        assertFalse(read.getProperty("wallet").startsWith("999999"), "o arquivo editado não é aceito");
        assertTrue(Files.readString(dir.resolve("save.log")).contains("reserva"));
    }

    @Test
    @DisplayName("SV20 — Salvo do formato anterior (estatísticas serializadas, sem soma) continua carregando")
    void legacyFormat() throws IOException {
        GameManager first = open();
        first.newGame(71);
        first.advanceFloor();
        int kills = first.getStatistics().getEnemiesDefeated();
        first.prepareExit();
        java.util.Properties p = RunSave.read(saveFile());
        java.util.Properties old = new java.util.Properties();
        for (String k : p.stringPropertyNames()) {
            if (!k.startsWith("cs.") && !k.startsWith("ts.") && !k.equals("checksum")) {
                old.setProperty(k, p.getProperty(k));
            }
        }
        old.setProperty("format", "2");
        old.setProperty("stats.combat", RunSave.encode(RunSave.readCombatStatistics(p)));
        old.setProperty("stats.trade", RunSave.encode(RunSave.readTradeStatistics(p)));
        try (var out = Files.newOutputStream(saveFile())) {
            old.store(out, "formato 2");
        }
        GameManager second = open();
        assertTrue(second.loadSavedRun());
        assertEquals(kills, second.getStatistics().getEnemiesDefeated());
    }

    @Test
    @DisplayName("SV21 — Estatísticas gravadas como texto (sem serialização de objetos): golpes por arma conferem")
    void statisticsAsText() throws Exception {
        BalanceBot bot = new BalanceBot(BalanceBot.Profile.BALANCED, 1002, 0.9);
        java.lang.reflect.Field gameField = BalanceBot.class.getDeclaredField("game");
        java.lang.reflect.Field inputField = BalanceBot.class.getDeclaredField("input");
        gameField.setAccessible(true);
        inputField.setAccessible(true);
        GameManager first = new GameManager((InputHandler) inputField.get(bot), ResonanceConfig.DEFAULT, store);
        gameField.set(bot, first);
        bot.play(2);
        java.lang.reflect.Field swings = dungeonzero.combat.CombatStatistics.class.getDeclaredField("weaponSwings");
        swings.setAccessible(true);
        Object before = new java.util.LinkedHashMap<>((java.util.Map<?, ?>) swings.get(first.getStatistics()));
        assertFalse(((java.util.Map<?, ?>) before).isEmpty());
        first.prepareExit();
        String text = Files.readString(saveFile());
        assertFalse(text.contains("stats.combat="), "sem estatísticas serializadas");
        assertTrue(text.contains("cs.weaponSwings="));
        GameManager second = open();
        assertTrue(second.loadSavedRun());
        assertEquals(before, swings.get(second.getStatistics()));
    }

    @Test
    @DisplayName("SV22 — Crédito da forja, garantia de recompensa e técnica da Chrys voltam depois de reabrir (1.3)")
    void buildStateRestored() {
        GameManager first = open();
        first.newGame(5150);
        first.getPlayer().getWallet().addForgeCredit(137);
        first.getItems().getGuarantee().restore(1, 2);
        first.getResonanceLoadout().restore(Set.of(), Set.of(ResonanceEnchantment.CADENCE_ECHO), Set.of(),
                ResonanceEnchantment.CADENCE_ECHO);
        first.advanceFloor();
        first.prepareExit();

        GameManager second = open();
        assertTrue(second.loadSavedRun());
        assertEquals(137, second.getPlayer().getWallet().getForgeCredit());
        assertEquals(1, second.getItems().getGuarantee().getUselessStreak());
        assertEquals(2, second.getItems().getGuarantee().getAttuned());
        assertEquals(ResonanceEnchantment.CADENCE_ECHO, second.getResonanceLoadout().getEnchantment());
        second.update(1 / 60.0);
        assertEquals(9.0, second.getCombat().getTuning().pulseCooldown(), 1e-9,
                "técnica equipada já ajusta o combate depois de carregar");
    }

    @Test
    @DisplayName("SV23 — Keeper no meio da luta: vida, fase, placas arrancadas e sequência voltam iguais (1.3)")
    void keeperMidFight() {
        GameManager first = open();
        first.newGame(5005);
        while (first.getFloorNumber() < 5) {
            first.advanceFloor();
        }
        first.forceState(GameState.PLAYING);
        Room arena = bossRoom(first);
        first.placePlayer(arena, arena.getSpawnTile().x * 32 + 4, arena.getSpawnTile().y * 32 + 4);
        DungeonKeeper keeper = (DungeonKeeper) arena.getEnemies().stream()
                .filter(e -> e instanceof DungeonKeeper).findFirst().orElseThrow();
        keeper.takeDamage((int) (keeper.getMaxHp() * 0.55));
        for (int t = 0; t < 10 && !keeper.isPostureBroken(); t++) {
            keeper.addPosture(keeper.getMaxPosture());
        }
        for (int i = 0; i < 5; i++) {
            first.update(1 / 60.0);
            first.getPlayer().heal(10000);
        }
        assertEquals(1, keeper.getPlatesLost());
        int hp = keeper.getHp();
        int phase = keeper.getPhase();
        first.prepareExit();

        GameManager second = open();
        assertTrue(second.loadSavedRun());
        Room again = second.getCurrentRoom();
        DungeonKeeper back = (DungeonKeeper) again.getEnemies().stream()
                .filter(e -> e instanceof DungeonKeeper).findFirst().orElseThrow();
        assertEquals(hp, back.getHp());
        assertEquals(phase, back.getPhase());
        assertEquals(1, back.getPlatesLost(), "placa arrancada não volta");
        assertEquals(DungeonKeeper.ARMORED_FACTOR + DungeonKeeper.PLATE_STEP, back.frontFactor(), 1e-9);
    }
}
