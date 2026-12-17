package dungeonzero.combat;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.Projectile;
import dungeonzero.systems.CollisionSystem;
import dungeonzero.systems.LineOfSight;
import dungeonzero.utils.GameConfig;

import java.awt.geom.Rectangle2D;
import java.util.Iterator;

/**
 * Valida ataques e aplica dano:
 * <ul>
 *   <li>golpe comum do jogador (dano único por inimigo, não atravessa paredes);</li>
 *   <li>golpes anunciados dos inimigos corpo a corpo e projéteis.</li>
 * </ul>
 * Todo ataque inimigo que alcançaria o jogador passa por {@link #resolveIncoming}, na ordem:
 * esquiva → bloqueio → invulnerabilidade pós-dano → dano.
 */
public class CombatSystem {

    private final CollisionSystem collision;
    private final DodgeSystem dodge;
    private final BlockSystem block;
    private final ResonanceConfig config;
    private Attack activeAttack;

    public CombatSystem(CollisionSystem collision, DodgeSystem dodge, BlockSystem block, ResonanceConfig config) {
        this.collision = collision;
        this.dodge = dodge;
        this.block = block;
        this.config = config;
    }

    /**
     * Tenta iniciar um golpe comum (respeita intervalo, bloqueio e esquiva).
     *
     * @return verdadeiro se o golpe começou
     */
    public boolean tryPlayerAttack(Player player) {
        if (!player.beginAttack(false)) {
            return false;
        }
        activeAttack = Attack.forPlayer(player);
        return true;
    }

    /** Fração do dano de golpe comum que atravessa a guarda frontal de um inimigo. */
    public static final double ENEMY_GUARD_PASS = 0.4;

    public void update(double deltaSeconds, Player player, Room room, CombatListener listener) {
        resolvePlayerAttack(player, room, listener);
        resolveEnemyStrikes(player, room, listener);
        resolveContactAttacks(player, room, listener);
        updateProjectiles(deltaSeconds, player, room, listener);
    }

    /** Área do golpe em andamento, ou null se não houver golpe ativo. */
    public Rectangle2D.Double getActiveAttackHitbox(Player player) {
        return (activeAttack != null && player.isAttacking()) ? activeAttack.hitbox(player) : null;
    }

    /** Descarta o golpe em andamento (troca de sala ou nova partida). */
    public void reset() {
        activeAttack = null;
    }

    /**
     * Resolve um ataque inimigo que alcançaria o jogador.
     */
    public AttackOutcome resolveIncoming(IncomingAttack attack, Player player, Room room, CombatListener listener) {
        if (player.isDodgeInvulnerable()) {
            if (player.getDodgeElapsed() <= config.perfectDodgeWindow() && player.markPerfectDodge()) {
                listener.onPerfectDodge(player.isSpecialDodge(), player.getCenterX(), player.getCenterY());
            }
            return AttackOutcome.DODGED;
        }
        int raw = DamageCalculator.damage(attack.attack(), player.getDefense());
        if (block.isProtected(player, attack.sourceX(), attack.sourceY())) {
            int damage = player.takeBlockedDamage(block.reduce(raw));
            pushBack(player, attack, room);
            listener.onAttackBlocked(attack.id(), damage, player.getCenterX(), player.getCenterY());
            return AttackOutcome.BLOCKED;
        }
        if (player.isInvulnerable() || !player.isAlive()) {
            return AttackOutcome.IGNORED;
        }
        int damage = player.takeDamage(raw);
        listener.onPlayerDamaged(damage, player.getCenterX(), player.getY());
        return AttackOutcome.HIT;
    }

    /** Recuo do jogador ao bloquear, respeitando colisões. */
    private void pushBack(Player player, IncomingAttack attack, Room room) {
        double dx = player.getCenterX() - attack.sourceX();
        double dy = player.getCenterY() - attack.sourceY();
        double length = Math.hypot(dx, dy);
        if (length > 1e-6) {
            double k = GameConfig.BLOCK_PUSHBACK;
            collision.move(player, dx / length * k, dy / length * k, room);
        }
    }

    private void resolvePlayerAttack(Player player, Room room, CombatListener listener) {
        if (activeAttack == null) {
            return;
        }
        if (!player.isAttacking()) {
            activeAttack = null;
            return;
        }
        // Candidatos na área, sem parede no caminho, do mais próximo ao mais distante (limite de alvos da arma).
        java.util.List<Enemy> candidates = new java.util.ArrayList<>();
        for (Enemy enemy : room.getEnemies()) {
            if (!enemy.isAlive() || activeAttack.hasHit(enemy) || !activeAttack.touches(player, enemy.getBounds())) {
                continue;
            }
            // Não atinge através de paredes ou pilares.
            if (!LineOfSight.isClear(room, player.getCenterX(), player.getCenterY(),
                    enemy.getCenterX(), enemy.getCenterY())) {
                continue;
            }
            candidates.add(enemy);
        }
        candidates.sort(java.util.Comparator.comparingDouble(
                e -> Math.hypot(e.getCenterX() - player.getCenterX(), e.getCenterY() - player.getCenterY())));
        for (Enemy enemy : candidates) {
            if (activeAttack.getHitCount() >= activeAttack.getMaxTargets()) {
                break;
            }
            activeAttack.registerHit(enemy);
            int raw = DamageCalculator.damage(player.getAttack(), enemy.getDefense());
            boolean guarded = enemy.guardCovers(player.getCenterX(), player.getCenterY());
            if (guarded) {
                raw = Math.max(1, (int) Math.round(raw * ENEMY_GUARD_PASS));
            }
            int damage = enemy.takeDamage(raw);
            if (damage <= 0) {
                continue;
            }
            if (guarded) {
                listener.onEnemyGuarded(enemy, damage);
            }
            applyKnockback(enemy, player.getCenterX(), player.getCenterY(), activeAttack.getCategory().getKnockback(),
                    room);
            if (activeAttack.markCountedAsValid()) {
                listener.onValidPlayerAttack();
            }
            listener.onEnemyDamaged(enemy, damage);
            if (!enemy.isAlive()) {
                listener.onEnemyKilled(enemy);
            }
        }
    }

