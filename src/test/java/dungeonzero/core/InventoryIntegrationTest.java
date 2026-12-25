package dungeonzero.core;

import dungeonzero.combat.ResonanceType;
import dungeonzero.dungeon.Dungeon;
import dungeonzero.dungeon.DungeonGenerator;
import dungeonzero.dungeon.Floor;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomType;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.ItemDrop;
import dungeonzero.entities.Player;
import dungeonzero.items.Chest;
import dungeonzero.items.EquipmentSlot;
import dungeonzero.items.ItemCatalog;
import dungeonzero.systems.InputHandler;
import dungeonzero.ui.GameView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.event.KeyEvent;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** I18–I26: inventário e itens no jogo completo, pelo teclado real (GameManager + InputHandler). */
class InventoryIntegrationTest {

    private static final double DT = 1 / 60.0;
    private InputHandler input;
    private GameManager game;

    @BeforeEach
    void setUp() {
        input = new InputHandler();
        game = new GameManager(input);
        game.newGame(31);
    }

    private void press(int key) {
        input.keyPressed(key);
        game.update(DT);
        input.keyReleased(key);
        game.update(DT);
    }

    private void run(double seconds) {
        for (int i = 0; i < Math.round(seconds / DT); i++) {
            game.update(DT);
        }
    }

    private Room roomOfType(RoomType type) {
        for (Room room : game.getFloor().getRooms()) {
            if (room.getType() == type) {
                return room;
            }
        }
        throw new AssertionError("Andar sem sala " + type);
    }

    @Test
    @DisplayName("I18 — Todo andar tem sala de tesouro com baú cheio; salas especiais com fonte; tudo alcançável")
    void generatorPlacesTreasure() {
        DungeonGenerator generator = new DungeonGenerator();
        int specials = 0;
        for (long seed = 0; seed < 60; seed++) {
            for (int f = 1; f <= 5; f++) {
                Floor floor = generator.generate(f, new Random(seed * 7 + f), Difficulty.NORMAL);
                int treasures = 0;
                for (Room room : floor.getRooms()) {
                    if (room.getType() == RoomType.TREASURE) {
                        treasures++;
                        assertEquals(1, room.getChests().size());
                        Chest chest = room.getChests().get(0);
                        assertFalse(chest.isOpened());
                        assertTrue(chest.peekContents().size() >= 2 && chest.getGold() > 0);
                        assertTrue(room.getEnemies().isEmpty());
                    } else if (room.getType() == RoomType.SPECIAL) {
                        specials++;
                        assertNotNull(room.getFountain());
                    } else {
                        assertTrue(room.getChests().isEmpty());
                    }
                }
                assertEquals(1, treasures, "andar " + f + " seed " + seed);
                assertTrue(floor.getCombatRoomCount() >= (f == 5 ? 1 : 2));
            }
        }
        assertTrue(specials > 60, "Salas especiais aparecem: " + specials);
        Dungeon dungeon = new Dungeon(5);
        assertNotNull(dungeon.getRandom());
    }

    @Test
    @DisplayName("I19 — Tecla I abre e fecha o inventário; o mundo e a Ressonância ficam congelados")
    void inventoryFreezesWorld() {
        Room combat = roomOfType(RoomType.COMBAT);
        game.placePlayer(combat, 15 * 32 + 6, 10 * 32 + 9);
        run(0.5);
        game.getResonance().onPerfectDodge();
        Enemy enemy = combat.getEnemies().get(0);
        double time = game.getPlayTimeSeconds();
        double aiTime = game.getAI().getTime();
        press(KeyEvent.VK_I);
        assertEquals(GameState.INVENTORY, game.getState());
        double ex = enemy.getX();
        double ey = enemy.getY();
        double remaining = game.getResonanceState().getRemaining(ResonanceType.BLUE);
        run(3);
        assertEquals(ex, enemy.getX(), 0);
        assertEquals(ey, enemy.getY(), 0);
        assertEquals(remaining, game.getResonanceState().getRemaining(ResonanceType.BLUE), 0);
        assertEquals(time, game.getPlayTimeSeconds(), 0, "O quadro que abre o inventário já não simula o mundo");
        assertEquals(aiTime, game.getAI().getTime(), 0);
        press(KeyEvent.VK_I);
        assertEquals(GameState.PLAYING, game.getState());
        press(KeyEvent.VK_I);
        press(KeyEvent.VK_ESCAPE);
        assertEquals(GameState.PLAYING, game.getState(), "ESC fecha o inventário (não pausa)");
    }

    @Test
    @DisplayName("I20 — Navegar e equipar pelo teclado atualiza os atributos na hora")
    void equipWithKeyboard() {
        Player player = game.getPlayer();
        player.getInventory().add(ItemCatalog.create(ItemCatalog.IRON_SWORD)); // espaço 1 (0 = poção inicial)
        player.getInventory().add(ItemCatalog.create(ItemCatalog.LEATHER_ARMOR)); // espaço 2
        press(KeyEvent.VK_I);
        assertEquals(0, ((GameView) game).getInventorySelection());
        press(KeyEvent.VK_RIGHT);
        assertEquals(1, game.getInventorySelection());
        press(KeyEvent.VK_ENTER);
        assertEquals(17, player.getAttack());
        assertTrue(game.getInventoryFeedback().contains("Equipado: Espada de Ferro"));
        press(KeyEvent.VK_D);
        press(KeyEvent.VK_SPACE);
        assertEquals(5, player.getDefense());
        // Coluna de equipamentos: à esquerda da coluna 0; desequipar a arma.
        press(KeyEvent.VK_LEFT);
        press(KeyEvent.VK_LEFT);
        press(KeyEvent.VK_LEFT);
        assertEquals(InventoryController.FIRST_EQUIPMENT, game.getInventorySelection());
        press(KeyEvent.VK_ENTER);
        assertEquals(10, player.getAttack());
        assertEquals(null, player.getInventory().getEquipped(EquipmentSlot.WEAPON));
        // Navegação em volta: cima a partir da linha 0 vai para a última linha.
        game.selectInventorySlot(0);
        press(KeyEvent.VK_UP);
        assertEquals(8, game.getInventorySelection());
    }

