package dungeonzero.core;

import dungeonzero.combat.ResonanceConfig;
import dungeonzero.combat.ResonanceListener;
import dungeonzero.combat.ResonanceSystem;
import dungeonzero.combat.ResonanceType;
import dungeonzero.combat.WeaponResonance;
import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.DungeonKeeper;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.caverns.CorruptedKnight;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.WeaponCategory;
import dungeonzero.items.WeaponEffect;
import dungeonzero.systems.GameOptions;
import dungeonzero.systems.OptionsStore;
import dungeonzero.ui.HudFrame;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Rectangle;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** RF01–RF07 — Identidade das armas, efeitos raros, carapaça do Keeper e HUD que não esconde avisos. */
class RefinementTest {

    @Test
    @DisplayName("RF01 — Categorias diferem em passo, bloqueio e afinidade de ressonância (não só em dano)")
    void weaponIdentity() {
        assertTrue(WeaponCategory.DAGGER.getMoveSpeedFactor() > WeaponCategory.SWORD.getMoveSpeedFactor());
        assertTrue(WeaponCategory.HAMMER.getMoveSpeedFactor() < WeaponCategory.SWORD.getMoveSpeedFactor());
        assertTrue(WeaponCategory.GREATSWORD.getBlockFactor() > WeaponCategory.DAGGER.getBlockFactor());
        assertEquals(ResonanceType.BLUE, WeaponResonance.affinity(WeaponCategory.DUAL_BLADES));
        assertEquals(ResonanceType.RED, WeaponResonance.affinity(WeaponCategory.AXE));
        assertEquals(ResonanceType.GRAY, WeaponResonance.affinity(WeaponCategory.HAMMER));
        assertEquals(null, WeaponResonance.affinity(WeaponCategory.SWORD));
        for (WeaponCategory c : WeaponCategory.values()) {
            assertFalse(WeaponResonance.describe(c).isBlank());
        }
        Player p = new Player(100, 100);
        p.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.IRON_SWORD));
        double sword = p.getCurrentSpeed();
        p.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.IRON_DAGGER));
        assertEquals(sword * WeaponCategory.DAGGER.getMoveSpeedFactor(), p.getCurrentSpeed(), 1e-9);
    }

    @Test
    @DisplayName("RF02 — Afinidade alonga só a frequência da categoria; espada alonga todas um pouco")
    void affinityDuration() {
        ResonanceSystem rs = new ResonanceSystem(ResonanceConfig.DEFAULT, new ResonanceListener() {
            @Override
            public void onFrequencyGenerated(ResonanceType type, boolean renewed) {
            }

            @Override
            public void onFrequencyExpired(ResonanceType type) {
            }

            @Override
            public void onCombined(dungeonzero.combat.ResonanceCombination combination) {
            }

            @Override
            public void onAbilityExpired(dungeonzero.combat.ResonanceCombination combination) {
            }

            @Override
            public void onAbilityConsumed(dungeonzero.combat.ResonanceCombination combination) {
            }
        });
        double base = rs.frequencyDurationFor(ResonanceType.BLUE);
        rs.setWeaponCategory(WeaponCategory.DAGGER);
        assertEquals(base * (1 + WeaponResonance.AFFINITY_BONUS), rs.frequencyDurationFor(ResonanceType.BLUE), 1e-9);
        assertEquals(base, rs.frequencyDurationFor(ResonanceType.RED), 1e-9);
        rs.setWeaponCategory(WeaponCategory.SWORD);
        assertEquals(base * (1 + WeaponResonance.BALANCED_BONUS), rs.frequencyDurationFor(ResonanceType.GRAY), 1e-9);
    }

    @Test
    @DisplayName("RF03 — Raridade muda a build: armas raras/lendárias com efeitos próprios")
    void rareEffects() {
        assertEquals(WeaponEffect.SHATTER, ItemCatalog.weapon(ItemCatalog.TITANIC_HAMMER).getEffect());
        assertEquals(WeaponEffect.REAPER, ItemCatalog.weapon(ItemCatalog.SPECTRAL_SCYTHE).getEffect());
        assertEquals(WeaponEffect.SUNDER, ItemCatalog.weapon(ItemCatalog.ABYSS_BLADE).getEffect());
        assertEquals(WeaponEffect.NONE, ItemCatalog.weapon(ItemCatalog.IRON_SWORD).getEffect(),
                "comuns continuam válidas: sem efeito, mas sem desvantagem");
    }

    @Test
    @DisplayName("RF04 — Keeper: carapaça fora das brechas; brecha depois do golpe pesado dele; habilidades ignoram")
    void keeperCarapace() {
        DungeonKeeper k = new DungeonKeeper(200, 200);
        k.update(1 / 60.0);
        assertFalse(k.isOpen());
        // golpe pela frente (ele olha para a direita); pelas costas a carapaça protege menos (1.3)
        double cx = k.getCenterX();
        double cy = k.getCenterY();
        assertEquals(DungeonKeeper.ARMORED_FACTOR, k.incomingDamageFactor(cx + 50, cy), 1e-9);
        assertEquals(DungeonKeeper.REAR_FACTOR, k.incomingDamageFactor(cx - 50, cy), 1e-9);
        assertEquals(1.0, k.abilityDamageFactor(), 1e-9, "habilidades de Ressonância ignoram a carapaça");
        assertTrue(k.beginWindup());
        for (int i = 0; i < 60 && !k.consumeStrike(); i++) {
            k.update(1 / 60.0);
        }
        k.update(1 / 60.0);
        assertFalse(k.isOpen(), "1.4: o golpe rápido não abre a carapaça");
        for (int i = 0; i < 120 && !k.canAttack(); i++) {
            k.update(1 / 60.0);
        }
        assertTrue(k.beginWindup(dungeonzero.entities.Enemy.StrikeKind.HEAVY, 0.6));
        for (int i = 0; i < 60 && !k.consumeStrike(); i++) {
            k.update(1 / 60.0);
        }
        k.update(1 / 60.0);
        assertTrue(k.isOpen(), "golpe pesado solto abre a carapaça");
        assertEquals(DungeonKeeper.OPENING_FACTOR, k.incomingDamageFactor(cx + 50, cy), 1e-9);
        for (int i = 0; i < (int) (DungeonKeeper.PUNISH_WINDOW * 60) + 2; i++) {
            k.update(1 / 60.0);
        }
        assertFalse(k.isOpen(), "a brecha fecha");
    }

    @Test
    @DisplayName("RF05 — HUD: aviso de ataque sob um painel faz o painel sair (não só ficar transparente)")
    void hudHidesNothing() {
        Room room = Room.fromLayout(dungeonzero.dungeon.RoomType.COMBAT, dungeonzero.dungeon.RoomLayouts.BOSS_ARENA);
        Enemy e = new CorruptedKnight(40, 40, Difficulty.NORMAL);
        room.addEnemy(e);
        assertTrue(GamePanel.criticalAreas(room).isEmpty());
        e.update(1 / 60.0);
        assertTrue(e.beginWindup());
        List<Rectangle> areas = GamePanel.criticalAreas(room);
        assertEquals(1, areas.size());
        room.getHazards().add(Hazard.blast(400, 300, 44, 1.3, 10));
        assertEquals(2, GamePanel.criticalAreas(room).size());
        HudFrame.reset();
        HudFrame.setWorld(0, 0, null);
        HudFrame.setCritical(areas);
        assertTrue(HudFrame.hidesTelegraph(10, 8, 200, 60), "painel de vida sobre o cavaleiro sai");
        assertFalse(HudFrame.hidesTelegraph(700, 500, 200, 60));
        HudFrame.reset();
        assertFalse(HudFrame.hidesTelegraph(10, 8, 200, 60));
    }

    @Test
    @DisplayName("RF06 — HUD compacta é gravada nas opções e recolhe os secundários; luta de chefe recolhe o minimapa")
    void compactHud() throws Exception {
        Path dir = Files.createTempDirectory("dz-opt");
        OptionsStore store = new OptionsStore(dir.resolve("options.properties"));
        GameOptions o = new GameOptions();
        o.setHudCompact(true);
        assertTrue(store.save(o));
        assertTrue(store.load().isHudCompact());
        HudFrame.reset();
        HudFrame.setCompact(false);
        assertTrue(HudFrame.showSecondary());
        HudFrame.setBossFight(true);
        assertFalse(HudFrame.showSecondary());
        HudFrame.setBossFight(false);
        HudFrame.setCompact(true);
        assertFalse(HudFrame.showSecondary());
        HudFrame.setCompact(false);
        HudFrame.reset();
    }
}
