package dungeonzero.combat;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Direction;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.Projectile;
import dungeonzero.entities.Skeleton;
import dungeonzero.systems.CollisionSystem;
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

/**
 * Esquiva e bloqueio, integrados à resolução de ataques do CombatSystem.
 */
class DodgeBlockTest {

    private final CollisionSystem collision = new CollisionSystem();
    private DodgeSystem dodge;
    private BlockSystem block;
    private CombatSystem combat;
    private Room room;
    private Player player;
    private CombatTestSupport.Recorder events;

    @BeforeEach
    void setUp() {
        setUpWith(ResonanceConfig.DEFAULT);
    }

    private void setUpWith(ResonanceConfig config) {
        dodge = new DodgeSystem(collision);
        block = new BlockSystem();
        combat = new CombatSystem(collision, dodge, block, config);
        room = CombatTestSupport.arena();
        player = new Player(300, 180);
        events = new CombatTestSupport.Recorder();
    }

    private void tick(int frames) {
        for (int i = 0; i < frames; i++) {
            dodge.move(player, DT, room);
            player.update(DT);
            for (Enemy e : room.getEnemies()) {
                e.update(DT);
            }
            combat.update(DT, player, room, events);
        }
    }

    private Skeleton skeletonAt(int side) {
        double x = side > 0 ? player.getX() + player.getWidth() + 4 : player.getX() - 18 - 4;
        Skeleton s = new Skeleton(x, player.getY(), Difficulty.NORMAL);
        room.addEnemy(s);
        return s;
    }

    /** Começa a preparação do golpe e avança até faltar {@code secondsBefore} para ele sair. */
    private void windUpUntil(Enemy enemy, double secondsBefore) {
        assertTrue(enemy.beginWindup());
        int frames = (int) Math.round((0.35 - secondsBefore) / DT);
        tick(frames);
    }

    @Test
    @DisplayName("R05 — Esquivar no instante do golpe gera esquiva perfeita e evita o dano")
    void perfectDodgeOnStrike() {
        Skeleton s = skeletonAt(1);
        windUpUntil(s, 0.05);
        assertTrue(dodge.tryStart(player, -1, 0, false));
        tick(20);
        assertEquals(1, events.perfectDodges);
        assertTrue(events.playerDamage.isEmpty());
        assertEquals(100, player.getHp());
    }

    @Test
    @DisplayName("R06 — Esquiva sem ameaça não gera esquiva perfeita")
    void dodgeWithoutThreat() {
        assertTrue(dodge.tryStart(player, 1, 0, false));
        tick(30);
        assertEquals(0, events.perfectDodges);
    }

    @Test
    @DisplayName("Esquiva cedo demais (fora da invulnerabilidade) não evita o golpe")
    void earlyDodgeFails() {
        Skeleton s = skeletonAt(1);
        assertTrue(s.beginWindup());
        assertTrue(dodge.tryStart(player, 0, -1, false));
        // Volta para o alcance logo depois da esquiva: o golpe sai sem invulnerabilidade.
        tick(14);
        player.setPosition(s.getX() - player.getWidth() - 4, s.getY());
        tick(20);
        assertEquals(0, events.perfectDodges);
        assertEquals(List.of(9), events.playerDamage); // 10 × 20/22
    }

    @Test
    @DisplayName("Janela de esquiva perfeita é configurável (janela menor que a invulnerabilidade)")
    void configurablePerfectWindow() {
        setUpWith(ResonanceConfig.DEFAULT.withPerfectDodgeWindow(0.02));
        Skeleton s = skeletonAt(1);
        windUpUntil(s, 0.10);
        dodge.tryStart(player, 0, -1, false);
        tick(20);
        assertEquals(0, events.perfectDodges, "Evitado, mas fora da janela de 20 ms");
        assertTrue(events.playerDamage.isEmpty(), "Ainda invulnerável: sem dano");
    }

    @Test
    @DisplayName("R36 — Um mesmo projétil não gera várias esquivas perfeitas")
    void projectileSinglePerfectDodge() {
        Projectile arrow = new Projectile(player.getCenterX() + 30, player.getCenterY(),
                player.getCenterX(), player.getCenterY(), 240, 8, Enemy.nextAttackId());
        room.getProjectiles().add(arrow);
        tick(4);
        assertTrue(dodge.tryStart(player, 0, -1, false));
        tick(40);
        assertEquals(1, events.perfectDodges);
        assertTrue(events.playerDamage.isEmpty());
        assertTrue(arrow.isResolved());
    }

    @Test
    @DisplayName("Só uma esquiva perfeita por esquiva, mesmo evitando vários ataques")
    void onePerfectPerDodge() {
        Skeleton a = skeletonAt(1);
        Skeleton b = skeletonAt(-1);
        assertTrue(a.beginWindup());
        assertTrue(b.beginWindup());
        tick((int) Math.round(0.30 / DT));
        dodge.tryStart(player, 0, -1, false);
        tick(20);
        assertEquals(1, events.perfectDodges);
    }

