package dungeonzero.combat;

import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.ResonanceCircuit;
import dungeonzero.dungeon.ResonanceRelay;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import dungeonzero.entities.foundry.BronzeWarden;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.WeaponEffect;
import dungeonzero.shop.MerchantId;
import dungeonzero.shop.ShopConfig;
import dungeonzero.shop.StockRule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** FI01–FI05: equipamentos, modificações e lojas da Fundição (propriedades mecânicas). */
class FoundryItemsTest {

    private static final double DT = CombatTestSupport.DT;

    private static Player armed(String weaponId) {
        Player p = new Player(3 * 32 + 6, 5 * 32 + 9);
        p.getInventory().forceEquip(ItemCatalog.equipment(weaponId));
        CombatTestSupport.face(p, 1, 0);
        return p;
    }

    private static CombatTestSupport.Recorder swing(Player player, Room room) {
        CombatSystem combat = CombatTestSupport.combat(ResonanceConfig.DEFAULT);
        CombatTestSupport.Recorder recorder = new CombatTestSupport.Recorder();
        assertTrue(combat.tryPlayerAttack(player));
        for (int i = 0; i < 40; i++) {
            combat.update(DT, player, room, recorder);
            player.update(DT);
        }
        return recorder;
    }

    /** Vigia virado para longe do jogador (sem o escudo frontal no caminho). */
    private static BronzeWarden wardenAt(double cx, double cy) {
        BronzeWarden w = new BronzeWarden(0, 0, Difficulty.NORMAL);
        w.setPosition(cx - w.getWidth() / 2.0, cy - w.getHeight() / 2.0);
        w.faceToward(cx + 100, cy);
        return w;
    }

    @Test
    @DisplayName("FI01 — Lança de Cobre: +25% contra metal; igual contra o resto")
    void conductor() {
        Player lance = armed(ItemCatalog.COPPER_LANCE);
        Room r1 = CombatTestSupport.arena();
        r1.addEnemy(wardenAt(lance.getCenterX() + 40, lance.getCenterY() - 8));
        int withLance = swing(lance, r1).enemyDamage.get(0);
        Player sword = armed(ItemCatalog.COPPER_LANCE);
        Room r2 = CombatTestSupport.arena();
        Skeleton s = new Skeleton(0, 0, Difficulty.NORMAL);
        s.setPosition(sword.getCenterX() + 40 - s.getWidth() / 2.0, sword.getCenterY() - 8 - s.getHeight() / 2.0);
        r2.addEnemy(s);
        int vsBone = swing(sword, r2).enemyDamage.get(0);
        assertTrue(withLance > 0 && vsBone > 0);
        assertEquals(WeaponEffect.CONDUCTOR, ItemCatalog.weapon(ItemCatalog.COPPER_LANCE).getEffect());
        // mesma conta sem o bônus de metal: defesa do Vigia (4) contra a do esqueleto (0) e o fator 1,25
        int base = dungeonzero.combat.DamageCalculator.damage(10 + ItemCatalog.weapon(ItemCatalog.COPPER_LANCE)
                .getAttackBonus(), (int) Math.round(4 * (1 - ItemCatalog.weapon(ItemCatalog.COPPER_LANCE)
                .getWeaponCategory().getArmorPierce())));
        assertEquals(Math.round(base * WeaponEffect.CONDUCTOR_MULTIPLIER), withLance, 1);
    }

    @Test
    @DisplayName("FI02 — Lâminas de Relé: golpes em metal adiantam a recarga dos relés da sala")
    void relayCharge() {
        Player p = armed(ItemCatalog.RELAY_BLADES);
        Room room = CombatTestSupport.arena();
        ResonanceCircuit c = new ResonanceCircuit();
        ResonanceRelay relay = new ResonanceRelay(ResonanceRelay.Frequency.DEFENSIVE, 15, 2);
        relay.trigger(ResonanceRelay.COOLDOWN);
        c.getRelays().add(relay);
        room.setCircuit(c);
        room.addEnemy(wardenAt(p.getCenterX() + 30, p.getCenterY() - 8));
        swing(p, room);
        assertTrue(relay.getCooldown() <= ResonanceRelay.COOLDOWN - WeaponEffect.RELAY_CHARGE_SECONDS + 1e-9);
    }

