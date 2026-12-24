package dungeonzero.combat;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Player;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.WeaponCategory;
import dungeonzero.items.WeaponEffect;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static dungeonzero.combat.CombatTestSupport.DT;
import static dungeonzero.combat.CombatTestSupport.face;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RF14-01 a RF14-12 (1.4): adagas (flanco, corte, emboscada, esquiva), besta (coronhada, mira no ponto de encontro,
 * carga e recarga), armas novas que fecham a progressão e aviso de golpe resistido.
 */
class Refinement14Test {

    private CombatSystem combat;
    private Room room;
    private Player player;
    private CombatTestSupport.Recorder events;

    @BeforeEach
    void setUp() {
        combat = CombatTestSupport.combat(ResonanceConfig.DEFAULT);
        room = CombatTestSupport.arena();
        player = new Player(100, 180);
        events = new CombatTestSupport.Recorder();
        face(player, 1, 0);
    }

    private void equip(String id) {
        player.getInventory().forceEquip(ItemCatalog.equipment(id));
        player.onEquipmentChanged();
    }

    private ArsenalTest.Dummy dummy(double dx) {
        ArsenalTest.Dummy d = new ArsenalTest.Dummy(player.getX() + player.getWidth() + dx, player.getY());
        room.addEnemy(d);
        return d;
    }

    private void step(double seconds) {
        for (double t = 0; t < seconds; t += DT) {
            player.update(DT);
            combat.update(DT, player, room, events);
        }
    }

    private int hitOnce(ArsenalTest.Dummy d) {
        int before = d.getHp();
        assertTrue(combat.tryPlayerAttack(player));
        step(0.35);
        return before - d.getHp();
    }

    @Test
    @DisplayName("RF14-01 — Adaga: golpe pelas costas causa +25%; de frente, não")
    void daggerFlank() {
        equip(ItemCatalog.IRON_DAGGER);
        ArsenalTest.Dummy d = dummy(4);
        d.faceToward(player.getCenterX(), player.getCenterY()); // de frente para o herói
        step(DT);
        int front = hitOnce(d);
        while (!player.canAttack()) {
            step(DT);
        }
        step(1.0); // fora da janela da sequência: golpe 1 de novo
        d.faceToward(d.getCenterX() + 100, d.getCenterY()); // de costas para o herói
        int back = hitOnce(d);
        assertTrue(front > 0);
        assertEquals(front * CombatSystem.DAGGER_FLANK, back, 1.0, "flanco: " + front + " → " + back);
        assertEquals(1, combat.getFlankHits());
    }

    @Test
    @DisplayName("RF14-02 — Flanco é só da adaga; o cone frontal (~70°) não conta como flanco")
    void flankOnlyDagger() {
        ArsenalTest.Dummy d = dummy(4);
        d.faceToward(d.getCenterX() + 100, d.getCenterY());
        equip(ItemCatalog.IRON_SWORD);
        step(DT);
        hitOnce(d);
        assertEquals(0, combat.getFlankHits(), "espada não ganha flanco");
        d.faceToward(player.getCenterX(), player.getCenterY() - 30); // olha ~45° acima do herói: ainda frente
        assertFalse(CombatSystem.isFlank(d, player.getCenterX(), player.getCenterY()));
        d.faceToward(d.getCenterX(), d.getCenterY() - 100); // olha para cima: herói ao lado = flanco
        assertTrue(CombatSystem.isFlank(d, player.getCenterX(), player.getCenterY()));
    }

    @Test
    @DisplayName("RF14-03 — Adaga de Cristal Partido: o corte só abre pelo flanco e dá 3 pulsos")
    void lacerate() {
        equip(ItemCatalog.SHARD_DAGGER);
        ArsenalTest.Dummy d = dummy(4);
        d.faceToward(player.getCenterX(), player.getCenterY());
        step(DT);
        hitOnce(d);
        int afterFront = d.getHp();
        step(3.5);
        assertEquals(afterFront, d.getHp(), "de frente: sem corte");
        d.faceToward(d.getCenterX() + 100, d.getCenterY());
        hitOnce(d);
        int afterFlank = d.getHp();
        step(3.5);
        int bleed = afterFlank - d.getHp();
        int tick = Math.max(1, (int) Math.round(player.getAttack() * WeaponEffect.LACERATE_TICK));
        assertEquals(3 * tick, bleed, "três pulsos de " + tick);
    }

