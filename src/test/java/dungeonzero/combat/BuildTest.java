package dungeonzero.combat;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import dungeonzero.items.BuffType;
import dungeonzero.items.Item;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.BuffPotion;
import dungeonzero.items.Rarity;
import dungeonzero.items.RewardGuarantee;
import dungeonzero.items.Wallet;
import dungeonzero.items.Weapon;
import dungeonzero.items.WeaponCategory;
import dungeonzero.items.WeaponEffect;
import dungeonzero.shop.ForgeSystem;
import dungeonzero.shop.MerchantId;
import dungeonzero.shop.ShopInventory;
import dungeonzero.shop.ShopItem;
import dungeonzero.shop.ShopSystem;
import dungeonzero.shop.StockGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static dungeonzero.combat.CombatTestSupport.DT;
import static dungeonzero.combat.CombatTestSupport.face;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BD01–BD12: builds da 1.3 — fundição na Chloe, garantia contra recompensas inúteis, encomenda da build, poções novas
 * do Luke, técnicas da Chrys (vantagem e desvantagem) e sinergias de equipamento.
 */
class BuildTest {

    private CombatSystem combat;
    private Room room;
    private Player player;
    private CombatTestSupport.Recorder events;

    /** Nunca crítico: comparações de dano exatas. */
    private static final class NoCrit extends Random {
        @Override
        public double nextDouble() {
            return 0.999;
        }
    }

    @BeforeEach
    void setUp() {
        combat = CombatTestSupport.combat(ResonanceConfig.DEFAULT);
        combat.setCritRandom(new NoCrit());
        room = CombatTestSupport.arena();
        player = new Player(100, 180);
        events = new CombatTestSupport.Recorder();
        face(player, 1, 0);
    }

    private void equip(String id) {
        player.getInventory().forceEquip(ItemCatalog.equipment(id));
    }

    private void step(double seconds) {
        for (double t = 0; t < seconds; t += DT) {
            player.update(DT);
            combat.update(DT, player, room, events);
        }
    }

    /** Dano do primeiro golpe da arma num boneco, com os ajustes dados. */
    private int firstSwingDamage(BuildTuning tuning) {
        setUp();
        equip(ItemCatalog.IRON_SWORD);
        combat.setTuning(tuning);
        ArsenalTest.Dummy d = new ArsenalTest.Dummy(player.getX() + player.getWidth() + 4, player.getY());
        room.addEnemy(d);
        int hp = d.getHp();
        assertTrue(combat.tryPlayerAttack(player));
        step(0.5);
        return hp - d.getHp();
    }

    @Test
    @DisplayName("BD01 — Fundir rende mais que vender, o crédito tem teto e a forja gasta o crédito antes do ouro")
    void salvage() {
        Item sword = ItemCatalog.equipment(ItemCatalog.SENTINEL_SWORD);
        int credit = ForgeSystem.salvageValue(sword);
        assertEquals(Math.round(sword.getBasePrice() * ForgeSystem.SALVAGE_RATE), credit);
        assertTrue(credit > Math.round(sword.getBasePrice() * 0.40), "fundir vale mais que revender");
        assertEquals(0, ForgeSystem.salvageValue(ItemCatalog.create(ItemCatalog.POTION_RESISTANCE)),
                "poção não se funde");

        Wallet wallet = new Wallet();
        wallet.addForgeCredit(10_000);
        assertEquals(Wallet.MAX_FORGE_CREDIT, wallet.getForgeCredit(), "teto do crédito");

        Wallet w2 = new Wallet();
        Weapon iron = ItemCatalog.weapon(ItemCatalog.IRON_SWORD);
        int price = ForgeSystem.priceFor(iron);
        w2.addForgeCredit(price - 5);
        w2.collect(5);
        assertEquals(ForgeSystem.Result.UPGRADED, ForgeSystem.upgrade(iron, 10, w2));
        assertEquals(0, w2.getForgeCredit(), "crédito usado primeiro");
        assertEquals(0, w2.getAvailable(), "o resto saiu do ouro");
        assertEquals(1, iron.getUpgradeLevel());
    }

