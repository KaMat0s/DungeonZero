package dungeonzero.core;

import dungeonzero.combat.ResonanceConfig;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.Rarity;
import dungeonzero.shop.MerchantId;
import dungeonzero.shop.ShopInventory;
import dungeonzero.shop.StockGenerator;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.LegacyProgression;
import dungeonzero.systems.OptionsStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** LG01–LG04: Legado do Zero (desbloqueios só de variedade, sem repetição, valendo na expedição seguinte). */
class LegacyTest {

    @BeforeEach
    void unlockAll() {
        ItemCatalog.setLegacyLocked(Set.of()); // estado estático da expedição: começa limpo
    }

    @Test
    @DisplayName("LG01 — Desbloqueio é sim/não, persiste no disco e repetir não dá nada")
    void idempotent() throws Exception {
        Path file = Files.createTempDirectory("dz-legacy").resolve("legacy.properties");
        LegacyProgression a = new LegacyProgression(file);
        assertEquals(3, a.lockedItems().size());
        assertTrue(a.unlock(LegacyProgression.Unlock.PRESS_FORGE));
        assertFalse(a.unlock(LegacyProgression.Unlock.PRESS_FORGE), "a segunda vez não conta");
        LegacyProgression b = new LegacyProgression(file);
        assertTrue(b.isUnlocked(LegacyProgression.Unlock.PRESS_FORGE));
        assertEquals(Set.of(ItemCatalog.RELAY_AMULET, ItemCatalog.RELAY_BLADES), b.lockedItems());
        assertTrue(new LegacyProgression(null).lockedItems().isEmpty(), "sem arquivo (testes): nada bloqueado");
    }

    @Test
    @DisplayName("LG02 — Itens bloqueados ficam fora das recompensas e das lojas")
    void lockedOutOfPools() {
        ItemCatalog.setLegacyLocked(Set.of(ItemCatalog.PRESS_MAUL, ItemCatalog.RELAY_BLADES, ItemCatalog.RELAY_AMULET));
        for (Rarity r : Rarity.values()) {
            assertFalse(ItemCatalog.equipmentIds(r, 30).contains(ItemCatalog.PRESS_MAUL));
            assertFalse(ItemCatalog.equipmentIds(r, 30).contains(ItemCatalog.RELAY_AMULET));
        }
        for (long seed = 1; seed < 30; seed++) {
            for (int floor = 21; floor <= 30; floor++) {
                for (MerchantId m : MerchantId.values()) {
                    ShopInventory inv = StockGenerator.generate(seed, m, floor);
                    for (int k = 0; k < inv.size(); k++) {
                        String id = inv.get(k).getItemId();
                        assertFalse(ItemCatalog.isLegacyLocked(id), id + " à venda bloqueado");
                    }
                }
            }
        }
        ItemCatalog.setLegacyLocked(Set.of());
        assertTrue(ItemCatalog.equipmentIds(Rarity.EPIC, 30).contains(ItemCatalog.PRESS_MAUL));
    }

    @Test
    @DisplayName("LG03 — A expedição em andamento mantém o conjunto com que começou; a próxima recebe o desbloqueio")
    void nextExpedition() throws Exception {
        Path dir = Files.createTempDirectory("dz-legacy2");
        OptionsStore store = new OptionsStore(dir.resolve("options.properties"));
        GameManager g = new GameManager(new InputHandler(), ResonanceConfig.DEFAULT, store);
        g.newGame(5);
        assertTrue(ItemCatalog.isLegacyLocked(ItemCatalog.PRESS_MAUL));
        g.getLegacy().unlock(LegacyProgression.Unlock.PRESS_FORGE);
        assertTrue(ItemCatalog.isLegacyLocked(ItemCatalog.PRESS_MAUL), "vale só a partir da próxima expedição");
        g.prepareExit();
        GameManager reopened = new GameManager(new InputHandler(), ResonanceConfig.DEFAULT, store);
        assertTrue(reopened.loadSavedRun());
        assertTrue(ItemCatalog.isLegacyLocked(ItemCatalog.PRESS_MAUL), "carregar mantém o conjunto da expedição");
        reopened.newGame(6);
        assertFalse(ItemCatalog.isLegacyLocked(ItemCatalog.PRESS_MAUL), "nova expedição: desbloqueado");
        assertTrue(ItemCatalog.isLegacyLocked(ItemCatalog.RELAY_AMULET));
        ItemCatalog.setLegacyLocked(Set.of());
    }

    @Test
    @DisplayName("LG04 — Retomar checkpoint não repete conquistas nem multiplica desbloqueios")
    void checkpointNoFarm() throws Exception {
        Path dir = Files.createTempDirectory("dz-legacy3");
        GameManager g = new GameManager(new InputHandler(), ResonanceConfig.DEFAULT,
                new OptionsStore(dir.resolve("options.properties")));
        g.newGame(7);
        assertTrue(g.getLegacy().unlock(LegacyProgression.Unlock.CIRCUIT_MASTER));
        g.getPlayer().takeDamage(1_000_000);
        for (int i = 0; i < 600 && g.getState() != GameState.GAME_OVER; i++) {
            g.update(1 / 60.0);
        }
        assertTrue(g.resumeFromCheckpoint());
        assertFalse(g.getLegacy().unlock(LegacyProgression.Unlock.CIRCUIT_MASTER));
        assertEquals(1, g.getLegacy().getUnlocked().size());
        ItemCatalog.setLegacyLocked(Set.of());
    }
}
