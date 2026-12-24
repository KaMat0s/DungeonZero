package dungeonzero.combat;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.DungeonKeeper;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import dungeonzero.items.HitboxShape;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.Rarity;
import dungeonzero.items.Weapon;
import dungeonzero.items.WeaponCategory;
import dungeonzero.items.WeaponEffect;
import dungeonzero.utils.GameConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** W01–W09: armas da Chloe integradas ao combate. */
class WeaponTest {

    private static final double DT = CombatTestSupport.DT;

    private static Player armed(String weaponId) {
        Player p = new Player(3 * 32 + 6, 5 * 32 + 9);
        if (weaponId != null) {
            p.getInventory().forceEquip(ItemCatalog.equipment(weaponId));
        }
        CombatTestSupport.face(p, 1, 0);
        return p;
    }

    /** Executa um golpe completo e devolve os eventos. */
    private static CombatTestSupport.Recorder swing(Player player, Room room) {
        CombatSystem combat = CombatTestSupport.combat(ResonanceConfig.DEFAULT);
        CombatTestSupport.Recorder recorder = new CombatTestSupport.Recorder();
        assertTrue(combat.tryPlayerAttack(player));
        for (int i = 0; i < 30; i++) {
            combat.update(DT, player, room, recorder);
            player.update(DT);
        }
        return recorder;
    }

    private static Skeleton skeletonAt(double cx, double cy) {
        Skeleton s = new Skeleton(0, 0, Difficulty.NORMAL);
        s.setPosition(cx - s.getWidth() / 2.0, cy - s.getHeight() / 2.0);
        return s;
    }

    @Test
    @DisplayName("W01 — A arma equipada muda o dano pela fórmula original")
    void weaponChangesDamage() {
        for (String id : new String[]{ItemCatalog.RUSTY_SWORD, ItemCatalog.IRON_SWORD, ItemCatalog.ABYSS_BLADE}) {
            Player p = armed(id);
            Room room = CombatTestSupport.arena();
            Skeleton target = skeletonAt(p.getCenterX() + 30, p.getCenterY() - 8);
            room.addEnemy(target);
            CombatTestSupport.Recorder r = swing(p, room);
            int expected = DamageCalculator.damage(10 + ItemCatalog.weapon(id).getAttackBonus(), target.getDefense());
            assertEquals(1, r.enemyDamage.size(), id);
            assertEquals(expected, (int) r.enemyDamage.get(0), id);
        }
    }

    @Test
    @DisplayName("W02 — Categorias têm áreas distintas (frontal, estocada, arco) e limites de alvos")
    void distinctHitboxes() {
        assertEquals(HitboxShape.LINE, WeaponCategory.SPEAR.getShape());
        assertEquals(HitboxShape.ARC, WeaponCategory.AXE.getShape());
        assertEquals(HitboxShape.ARC, WeaponCategory.SCYTHE.getShape());
        // Lança: alcança 80 px à frente, onde a espada de ferro (44 px) não chega.
        Player spear = armed(ItemCatalog.GUARDIAN_SPEAR);
        Room r1 = CombatTestSupport.arena();
        r1.addEnemy(skeletonAt(spear.getCenterX() + 80, spear.getCenterY() - 8));
        assertEquals(1, swing(spear, r1).enemyDamage.size());
        Player sword = armed(ItemCatalog.IRON_SWORD);
        Room r2 = CombatTestSupport.arena();
        r2.addEnemy(skeletonAt(sword.getCenterX() + 80, sword.getCenterY() - 8));
        assertEquals(0, swing(sword, r2).enemyDamage.size());
        // Machado (arco amplo): atinge também quem está acima e à frente; a adaga não.
        Player axe = armed(ItemCatalog.WAR_AXE);
        Room r3 = CombatTestSupport.arena();
        r3.addEnemy(skeletonAt(axe.getCenterX() + 20, axe.getCenterY() - 8 - 38));
        r3.addEnemy(skeletonAt(axe.getCenterX() + 30, axe.getCenterY() - 8));
        assertEquals(2, swing(axe, r3).enemyDamage.size());
        Player dagger = armed(ItemCatalog.IRON_DAGGER);
        Room r4 = CombatTestSupport.arena();
        r4.addEnemy(skeletonAt(dagger.getCenterX() + 20, dagger.getCenterY() - 8 - 38));
        r4.addEnemy(skeletonAt(dagger.getCenterX() + 30, dagger.getCenterY() - 8));
        r4.addEnemy(skeletonAt(dagger.getCenterX() + 32, dagger.getCenterY() - 2));
        assertEquals(1, swing(dagger, r4).enemyDamage.size(), "adaga: um alvo por golpe");
        // Lâminas duplas alternam o lado.
        Player fangs = armed(ItemCatalog.TWIN_FANGS);
        Attack first = Attack.forPlayer(beginAndGet(fangs));
        fangs.update(1);
        Attack second = Attack.forPlayer(beginAndGet(fangs));
        assertTrue(first.isLeftHand() != second.isLeftHand());
        assertTrue(first.hitbox(fangs).getY() != second.hitbox(fangs).getY());
    }

