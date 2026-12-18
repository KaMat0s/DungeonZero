package dungeonzero.combat;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.Projectile;
import dungeonzero.entities.Skeleton;
import dungeonzero.entities.Slime;
import dungeonzero.utils.GameConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static dungeonzero.combat.CombatTestSupport.DT;
import static dungeonzero.combat.CombatTestSupport.face;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombatSystemTest {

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
    }

    private void tick(int frames) {
        for (int i = 0; i < frames; i++) {
            player.update(DT);
            for (Enemy e : room.getEnemies()) {
                e.update(DT);
            }
            combat.update(DT, player, room, events);
        }
    }

    private Enemy slimeRightOfPlayer() {
        Enemy slime = new Slime(player.getX() + player.getWidth() + 6, player.getY(), Difficulty.NORMAL);
        room.addEnemy(slime);
        return slime;
    }

    /** Faz o inimigo preparar o golpe e avança até ele ser resolvido. */
    private void strike(Enemy enemy) {
        assertTrue(enemy.beginWindup());
        tick((int) Math.ceil(0.5 / DT));
    }

    @Test
    @DisplayName("DamageCalculator: defesa proporcional (ataque × 20 / (20 + defesa)), mínimo 1")
    void damageFormula() {
        assertEquals(10, DamageCalculator.damage(10, 0));
        assertEquals(9, DamageCalculator.damage(10, 2));
        assertEquals(5, DamageCalculator.damage(10, 20), "defesa 20 deixa passar metade");
        assertEquals(1, DamageCalculator.damage(2, 200), "mínimo 1");
        assertEquals(1, DamageCalculator.damage(0, 0));
        // Defesa alta nunca anula um ataque forte (fim do "invencível por armadura").
        assertEquals(40, DamageCalculator.damage(120, 40));
        assertEquals(0.5, DamageCalculator.passFraction(20), 1e-9);
    }

    @Test
    @DisplayName("T05 — Golpe aplica dano uma única vez e conta uma vez como ataque válido")
    void attackHitsOncePerSwing() {
        face(player, 1, 0);
        Enemy slime = slimeRightOfPlayer();
        assertTrue(combat.tryPlayerAttack(player));
        tick(12);
        assertEquals(List.of(10), events.enemyDamage);
        assertEquals(15, slime.getHp());
        assertEquals(1, events.validAttacks);
    }

    @Test
    @DisplayName("Um golpe que atinge dois inimigos conta como UM ataque válido")
    void multiHitCountsOnce() {
        face(player, 1, 0);
        room.addEnemy(new Slime(player.getX() + player.getWidth() + 4, player.getY() - 6, Difficulty.NORMAL));
        room.addEnemy(new Slime(player.getX() + player.getWidth() + 4, player.getY() + 6, Difficulty.NORMAL));
        combat.tryPlayerAttack(player);
        tick(12);
        assertEquals(2, events.enemyDamage.size());
        assertEquals(1, events.validAttacks);
    }

    @Test
    @DisplayName("Golpe no vazio não é ataque válido")
    void whiffIsNotValid() {
        face(player, 1, 0);
        combat.tryPlayerAttack(player);
        tick(12);
        assertEquals(0, events.validAttacks);
    }

    @Test
    @DisplayName("Intervalo mínimo entre golpes é respeitado")
    void cooldownRespected() {
        face(player, 1, 0);
        assertTrue(combat.tryPlayerAttack(player));
        tick(1);
        assertFalse(combat.tryPlayerAttack(player));
        tick((int) Math.ceil(GameConfig.PLAYER_ATTACK_COOLDOWN / DT));
        assertTrue(combat.tryPlayerAttack(player));
    }

    @Test
    @DisplayName("Golpe só atinge na direção em que o jogador está virado")
    void attackRespectsDirection() {
        face(player, -1, 0);
        slimeRightOfPlayer();
        combat.tryPlayerAttack(player);
        tick(12);
        assertTrue(events.enemyDamage.isEmpty());
    }

    @Test
    @DisplayName("Golpe não atravessa pilar")
    void attackBlockedByPillar() {
        player.setPosition(7 * 32 - player.getWidth(), 3 * 32 + 9);
        face(player, 1, 0);
        room.addEnemy(new Slime(9 * 32 + 1, 3 * 32 + 9, Difficulty.NORMAL));
        combat.tryPlayerAttack(player);
        tick(12);
        assertTrue(events.enemyDamage.isEmpty());
    }

    @Test
    @DisplayName("T06 — Inimigo morre após golpes suficientes; mortos não recebem mais dano")
    void enemyDies() {
        face(player, 1, 0);
        Enemy slime = slimeRightOfPlayer();
        for (int i = 0; i < 4; i++) {
            slime.setPosition(player.getX() + player.getWidth() + 6, player.getY());
            combat.tryPlayerAttack(player);
            tick((int) Math.ceil(GameConfig.PLAYER_ATTACK_COOLDOWN / DT) + 1);
        }
        assertFalse(slime.isAlive());
        assertEquals(1, events.killed.size());
        assertEquals(3, events.enemyDamage.size(), "Inimigo morto recebeu dano");
        assertEquals(0, slime.takeDamage(50));
    }

    @Test
    @DisplayName("Golpe anunciado do inimigo causa dano real (defesa proporcional)")
    void enemyStrikeDamage() {
        Skeleton skeleton = new Skeleton(player.getX() + player.getWidth() + 4, player.getY(), Difficulty.NORMAL);
        room.addEnemy(skeleton);
        strike(skeleton);
        assertEquals(List.of(9), events.playerDamage); // 10 × 20/22
        assertEquals(91, player.getHp());
    }

    @Test
    @DisplayName("Golpe no vazio: jogador fora do alcance quando o golpe sai não sofre dano")
    void strikeMissesIfOutOfReach() {
        Skeleton skeleton = new Skeleton(player.getX() + player.getWidth() + 4, player.getY(), Difficulty.NORMAL);
        room.addEnemy(skeleton);
        assertTrue(skeleton.beginWindup());
        player.setPosition(player.getX() - 120, player.getY());
        tick(40);
        assertTrue(events.playerDamage.isEmpty());
        assertEquals(100, player.getHp());
    }

    @Test
    @DisplayName("Inimigos sobrepostos: invulnerabilidade pós-dano evita dano múltiplo no mesmo instante")
    void stackedEnemiesSingleHit() {
        for (int i = 0; i < 4; i++) {
            Enemy slime = new Slime(player.getX(), player.getY(), Difficulty.NORMAL);
            room.addEnemy(slime);
            slime.beginWindup();
        }
        tick(40);
        assertEquals(1, events.playerDamage.size());
        assertEquals(95, player.getHp()); // um golpe de Slime: 5 × 20/22 = 4,5 → 5
    }

    @Test
    @DisplayName("Projétil acerta o jogador uma vez e some")
    void projectileHitsPlayer() {
        room.getProjectiles().add(new Projectile(player.getCenterX() + 60, player.getCenterY(),
                player.getCenterX(), player.getCenterY(), 240, 8, Enemy.nextAttackId()));
        tick(30);
        assertEquals(List.of(7), events.playerDamage); // 8 × 20/22
        assertTrue(room.getProjectiles().isEmpty());
    }

    @Test
    @DisplayName("Projétil é destruído ao atingir parede")
    void projectileStopsAtWall() {
        room.getProjectiles().add(new Projectile(200, 150, 200, -100, 240, 8, Enemy.nextAttackId()));
        tick(60);
        assertTrue(room.getProjectiles().isEmpty());
        assertTrue(events.playerDamage.isEmpty());
    }

    @Test
    @DisplayName("Morte durante o combate: HP nunca fica negativo e o jogador não age")
    void deathDuringCombat() {
        Skeleton skeleton = new Skeleton(player.getX() + player.getWidth() + 2, player.getY(), Difficulty.NORMAL);
        room.addEnemy(skeleton);
        for (int i = 0; i < 60 * 40 && player.isAlive(); i++) {
            skeleton.beginWindup();
            tick(1);
        }
        assertFalse(player.isAlive());
        assertEquals(0, player.getHp());
        assertFalse(player.canAttack());
        assertFalse(player.canDodge());
    }
}