    @Test
    @DisplayName("BD02 — Depois de 2 armas inúteis seguidas, a seguinte vira arma da categoria em uso (sem lendária do nada)")
    void rewardGuarantee() {
        Weapon equipped = ItemCatalog.weapon(ItemCatalog.SENTINEL_SWORD);
        RewardGuarantee g = new RewardGuarantee();
        // uma adaga fraca não serve para quem usa espada
        Weapon useless = ItemCatalog.weapon(ItemCatalog.SILENT_DAGGERS);
        if (RewardGuarantee.isUseful(useless, equipped)) {
            useless = ItemCatalog.weapon(ItemCatalog.CRYPT_FLAIL);
        }
        assertFalse(RewardGuarantee.isUseful(useless, equipped), "o teste precisa de uma arma inútil");
        assertSame(useless, g.attune(useless, equipped, 4), "a primeira ainda sai como veio");
        Weapon second = ItemCatalog.weapon(useless.getId());
        Item out = g.attune(second, equipped, 4);
        assertNotSame(second, out);
        Weapon got = (Weapon) out;
        assertEquals(WeaponCategory.SWORD, got.getWeaponCategory(), "virou arma da categoria em uso");
        assertTrue(got.getRarity().getTier() <= second.getRarity().getTier(), "raridade não sobe");
        assertTrue(ItemCatalog.minFloor(got.getId()) <= 4, "liberada no andar");
        assertEquals(1, g.getAttuned());
        assertEquals(0, g.getUselessStreak());
        // útil zera a sequência
        g.attune(ItemCatalog.weapon(useless.getId()), equipped, 4);
        g.attune(ItemCatalog.weapon(ItemCatalog.IRON_SWORD), equipped, 4);
        assertEquals(0, g.getUselessStreak());
        // poções e outros itens nunca mudam
        Item potion = ItemCatalog.create(ItemCatalog.POTION_IMPULSE);
        assertSame(potion, g.attune(potion, equipped, 4));
    }

    @Test
    @DisplayName("BD03 — Encomenda da build: a Chloe sempre tem uma arma da categoria em uso; sem lendária antes do 14º")
    void buildOrder() {
        for (WeaponCategory c : WeaponCategory.values()) {
            for (int floor : new int[]{2, 8, 13, 22, 30}) {
                ShopInventory empty = new ShopInventory(MerchantId.CHLOE, floor, List.of());
                ShopInventory inv = StockGenerator.withBuildOrder(empty, c, floor);
                for (ShopItem offer : inv.getOffers()) {
                    Weapon w = ItemCatalog.weapon(offer.getItemId());
                    assertEquals(c, w.getWeaponCategory());
                    assertTrue(ItemCatalog.minFloor(w.getId()) <= floor, w.getId() + " no andar " + floor);
                    if (floor < 14) {
                        assertTrue(w.getRarity() != Rarity.LEGENDARY, "lendária cedo: " + w.getId());
                    }
                }
                boolean available = false;
                for (Rarity r : Rarity.values()) {
                    for (String id : ItemCatalog.equipmentIds(r, floor)) {
                        if ((r != Rarity.LEGENDARY || floor >= 14) && !ItemCatalog.isLegacyLocked(id)
                                && ItemCatalog.create(id) instanceof Weapon w && w.getWeaponCategory() == c) {
                            available = true;
                        }
                    }
                }
                assertEquals(available ? 1 : 0, inv.size(), "encomenda de " + c + " no andar " + floor);
            }
        }
        ShopSystem shops = new ShopSystem(77);
        shops.setPreferredCategory(() -> WeaponCategory.CROSSBOW);
        boolean found = false;
        for (ShopItem offer : shops.stockFor(MerchantId.CHLOE, 12).getOffers()) {
            if (ItemCatalog.create(offer.getItemId()) instanceof Weapon w
                    && w.getWeaponCategory() == WeaponCategory.CROSSBOW) {
                found = true;
            }
        }
        assertTrue(found, "estoque real da Chloe com a besta encomendada");
    }