    @Test
    @DisplayName("RF14-04 — Estilete de Cobre: golpe logo depois da esquiva é crítico garantido, uma vez")
    void ambush() {
        equip(ItemCatalog.COPPER_STILETTO);
        ArsenalTest.Dummy d = dummy(4);
        step(DT);
        assertTrue(new DodgeSystem(new dungeonzero.systems.CollisionSystem()).tryStart(player, -1, 0, false));
        while (player.isDodging()) {
            step(DT);
        }
        step(DT);
        assertTrue(combat.getEffectRules().isAmbushReady(), "janela aberta ao fim da esquiva");
        face(player, 1, 0);
        hitOnce(d);
        assertEquals(1, events.criticalDamage.size(), "crítico garantido");
        assertFalse(combat.getEffectRules().isAmbushReady(), "uma vez por esquiva");
    }

    @Test
    @DisplayName("RF14-05 — Adaga: esquiva recarrega 15% mais rápido (sinergia de categoria)")
    void daggerDodge() {
        equip(ItemCatalog.IRON_DAGGER);
        assertEquals(BuildTuning.DAGGER_DODGE, BuildTuning.from(null, player).dodgeRecovery(), 1e-9);
        equip(ItemCatalog.IRON_SWORD);
        assertEquals(1.0, BuildTuning.from(null, player).dodgeRecovery(), 1e-9);
    }

    @Test
    @DisplayName("RF14-06 — Coronhada: inimigo colado troca o virote por um golpe curto que empurra, sem gastar munição")
    void bash() {
        equip(ItemCatalog.VOID_CROSSBOW);
        ArsenalTest.Dummy d = dummy(2);
        step(DT);
        double x0 = d.getX();
        int bolts = player.getBolts();
        assertTrue(combat.tryPlayerAttack(player));
        step(0.2);
        assertEquals(bolts, player.getBolts(), "não gastou virote");
        assertTrue(combat.getWeaponAbilities().getBolts().isEmpty(), "não disparou");
        assertTrue(d.getHp() < 5000, "acertou com a coronha");
        assertTrue(d.getX() > x0 + 4, "empurrou");
        assertEquals(1, combat.getWeaponAbilities().getBashes());
        assertFalse(combat.getWeaponAbilities().isBashReady(), "coronhada em recarga");
        while (!player.canAttack()) {
            step(DT);
        }
        d.setPosition(player.getX() + player.getWidth() + 2, d.getY());
        assertTrue(combat.tryPlayerAttack(player), "coronhada em recarga: dispara à queima-roupa");
        assertEquals(bolts - 1, player.getBolts());
    }

    @Test
    @DisplayName("RF14-07 — Besta vazia ainda golpeia com a coronha; sem coronhada pronta, não faz nada")
    void emptyBash() {
        equip(ItemCatalog.VOID_CROSSBOW);
        dummy(120);
        step(DT);
        for (int i = 0; i < Player.CROSSBOW_MAGAZINE; i++) {
            while (!player.canAttack()) {
                step(DT);
            }
            assertTrue(combat.tryPlayerAttack(player));
        }
        assertEquals(0, player.getBolts());
        assertTrue(player.isReloading());
        while (!player.canAttack()) {
            step(DT);
        }
        assertTrue(combat.tryPlayerAttack(player), "vazia: coronhada (no ar)");
        step(DT); // a coronhada sai no quadro seguinte, com o ouvinte
        assertEquals(1, combat.getWeaponAbilities().getBashes());
        while (!player.canAttack()) {
            step(DT);
        }
        if (player.getBolts() == 0) {
            assertFalse(combat.tryPlayerAttack(player), "vazia e coronhada em recarga: nada");
        }
    }

    @Test
    @DisplayName("RF14-08 — Mira no ponto de encontro: o virote acerta quem anda de lado")
    void leadAim() {
        equip(ItemCatalog.VOID_CROSSBOW);
        ArsenalTest.Dummy d = new ArsenalTest.Dummy(player.getX() + 170, player.getY() - 70);
        room.addEnemy(d);
        // anda para baixo a 110 px/s: a velocidade medida entra na mira
        for (int i = 0; i < 20; i++) {
            d.setPosition(d.getX(), d.getY() + 110 * DT);
            d.update(DT);
            step(DT);
        }
        assertTrue(d.getVelocityY() > 80, "velocidade medida: " + d.getVelocityY());
        assertTrue(combat.tryPlayerAttack(player));
        WeaponAbilitySystem.Bolt b = combat.getWeaponAbilities().getBolts().get(0);
        double toNowY = d.getCenterY() - b.getY();
        double toNowX = d.getCenterX() - b.getX();
        assertTrue(b.getVy() / b.getVx() > toNowY / toNowX + 0.02, "mira à frente do alvo");
        for (int i = 0; i < 40; i++) {
            d.setPosition(d.getX(), d.getY() + 110 * DT);
            d.update(DT);
            step(DT);
        }
        assertTrue(d.getHp() < 5000, "acertou o alvo em movimento");
    }