    private static Player beginAndGet(Player p) {
        assertTrue(p.beginAttack());
        return p;
    }

    @Test
    @DisplayName("W03 — Cada arma respeita a própria recarga")
    void cooldowns() {
        for (String id : ItemCatalog.CHLOE_WEAPONS) {
            Player p = armed(id);
            Weapon w = ItemCatalog.weapon(id);
            assertTrue(p.beginAttack());
            assertEquals(w.getCooldown(), p.getAttackCooldownSeconds(), 1e-12);
            double t = 0;
            while (!p.canAttack()) {
                p.update(DT);
                t += DT;
                assertTrue(t < 3);
            }
            assertEquals(w.getCooldown(), t, DT + 1e-9, id);
        }
        Player unarmed = armed(null);
        unarmed.getInventory().unequip(dungeonzero.items.EquipmentSlot.WEAPON);
        assertEquals(GameConfig.PLAYER_ATTACK_COOLDOWN, unarmed.getAttackCooldownSeconds(), 1e-12);
    }

    @Test
    @DisplayName("W04 — Nenhuma arma atinge através de paredes ou pilares")
    void respectsWalls() {
        // Pilar da arena em (8, 3). Jogador à esquerda, inimigo à direita do pilar, dentro do alcance da lança.
        for (String id : new String[]{ItemCatalog.GUARDIAN_SPEAR, ItemCatalog.SPECTRAL_SCYTHE,
                ItemCatalog.WAR_AXE}) {
            Player p = new Player(0, 0);
            p.getInventory().forceEquip(ItemCatalog.equipment(id));
            p.setPosition(7 * 32 + 6 - 40, 3 * 32 + 6);
            CombatTestSupport.face(p, 1, 0);
            Room room = CombatTestSupport.arena();
            Skeleton behind = skeletonAt(9 * 32 + 16, p.getCenterY() - 4);
            room.addEnemy(behind);
            assertEquals(0, swing(p, room).enemyDamage.size(), id);
        }
    }

    @Test
    @DisplayName("W05 — A repulsão do martelo respeita colisões")
    void knockbackRespectsCollisions() {
        Player p = armed(ItemCatalog.TITANIC_HAMMER);
        p.setPosition(16 * 32, 5 * 32 + 9);
        CombatTestSupport.face(p, 1, 0);
        Room room = CombatTestSupport.arena();
        Skeleton s = skeletonAt(18 * 32 + 20, p.getCenterY() - 8);
        room.addEnemy(s);
        double before = s.getX();
        swing(p, room);
        assertTrue(s.getX() >= before, "empurrado para longe do jogador");
        int t = 32;
        for (double[] c : new double[][]{{s.getX(), s.getY()}, {s.getX() + s.getWidth() - 1, s.getY()},
                {s.getX(), s.getY() + s.getHeight() - 1}, {s.getX() + s.getWidth() - 1, s.getY() + s.getHeight() - 1}}) {
            assertFalse(room.isSolid((int) Math.floor(c[0] / t), (int) Math.floor(c[1] / t)));
        }
        assertEquals(36, WeaponCategory.HAMMER.getKnockback(), 1e-9);
    }

    @Test
    @DisplayName("W06 — O chefe continua imune à repulsão (martelo)")
    void bossImmune() {
        Player p = armed(ItemCatalog.TITANIC_HAMMER);
        Room room = CombatTestSupport.arena();
        DungeonKeeper keeper = new DungeonKeeper(0, 0);
        keeper.setPosition(p.getCenterX() + 24, p.getCenterY() - keeper.getHeight() / 2.0 - 6);
        room.addEnemy(keeper);
        double x = keeper.getX();
        double y = keeper.getY();
        CombatTestSupport.Recorder r = swing(p, room);
        assertEquals(1, r.enemyDamage.size());
        assertEquals(x, keeper.getX(), 1e-9);
        assertEquals(y, keeper.getY(), 1e-9);
        assertTrue(keeper.isKnockbackImmune());
    }