    @Test
    @DisplayName("I21 — R bebe poção no mundo, sem passar do máximo; a IA registra a ação (perfil de cura)")
    void quickPotionInWorld() {
        Player player = game.getPlayer();
        press(KeyEvent.VK_R);
        assertEquals(1, player.getInventory().countPotions(), "Vida cheia: poção não usada");
        player.takeDamage(10);
        press(KeyEvent.VK_R);
        assertEquals(100, player.getHp());
        assertEquals(0, player.getInventory().countPotions());
        assertEquals(1, game.getStatistics().getPotionsUsed());
        assertEquals(1, game.getAI().getTracker().getPotions());
    }

    @Test
    @DisplayName("I22 — X descarta o item selecionado no chão da sala; ao se afastar e voltar, ele é recolhido")
    void discardWithKeyboard() {
        Player player = game.getPlayer();
        Room room = game.getCurrentRoom();
        press(KeyEvent.VK_I);
        press(KeyEvent.VK_X);
        assertEquals(0, player.getInventory().countPotions());
        assertEquals(1, room.getItems().size());
        ItemDrop drop = room.getItems().get(0);
        press(KeyEvent.VK_I);
        run(0.5);
        assertEquals(1, room.getItems().size(), "Não volta enquanto o jogador está em cima");
        double x = player.getX();
        double y = player.getY();
        player.setPosition(x + 120, y);
        run(0.1);
        player.setPosition(drop.getCenterX() - player.getWidth() / 2.0, drop.getCenterY() - player.getHeight() / 2.0);
        run(0.1);
        assertTrue(room.getItems().isEmpty());
        assertEquals(1, player.getInventory().countPotions());
    }

    @Test
    @DisplayName("I23 — E abre o baú da sala de tesouro uma única vez")
    void openChestWithE() {
        Room treasure = roomOfType(RoomType.TREASURE);
        Chest chest = treasure.getChests().get(0);
        Player at = Player.atTile(chest.getCol(), chest.getRow() + 1);
        game.placePlayer(treasure, at.getX(), at.getY());
        assertEquals("[E] Abrir baú", game.getInteractionHint());
        int items = game.getPlayer().getInventory().usedSlots();
        int expected = chest.peekContents().size();
        int gold = chest.getGold();
        press(KeyEvent.VK_E);
        assertTrue(chest.isOpened());
        assertTrue(game.getPlayer().getInventory().usedSlots() > items);
        assertEquals(gold, game.getPlayer().getGold());
        assertEquals(1, game.getStatistics().getChestsOpened());
        assertTrue(game.getStatistics().getItemsCollected() >= expected - 1);
        int after = game.getPlayer().getInventory().usedSlots();
        press(KeyEvent.VK_E);
        assertEquals(after, game.getPlayer().getInventory().usedSlots());
        assertEquals(gold, game.getPlayer().getGold());
        assertEquals(null, game.getInteractionHint());
    }

    @Test
    @DisplayName("I24 — Equipamentos e itens são mantidos ao mudar de andar")
    void keepItemsAcrossFloors() {
        Player player = game.getPlayer();
        player.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.CURSED_SWORD));
        player.getInventory().add(ItemCatalog.create(ItemCatalog.POTION_LARGE));
        game.advanceFloor();
        game.advanceFloor();
        assertEquals(3, game.getFloorNumber());
        assertEquals(22, game.getPlayer().getAttack());
        assertEquals(2, game.getPlayer().getInventory().countPotions());
    }

    @Test
    @DisplayName("I25/I26 — Morte encerra a tentativa: a nova partida começa só com o equipamento inicial")
    void deathLosesItems() {
        Player player = game.getPlayer();
        player.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.ABYSS_BLADE));
        player.getInventory().add(ItemCatalog.create(ItemCatalog.POTION_LARGE));
        for (int i = 0; i < 120 && game.getState() == GameState.PLAYING; i++) {
            game.getPlayer().takeDamage(1000);
            game.update(DT);
        }
        assertEquals(GameState.GAME_OVER, game.getState());
        DefeatReveal.await(game);
        press(KeyEvent.VK_ENTER);
        assertEquals(GameState.PLAYING, game.getState());
        Player fresh = game.getPlayer();
        assertEquals(10, fresh.getAttack());
        assertEquals(ItemCatalog.RUSTY_SWORD, fresh.getInventory().getEquipped(EquipmentSlot.WEAPON).getId());
        assertEquals(1, fresh.getInventory().countPotions());
        assertEquals(1, fresh.getInventory().usedSlots());
    }
}