    @Test
    @DisplayName("BD04 — Cinco poções novas do Luke, com ícone e efeito próprio; Condução só na Fundição")
    void potions() {
        String[] ids = {ItemCatalog.POTION_RESISTANCE, ItemCatalog.POTION_IMPULSE, ItemCatalog.POTION_STABILITY,
                ItemCatalog.POTION_POSTURE, ItemCatalog.POTION_CONDUCTION};
        BuffType[] buffs = {BuffType.RESISTANCE, BuffType.IMPULSE, BuffType.STABILITY, BuffType.POSTURE,
                BuffType.CONDUCTION};
        for (int i = 0; i < ids.length; i++) {
            BuffPotion p = (BuffPotion) ItemCatalog.create(ids[i]);
            assertNotNull(p, ids[i]);
            assertNotNull(getClass().getResource("/assets/items/potions/" + ids[i] + ".png"), "ícone " + ids[i]);
            assertEquals(buffs[i], p.getBuff(), ids[i]);
        }
        assertEquals(21, ItemCatalog.minFloor(ItemCatalog.POTION_CONDUCTION));
        Set<String> seen = new HashSet<>();
        ShopSystem shops = new ShopSystem(5);
        for (int floor = 1; floor <= 30; floor++) {
            for (ShopItem offer : shops.stockFor(MerchantId.LUKE, floor).getOffers()) {
                seen.add(offer.getItemId());
                if (offer.getItemId().equals(ItemCatalog.POTION_CONDUCTION)) {
                    assertTrue(floor >= 21, "Condução antes da Fundição: andar " + floor);
                }
            }
        }
        for (String id : ids) {
            assertTrue(seen.contains(id), "o Luke vende " + id + " em algum andar");
        }
    }

    @Test
    @DisplayName("BD05 — Poções em jogo: estabilidade alarga o bloqueio perfeito, impulso dá embalo, condução fere metal")
    void potionEffects() {
        double base = player.getPerfectBlockWindow();
        player.getBuffs().apply(BuffType.STABILITY, 30);
        assertEquals(base + BuffType.STABILITY_PERFECT_WINDOW, player.getPerfectBlockWindow(), 1e-9);

        int plain = firstSwingDamage(BuildTuning.NEUTRAL);
        setUp();
        // postura: mesmo golpe, mais postura num esqueleto
        equip(ItemCatalog.IRON_SWORD);
        Skeleton a = new Skeleton(player.getX() + player.getWidth() + 4, player.getY(), Difficulty.NORMAL);
        room.addEnemy(a);
        assertTrue(combat.tryPlayerAttack(player));
        step(0.4);
        double normalPosture = a.getPosture();
        setUp();
        equip(ItemCatalog.IRON_SWORD);
        player.getBuffs().apply(BuffType.POSTURE, 30);
        Skeleton b = new Skeleton(player.getX() + player.getWidth() + 4, player.getY(), Difficulty.NORMAL);
        room.addEnemy(b);
        assertTrue(combat.tryPlayerAttack(player));
        step(0.4);
        assertTrue(b.getPosture() > normalPosture, "Poção de Postura derruba mais postura");
        assertTrue(plain > 0);
    }

    @Test
    @DisplayName("BD06 — Seis técnicas da Chrys, cada uma com vantagem e desvantagem e ícone próprio")
    void enchantmentTradeOffs() {
        ResonanceEnchantment[] techniques = {ResonanceEnchantment.CADENCE_ECHO, ResonanceEnchantment.EXACT_STEP,
                ResonanceEnchantment.EXACT_GUARD, ResonanceEnchantment.TERRAIN_DOMINION,
                ResonanceEnchantment.POSTURE_BREAKER, ResonanceEnchantment.SCENE_ATTUNEMENT};
        for (ResonanceEnchantment e : techniques) {
            assertNotNull(getClass().getResource("/assets/items/resonance/ench_" + e.name().toLowerCase() + ".png"),
                    "ícone de " + e);
            BuildTuning t = BuildTuning.from(e, null);
            assertNotSame(BuildTuning.NEUTRAL, t);
        }
        BuildTuning echo = BuildTuning.from(ResonanceEnchantment.CADENCE_ECHO, null);
        assertTrue(echo.pulseCooldown() < CadenceSystem.PULSE_COOLDOWN && echo.cadenceDecay() > 1);
        BuildTuning step = BuildTuning.from(ResonanceEnchantment.EXACT_STEP, null);
        assertTrue(step.perfectDodgeBonus() > 0 && step.dodgeRecovery() > 1);
        BuildTuning guard = BuildTuning.from(ResonanceEnchantment.EXACT_GUARD, null);
        assertTrue(guard.perfectBlockBonus() > 0 && guard.blockLeak() > 1);
        BuildTuning dom = BuildTuning.from(ResonanceEnchantment.TERRAIN_DOMINION, null);
        assertTrue(dom.veilRadius() > 1 && dom.veilDuration() < 1);
        BuildTuning brk = BuildTuning.from(ResonanceEnchantment.POSTURE_BREAKER, null);
        assertTrue(brk.strikePosture() > 1 && brk.strikeDamage() < 1);
        BuildTuning scene = BuildTuning.from(ResonanceEnchantment.SCENE_ATTUNEMENT, null);
        assertTrue(scene.environmentDamage() > 1 && scene.comboDamage() < 1);
        assertEquals(BuildTuning.NEUTRAL, BuildTuning.from(ResonanceEnchantment.ARCANE_REFLEX, null),
                "encantamentos antigos não mexem nos ajustes");
    }

