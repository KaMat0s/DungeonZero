package dungeonzero.combat;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import dungeonzero.items.BuffType;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.Wallet;
import dungeonzero.systems.AreaEffectSystem;
import dungeonzero.systems.StatusEffectSystem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** C01–C22 e E13: Tecelagem de Ressonâncias (modificações, encantamentos e limites). */
class WeavingTest {

    private static final ResonanceConfig CFG = CombatTestSupport.REFERENCE; // multiplicadores de referência (1.4.1)
    private static final int DEF = new CombatTestSupport.ResistantEnemy(0, 0).getDefense();
    private final ResonanceWeavingSystem weaving = new ResonanceWeavingSystem();
    private final Wallet wallet = new Wallet();

    private static Player player() {
        Player p = new Player(3 * 32 + 6, 5 * 32 + 9);
        CombatTestSupport.face(p, 1, 0);
        return p;
    }

    private static ResonanceAbilities abilities() {
        return new ResonanceAbilities(CFG, CombatTestSupport.combat(CFG));
    }

    private static Enemy tough(double cx, double cy) {
        Enemy e = new CombatTestSupport.ResistantEnemy(0, 0);
        e.setPosition(cx - e.getWidth() / 2.0, cy - e.getHeight() / 2.0);
        return e;
    }

    private static Skeleton skeleton(double cx, double cy) {
        Skeleton s = new Skeleton(0, 0, Difficulty.NORMAL);
        s.setPosition(cx - s.getWidth() / 2.0, cy - s.getHeight() / 2.0);
        return s;
    }

    private void own(ResonanceModifier m) {
        wallet.collect(m.getPrice());
        assertEquals(ResonanceWeavingSystem.Result.BOUGHT, weaving.buy(m, 5, wallet));
        assertEquals(ResonanceWeavingSystem.Result.EQUIPPED, weaving.equip(m));
    }

    private ResonanceSystem preparedWith(ResonanceCombination combination) {
        ResonanceSystem resonance = new ResonanceSystem(CFG, new ResonanceEvents());
        resonance.setLoadout(weaving.getLoadout());
        prepare(resonance, combination);
        return resonance;
    }

    private static void prepare(ResonanceSystem resonance, ResonanceCombination combination) {
        for (ResonanceType type : new ResonanceType[]{combination.getFirst(), combination.getSecond()}) {
            switch (type) {
                case RED -> {
                    for (int i = 0; i < CFG.redHitsRequired(); i++) {
                        resonance.onValidAttack();
                    }
                }
                case BLUE -> resonance.onPerfectDodge();
                case GRAY -> {
                    resonance.onBlock(9001);
                    resonance.onBlock(9002);
                }
            }
        }
        assertSame(combination, resonance.getState().getPrepared());
    }

    @Test
    @DisplayName("C01 — Compra: cobra o preço, fica adquirida (não equipada) e respeita andar e saldo")
    void purchase() {
        wallet.collect(150);
        assertEquals(ResonanceWeavingSystem.Result.NOT_AVAILABLE,
                weaving.buy(ResonanceModifier.COLLAPSE_ECHOING, 1, wallet));
        assertEquals(ResonanceWeavingSystem.Result.BOUGHT, weaving.buy(ResonanceModifier.RUPTURE_VORACIOUS, 1, wallet));
        assertEquals(10, wallet.getAvailable());
        assertTrue(weaving.getLoadout().owns(ResonanceModifier.RUPTURE_VORACIOUS));
        assertNull(weaving.getLoadout().modifierFor(ResonanceCombination.CRIMSON_RUPTURE));
        assertEquals(ResonanceWeavingSystem.Result.NOT_ENOUGH_GOLD,
                weaving.buy(ResonanceModifier.VEIL_ETERNAL, 1, wallet));
        assertEquals(10, wallet.getAvailable());
        assertFalse(weaving.getLoadout().owns(ResonanceModifier.VEIL_ETERNAL));
        int[] prices = {140, 120, 170, 120, 140, 160, 160, 180, 200};
        for (int i = 0; i < prices.length; i++) {
            assertEquals(prices[i], ResonanceModifier.values()[i].getPrice());
        }
    }