    @Test
    @DisplayName("RF14-09 — Besta: carga 4 e recarga 1,1 s (Besta de Bronze continua com 5)")
    void magazine() {
        equip(ItemCatalog.VOID_CROSSBOW);
        assertEquals(4, player.getMagazine());
        assertEquals(1.1, player.getReloadSeconds(), 1e-9);
        equip(ItemCatalog.BRONZE_CROSSBOW);
        assertEquals(WeaponEffect.DRUM_MAGAZINE, player.getMagazine());
    }

    @Test
    @DisplayName("RF14-10 — Golpe sai para a direção segurada no mesmo quadro (não para a anterior)")
    void aimFromInput() {
        equip(ItemCatalog.IRON_SWORD);
        face(player, 1, 0);
        player.aimFromInput(0, -1);
        assertTrue(combat.tryPlayerAttack(player));
        assertEquals(dungeonzero.entities.Direction.UP, player.getAttackDirection());
        player.setBlocking(true);
        player.aimFromInput(-1, 0);
        assertEquals(dungeonzero.entities.Direction.UP, player.getFacing(), "bloqueando: não vira");
    }

    @Test
    @DisplayName("RF14-11 — Progressão: besta antes do andar 9 e adagas rara e épica, com ícone e na loja")
    void progressionGaps() {
        assertEquals(3, ItemCatalog.ARSENAL_14.size());
        assertEquals(WeaponCategory.CROSSBOW, ItemCatalog.weapon(ItemCatalog.HUNTER_CROSSBOW).getWeaponCategory());
        assertEquals(WeaponCategory.DAGGER, ItemCatalog.weapon(ItemCatalog.SHARD_DAGGER).getWeaponCategory());
        assertEquals(WeaponCategory.DAGGER, ItemCatalog.weapon(ItemCatalog.COPPER_STILETTO).getWeaponCategory());
        assertTrue(ItemCatalog.equipmentIds(dungeonzero.items.Rarity.UNCOMMON, 3).contains(ItemCatalog.HUNTER_CROSSBOW));
        assertFalse(ItemCatalog.equipmentIds(dungeonzero.items.Rarity.UNCOMMON, 2).contains(ItemCatalog.HUNTER_CROSSBOW));
        assertTrue(ItemCatalog.equipmentIds(dungeonzero.items.Rarity.RARE, 6).contains(ItemCatalog.SHARD_DAGGER));
        assertTrue(ItemCatalog.equipmentIds(dungeonzero.items.Rarity.EPIC, 21).contains(ItemCatalog.COPPER_STILETTO));
        for (String id : ItemCatalog.ARSENAL_14) {
            assertNotNull(getClass().getResource("/assets/items/weapons/" + id + ".png"), "ícone: " + id);
        }
    }

    @Test
    @DisplayName("RF14-12 — Golpe na frente blindada avisa \"resistido\" (fator ≤ 0,8)")
    void resisted() {
        equip(ItemCatalog.IRON_SWORD);
        dungeonzero.entities.foundry.SlagBellows bellows = new dungeonzero.entities.foundry.SlagBellows(
                player.getX() + player.getWidth() + 2, player.getY(),
                new dungeonzero.systems.DifficultyScaler().difficultyFor(21));
        bellows.faceToward(player.getCenterX(), player.getCenterY());
        room.addEnemy(bellows);
        int[] resisted = new int[1];
        CombatTestSupport.Recorder rec = new CombatTestSupport.Recorder() {
            @Override
            public void onStrikeResisted(dungeonzero.entities.Enemy enemy, double factor) {
                resisted[0]++;
                assertTrue(factor <= CombatSystem.RESIST_CUE);
            }
        };
        step(DT);
        assertTrue(combat.tryPlayerAttack(player));
        for (int i = 0; i < 20; i++) {
            player.update(DT);
            combat.update(DT, player, room, rec);
        }
        assertEquals(1, resisted[0], "frente do Fole: resistido");
    }
}
