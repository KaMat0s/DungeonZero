package dungeonzero.combat;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import dungeonzero.systems.AreaEffectSystem;
import dungeonzero.systems.EffectSystem;
import dungeonzero.systems.ParticleSystem;
import dungeonzero.systems.StatusEffectSystem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static dungeonzero.combat.CombatTestSupport.face;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Habilidades especiais e efeitos de área.
 */
class ResonanceAbilitiesTest {

    private ResonanceAbilities abilities;
    private Room room;
    private Player player;

    @BeforeEach
    void setUp() {
        abilities = new ResonanceAbilities(CombatTestSupport.REFERENCE, CombatTestSupport.combat(CombatTestSupport.REFERENCE));
        room = CombatTestSupport.arena();
        player = new Player(64 + 6, 5 * 32 + 9); // linha 5, livre de pilares
    }

    private Skeleton skeleton(double x, double y) {
        Skeleton s = new Skeleton(x, y, Difficulty.NORMAL);
        room.addEnemy(s);
        return s;
    }

    @Test
    @DisplayName("R20 — Ruptura Carmesim atinge todos os inimigos alinhados, com 150% do ataque")
    void ruptureHitsAligned() {
        face(player, 1, 0);
        double y = player.getY();
        Skeleton a = skeleton(player.getX() + 30, y);
        Skeleton b = skeleton(player.getX() + 60, y);
        Skeleton c = skeleton(player.getX() + 95, y);
        Skeleton far = skeleton(player.getX() + 200, y);
        Skeleton off = skeleton(player.getX() + 40, y - 70);
        ResonanceAbilities.Result r = abilities.castCrimsonRupture(player, room);
        assertEquals(3, r.hits().size());
        for (Skeleton s : List.of(a, b, c)) {
            assertEquals(50 - 15, s.getHp());
        }
        assertEquals(50, far.getHp(), "Fora do alcance");
        assertEquals(50, off.getHp(), "Fora da linha");
        assertEquals(45, r.damage());
    }

    @Test
    @DisplayName("Ruptura tem alcance maior que o golpe comum")
    void ruptureLongerThanBasic() {
        assertTrue(ResonanceConfig.DEFAULT.ruptureRange() > dungeonzero.utils.GameConfig.PLAYER_ATTACK_RANGE * 3);
    }

    @Test
    @DisplayName("R21 — Ruptura Carmesim para na primeira parede/obstáculo")
    void ruptureRespectsWalls() {
        // Jogador à esquerda do pilar (8,3), inimigo logo depois dele.
        player.setPosition(6 * 32 + 6, 3 * 32 + 9);
        face(player, 1, 0);
        Skeleton behindPillar = skeleton(9 * 32 + 2, 3 * 32 + 9);
        ResonanceAbilities.Result r = abilities.castCrimsonRupture(player, room);
        assertTrue(r.hits().isEmpty());
        assertEquals(50, behindPillar.getHp());
        assertTrue(r.endX() <= 8 * 32, "O feixe termina antes do pilar");
    }

    @Test
    @DisplayName("R24 — Colapso Titânico causa 130% do ataque em área (raio 96) e repele")
    void collapseAreaDamage() {
        player.setPosition(10 * 32 + 6, 5 * 32 + 9);
        double cx = player.getX();
        double cy = player.getY();
        Skeleton right = skeleton(cx + 50, cy);
        Skeleton left = skeleton(cx - 60, cy);
        Skeleton far = skeleton(cx + 200, cy);
        double rightBefore = right.getX();
        ResonanceAbilities.Result r = abilities.castTitanicCollapse(player, room);
        assertEquals(2, r.hits().size());
        assertEquals(50 - 13, right.getHp());
        assertEquals(50 - 13, left.getHp());
        assertEquals(50, far.getHp());
        assertTrue(right.getX() > rightBefore, "Repelido para longe do jogador");
    }

    @Test
    @DisplayName("R25 — Colapso Titânico não atinge inimigos protegidos por obstáculos")
    void collapseRespectsObstacles() {
        player.setPosition(7 * 32 - 20 - 8, 3 * 32 + 9);
        Skeleton shielded = skeleton(9 * 32 + 2, 3 * 32 + 9);
        ResonanceAbilities.Result r = abilities.castTitanicCollapse(player, room);
        assertTrue(r.hits().isEmpty());
        assertEquals(50, shielded.getHp());
    }

    @Test
    @DisplayName("R26 (parcial) — Inimigo com as resistências do chefe: imune à repulsão, lentidão limitada a 20%")
    void bossLikeResistances() {
        CombatTestSupport.ResistantEnemy boss = new CombatTestSupport.ResistantEnemy(player.getX() + 40, player.getY());
        room.addEnemy(boss);
        double x = boss.getX();
        abilities.castTitanicCollapse(player, room);
        assertTrue(boss.getHp() < boss.getMaxHp(), "Recebe dano");
        assertEquals(x, boss.getX(), 1e-9, "Não é repelido");
        AreaEffectSystem areas = new AreaEffectSystem();
        abilities.castGlacialVeil(boss.getCenterX(), boss.getCenterY(), areas);
        new StatusEffectSystem().update(room.getEnemies(), areas);
        assertEquals(0.20, boss.getSlowFactor(), 1e-9);
    }