    @Test
    @DisplayName("C02 — Uma modificação ativa por combinação; as três combinações podem ser modificadas")
    void onePerCombination() {
        own(ResonanceModifier.RUPTURE_VORACIOUS);
        own(ResonanceModifier.RUPTURE_SPECTRAL);
        own(ResonanceModifier.VEIL_EXPANSIVE);
        own(ResonanceModifier.COLLAPSE_BRUTAL);
        ResonanceLoadout l = weaving.getLoadout();
        assertSame(ResonanceModifier.RUPTURE_SPECTRAL, l.modifierFor(ResonanceCombination.CRIMSON_RUPTURE));
        assertSame(ResonanceModifier.VEIL_EXPANSIVE, l.modifierFor(ResonanceCombination.GLACIAL_VEIL));
        assertSame(ResonanceModifier.COLLAPSE_BRUTAL, l.modifierFor(ResonanceCombination.TITANIC_COLLAPSE));
        // Espectral substituiu Voraz: o dano é o da Espectral, não a soma das duas.
        assertEquals((int) Math.round(10 * 1.5 * 0.85),
                ResonanceAbilities.abilityPower(player(), 1.5, l.modifierFor(ResonanceCombination.CRIMSON_RUPTURE)));
    }

    @Test
    @DisplayName("C03 — Restaurar a versão original é gratuito")
    void restore() {
        own(ResonanceModifier.COLLAPSE_BRUTAL);
        int gold = wallet.getAvailable();
        assertEquals(ResonanceWeavingSystem.Result.RESTORED, weaving.restore(ResonanceCombination.TITANIC_COLLAPSE));
        assertNull(weaving.getLoadout().modifierFor(ResonanceCombination.TITANIC_COLLAPSE));
        assertEquals(gold, wallet.getAvailable());
        assertTrue(weaving.getLoadout().owns(ResonanceModifier.COLLAPSE_BRUTAL));
    }

    @Test
    @DisplayName("C04 — Modificações adquiridas podem ser reequipadas sem custo")
    void reequip() {
        own(ResonanceModifier.VEIL_ETERNAL);
        own(ResonanceModifier.VEIL_EXPANSIVE);
        int gold = wallet.getAvailable();
        assertEquals(ResonanceWeavingSystem.Result.EQUIPPED, weaving.equip(ResonanceModifier.VEIL_ETERNAL));
        assertEquals(ResonanceWeavingSystem.Result.ALREADY_EQUIPPED, weaving.equip(ResonanceModifier.VEIL_ETERNAL));
        assertEquals(gold, wallet.getAvailable());
        assertEquals(ResonanceWeavingSystem.Result.NOT_OWNED, weaving.equip(ResonanceModifier.VEIL_SHATTERED));
    }

    @Test
    @DisplayName("C05 — Ruptura Voraz: +25% de dano e -20% de alcance")
    void voracious() {
        Player p = player();
        Room near = CombatTestSupport.arena();
        near.addEnemy(tough(p.getCenterX() + 60, p.getCenterY() - 8));
        int original = abilities().castCrimsonRupture(p, near, null).damage();
        Room near2 = CombatTestSupport.arena();
        near2.addEnemy(tough(p.getCenterX() + 60, p.getCenterY() - 8));
        int voracious = abilities().castCrimsonRupture(p, near2, ResonanceModifier.RUPTURE_VORACIOUS).damage();
        assertEquals(DamageCalculator.damage((int) Math.round(10 * 1.5), DEF), original);
        assertEquals(DamageCalculator.damage((int) Math.round(10 * 1.5 * 1.25), DEF), voracious);
        Room far = CombatTestSupport.arena();
        far.addEnemy(tough(p.getCenterX() + 112, p.getCenterY() - 8));
        assertEquals(0, abilities().castCrimsonRupture(p, far, ResonanceModifier.RUPTURE_VORACIOUS).hits().size());
        Room far2 = CombatTestSupport.arena();
        far2.addEnemy(tough(p.getCenterX() + 112, p.getCenterY() - 8));
        assertEquals(1, abilities().castCrimsonRupture(p, far2, null).hits().size());
    }

