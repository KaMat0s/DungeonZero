package dungeonzero.combat;

import dungeonzero.ai.core.AIConfig;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.EliteModifier;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Projectile;
import dungeonzero.entities.Skeleton;
import dungeonzero.entities.Slime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** EL01–EL09 — Elites: atributos, aura do Comandante, estilhaços do Corrompido, Ressonante e coordenação. */
class EliteTest {

    private static Skeleton skeleton(double x, double y) {
        return new Skeleton(x, y, Difficulty.NORMAL);
    }

    @Test
    @DisplayName("EL01 — Guardião: vida ×1,6 cheia, defesa +4, postura ×1,8, mais lento; título no nome")
    void guardian() {
        Skeleton base = skeleton(0, 0);
        Skeleton elite = skeleton(0, 0);
        elite.makeElite(EliteModifier.GUARDIAN);
        assertEquals(Math.round(base.getMaxHp() * 1.6), elite.getMaxHp());
        assertEquals(elite.getMaxHp(), elite.getHp());
        assertEquals(base.getTotalDefense() + 4, elite.getTotalDefense());
        assertEquals(base.getMaxPosture() * 1.8, elite.getMaxPosture(), 1e-9);
        assertTrue(elite.getSpeed() < base.getSpeed());
        assertEquals("Skeleton Guardião", elite.getDisplayName());
        assertThrows(IllegalStateException.class, () -> elite.makeElite(EliteModifier.FRENZIED));
    }

    @Test
    @DisplayName("EL02 — Frenético: mais rápido e ataca mais vezes, sem preparação abaixo do mínimo de reação")
    void frenzied() {
        Slime base = new Slime(0, 0, Difficulty.NORMAL);
        Slime elite = new Slime(0, 0, Difficulty.NORMAL);
        elite.makeElite(EliteModifier.FRENZIED);
        assertEquals(base.getSpeed() * 1.3, elite.getSpeed(), 1e-9);
        assertEquals(base.getAttackInterval() * 0.7, elite.getAttackInterval(), 1e-9);
        assertTrue(elite.getDefaultWindup() >= Enemy.MIN_WINDUP_SECONDS);
        assertTrue(elite.getDefaultWindup() < base.getDefaultWindup() || base.getDefaultWindup() * 0.85
                < Enemy.MIN_WINDUP_SECONDS);
    }

    @Test
    @DisplayName("EL03 — Ressonante: metade do dano de habilidades e lentidão limitada")
    void resonant() {
        Skeleton elite = skeleton(0, 0);
        elite.makeElite(EliteModifier.RESONANT);
        assertEquals(0.5, elite.abilityDamageFactor(), 1e-9);
        elite.setSlowFactor(0.6);
        assertEquals(EliteModifier.RESONANT_MAX_SLOW, elite.getSlowFactor(), 1e-9);
        assertEquals(1.0, skeleton(0, 0).abilityDamageFactor(), 1e-9);
    }

    @Test
    @DisplayName("EL04 — Comandante fortalece só os aliados no alcance: +15% de dano e ataques 20% mais frequentes")
    void commanderAura() {
        Room room = CombatTestSupport.arena();
        Skeleton commander = skeleton(200, 180);
        commander.makeElite(EliteModifier.COMMANDER);
        Skeleton near = skeleton(260, 180);
        Skeleton far = skeleton(200 + EliteModifier.COMMAND_RADIUS + 60, 180);
        room.addEnemy(commander);
        room.addEnemy(near);
        room.addEnemy(far);
        new EliteSystem().updateAuras(room);
        assertTrue(near.isCommanded());
        assertFalse(far.isCommanded());
        assertFalse(commander.isCommanded(), "o Comandante não comanda a si mesmo");
        near.resetAttackCooldown();
        assertEquals(near.getAttackInterval() * EliteModifier.COMMAND_INTERVAL, near.getAttackCooldown(), 1e-9);
        assertEquals(Math.round(near.getAttack() * EliteModifier.COMMAND_DAMAGE), near.getRangedAttack());
        assertTrue(EliteSystem.hasCommander(room));
    }

    @Test
    @DisplayName("EL05 — Comandante cai: aliados próximos perdem a aura e vacilam")
    void commanderLoss() {
        Room room = CombatTestSupport.arena();
        Skeleton commander = skeleton(200, 180);
        commander.makeElite(EliteModifier.COMMANDER);
        Skeleton ally = skeleton(250, 180);
        room.addEnemy(commander);
        room.addEnemy(ally);
        EliteSystem system = new EliteSystem();
        system.updateAuras(room);
        commander.takeDamage(100000);
        EliteSystem.DeathResult result = system.onDeath(commander, room);
        assertEquals(1, result.staggered().size());
        assertSame(ally, result.staggered().get(0));
        assertTrue(ally.isStunned());
        assertFalse(ally.isCommanded());
        assertFalse(EliteSystem.hasCommander(room));
    }

    @Test
    @DisplayName("EL06 — Corrompido explode em 6 estilhaços de cristal em leque, com 60% do ataque")
    void corruptedShards() {
        Room room = CombatTestSupport.arena();
        Skeleton elite = skeleton(200, 180);
        elite.makeElite(EliteModifier.CORRUPTED);
        room.addEnemy(elite);
        elite.takeDamage(100000);
        EliteSystem.DeathResult result = new EliteSystem().onDeath(elite, room);
        assertEquals(6, result.shards());
        assertEquals(6, room.getProjectiles().size());
        int expected = (int) Math.round(elite.getAttack() * EliteModifier.CORRUPTED_SHARD_DAMAGE);
        double angles = 0;
        for (Projectile p : room.getProjectiles()) {
            assertTrue(p.isCrystal());
            assertEquals(expected, p.getDamage());
            angles += Math.cos(p.getAngle());
        }
        assertEquals(0, angles, 1e-6, "estilhaços simétricos");
    }

    @Test
    @DisplayName("EL07 — Inimigo comum morrendo não tem efeito de elite")
    void commonDeath() {
        Room room = CombatTestSupport.arena();
        Skeleton common = skeleton(200, 180);
        room.addEnemy(common);
        common.takeDamage(100000);
        assertSame(EliteSystem.DeathResult.NONE, new EliteSystem().onDeath(common, room));
        assertTrue(room.getProjectiles().isEmpty());
    }

    @Test
    @DisplayName("EL08 — Coordenação: andar 8 com 4 inimigos libera 3 atacantes; Comandante +1; teto 4; Criptas iguais")
    void coordination() {
        AIConfig c = AIConfig.DEFAULT;
        assertEquals(2, c.meleeAttackerLimit(3, 6));
        assertEquals(3, c.meleeAttackerLimit(4, 5));
        assertEquals(2, c.meleeAttackerLimit(7, 4));
        assertEquals(3, c.meleeAttackerLimit(8, 4));
        assertEquals(4, c.meleeAttackerLimit(8, 4, true));
        assertEquals(4, c.meleeAttackerLimit(12, 8, true));
        assertTrue(c.adaptationCap(20) > c.adaptationCap(10));
        assertTrue(c.adaptationCap(6) < c.adaptationCap(5), "bioma novo recomeça a leitura do jogador");
    }
}