    /** Sistema de colisão usado para deslocamentos forçados (repulsão e atração). */
    public CollisionSystem getCollision() {
        return collision;
    }

    /** Empurra o inimigo para longe do ponto, respeitando colisões e imunidade a repulsão. */
    public void applyKnockback(Enemy enemy, double fromX, double fromY, double distance, Room room) {
        if (enemy.isKnockbackImmune()) {
            return;
        }
        double dx = enemy.getCenterX() - fromX;
        double dy = enemy.getCenterY() - fromY;
        double length = Math.hypot(dx, dy);
        if (length < 1e-6) {
            return;
        }
        collision.move(enemy, dx / length * distance, dy / length * distance, room);
    }

    private void resolveEnemyStrikes(Player player, Room room, CombatListener listener) {
        for (Enemy enemy : room.getEnemies()) {
            if (enemy.isRanged() || !enemy.isAlive() || !enemy.consumeStrike()) {
                continue;
            }
            if (!player.isAlive() || !dodge.wouldHit(player, enemy.getStrikeArea())) {
                listener.onEnemyAttackResolved(enemy, AttackOutcome.MISSED); // golpe no vazio
                continue;
            }
            AttackOutcome outcome = resolveIncoming(new IncomingAttack(enemy.getStrikeId(), enemy.getStrikeAttack(),
                    enemy.getCenterX(), enemy.getCenterY()), player, room, listener);
            listener.onEnemyAttackResolved(enemy, outcome);
        }
    }

    /** Investidas: o primeiro contato durante o ataque é resolvido uma única vez. */
    private void resolveContactAttacks(Player player, Room room, CombatListener listener) {
        for (Enemy enemy : room.getEnemies()) {
            if (!enemy.isAlive() || !enemy.isContactAttackActive() || enemy.isContactAttackResolved()) {
                continue;
            }
            Rectangle2D.Double reach = enemy.getBounds();
            reach.setRect(reach.x - 4, reach.y - 4, reach.width + 8, reach.height + 8);
            if (player.isAlive() && dodge.wouldHit(player, reach)) {
                enemy.markContactAttackResolved();
                AttackOutcome outcome = resolveIncoming(new IncomingAttack(enemy.getContactAttackId(),
                        enemy.getContactAttack(), enemy.getCenterX(), enemy.getCenterY()), player, room, listener);
                listener.onEnemyAttackResolved(enemy, outcome);
            }
        }
    }

    private void updateProjectiles(double deltaSeconds, Player player, Room room, CombatListener listener) {
        Iterator<Projectile> it = room.getProjectiles().iterator();
        while (it.hasNext()) {
            Projectile p = it.next();
            p.update(deltaSeconds);
            if (p.isAlive() && collision.overlapsSolid(p.getX(), p.getY(), p.getWidth(), p.getHeight(), room)) {
                p.destroy();
            }
            if (!p.isAlive() && !p.isResolved()) {
                p.markResolved();
                reportProjectile(p, AttackOutcome.MISSED, listener); // parede ou fim do alcance
            }
            if (p.isAlive() && !p.isResolved() && player.isAlive() && dodge.wouldHit(player, p.getBounds())) {
                double speed = Math.hypot(p.getVelocityX(), p.getVelocityY());
                double sourceX = p.getCenterX() - p.getVelocityX() / speed * 64;
                double sourceY = p.getCenterY() - p.getVelocityY() / speed * 64;
                AttackOutcome outcome = resolveIncoming(
                        new IncomingAttack(p.getAttackId(), p.getDamage(), sourceX, sourceY), player, room, listener);
                p.markResolved();
                reportProjectile(p, outcome, listener);
                if (outcome != AttackOutcome.DODGED) {
                    p.destroy(); // esquivado: segue voando sem gerar novos eventos
                }
            }
            if (!p.isAlive()) {
                it.remove();
            }
        }
    }

    private static void reportProjectile(Projectile p, AttackOutcome outcome, CombatListener listener) {
        if (p.getOwner() != null) {
            listener.onEnemyAttackResolved(p.getOwner(), outcome);
        }
    }
}