    @Test
    @DisplayName("C06 — Ruptura Espectral: +40% de alcance, -15% de dano, vários alvos, sem atravessar paredes")
    void spectral() {
        Player p = player();
        Room room = CombatTestSupport.arena();
        room.addEnemy(tough(p.getCenterX() + 50, p.getCenterY() - 8));
        room.addEnemy(tough(p.getCenterX() + 150, p.getCenterY() - 8));
        ResonanceAbilities.Result r = abilities().castCrimsonRupture(p, room, ResonanceModifier.RUPTURE_SPECTRAL);
        assertEquals(2, r.hits().size(), "alcance 168 px atinge os dois");
        assertEquals(DamageCalculator.damage((int) Math.round(10 * 1.5 * 0.85), DEF), r.hits().get(0).damage());
        // Pilar em (8, 3): o feixe para nele.
        Player q = new Player(5 * 32, 3 * 32 + 9);
        CombatTestSupport.face(q, 1, 0);
        Room walled = CombatTestSupport.arena();
        walled.addEnemy(tough(10 * 32, q.getCenterY() - 8));
        assertEquals(0, abilities().castCrimsonRupture(q, walled, ResonanceModifier.RUPTURE_SPECTRAL).hits().size());
    }

    @Test
    @DisplayName("C07 — Ruptura Vital: cura 10% do dano causado, no máximo 15% da vida máxima por uso")
    void vital() {
        Player p = player();
        p.takeDamage(60);
        Room one = CombatTestSupport.arena();
        one.addEnemy(tough(p.getCenterX() + 50, p.getCenterY() - 8));
        int hp = p.getHp();
        ResonanceAbilities.Result r = abilities().castCrimsonRupture(p, one, ResonanceModifier.RUPTURE_VITAL);
        assertEquals((int) Math.round(r.damage() * 0.10), r.healed());
        assertEquals(hp + r.healed(), p.getHp());
        // Muito dano: a cura para em 15% da vida máxima.
        Player strong = player();
        strong.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.ABYSS_BLADE));
        strong.getBuffs().apply(BuffType.FURY, 20);
        strong.getBuffs().apply(BuffType.ABYSS, 20);
        strong.takeDamage(80);
        Room many = CombatTestSupport.arena();
        for (int i = 0; i < 4; i++) {
            many.addEnemy(tough(strong.getCenterX() + 30 + i * 30, strong.getCenterY() - 8));
        }
        ResonanceAbilities.Result big = abilities().castCrimsonRupture(strong, many, ResonanceModifier.RUPTURE_VITAL);
        assertTrue(big.damage() * 0.10 > 15);
        assertEquals(15, big.healed());
        // Nada vivo atingido: nenhuma cura.
        Room empty = CombatTestSupport.arena();
        Enemy dead = tough(p.getCenterX() + 50, p.getCenterY() - 8);
        dead.takeDamage(10_000);
        empty.addEnemy(dead);
        assertEquals(0, abilities().castCrimsonRupture(p, empty, ResonanceModifier.RUPTURE_VITAL).healed());
    }

    @Test
    @DisplayName("C08 — Véu Eterno: +75% de duração, -10 pontos de lentidão")
    void eternal() {
        AreaEffectSystem areas = new AreaEffectSystem();
        AreaEffectSystem.AreaEffect veil = abilities().castGlacialVeil(100, 100, areas, 0,
                ResonanceModifier.VEIL_ETERNAL);
        assertEquals(CFG.veilDuration() * 1.75, veil.getRemaining(), 1e-9);
        assertEquals(CFG.veilSlow() - 0.10, veil.getSlow(), 1e-9);
        assertEquals(CFG.veilRadius(), veil.getRadius(), 1e-9);
    }

    @Test
    @DisplayName("C09 — Véu Expansivo: +50% de raio, -25% de duração")
    void expansive() {
        AreaEffectSystem.AreaEffect veil = abilities().castGlacialVeil(100, 100, new AreaEffectSystem(), 0,
                ResonanceModifier.VEIL_EXPANSIVE);
        assertEquals(CFG.veilRadius() * 1.5, veil.getRadius(), 1e-9);
        assertEquals(CFG.veilDuration() * 0.75, veil.getRemaining(), 1e-9);
        assertEquals(CFG.veilSlow(), veil.getSlow(), 1e-9);
    }

    @Test
    @DisplayName("C10 — Véu Estilhaçado: duas áreas (início e fim da esquiva) com 65% do raio")
    void shattered() {
        AreaEffectSystem areas = new AreaEffectSystem();
        AreaEffectSystem.AreaEffect a = abilities().castGlacialVeil(100, 100, areas, 0, ResonanceModifier.VEIL_SHATTERED);
        AreaEffectSystem.AreaEffect b = abilities().castGlacialVeil(190, 100, areas, 0, ResonanceModifier.VEIL_SHATTERED);
        assertEquals(2, areas.getAreas().size());
        for (AreaEffectSystem.AreaEffect veil : List.of(a, b)) {
            assertEquals(CFG.veilRadius() * 0.65, veil.getRadius(), 1e-9);
            assertEquals(CFG.veilDuration() * 0.75, veil.getRemaining(), 1e-9);
            assertEquals(CFG.veilSlow() - 0.05, veil.getSlow(), 1e-9);
        }
        assertTrue(ResonanceModifier.VEIL_SHATTERED.getBehavior() == ResonanceModifier.Behavior.TWIN_AREAS);
    }

    @Test
    @DisplayName("C11 — Áreas sobrepostas não acumulam lentidão")
    void overlapDoesNotStack() {
        AreaEffectSystem areas = new AreaEffectSystem();
        abilities().castGlacialVeil(100, 100, areas, 0, ResonanceModifier.VEIL_SHATTERED);
        abilities().castGlacialVeil(110, 100, areas, 0, ResonanceModifier.VEIL_SHATTERED);
        Skeleton s = skeleton(105, 100);
        new StatusEffectSystem().update(List.of(s), areas);
        assertEquals(CFG.veilSlow() - 0.05, s.getSlowFactor(), 1e-9);
    }

    @Test
    @DisplayName("C12 — Colapso Brutal: +40% de dano, -30% de raio; o chefe continua imune à repulsão")
    void brutal() {
        Player p = player();
        Room room = CombatTestSupport.arena();
        Enemy immune = tough(p.getCenterX() + 40, p.getCenterY());
        room.addEnemy(immune);
        double x = immune.getX();
        ResonanceAbilities.Result r = abilities().castTitanicCollapse(p, room, ResonanceModifier.COLLAPSE_BRUTAL);
        assertEquals(DamageCalculator.damage((int) Math.round(10 * 1.3 * 1.4), DEF), r.damage());
        assertEquals(x, immune.getX(), 1e-9);
        assertEquals(CFG.collapseRadius() * 0.7, abilities().collapseRadius(ResonanceModifier.COLLAPSE_BRUTAL), 1e-9);
        Room far = CombatTestSupport.arena();
        far.addEnemy(tough(p.getCenterX() + 85, p.getCenterY()));
        assertEquals(0, abilities().castTitanicCollapse(p, far, ResonanceModifier.COLLAPSE_BRUTAL).hits().size());
    }

    @Test
    @DisplayName("C13 — Colapso Gravitacional: atrai respeitando paredes e imunidades, sem sobreposição")
    void gravitational() {
        Player p = new Player(10 * 32, 5 * 32);
        Room room = CombatTestSupport.arena();
        Skeleton a = skeleton(p.getCenterX() + 70, p.getCenterY());
        Skeleton b = skeleton(p.getCenterX() + 70, p.getCenterY() + 6);
        Enemy immune = tough(p.getCenterX() - 60, p.getCenterY());
        room.addEnemy(a);
        room.addEnemy(b);
        room.addEnemy(immune);
        double da = Math.hypot(a.getCenterX() - p.getCenterX(), a.getCenterY() - p.getCenterY());
        double ix = immune.getX();
        ResonanceAbilities.Result r = abilities().castTitanicCollapse(p, room,
                ResonanceModifier.COLLAPSE_GRAVITATIONAL);
        assertEquals(3, r.hits().size());
        if (a.isAlive()) {
            assertTrue(Math.hypot(a.getCenterX() - p.getCenterX(), a.getCenterY() - p.getCenterY()) < da);
        }
        assertEquals(ix, immune.getX(), 1e-9);
        if (a.isAlive() && b.isAlive()) {
            assertFalse(a.getBounds().intersects(b.getBounds()), "inimigos atraídos não ficam sobrepostos");
        }
        int expected = DamageCalculator.damage((int) Math.round(10 * 1.3 * 0.75), DEF);
        assertEquals(expected, r.hits().get(2).damage());
        // Parede: inimigo encostado na parede de baixo não atravessa nada ao ser puxado.
        for (Enemy e : room.getEnemies()) {
            assertFalse(room.isSolid((int) (e.getX() / 32), (int) (e.getY() / 32)));
        }
    }

    @Test
    @DisplayName("C14 — Colapso Ecoante: 60% agora e 40% depois de 0,6 s, no mesmo local, uma vez por onda")
    void echoing() {
        Player p = player();
        Room room = CombatTestSupport.arena();
        Enemy target = tough(p.getCenterX() + 40, p.getCenterY());
        room.addEnemy(target);
        ResonanceAbilities ab = abilities();
        int full = ResonanceAbilities.abilityPower(p, CFG.collapseDamageMultiplier(), ResonanceModifier.COLLAPSE_ECHOING);
        ResonanceAbilities.Result first = ab.castTitanicCollapse(p, room, ResonanceModifier.COLLAPSE_ECHOING);
        assertEquals(DamageCalculator.damage((int) Math.round(full * 0.6), DEF), first.damage());
        assertEquals(1, ab.getPendingWaveCount());
        p.setPosition(p.getX() + 200, p.getY()); // o jogador se afasta: a onda fica no local da primeira
        assertTrue(ab.update(0.59, room).isEmpty());
        List<ResonanceAbilities.Result> second = ab.update(0.02, room);
        assertEquals(1, second.size());
        assertEquals(1, second.get(0).hits().size());
        assertEquals(DamageCalculator.damage((int) Math.round(full * 0.4), DEF), second.get(0).damage());
        assertEquals(first.startX(), second.get(0).startX(), 1e-9);
        assertEquals(0, ab.getPendingWaveCount());
        assertTrue(ab.update(1, room).isEmpty());
    }

    @Test
    @DisplayName("C15 — A segunda onda é cancelada ao sair da sala ou ao terminar a partida")
    void echoCancelled() {
        Player p = player();
        Room room = CombatTestSupport.arena();
        Enemy target = tough(p.getCenterX() + 40, p.getCenterY());
        room.addEnemy(target);
        ResonanceAbilities ab = abilities();
        ab.castTitanicCollapse(p, room, ResonanceModifier.COLLAPSE_ECHOING);
        int hp = target.getHp();
        assertTrue(ab.update(1, CombatTestSupport.arena()).isEmpty(), "outra sala: descartada");
        assertEquals(hp, target.getHp());
        ab.castTitanicCollapse(p, room, ResonanceModifier.COLLAPSE_ECHOING);
        ab.cancelPending();
        assertTrue(ab.update(1, room).isEmpty());
        assertEquals(0, ab.getPendingWaveCount());
    }

    @Test
    @DisplayName("C16 — Encantamentos prolongam a frequência certa (+50%) e a habilidade (Harmonia +30%)")
    void enchantments() {
        wallet.collect(1000);
        weaving.buy(ResonanceEnchantment.PERSISTENT_FURY, 1, wallet);
        weaving.equip(ResonanceEnchantment.PERSISTENT_FURY);
        ResonanceSystem r = new ResonanceSystem(CFG, new ResonanceEvents());
        r.setLoadout(weaving.getLoadout());
        assertEquals(12, r.frequencyDurationFor(ResonanceType.RED), 1e-9);
        assertEquals(8, r.frequencyDurationFor(ResonanceType.BLUE), 1e-9);
        assertEquals(ResonanceWeavingSystem.Result.NOT_AVAILABLE,
                weaving.buy(ResonanceEnchantment.ABYSS_HARMONY, 3, wallet));
        weaving.buy(ResonanceEnchantment.ABYSS_HARMONY, 4, wallet);
        weaving.equip(ResonanceEnchantment.ABYSS_HARMONY);
        assertEquals(13, r.abilityDuration(), 1e-9);
        prepare(r, ResonanceCombination.CRIMSON_RUPTURE);
        assertEquals(13, r.getState().getPreparedRemaining(), 1e-9);
        // Condições de geração não mudam: continuam 3 golpes válidos para a Fúria.
        ResonanceSystem fresh = new ResonanceSystem(CFG, new ResonanceEvents());
        fresh.setLoadout(weaving.getLoadout());
        fresh.onValidAttack();
        fresh.onValidAttack();
        assertFalse(fresh.getState().isActive(ResonanceType.RED));
        fresh.onValidAttack();
        assertTrue(fresh.getState().isActive(ResonanceType.RED));
    }

    @Test
    @DisplayName("C17 — Apenas um encantamento equipado por vez")
    void oneEnchantment() {
        wallet.collect(1000);
        for (ResonanceEnchantment e : new ResonanceEnchantment[]{ResonanceEnchantment.PERSISTENT_FURY,
                ResonanceEnchantment.ARCANE_REFLEX}) {
            weaving.buy(e, 1, wallet);
            weaving.equip(e);
        }
        assertSame(ResonanceEnchantment.ARCANE_REFLEX, weaving.getLoadout().getEnchantment());
        ResonanceSystem r = new ResonanceSystem(CFG, new ResonanceEvents());
        r.setLoadout(weaving.getLoadout());
        assertEquals(8, r.frequencyDurationFor(ResonanceType.RED), 1e-9);
        assertEquals(12, r.frequencyDurationFor(ResonanceType.BLUE), 1e-9);
        weaving.unequipEnchantment();
        assertNull(weaving.getLoadout().getEnchantment());
    }

    @Test
    @DisplayName("C18 — Limites globais: nenhuma combinação passa de 2x a duração ou 2x o dano de habilidade")
    void caps() {
        wallet.collect(1000);
        weaving.buy(ResonanceEnchantment.ARCANE_REFLEX, 1, wallet);
        weaving.equip(ResonanceEnchantment.ARCANE_REFLEX);
        ResonanceSystem r = new ResonanceSystem(CFG, new ResonanceEvents());
        r.setLoadout(weaving.getLoadout());
        r.setFrequencyBonus(3.0);          // Coração do Abismo
        r.setPotionFrequencyBonus(0.5);     // Elixir de Ressonância
        assertEquals(CFG.frequencyDuration() * WeavingLimits.MAX_DURATION_MULTIPLIER,
                r.frequencyDurationFor(ResonanceType.BLUE), 1e-9);
        AreaEffectSystem.AreaEffect veil = abilities().castGlacialVeil(0, 0, new AreaEffectSystem(), 1.5,
                ResonanceModifier.VEIL_ETERNAL);
        assertEquals(CFG.veilDuration() * 2, veil.getRemaining(), 1e-9, "(4 + 1,5) x 1,75 = 9,6 → 8");
        Player p = player();
        p.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.RESONANCE_SWORD));
        p.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.CRIMSON_AMULET));
        // (1 + 0,15 + 0,20) x 1,4 = 1,89; sem passar de 2.
        int attack = p.getAttack();
        assertEquals((int) Math.round(attack * 1.3 * 1.89),
                ResonanceAbilities.abilityPower(p, 1.3, ResonanceModifier.COLLAPSE_BRUTAL));
        p.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.ABYSS_HEART)); // troca o amuleto
        assertEquals(2.0, WeavingLimits.abilityDamage(2.5), 1e-12);
        assertTrue(ResonanceAbilities.abilityPower(p, 1.0, ResonanceModifier.COLLAPSE_BRUTAL)
                <= Math.round(p.getAttack() * WeavingLimits.MAX_ABILITY_DAMAGE_MULTIPLIER));
    }

    @Test
    @DisplayName("C19 — Habilidades modificadas não geram frequências")
    void noAutomaticFrequencies() {
        ResonanceEvents events = new ResonanceEvents();
        ResonanceSystem r = new ResonanceSystem(CFG, events);
        own(ResonanceModifier.COLLAPSE_ECHOING);
        r.setLoadout(weaving.getLoadout());
        prepare(r, ResonanceCombination.TITANIC_COLLAPSE);
        long generated = events.generated();
        ResonanceSystem.PreparedAbility ability = r.consumePrepared(CombatAction.ATTACK);
        Player p = player();
        Room room = CombatTestSupport.arena();
        room.addEnemy(tough(p.getCenterX() + 30, p.getCenterY()));
        ResonanceAbilities ab = abilities();
        ab.castTitanicCollapse(p, room, ability.modifier());
        ab.update(1, room);
        r.update(1);
        assertEquals(generated, events.generated());
        assertTrue(r.getState().getActiveTypes().isEmpty());
        assertNull(r.getState().getPrepared());
    }

    @Test
    @DisplayName("C20 — Trocar a modificação não altera uma habilidade já preparada")
    void noRetroactiveChange() {
        own(ResonanceModifier.RUPTURE_VORACIOUS);
        ResonanceSystem r = preparedWith(ResonanceCombination.CRIMSON_RUPTURE);
        assertSame(ResonanceModifier.RUPTURE_VORACIOUS, r.getState().getPreparedModifier());
        own(ResonanceModifier.RUPTURE_SPECTRAL);
        weaving.restore(ResonanceCombination.CRIMSON_RUPTURE);
        ResonanceSystem.PreparedAbility used = r.consumePrepared(CombatAction.ATTACK);
        assertSame(ResonanceModifier.RUPTURE_VORACIOUS, used.modifier());
        // A próxima preparação usa o estado atual (original).
        prepare(r, ResonanceCombination.CRIMSON_RUPTURE);
        assertNull(r.getState().getPreparedModifier());
    }

    @Test
    @DisplayName("C21 — Nova partida reinicia modificações e encantamentos")
    void newGameResets() {
        own(ResonanceModifier.VEIL_ETERNAL);
        wallet.collect(200);
        weaving.buy(ResonanceEnchantment.PERSISTENT_FURY, 1, wallet);
        weaving.equip(ResonanceEnchantment.PERSISTENT_FURY);
        weaving.newGame();
        assertTrue(weaving.getLoadout().getOwnedModifiers().isEmpty());
        assertTrue(weaving.getLoadout().getOwnedEnchantments().isEmpty());
        assertNull(weaving.getLoadout().modifierFor(ResonanceCombination.GLACIAL_VEIL));
        assertNull(weaving.getLoadout().getEnchantment());
    }

    @Test
    @DisplayName("C22 — Sem modificações, as três combinações originais funcionam como antes")
    void originals() {
        Player p = player();
        Room room = CombatTestSupport.arena();
        room.addEnemy(tough(p.getCenterX() + 100, p.getCenterY() - 8));
        ResonanceAbilities ab = abilities();
        ResonanceAbilities.Result rupture = ab.castCrimsonRupture(p, room);
        assertEquals(DamageCalculator.damage(15, DEF), rupture.damage());
        assertEquals(CFG.ruptureRange(), rupture.endX() - rupture.startX(), 4.0);
        assertEquals(CFG.collapseRadius(), ab.collapseRadius(null), 1e-12);
        AreaEffectSystem.AreaEffect veil = ab.castGlacialVeil(0, 0, new AreaEffectSystem());
        assertEquals(CFG.veilRadius(), veil.getRadius(), 1e-12);
        assertEquals(CFG.veilDuration(), veil.getRemaining(), 1e-12);
        assertEquals(CFG.veilSlow(), veil.getSlow(), 1e-12);
        ResonanceSystem r = new ResonanceSystem(CFG, new ResonanceEvents());
        assertEquals(CFG.frequencyDuration(), r.frequencyDurationFor(ResonanceType.GRAY), 1e-12);
        assertEquals(CFG.abilityDuration(), r.abilityDuration(), 1e-12);
    }

    @Test
    @DisplayName("E13 — Modificações e encantamentos já adquiridos não podem ser comprados de novo")
    void noDuplicates() {
        wallet.collect(1000);
        assertEquals(ResonanceWeavingSystem.Result.BOUGHT, weaving.buy(ResonanceModifier.COLLAPSE_BRUTAL, 2, wallet));
        assertEquals(ResonanceWeavingSystem.Result.ALREADY_OWNED,
                weaving.buy(ResonanceModifier.COLLAPSE_BRUTAL, 2, wallet));
        assertEquals(ResonanceWeavingSystem.Result.BOUGHT, weaving.buy(ResonanceEnchantment.ANCESTRAL_FORTITUDE, 2,
                wallet));
        assertEquals(ResonanceWeavingSystem.Result.ALREADY_OWNED,
                weaving.buy(ResonanceEnchantment.ANCESTRAL_FORTITUDE, 2, wallet));
        assertEquals(1000 - 160 - 90, wallet.getAvailable());
        assertEquals(250, wallet.getSpent());
    }
}