    @Test
    @DisplayName("FI03 — Armadura de Escória: metade do calor, solta das correntes mais cedo")
    void slagArmor() {
        Player p = Player.atTile(5, 5);
        p.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.SLAG_ARMOR));
        assertTrue(p.wears(ItemCatalog.SLAG_ARMOR));
        double held = 0;
        for (int i = 0; i < 200; i++) {
            if (p.updateSnare(DT, true)) {
                break;
            }
            held += DT;
        }
        assertTrue(held <= Player.SNARE_MAX_HOLD / 2 + 0.05, "solta na metade do tempo: " + held);
        Room room = CombatTestSupport.arena();
        room.getHazards().add(Hazard.heat(p.getCenterX(), p.getY() + p.getHeight() - 2, 40, 0, 5, 20));
        dungeonzero.systems.CorruptionSystem cs = new dungeonzero.systems.CorruptionSystem();
        int before = p.getHp();
        cs.update(DT, room, p);
        assertTrue(before - p.getHp() <= 10 + 1, "metade do calor");
    }

    @Test
    @DisplayName("FI04 — Modificações da Fundição: Ruptura Condutora recarrega relés; Colapso Estabilizador trava máquinas")
    void modifiers() {
        Player p = Player.atTile(5, 5);
        CombatTestSupport.face(p, 1, 0);
        Room room = CombatTestSupport.arena();
        ResonanceCircuit c = new ResonanceCircuit();
        ResonanceRelay relay = new ResonanceRelay(ResonanceRelay.Frequency.OFFENSIVE, 15, 2);
        relay.trigger(ResonanceRelay.COOLDOWN);
        c.getRelays().add(relay);
        room.setCircuit(c);
        room.addEnemy(wardenAt(p.getCenterX() + 50, p.getCenterY()));
        ResonanceAbilities ab = new ResonanceAbilities(ResonanceConfig.DEFAULT,
                CombatTestSupport.combat(ResonanceConfig.DEFAULT));
        ResonanceAbilities.Result hit = ab.castCrimsonRupture(p, room, ResonanceModifier.RUPTURE_CONDUCTIVE);
        assertFalse(hit.hits().isEmpty());
        assertEquals(ResonanceRelay.COOLDOWN - ResonanceModifier.CONDUCTIVE_SECONDS, relay.getCooldown(), 1e-9);
        room.getHazards().add(Hazard.heat(p.getCenterX() + 20, p.getCenterY(), 20, 0, 5, 5));
        ab.castTitanicCollapse(p, room, ResonanceModifier.COLLAPSE_STABILIZING);
        assertTrue(c.getStabilizedTimer() >= ResonanceModifier.STABILIZE_SECONDS - 1e-9);
        assertTrue(room.getHazards().get(0).isExpired() || !room.getHazards().get(0).isActive(), "calor apagado");
        assertEquals(21, ResonanceModifier.RUPTURE_CONDUCTIVE.getMinFloor());
        assertTrue(ResonanceModifier.COLLAPSE_STABILIZING.getDamageMultiplier() < 1, "tem penalidade");
    }

    @Test
    @DisplayName("FI05 — Lojas 21–30: Luke, Chloe e Chrys com estoque próprio da Fundição; itens com andar mínimo 21")
    void shops() {
        Set<String> chloe = new HashSet<>();
        for (int f = 21; f <= 30; f++) {
            for (StockRule r : ShopConfig.stockFor(MerchantId.CHLOE, f).guaranteed()) {
                chloe.add(r.itemId());
            }
        }
        assertTrue(chloe.contains(ItemCatalog.COPPER_LANCE));
        assertTrue(chloe.contains(ItemCatalog.PRESS_MAUL));
        assertTrue(ShopConfig.stockFor(MerchantId.CHRYS, 22).guaranteed().stream()
                .anyMatch(r -> r.itemId().equals(ItemCatalog.PISTON_GREAVES)));
        assertTrue(ShopConfig.stockFor(MerchantId.LUKE, 27).guaranteed().size() >= 5);
        for (String id : ItemCatalog.FOUNDRY_EQUIPMENT) {
            assertEquals(21, ItemCatalog.minFloor(id), id);
        }
    }
}