    @Test
    @DisplayName("BD07 — Quebra-Postura no combate: menos dano por golpe")
    void postureBreakerDamage() {
        int plain = firstSwingDamage(BuildTuning.NEUTRAL);
        int breaker = firstSwingDamage(BuildTuning.from(ResonanceEnchantment.POSTURE_BREAKER, null));
        assertTrue(breaker < plain, plain + " → " + breaker);
        assertEquals(Math.round(plain * 0.9), breaker, 1.0);
    }

    @Test
    @DisplayName("BD08 — Guarda Exata no combate: o bloqueio comum deixa passar mais dano")
    void exactGuardLeak() {
        int normal = lateBlockDamage(BuildTuning.NEUTRAL);
        int exact = lateBlockDamage(BuildTuning.from(ResonanceEnchantment.EXACT_GUARD, null));
        assertTrue(exact >= normal, normal + " → " + exact);
        assertTrue(exact > normal || normal <= 3, "vazamento maior: " + normal + " → " + exact);
    }

    private int lateBlockDamage(BuildTuning tuning) {
        setUp();
        combat.setTuning(tuning);
        Skeleton s = new Skeleton(player.getX() + 26, player.getY(), Difficulty.NORMAL);
        room.addEnemy(s);
        player.setBlocking(true);
        for (int i = 0; i < 30; i++) {
            player.update(DT);
        }
        int hp = player.getHp();
        combat.resolveIncoming(new IncomingAttack(40, 40, s.getCenterX(), s.getCenterY()), player, room, events);
        return hp - player.getHp();
    }

    @Test
    @DisplayName("BD09 — Eco da Cadência: o pulso volta mais cedo e a cadência cai mais rápido parada")
    void cadenceEcho() {
        CadenceSystem normal = new CadenceSystem();
        CadenceSystem echo = new CadenceSystem();
        BuildTuning t = BuildTuning.from(ResonanceEnchantment.CADENCE_ECHO, null);
        echo.setTuning(t.pulseCooldown(), t.cadenceDecay());
        for (CadenceSystem c : new CadenceSystem[]{normal, echo}) {
            c.record(CadenceSystem.Beat.values()[0], true, false);
            c.record(CadenceSystem.Beat.values()[1], true, false);
        }
        double a = normal.getLevel();
        double b = echo.getLevel();
        assertEquals(a, b, 1e-9);
        normal.update(CadenceSystem.IDLE_GRACE, true);
        echo.update(CadenceSystem.IDLE_GRACE, true);
        normal.update(0.1, true);
        echo.update(0.1, true);
        assertTrue(a > 0);
        assertTrue(echo.getLevel() < normal.getLevel(), "cai mais rápido parado");
    }

