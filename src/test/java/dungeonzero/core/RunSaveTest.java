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

/** SV01–SV07 — Partida salva no começo de cada andar: fechar o jogo e continuar depois. */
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
        assertEquals("7", RunSave.read(saveFile()).getProperty("floor"));
        assertTrue(game.hasSavedRun());
    }
}
