package dungeonzero.combat;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.DungeonKeeper;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import dungeonzero.entities.Slime;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.WeaponCategory;
import dungeonzero.utils.Balance;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static dungeonzero.combat.CombatTestSupport.DT;
import static dungeonzero.combat.CombatTestSupport.face;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** C01–C10 — Postura, quebra, preparação de armas pesadas, interrupção e perfuração de armadura. */
class PostureTest {

    private CombatSystem combat;
    private Room room;
    private Player player;
    private CombatTestSupport.Recorder events;

    /** Inimigo de teste com defesa alta e sem postura (mede só a perfuração). */
    private static final class Armored extends Enemy {
        Armored(double x, double y) {
            super(x, y, 18, 14, 500, 5, 0, 0, 9, 0.5, 18);
        }

        @Override
        public int getDefense() {
            return 20;
        }

        @Override
        public String getName() {
            return "Blindado";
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

    private <T extends Enemy> T inFront(T enemy) {
        room.addEnemy(enemy);
        return enemy;
    }

    private double frontX() {
        return player.getX() + player.getWidth() + 6;
    }

    /** Um golpe completo, incluindo preparação e recarga; o inimigo não age (só os temporizadores correm). */
    private void swing() {
        assertTrue(combat.tryPlayerAttack(player), "golpe deveria começar");
        // espera também a janela da sequência (1.3) fechar: o teste mede o golpe base da arma, sempre o primeiro
        double total = player.getWeaponCategory().getWindupSeconds()
                + Math.max(player.getAttackCooldownSeconds() * 1.6, 0.4) + dungeonzero.items.ComboSystem.WINDOW + 0.1;
        for (double t = 0; t < total; t += DT) {
            player.update(DT);
            combat.update(DT, player, room, events);
        }
    }

    private void equip(String id) {
        player.getInventory().forceEquip(ItemCatalog.equipment(id));
    }

    @Test
    @DisplayName("C01 — Postura vem do balanceamento: esqueleto tem, slime e goblin não; o andar escala")
    void postureFromBalance() {
        Skeleton skeleton = new Skeleton(0, 0, Difficulty.NORMAL);
        assertEquals(Balance.get().number("posture.enemy.Skeleton"), skeleton.getMaxPosture(), 1e-9);
        assertFalse(new Slime(0, 0, Difficulty.NORMAL).hasPosture());
        skeleton.scalePosture(1.5);
        assertEquals(45, skeleton.getMaxPosture(), 1e-9);
        assertFalse(new Slime(0, 0, Difficulty.NORMAL).addPosture(999), "sem postura nunca quebra");
    }

    @Test
    @DisplayName("C02 — Espada inicial quebra a postura do esqueleto em 4 golpes e avisa o ouvinte uma vez")
    void swordBreaksSkeleton() {
        Skeleton skeleton = inFront(new Skeleton(frontX(), player.getY(), Difficulty.NORMAL));
        for (int i = 0; i < 3; i++) {
            swing();
            assertEquals(i + 1, events.enemyDamage.size(), "golpe " + (i + 1) + " acertou");
            assertFalse(skeleton.isPostureBroken(), "golpe " + (i + 1));
            skeleton.setPosition(frontX(), player.getY()); // anula a repulsão: o teste mede só a postura
        }
        swing();
        assertEquals(4, events.enemyDamage.size(), "quarto golpe acertou");
        assertTrue(skeleton.isPostureBroken(), "postura " + skeleton.getPosture());
        assertTrue(skeleton.isStunned());
        assertEquals(List.of(skeleton), events.postureBreaks);
        assertFalse(skeleton.consumeBreakEvent(), "a quebra pelo golpe já foi anunciada");
    }

    @Test
    @DisplayName("C03 — Postura quebrada: o inimigo recebe dano extra")
    void brokenIsVulnerable() {
        Skeleton skeleton = inFront(new Skeleton(frontX(), player.getY(), Difficulty.NORMAL));
        assertTrue(skeleton.addPosture(skeleton.getMaxPosture()));
        swing();
        double mult = Balance.get().number("posture.vulnerableMultiplier");
        assertEquals(List.of((int) Math.round(10 * mult)), events.enemyDamage);
    }

    @Test
    @DisplayName("C04 — Postura baixa sozinha depois de um tempo sem golpes; a quebra termina")
    void postureRecovers() {
        Skeleton skeleton = new Skeleton(0, 0, Difficulty.NORMAL);
        skeleton.addPosture(20);
        skeleton.update(1.0);
        assertEquals(20, skeleton.getPosture(), 1e-9, "antes do atraso não recupera");
        skeleton.update(1.0);
        assertTrue(skeleton.getPosture() < 20);
        skeleton.update(5.0);
        assertEquals(0, skeleton.getPosture(), 1e-9);

        assertTrue(skeleton.addPosture(skeleton.getMaxPosture()));
        skeleton.update(Balance.get().number("posture.breakSeconds") + 0.01);
        assertFalse(skeleton.isPostureBroken());
    }

    @Test
    @DisplayName("C05 — Chefe: quebra mais curta e imunidade à pressão depois dela (sem quebras em sequência)")
    void bossImmunity() {
        DungeonKeeper keeper = new DungeonKeeper(0, 0);
        assertTrue(keeper.isBoss());
        assertTrue(keeper.addPosture(keeper.getMaxPosture()));
        Balance b = Balance.get();
        keeper.update(b.number("posture.bossBreakSeconds") + 0.01);
        assertFalse(keeper.isPostureBroken());
        assertTrue(keeper.isPostureImmune());
        assertFalse(keeper.addPosture(keeper.getMaxPosture()), "imune logo depois da quebra");
        assertEquals(0, keeper.getPosture(), 1e-9);
        keeper.update(b.number("posture.bossImmunitySeconds"));
        assertFalse(keeper.isPostureImmune());
        assertTrue(keeper.addPosture(keeper.getMaxPosture()));
    }

    @Test
    @DisplayName("C06 — Espadão prepara o golpe: nada acerta durante a preparação, acerta depois")
    void greatswordWindup() {
        equip(ItemCatalog.IRON_GREATSWORD);
        assertEquals(WeaponCategory.GREATSWORD, player.getWeaponCategory());
        inFront(new Slime(frontX(), player.getY(), Difficulty.NORMAL));
        assertTrue(combat.tryPlayerAttack(player));
        double windup = WeaponCategory.GREATSWORD.getWindupSeconds();
        double t = 0;
        while (t + DT < windup) {
            player.update(DT);
            combat.update(DT, player, room, events);
            t += DT;
            assertTrue(events.enemyDamage.isEmpty(), "acertou durante a preparação em t=" + t);
        }
        assertTrue(player.isAttacking());
        for (int i = 0; i < 20; i++) {
            player.update(DT);
            combat.update(DT, player, room, events);
        }
        assertEquals(1, events.enemyDamage.size());
    }

    @Test
    @DisplayName("C07 — Martelo interrompe a preparação do esqueleto; a espada inicial não tem força para isso")
    void interrupt() {
        Skeleton skeleton = inFront(new Skeleton(frontX(), player.getY(), Difficulty.NORMAL));
        assertTrue(skeleton.beginWindup());
        swing();
        assertTrue(events.interrupted.isEmpty(), "espada (força 1) contra esqueleto (resistência 2)");

        setUp();
        equip(ItemCatalog.TITANIC_HAMMER);
        Skeleton other = inFront(new Skeleton(frontX(), player.getY(), Difficulty.NORMAL));
        assertTrue(other.beginWindup());
        combat.tryPlayerAttack(player);
        for (int i = 0; i < 40 && events.enemyDamage.isEmpty(); i++) {
            player.update(DT);
            combat.update(DT, player, room, events);
        }
        assertEquals(List.of(other), events.interrupted);
        assertFalse(other.isWindingUp());
        assertTrue(other.isStunned());
    }

    @Test
    @DisplayName("C08 — Perfuração: o martelo ignora metade da defesa; a espada não ignora nada")
    void armorPierce() {
        inFront(new Armored(frontX(), player.getY()));
        swing();
        assertEquals(List.of(DamageCalculator.damage(10, 20)), events.enemyDamage);

        setUp();
        equip(ItemCatalog.TITANIC_HAMMER);
        inFront(new Armored(frontX(), player.getY()));
        swing();
        int attack = player.getAttack();
        assertEquals(List.of(DamageCalculator.damage(attack, 10)), events.enemyDamage);
        assertTrue(DamageCalculator.damage(attack, 10) > DamageCalculator.damage(attack, 20));
    }

    @Test
    @DisplayName("C09 — Categorias diferem em mais que dano: pesadas preparam, pressionam e perfuram mais")
    void categoriesHaveIdentity() {
        for (WeaponCategory c : WeaponCategory.values()) {
            assertTrue(c.getPostureDamage() > 0, c.name());
        }
        assertTrue(WeaponCategory.HAMMER.getPostureDamage() > WeaponCategory.SWORD.getPostureDamage() * 3);
        assertTrue(WeaponCategory.DUAL_BLADES.getPostureDamage() < WeaponCategory.SWORD.getPostureDamage());
        assertEquals(0, WeaponCategory.SWORD.getWindupSeconds(), 1e-9);
        assertTrue(WeaponCategory.HAMMER.getWindupSeconds() > WeaponCategory.AXE.getWindupSeconds());
        assertEquals(0, WeaponCategory.DAGGER.getInterruptPower());
        assertTrue(WeaponCategory.HAMMER.getArmorPierce() > WeaponCategory.GREATSWORD.getArmorPierce());
    }

    @Test
    @DisplayName("C10 — Golpe crítico e golpe na guarda pressionam mais a postura")
    void pressureMultipliers() {
        PostureRules rules = PostureRules.get();
        assertTrue(rules.critMultiplier() > 1);
        assertTrue(rules.guardMultiplier() > 1);
        assertTrue(rules.vulnerableMultiplier() > 1);
    }
}
