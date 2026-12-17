package dungeonzero.core;

import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomType;
import dungeonzero.entities.ItemDrop;
import dungeonzero.items.ItemCatalog;
import dungeonzero.systems.InputHandler;
import dungeonzero.utils.AssetManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** I31: a interface dos itens desenha todos os estados sem erros (renderização fora da tela). */
class InventoryRenderTest {

    @Test
    @DisplayName("I31 — Inventário, HUD, baús, fonte e itens no chão são desenhados em todos os estados")
    void rendersEverything() {
        AssetManager assets = new AssetManager();
        for (String id : ItemCatalog.ids()) {
            assertNotNull(assets.get(id), "Sprite do item " + id);
        }
        for (String key : new String[]{"chest_closed", "chest_open", "fountain_full", "fountain_empty"}) {
            assertNotNull(assets.get(key));
        }

        InputHandler input = new InputHandler();
        GameManager game = new GameManager(input);
        game.newGame(31);
        GamePanel panel = new GamePanel(game, assets);
        for (Room room : game.getFloor().getRooms()) {
            if (room.getType() == RoomType.TREASURE) {
                game.placePlayer(room, 15 * 32 + 6, 12 * 32 + 9);
                room.getItems().add(new ItemDrop(200, 300, ItemCatalog.create(ItemCatalog.ABYSS_BLADE)));
            }
        }
        for (String id : ItemCatalog.ids()) {
            game.getPlayer().getInventory().add(ItemCatalog.create(id));
        }
        assertDoesNotThrow(panel::renderFrame);
        BufferedImage world = panel.snapshot();

        game.setState(GameState.INVENTORY);
        for (int selection = 0; selection < InventoryController.FIRST_EQUIPMENT + 3; selection++) {
            game.selectInventorySlot(selection);
            assertDoesNotThrow(panel::renderFrame);
        }
        BufferedImage inventory = panel.snapshot();
        int differences = 0;
        for (int y = 0; y < world.getHeight(); y += 8) {
            for (int x = 0; x < world.getWidth(); x += 8) {
                if (world.getRGB(x, y) != inventory.getRGB(x, y)) {
                    differences++;
                }
            }
        }
        assertTrue(differences > 1000, "A tela de inventário cobre o mundo: " + differences);
        assertNotEquals(world.getRGB(480, 100), inventory.getRGB(480, 100));
    }
}
