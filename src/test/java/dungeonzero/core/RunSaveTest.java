package dungeonzero.core;

import dungeonzero.combat.ResonanceConfig;
import dungeonzero.combat.ResonanceEnchantment;
import dungeonzero.combat.ResonanceModifier;
import dungeonzero.dungeon.Room;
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

/** SV01–SV10 — Partida salva: automática, ponto exato, fechar o jogo e continuar depois. */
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
    @DisplayName("SV02 — Morrer apaga a partida salva (não dá para voltar atrás)")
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
        assertFalse(Files.exists(saveFile()));
        assertFalse(open().getMenu().isContinueAvailable());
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
    @DisplayName("SV04 — Arquivo danificado: aviso no menu, arquivo descartado, nada quebra")
    void corruptedSave() throws IOException {
        Files.writeString(saveFile(), "format=1\nseed=abc\nfloor=2\n");
        GameManager game = open();
        assertTrue(game.getMenu().isContinueAvailable());
        assertFalse(game.loadSavedRun());
        assertEquals(GameState.MENU, game.getState());
        assertFalse(Files.exists(saveFile()));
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
}