    @Test
    @DisplayName("R27 — Nenhum inimigo recebe dano duplicado da mesma habilidade")
    void noDuplicateDamage() {
        face(player, 1, 0);
        Skeleton a = skeleton(player.getX() + 30, player.getY());
        Skeleton b = skeleton(player.getX() + 34, player.getY()); // sobrepostos
        ResonanceAbilities.Result r = abilities.castCrimsonRupture(player, room);
        Set<Enemy> distinct = new HashSet<>();
        for (ResonanceAbilities.Hit hit : r.hits()) {
            assertTrue(distinct.add(hit.enemy()), "Inimigo atingido duas vezes");
        }
        assertEquals(35, a.getHp());
        assertEquals(35, b.getHp());
    }

    @Test
    @DisplayName("Inimigos mortos não recebem dano das habilidades")
    void deadEnemiesIgnored() {
        Skeleton dead = skeleton(player.getX() + 40, player.getY());
        dead.takeDamage(999);
        ResonanceAbilities.Result r = abilities.castTitanicCollapse(player, room);
        assertTrue(r.hits().isEmpty());
        assertEquals(0, r.damage());
    }

    @Test
    @DisplayName("R22 — Véu Glacial aplica 45% de lentidão a inimigos dentro da área, sem acumular")
    void veilSlows() {
        AreaEffectSystem areas = new AreaEffectSystem();
        StatusEffectSystem status = new StatusEffectSystem();
        Skeleton inside = skeleton(300, 180);
        Skeleton outside = skeleton(600, 180);
        abilities.castGlacialVeil(inside.getCenterX(), inside.getCenterY(), areas);
        abilities.castGlacialVeil(inside.getCenterX() + 5, inside.getCenterY(), areas); // sobreposta
        status.update(room.getEnemies(), areas);
        assertEquals(0.45, inside.getSlowFactor(), 1e-9, "Duas áreas não somam");
        assertEquals(inside.getSpeed() * 0.55, inside.getEffectiveSpeed(), 1e-9);
        assertEquals(0, outside.getSlowFactor(), 1e-9);
        assertFalse(outside.isSlowed());
    }

    @Test
    @DisplayName("R23 — A lentidão some ao sair da área e quando a área expira (4 s)")
    void slowRemoved() {
        AreaEffectSystem areas = new AreaEffectSystem();
        StatusEffectSystem status = new StatusEffectSystem();
        Skeleton s = skeleton(300, 180);
        abilities.castGlacialVeil(s.getCenterX(), s.getCenterY(), areas);
        status.update(room.getEnemies(), areas);
        assertTrue(s.isSlowed());
        s.setPosition(s.getX() + 100, s.getY());
        status.update(room.getEnemies(), areas);
        assertFalse(s.isSlowed(), "Saiu da área");
        s.setPosition(s.getX() - 100, s.getY());
        areas.update(3.9);
        status.update(room.getEnemies(), areas);
        assertTrue(s.isSlowed());
        areas.update(0.2);
        status.update(room.getEnemies(), areas);
        assertTrue(areas.getAreas().isEmpty());
        assertFalse(s.isSlowed(), "Área expirou");
    }

    @Test
    @DisplayName("R35 — Efeitos temporários (visuais, partículas, áreas) são removidos ao expirar")
    void temporaryEffectsCleanup() {
        EffectSystem effects = new EffectSystem();
        ParticleSystem particles = new ParticleSystem();
        AreaEffectSystem areas = new AreaEffectSystem();
        effects.spawnShockwave(10, 10, 96);
        effects.spawnRuptureBeam(0, 0, 100, 0, 28);
        effects.spawnCracks(10, 10, 70);
        effects.spawnAfterimage("hero_ghost_down", 0, 0);
        effects.spawnPerfectFlash(0, 0);
        effects.spawnBlockFlash(0, 0);
        effects.spawn("10", 0, 0, EffectSystem.Kind.ENEMY_DAMAGE);
        effects.shake(5, 0.3);
        particles.burst(0, 0, 50, 10, 20, 0.6, 2, 0xFFFFFFFF, 0);
        areas.add(AreaEffectSystem.Kind.GLACIAL_VEIL, 0, 0, 64, 4, 0.45);
        for (int i = 0; i < 60 * 5; i++) {
            effects.update(1 / 60.0);
            particles.update(1 / 60.0);
            areas.update(1 / 60.0);
        }
        assertTrue(effects.getVisuals().isEmpty());
        assertTrue(effects.getTexts().isEmpty());
        assertEquals(0, particles.size());
        assertTrue(areas.getAreas().isEmpty());
        assertEquals(0, effects.getShakeOffsetX());
        assertEquals(0, effects.getShakeOffsetY());
    }

    @Test
    @DisplayName("Partículas respeitam o limite máximo (desempenho)")
    void particleCap() {
        ParticleSystem particles = new ParticleSystem();
        particles.burst(0, 0, ParticleSystem.MAX_PARTICLES + 300, 10, 20, 1, 2, 0xFFFFFFFF, 0);
        assertEquals(ParticleSystem.MAX_PARTICLES, particles.size());
    }
}
