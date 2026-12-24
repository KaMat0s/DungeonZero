package dungeonzero.combat;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.items.ComboSystem;
import dungeonzero.items.HitboxShape;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.Weapon;
import dungeonzero.items.WeaponAbility;
import dungeonzero.items.WeaponCategory;
import dungeonzero.items.WeaponEffect;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static dungeonzero.combat.CombatTestSupport.DT;
import static dungeonzero.combat.CombatTestSupport.face;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** AR01–AR14: arsenal da 1.3 — categorias, sequências, habilidades de arma, besta e efeitos das armas novas. */
class ArsenalTest {

    private CombatSystem combat;
    private Room room;
    private Player player;
    private CombatTestSupport.Recorder events;

    /** Alvo de treino: muita vida, sem defesa e sem postura. */
    static final class Dummy extends Enemy {
        Dummy(double x, double y) {
            super(x, y, 18, 14, 5000, 5, 0, 0, 9, 0.5, 18);
        }

        @Override
        public String getName() {
            return "Boneco";
        }

        @Override
        public String getSpriteKey() {
            return "skeleton_0";
        }

        @Override
        public int rollGold(Random random) {
            return 0;
        }
    }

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
    }

    private Dummy dummy(double dx) {
        Dummy d = new Dummy(player.getX() + player.getWidth() + dx, player.getY());
        room.addEnemy(d);
        return d;
    }

    private void step(double seconds) {
        for (double t = 0; t < seconds; t += DT) {
            player.update(DT);
            combat.update(DT, player, room, events);
        }
    }

    /** Espera o golpe e a recuperação, mas não a janela da sequência. */
    private void recover() {
        while (!player.canAttack()) {
            step(DT);
        }
    }

    @Test
    @DisplayName("AR01 — 14 categorias, cada uma com sequência e habilidade própria; o 1º golpe é o da arma")
    void categories() {
        assertEquals(14, WeaponCategory.values().length);
        Set<WeaponAbility> abilities = new HashSet<>();
        for (WeaponCategory c : WeaponCategory.values()) {
            ComboSystem.ComboStep first = ComboSystem.moveset(c).get(0);
            assertEquals(1.0, first.damage(), 1e-9, c.name());
            assertEquals(1.0, first.recovery(), 1e-9, c.name());
            assertNull(first.shape(), c.name());
            assertTrue(abilities.add(WeaponAbility.of(c)), "uma habilidade por categoria: " + c);
            assertTrue(WeaponAbility.of(c).getCooldown() >= 6, "habilidade com recarga: " + c);
        }
        for (WeaponCategory c : new WeaponCategory[]{WeaponCategory.RAPIER, WeaponCategory.HALBERD,
                WeaponCategory.FLAIL, WeaponCategory.GAUNTLETS, WeaponCategory.CROSSBOW}) {
            assertNotNull(WeaponResonance.affinity(c), "categoria nova com afinidade: " + c);
        }
        assertTrue(WeaponCategory.CROSSBOW.isRanged());
        assertFalse(WeaponCategory.SWORD.isRanged());
    }

    @Test
    @DisplayName("AR02 — 20 armas novas com ícone próprio, sem repetir categoria+efeito, distribuídas pelos 3 biomas")
    void arsenal() {
        assertEquals(20, ItemCatalog.ARSENAL_13.size());
        Set<String> pairs = new HashSet<>();
        int crypts = 0;
        int caverns = 0;
        int foundry = 0;
        Set<WeaponCategory> newCats = new HashSet<>();
        for (String id : ItemCatalog.ARSENAL_13) {
            Weapon w = ItemCatalog.weapon(id);
            assertTrue(pairs.add(w.getWeaponCategory() + "/" + w.getEffect()), "repetida: " + id);
            assertNotNull(getClass().getResource("/assets/items/weapons/" + id + ".png"), "ícone de " + id);
            int floor = ItemCatalog.minFloor(id);
            if (floor <= 5) {
                crypts++;
            } else if (floor <= 20) {
                caverns++;
            } else {
                foundry++;
            }
            newCats.add(w.getWeaponCategory());
        }
        assertEquals(6, crypts);
        assertEquals(7, caverns);
        assertEquals(7, foundry);
        assertTrue(newCats.containsAll(Set.of(WeaponCategory.RAPIER, WeaponCategory.HALBERD, WeaponCategory.FLAIL,
                WeaponCategory.GAUNTLETS, WeaponCategory.CROSSBOW)));
    }

    @Test
    @DisplayName("AR03 — Sequência da espada: 3 golpes que avançam na janela e recomeçam depois; sem cancelar golpe")
    void swordCombo() {
        equip(ItemCatalog.IRON_SWORD);
        dummy(4);
        assertTrue(combat.tryPlayerAttack(player));
        assertEquals(0, player.getComboIndex());
        assertFalse(combat.tryPlayerAttack(player), "não dá para começar outro golpe no meio deste");
        double base = player.getAttackCooldownSeconds();
        recover();
        assertTrue(combat.tryPlayerAttack(player));
        assertEquals(1, player.getComboIndex());
        recover();
        assertTrue(combat.tryPlayerAttack(player));
        assertEquals(2, player.getComboIndex());
        assertEquals("Estocada final", player.getComboStep().name());
        assertEquals(base * 1.45, player.getComboStep().recovery() * base, 1e-9);
        recover();
        assertTrue(combat.tryPlayerAttack(player));
        assertEquals(0, player.getComboIndex(), "depois do golpe final a sequência recomeça");
        step(base + ComboSystem.WINDOW + 0.2);
        assertFalse(player.isComboWindowOpen());
        assertTrue(combat.tryPlayerAttack(player));
        assertEquals(0, player.getComboIndex(), "janela fechada: recomeça");
    }

    @Test
    @DisplayName("AR04 — Golpes da sequência diferem de verdade: dano maior no fim, alcance e forma próprios")
    void comboDifferences() {
        equip(ItemCatalog.IRON_SWORD);
        Dummy d = dummy(4);
        int[] dealt = new int[3];
        for (int i = 0; i < 3; i++) {
            int before = events.enemyDamage.size();
            assertTrue(combat.tryPlayerAttack(player));
            step(0.12);
            assertTrue(events.enemyDamage.size() > before, "golpe " + i + " acertou");
            dealt[i] = events.enemyDamage.get(events.enemyDamage.size() - 1);
            d.setPosition(player.getX() + player.getWidth() + 4, player.getY());
            recover();
        }
        assertTrue(dealt[2] > dealt[0], "golpe final mais forte: " + dealt[0] + " → " + dealt[2]);
        // Alabarda: o 2º golpe é uma estocada longa
        equip(ItemCatalog.DESECRATED_HALBERD);
        player.resetCombo();
        combat.tryPlayerAttack(player);
        assertEquals(HitboxShape.ARC, Attack.forPlayer(player).getShape());
        recover();
        combat.tryPlayerAttack(player);
        Attack thrust = Attack.forPlayer(player);
        assertEquals(HitboxShape.LINE, thrust.getShape());
        assertEquals(66 * 1.35, thrust.getReach(), 1e-9);
    }

    @Test
    @DisplayName("AR05 — Mangual: o 1º giro deixa um vão nas costas; o giro completo atinge quem está atrás")
    void flailSpin() {
        equip(ItemCatalog.CRYPT_FLAIL);
        // bem atrás, na altura do corpo (o vão de 60° do giro de 300° fica nas costas)
        Dummy behind = new Dummy(player.getX() - 45, player.getCenterY() - Attack.BODY_OFFSET_Y - 7);
        room.addEnemy(behind);
        step(1 / 60.0);
        combat.tryPlayerAttack(player);
        step(0.5);
        assertEquals(5000, behind.getHp(), "giro de 300°: as costas ficam livres");
        recover();
        combat.tryPlayerAttack(player);
        step(0.6);
        assertTrue(behind.getHp() < 5000, "giro completo (360°) atinge atrás");
    }

    @Test
    @DisplayName("AR06 — Habilidade: preparação visível, dano no momento do golpe, recarga e jogador comprometido")
    void abilityTiming() {
        equip(ItemCatalog.IRON_GREATSWORD);
        Dummy a = dummy(6);
        Dummy b = new Dummy(player.getX() + player.getWidth() + 6, player.getY() - 30);
        room.addEnemy(b);
        WeaponAbility used = combat.getWeaponAbilities().tryActivate(player);
        assertEquals(WeaponAbility.DEVASTATING_ARC, used);
        step(0.40);
        assertEquals(5000, a.getHp(), "ainda na preparação: sem dano");
        assertFalse(player.canAttack(), "comprometido com a habilidade");
        assertFalse(player.canDodge());
        step(0.10);
        assertTrue(a.getHp() < 5000 && b.getHp() < 5000, "o arco atinge os dois");
        assertNull(combat.getWeaponAbilities().tryActivate(player), "em recarga");
        step(WeaponAbility.DEVASTATING_ARC.getCooldown() + 0.1);
        assertNotNull(combat.getWeaponAbilities().tryActivate(player), "recarga cumprida");
    }

    @Test
    @DisplayName("AR07 — Investida das adagas: atravessa sem receber dano e avança; execução do machado pune vida baixa")
    void dashAndExecute() {
        equip(ItemCatalog.IRON_DAGGER);
        Dummy d = dummy(20);
        double x0 = player.getX();
        combat.getWeaponAbilities().tryActivate(player);
        step(0.05);
        assertTrue(player.isDodgeInvulnerable(), "invulnerável durante o avanço");
        step(0.4);
        assertTrue(player.getX() - x0 > 60, "avançou: " + (player.getX() - x0));
        assertTrue(d.getHp() < 5000);

        setUp();
        equip(ItemCatalog.WAR_AXE);
        Dummy full = dummy(6);
        combat.getWeaponAbilities().tryActivate(player);
        step(0.8);
        int normal = 5000 - full.getHp();
        setUp();
        equip(ItemCatalog.WAR_AXE);
        Dummy low = dummy(6);
        low.takeDamage(5000 - 1000); // 20% da vida
        combat.getWeaponAbilities().tryActivate(player);
        step(0.8);
        int execute = 1000 - low.getHp();
        assertEquals(normal * (1 + 1.75), execute, normal * 0.1, "execução: +175% em vida baixa");
    }

    @Test
    @DisplayName("AR08 — Rapier: aparo anula o golpe frontal e responde; pelas costas o aparo não cobre")
    void riposte() {
        equip(ItemCatalog.OATH_RAPIER);
        Dummy attacker = dummy(8);
        int hp = player.getHp();
        assertNotNull(combat.getWeaponAbilities().tryActivate(player));
        step(0.05);
        AttackOutcome out = combat.resolveIncoming(new IncomingAttack(1, 40, attacker.getCenterX(),
                attacker.getCenterY()), player, room, events);
        assertEquals(AttackOutcome.BLOCKED, out);
        assertEquals(hp, player.getHp(), "aparo perfeito: sem dano");
        assertTrue(attacker.getHp() < 5000, "resposta no atacante");
        assertFalse(player.isParrying(), "um aparo por uso");

        setUp();
        equip(ItemCatalog.OATH_RAPIER);
        combat.getWeaponAbilities().tryActivate(player);
        step(0.05);
        AttackOutcome back = combat.resolveIncoming(new IncomingAttack(2, 40, player.getCenterX() - 40,
                player.getCenterY()), player, room, events);
        assertEquals(AttackOutcome.HIT, back, "pelas costas: sem aparo");
    }

    @Test
    @DisplayName("AR09 — Besta: virote com colisão, carga de 3 e recarga; queda de dano à distância; parede bloqueia")
    void crossbow() {
        equip(ItemCatalog.VOID_CROSSBOW);
        Dummy near = dummy(80);
        assertEquals(Player.CROSSBOW_MAGAZINE, player.getBolts()); // 1.4: carga 4 (era 3)
        assertTrue(combat.tryPlayerAttack(player), "disparo");
        assertEquals(Player.CROSSBOW_MAGAZINE - 1, player.getBolts());
        assertEquals(1, combat.getWeaponAbilities().getBolts().size());
        step(0.4);
        assertTrue(near.getHp() < 5000, "o virote acertou");
        int nearDamage = 5000 - near.getHp();
        step(0.3);
        assertTrue(combat.getWeaponAbilities().getBolts().isEmpty(), "o virote some no fim do alcance");
        while (player.getBolts() > 0) {
            recover();
            combat.tryPlayerAttack(player);
        }
        assertEquals(0, player.getBolts());
        assertTrue(player.isReloading(), "vazia: recarregando");
        // 1.4: vazia, o golpe vira coronhada (Refinement14Test RF14-07); o virote só volta com a recarga
        step(Player.CROSSBOW_RELOAD + 0.05);
        assertEquals(Player.CROSSBOW_MAGAZINE, player.getBolts());

        setUp();
        equip(ItemCatalog.VOID_CROSSBOW);
        Dummy far = dummy(225); // 1.4: a queda de dano começa a 200 px (era 170)
        combat.tryPlayerAttack(player);
        step(0.6);
        int farDamage = 5000 - far.getHp();
        assertTrue(farDamage > 0 && farDamage < nearDamage, "longe: dano menor (" + farDamage + " < " + nearDamage
                + ")");

        setUp();
        equip(ItemCatalog.VOID_CROSSBOW);
        face(player, 0, -1); // parede logo acima
        combat.tryPlayerAttack(player);
        step(0.3);
        assertTrue(combat.getWeaponAbilities().getBolts().isEmpty(), "a parede destrói o virote");
    }

    @Test
    @DisplayName("AR15 — Mira assistida da besta: acerta inimigo na diagonal dentro do cone; fora dele, segue reto")
    void crossbowAim() {
        equip(ItemCatalog.VOID_CROSSBOW);
        Dummy diagonal = new Dummy(player.getX() + 90, player.getY() - 60); // ~34° acima da frente
        room.addEnemy(diagonal);
        step(1 / 60.0); // a sala do quadro já conhecida (no jogo o primeiro quadro sempre vem antes do tiro)
        combat.tryPlayerAttack(player);
        String dbg = combat.getWeaponAbilities().getBolts().isEmpty() ? "sem virote" : combat.getWeaponAbilities()
                .getBolts().get(0).getVx() + "," + combat.getWeaponAbilities().getBolts().get(0).getVy() + " p="
                + player.getCenterX() + "," + player.getCenterY() + " d=" + diagonal.getCenterX() + ","
                + diagonal.getCenterY() + " dir=" + player.getAttackDirection();
        step(0.5);
        assertTrue(diagonal.getHp() < 5000, "virote foi até o inimigo na diagonal: " + dbg);
        WeaponAbilitySystem.Bolt b;
        setUp();
        equip(ItemCatalog.VOID_CROSSBOW);
        Dummy behind = new Dummy(player.getX() - 90, player.getY());
        room.addEnemy(behind);
        step(1 / 60.0);
        combat.tryPlayerAttack(player);
        b = combat.getWeaponAbilities().getBolts().get(0);
        assertEquals(1, b.getVx(), 1e-9, "nada no cone: reto para a frente");
        step(0.6);
        assertEquals(5000, behind.getHp(), "não acerta quem está atrás");
    }

    @Test
    @DisplayName("AR10 — Virote perfurante atravessa um inimigo (60% no segundo); Besta de Bronze tem carga 5")
    void pierceAndDrum() {
        equip(ItemCatalog.VOID_CROSSBOW);
        Dummy first = dummy(60);
        Dummy second = dummy(110);
        combat.tryPlayerAttack(player);
        step(0.5);
        int a = 5000 - first.getHp();
        int b = 5000 - second.getHp();
        assertTrue(a > 0 && b > 0, "atingiu os dois");
        assertEquals(a * WeaponEffect.PIERCE_DAMAGE, b, Math.max(2, a * 0.1));

        setUp();
        equip(ItemCatalog.BRONZE_CROSSBOW);
        step(Player.CROSSBOW_IDLE_RELOAD + Player.CROSSBOW_RELOAD + 0.2); // completa o tambor
        assertEquals(5, player.getBolts());
        assertEquals(Player.CROSSBOW_RELOAD * WeaponEffect.DRUM_RELOAD, player.getReloadSeconds(), 1e-9);
    }

    @Test
    @DisplayName("AR11 — Espada do Sentinela: golpe logo depois de bloquear causa +30%")
    void sentinel() {
        equip(ItemCatalog.SENTINEL_SWORD);
        Dummy d = dummy(4);
        combat.tryPlayerAttack(player);
        step(0.15);
        int plain = 5000 - d.getHp();
        step(1.6);
        player.resetCombo();
        player.setBlocking(true);
        combat.resolveIncoming(new IncomingAttack(9, 10, d.getCenterX(), d.getCenterY()), player, room, events);
        player.setBlocking(false);
        int before = d.getHp();
        assertTrue(combat.tryPlayerAttack(player));
        step(0.15);
        int after = before - d.getHp();
        assertEquals(plain * WeaponEffect.SENTINEL_DAMAGE, after, Math.max(2, plain * 0.1));
    }

    @Test
    @DisplayName("AR12 — Mangual de Escória queima 3 vezes; Garras corroem por 3 s; efeitos sem acúmulo")
    void dotAndMarks() {
        equip(ItemCatalog.SLAG_FLAIL);
        Dummy d = dummy(6);
        combat.tryPlayerAttack(player);
        step(0.5);
        int hits = events.enemyDamage.size();
        step(3.2);
        assertEquals(hits + 3, events.enemyDamage.size(), "três pulsos de queimadura");
        assertFalse(combat.getWeaponEffects().isBurning(d));

        setUp();
        equip(ItemCatalog.CORRUPTION_CLAWS);
        Dummy c = dummy(4);
        combat.tryPlayerAttack(player);
        step(0.1);
        assertTrue(combat.getWeaponEffects().isCorroded(c));
        step(3.2);
        assertFalse(combat.getWeaponEffects().isCorroded(c), "a corrosão passa");
    }

    @Test
    @DisplayName("AR13 — Rapier do Juramento: esquiva perfeita garante o crítico do próximo golpe")
    void oath() {
        equip(ItemCatalog.OATH_RAPIER);
        player.startDodge(1, 0, false);
        combat.resolveIncoming(new IncomingAttack(3, 30, player.getCenterX() + 30, player.getCenterY()), player,
                room, events);
        assertTrue(combat.getWeaponEffects().hasGuaranteedCrit());
        step(0.6);
        dummy(4);
        assertTrue(combat.tryPlayerAttack(player));
        assertTrue(combat.isCriticalSwing());
        assertFalse(combat.getWeaponEffects().hasGuaranteedCrit(), "um crítico por esquiva");
    }

    @Test
    @DisplayName("AR14 — Martelo de Varkos: golpe final solta onda de prensa em quem está perto, fora do golpe")
    void pressWave() {
        equip(ItemCatalog.VARKOS_HAMMER);
        dummy(4);
        Dummy behind = new Dummy(player.getX() - 70, player.getY());
        room.addEnemy(behind);
        step(1 / 60.0);
        combat.tryPlayerAttack(player);
        step(0.5);
        assertEquals(5000, behind.getHp(), "1º golpe: só à frente");
        recover();
        combat.tryPlayerAttack(player);
        step(0.8);
        assertTrue(behind.getHp() < 5000, "golpe final: onda de prensa em volta");
    }
}