    @Test
    @DisplayName("W07 — Espada da Ressonância: +15% no dano das habilidades, sem gerar frequências")
    void resonanceSword() {
        Weapon sword = ItemCatalog.weapon(ItemCatalog.RESONANCE_SWORD);
        assertEquals(WeaponEffect.RESONANCE_FOCUS, sword.getEffect());
        assertEquals(0.15, sword.getResonanceBonus().abilityDamageBonus(), 1e-12);
        assertEquals(0, sword.getResonanceBonus().frequencySeconds(), 1e-12);
        Player p = armed(ItemCatalog.RESONANCE_SWORD);
        int attack = 10 + ItemCatalog.weapon(ItemCatalog.RESONANCE_SWORD).getAttackBonus(); // 1.4: 16 → 22
        assertEquals((int) Math.round(attack * 1.5 * 1.15), ResonanceAbilities.abilityPower(p, 1.5));
        assertTrue(ItemCatalog.isShopExclusive(ItemCatalog.RESONANCE_SWORD));
        assertFalse(ItemCatalog.equipmentIds(Rarity.LEGENDARY).contains(ItemCatalog.RESONANCE_SWORD));
    }

    @Test
    @DisplayName("W08 — Um golpe que acerta vários inimigos gera um único ataque válido para a Ressonância")
    void singleResonanceEvent() {
        Player p = armed(ItemCatalog.SPECTRAL_SCYTHE);
        Room room = CombatTestSupport.arena();
        room.addEnemy(skeletonAt(p.getCenterX() + 30, p.getCenterY() - 8));
        room.addEnemy(skeletonAt(p.getCenterX() + 20, p.getCenterY() - 8 - 40));
        room.addEnemy(skeletonAt(p.getCenterX() + 20, p.getCenterY() - 8 + 40));
        CombatTestSupport.Recorder r = swing(p, room);
        assertEquals(3, r.enemyDamage.size());
        assertEquals(1, r.validAttacks);
    }

    @Test
    @DisplayName("W09 — Catálogo e comparação: bônus, recarga, alcance, preço, velocidade e DPS estimado")
    void comparisonData() {
        Object[][] table = {
                {ItemCatalog.IRON_DAGGER, 4, 0.25, 30, 45}, {ItemCatalog.IRON_SWORD, 7, 0.45, 44, 65},
                // 1.4: valores da arena de armas (docs/BALANCEAMENTO.md, seção 1.4)
                {ItemCatalog.CRIMSON_SABER, 9, 0.42, 48, 110}, {ItemCatalog.WAR_AXE, 16, 0.74, 48, 140},
                {ItemCatalog.GUARDIAN_SPEAR, 12, 0.60, 85, 135}, {ItemCatalog.TITANIC_HAMMER, 20, 1.10, 42, 180},
                {ItemCatalog.TWIN_FANGS, 9, 0.20, 32, 170}, {ItemCatalog.SPECTRAL_SCYTHE, 19, 0.74, 72, 220},
                {ItemCatalog.ABYSS_BLADE, 28, 0.52, 60, 260}, {ItemCatalog.RESONANCE_SWORD, 22, 0.48, 55, 300}};
        assertEquals(10, ItemCatalog.CHLOE_WEAPONS.size());
        for (Object[] row : table) {
            Weapon w = ItemCatalog.weapon((String) row[0]);
            assertEquals((int) row[1], w.getAttackBonus());
            assertEquals((double) row[2], w.getCooldown(), 1e-12);
            assertEquals((int) row[3], w.getReach());
            assertEquals((int) row[4], w.getBasePrice());
            assertEquals(1 / (double) row[2], w.getAttacksPerSecond(), 1e-9);
            assertEquals((10 + (int) row[1]) / (double) row[2], w.estimatedDps(10), 1e-9);
        }
        Weapon iron = ItemCatalog.weapon(ItemCatalog.IRON_SWORD);
        assertTrue(iron.getEffectLines().contains("+7 de ataque"));
        assertTrue(iron.getEffectLines().get(1).contains("0,45 s"));
    }
}