    @Test
    @DisplayName("R34 — Esquiva não atravessa paredes nem obstáculos")
    void dodgeRespectsWalls() {
        player.setPosition(32 + 10, 180);
        dodge.tryStart(player, -1, 0, false);
        tick(20);
        assertEquals(32, player.getX(), 1e-9);
        // Pilar em (8,3): esquiva em direção a ele, vindo da esquerda.
        player.setPosition(7 * 32 - player.getWidth() - 40, 3 * 32 + 9);
        tick((int) Math.ceil(GameConfig.DODGE_COOLDOWN / DT) + 1);
        dodge.tryStart(player, 1, 0, false);
        tick(20);
        assertEquals(8 * 32 - player.getWidth(), player.getX(), 1e-9);
    }

    @Test
    @DisplayName("Esquiva percorre ~2,5x a velocidade normal durante 220 ms")
    void dodgeDistance() {
        double start = player.getX();
        dodge.tryStart(player, 1, 0, false);
        tick(20);
        double expected = GameConfig.PLAYER_SPEED * GameConfig.DODGE_SPEED_MULTIPLIER * GameConfig.DODGE_DURATION;
        assertEquals(expected, player.getX() - start, 4.0);
    }

    @Test
    @DisplayName("R33 — Recargas impedem uso abusivo de esquiva e ataque")
    void cooldownsPreventAbuse() {
        assertTrue(dodge.tryStart(player, 1, 0, false));
        tick(20);
        assertFalse(dodge.tryStart(player, 1, 0, false), "Esquiva em recarga");
        tick((int) Math.ceil((GameConfig.DODGE_COOLDOWN - 20 * DT) / DT) + 1);
        assertTrue(dodge.tryStart(player, 1, 0, false));
        tick(20);
        assertTrue(combat.tryPlayerAttack(player));
        assertFalse(combat.tryPlayerAttack(player), "Ataque em recarga");
    }

    @Test
    @DisplayName("Bloqueio frontal reduz o dano em 70% e não dá invulnerabilidade")
    void frontalBlockReducesDamage() {
        face(player, 1, 0);
        block.update(player, true);
        Skeleton s = skeletonAt(1);
        windUpUntil(s, 0);
        tick(2);
        assertEquals(List.of(3), events.blockedDamage); // 9 × 0,3 = 2,7 → 3
        assertEquals(97, player.getHp());
        assertFalse(player.isInvulnerable());
    }

    @Test
    @DisplayName("X12 — Eficiência de bloqueio vem do atributo do jogador (evolução aumenta, com limite)")
    void blockEfficiencyAttribute() {
        player.getAttributes().addLevelBonus(dungeonzero.items.Attribute.BLOCK_EFFICIENCY, 0.15, 0);
        face(player, 1, 0);
        block.update(player, true);
        Skeleton s = skeletonAt(1);
        windUpUntil(s, 0);
        tick(2);
        assertEquals(List.of(1), events.blockedDamage); // 9 × (1 − 0,85) = 1,35 → 1 (limite 85%)
    }

    @Test
    @DisplayName("R09 — Ataques pelas costas não são bloqueados")
    void attackFromBehindNotBlocked() {
        face(player, 1, 0);
        block.update(player, true);
        Skeleton behind = skeletonAt(-1);
        windUpUntil(behind, 0);
        tick(2);
        assertTrue(events.blockedIds.isEmpty());
        assertEquals(List.of(9), events.playerDamage); // 10 × 20/22
    }

    @Test
    @DisplayName("Arco de 120°: 59° protege, 61° não")
    void blockArcLimits() {
        face(player, 1, 0);
        block.update(player, true);
        double r = 100;
        assertTrue(block.isProtected(player, player.getCenterX() + r * Math.cos(Math.toRadians(59)),
                player.getCenterY() + r * Math.sin(Math.toRadians(59))));
        assertFalse(block.isProtected(player, player.getCenterX() + r * Math.cos(Math.toRadians(61)),
                player.getCenterY() + r * Math.sin(Math.toRadians(61))));
    }

    @Test
    @DisplayName("Projétil frontal é bloqueado e destruído")
    void blockProjectile() {
        face(player, 1, 0);
        block.update(player, true);
        room.getProjectiles().add(new Projectile(player.getCenterX() + 80, player.getCenterY(),
                player.getCenterX(), player.getCenterY(), 240, 8, Enemy.nextAttackId()));
        tick(30);
        assertEquals(1, events.blockedIds.size());
        assertTrue(room.getProjectiles().isEmpty());
    }

    @Test
    @DisplayName("Bloqueando: direção travada, 40% mais lento, sem atacar e sem esquivar")
    void blockingRestrictions() {
        face(player, 1, 0);
        block.update(player, true);
        assertTrue(player.isBlocking());
        player.setMoveInput(-1, 0);
        assertEquals(Direction.RIGHT, player.getBlockDirection());
        assertEquals(Direction.RIGHT, player.getFacing(), "Direção não muda durante o bloqueio");
        assertEquals(GameConfig.PLAYER_SPEED * 0.6, Math.abs(player.getVelocityX()), 1e-9);
        assertFalse(combat.tryPlayerAttack(player));
        assertFalse(dodge.tryStart(player, 1, 0, false));
        block.update(player, false);
        assertFalse(player.isBlocking());
        assertTrue(combat.tryPlayerAttack(player), "Após cancelar o bloqueio, volta a atacar");
    }

    @Test
    @DisplayName("Não é possível começar a bloquear durante a esquiva")
    void noBlockWhileDodging() {
        dodge.tryStart(player, 1, 0, false);
        block.update(player, true);
        assertFalse(player.isBlocking());
    }
}