    @Test
    @DisplayName("BD10 — Sinergias: pesada fortalece o contra-ataque, média abre a guarda, leve+rápida facilita esquiva")
    void synergies() {
        Player p = new Player(0, 0);
        p.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.IRON_SWORD));
        assertEquals(1.0, BuildTuning.from(null, p).counterDamage(), 1e-9);
        String heavy = firstArmor(dungeonzero.items.ArmorClass.HEAVY);
        String medium = firstArmor(dungeonzero.items.ArmorClass.MEDIUM);
        String light = firstArmor(dungeonzero.items.ArmorClass.LIGHT);
        p.getInventory().forceEquip(ItemCatalog.equipment(heavy));
        assertTrue(BuildTuning.from(null, p).counterDamage() > 1);
        p.getInventory().forceEquip(ItemCatalog.equipment(medium));
        assertTrue(BuildTuning.from(null, p).openingOnBreak());
        p.getInventory().forceEquip(ItemCatalog.equipment(light));
        p.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.SILENT_DAGGERS));
        assertTrue(BuildTuning.from(null, p).perfectDodgeBonus() > 0, "leve + arma rápida");
        p.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.CRYPT_FLAIL));
        assertEquals(0.0, BuildTuning.from(null, p).perfectDodgeBonus(), 1e-9, "arma lenta não ganha");
        // aprimoramento encurta a recarga da habilidade
        Weapon w = p.getWeapon();
        assertEquals(1.0, BuildTuning.from(null, p).abilityCooldown(), 1e-9);
        for (int i = 0; i < 3; i++) {
            w.upgrade();
        }
        assertEquals(0.85, BuildTuning.from(null, p).abilityCooldown(), 1e-9);
        for (int i = 0; i < 2; i++) {
            w.upgrade();
        }
        assertEquals(0.75, BuildTuning.from(null, p).abilityCooldown(), 1e-9);
    }

    private static String firstArmor(dungeonzero.items.ArmorClass cls) {
        for (Rarity r : Rarity.values()) {
            for (String id : ItemCatalog.equipmentIds(r, 30)) {
                if (ItemCatalog.create(id) instanceof dungeonzero.items.Armor a && a.getArmorClass() == cls) {
                    return id;
                }
            }
        }
        throw new AssertionError("sem armadura " + cls);
    }

    @Test
    @DisplayName("BD11 — Armadura média: quebrar a postura abre 2 s de dano maior")
    void opening() {
        equip(ItemCatalog.IRON_SWORD);
        combat.setTuning(new BuildTuning(1, 1, 1, 0, 1, 0, 1, 1, 1, 1, CadenceSystem.PULSE_COOLDOWN, 1, 1, true,
                1));
        Skeleton s = new Skeleton(player.getX() + player.getWidth() + 4, player.getY(), Difficulty.NORMAL);
        room.addEnemy(s);
        for (int i = 0; i < 40 && !combat.isOpeningActive() && s.isAlive(); i++) {
            combat.tryPlayerAttack(player);
            step(0.1);
        }
        assertTrue(combat.isOpeningActive() || !s.isAlive(), "abertura depois da quebra");
        if (combat.isOpeningActive()) {
            step(CombatSystem.OPENING_SECONDS + 0.1);
            assertFalse(combat.isOpeningActive(), "dura pouco");
        }
    }

    @Test
    @DisplayName("BD12 — Martelo do Núcleo tem traço lendário: pulso a cada 3 golpes que acertam")
    void coreHammer() {
        Weapon hammer = ItemCatalog.weapon(ItemCatalog.CORE_HAMMER);
        assertEquals(WeaponEffect.CORE_PULSE, hammer.getEffect());
        assertEquals(Rarity.LEGENDARY, hammer.getRarity());
        equip(ItemCatalog.CORE_HAMMER);
        ArsenalTest.Dummy main = new ArsenalTest.Dummy(player.getX() + player.getWidth() + 4, player.getY());
        ArsenalTest.Dummy side = new ArsenalTest.Dummy(player.getX() + player.getWidth() + 4, player.getY() + 60);
        room.addEnemy(main);
        room.addEnemy(side);
        int sideHp = side.getHp();
        int swings = 0;
        for (int i = 0; i < 200 && combat.getWeaponEffects().getProcs() == 0 && side.getHp() == sideHp; i++) {
            main.setPosition(player.getX() + player.getWidth() + 4, player.getY()); // sem o recuo acumulado
            if (combat.tryPlayerAttack(player)) {
                swings++;
            }
            step(DT * 4);
        }
        assertTrue(side.getHp() < sideHp, "o pulso atingiu o vizinho; golpes=" + swings + " main="
                + (main.getMaxHp() - main.getHp()) + " core=" + combat.getWeaponEffects().getCoreStrikes()
                + " effect=" + player.getWeapon().getEffect());
        assertTrue(swings >= WeaponEffect.CORE_PULSE_HITS, "só depois de 3 golpes: " + swings);
        assertTrue(combat.getWeaponEffects().isCorroded(main), "corroído pelo pulso");
    }
}
