package dungeonzero.combat;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Direction;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.Projectile;
import dungeonzero.items.Attribute;
import dungeonzero.items.WeaponCategory;
import dungeonzero.systems.CollisionSystem;
import dungeonzero.systems.LineOfSight;
import dungeonzero.utils.GameConfig;

import java.awt.geom.Rectangle2D;
import java.util.Iterator;
import java.util.Random;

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
    /** Sorteio de críticos (gerador próprio para não mexer na sequência da geração dos andares). */
    private Random critRandom = new Random(0x0C417);
    private boolean criticalSwing;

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
        double chance = player.getAttributes().value(Attribute.CRIT_CHANCE);
        // Um sorteio por golpe: o golpe inteiro é crítico ou não. Sem chance, não consome o gerador.
        criticalSwing = chance > 0 && critRandom.nextDouble() < chance;
        return true;
    }

    /** Gerador dos críticos (a partida usa um derivado da seed). */
    public void setCritRandom(Random random) {
        this.critRandom = random;
    }

    /** O golpe em andamento é crítico. */
    public boolean isCriticalSwing() {
        return criticalSwing && activeAttack != null;
    }

    /** Fração do dano de golpe comum que atravessa a guarda frontal de um inimigo. */
    public static final double ENEMY_GUARD_PASS = 0.4;

    /** Sala da última atualização (efeitos do circuito da Fundição sobre o dano). */
    private Room lastRoom;

    public void update(double deltaSeconds, Player player, Room room, CombatListener listener) {
        lastRoom = room;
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
            double factor = player.getWeapon() == null ? 1 : player.getWeapon().getWeaponCategory().getBlockFactor();
            int damage = player.takeBlockedDamage(block.reduce(raw,
                    Math.min(0.9, player.getAttributes().value(Attribute.BLOCK_EFFICIENCY) * factor)
                            * (1 - attack.guardBreak())));
            pushBack(player, attack, room);
            if (attack.guardBreak() > 0) {
                pushBack(player, attack, room); // golpe de pistão: empurra a guarda com força
            }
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
        if (!player.isStrikeActive()) {
            return; // preparação de arma pesada: ainda não acerta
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
            WeaponCategory category = activeAttack.getCategory();
            // Armas de impacto ignoram parte da defesa (vantagem contra inimigos protegidos).
            int defense = (int) Math.round(enemy.getTotalDefense() * (1 - category.getArmorPierce()));
            int raw = DamageCalculator.damage(player.getAttack(), defense);
            if (criticalSwing) {
                raw = (int) Math.round(raw * player.getAttributes().value(Attribute.CRIT_DAMAGE));
            }
            raw = (int) Math.round(raw * player.momentumMultiplier()); // ímpeto de esquiva
            if (enemy.isPostureBroken()) {
                raw = (int) Math.round(raw * PostureRules.get().vulnerableMultiplier());
            }
            if (weaponEffect(player) == dungeonzero.items.WeaponEffect.SHATTER
                    && (enemy.isPostureBroken() || enemy.isStunned())) {
                raw = (int) Math.round(raw * dungeonzero.items.WeaponEffect.SHATTER_MULTIPLIER);
            }
            raw = Math.max(1, (int) Math.round(raw * enemy.incomingDamageFactor(player.getCenterX(),
                    player.getCenterY())));
            raw = Math.max(1, (int) Math.round(raw * FoundrySystem.weaknessFor(lastRoom, enemy)));
            if (weaponEffect(player) == dungeonzero.items.WeaponEffect.CONDUCTOR && enemy.isMetallic()) {
                raw = (int) Math.round(raw * dungeonzero.items.WeaponEffect.CONDUCTOR_MULTIPLIER);
            }
            boolean guarded = enemy.guardCovers(player.getCenterX(), player.getCenterY());
            if (guarded) {
                raw = Math.max(1, (int) Math.round(raw * ENEMY_GUARD_PASS));
            }
            boolean windingUp = enemy.isWindingUp();
            int damage = enemy.takeDamage(raw);
            if (damage <= 0) {
                continue;
            }
            if (guarded) {
                listener.onEnemyGuarded(enemy, damage);
            }
            if (enemy.isAlive()) {
                boolean wasBroken = enemy.isPostureBroken();
                applyPressure(enemy, category, guarded, windingUp, listener,
                        weaponEffect(player) == dungeonzero.items.WeaponEffect.SUNDER
                                ? dungeonzero.items.WeaponEffect.SUNDER_MULTIPLIER : 1);
                if (!wasBroken && enemy.isPostureBroken()
                        && weaponEffect(player) == dungeonzero.items.WeaponEffect.AFTERSHOCK) {
                    aftershock(player, enemy, room, listener);
                }
            }
            if (weaponEffect(player) == dungeonzero.items.WeaponEffect.RELAY_CHARGE && enemy.isMetallic()
                    && room.getCircuit() != null) {
                for (dungeonzero.dungeon.ResonanceRelay relay : room.getCircuit().getRelays()) {
                    relay.reduceCooldown(dungeonzero.items.WeaponEffect.RELAY_CHARGE_SECONDS);
                }
            }
            applyKnockback(enemy, player.getCenterX(), player.getCenterY(), activeAttack.getCategory().getKnockback(),
                    room);
            if (activeAttack.markCountedAsValid()) {
                listener.onValidPlayerAttack();
            }
            listener.onEnemyDamaged(enemy, damage);
            if (criticalSwing) {
                listener.onCriticalHit(enemy, damage);
            }
            if (!enemy.isAlive()) {
                listener.onEnemyKilled(enemy);
            }
        }
    }

    /** Malho de Prensa: impacto em volta do alvo cuja postura acabou de quebrar (não atinge o próprio alvo). */
    private int aftershocks;

    private void aftershock(Player player, Enemy target, Room room, CombatListener listener) {
        aftershocks++;
        int base = Math.max(1, (int) Math.round(player.getAttack() * dungeonzero.items.WeaponEffect.AFTERSHOCK_DAMAGE));
        for (Enemy e : room.getEnemies()) {
            if (e == target || !e.isAlive() || e.isStructure() || Math.hypot(e.getCenterX() - target.getCenterX(),
                    e.getCenterY() - target.getCenterY()) > dungeonzero.items.WeaponEffect.AFTERSHOCK_RADIUS) {
                continue;
            }
            int dealt = e.takeDamage(Math.max(1, (int) Math.round(base * e.incomingDamageFactor(target.getCenterX(),
                    target.getCenterY()))));
            if (dealt > 0) {
                listener.onEnemyDamaged(e, dealt);
                if (!e.isAlive()) {
                    listener.onEnemyKilled(e);
                }
            }
        }
    }

    public int getAftershocks() {
        return aftershocks;
    }

    /** Postura e interrupção causadas por um golpe do jogador que acertou. */
    private static dungeonzero.items.WeaponEffect weaponEffect(Player player) {
        return player.getWeapon() == null ? dungeonzero.items.WeaponEffect.NONE : player.getWeapon().getEffect();
    }

    private void applyPressure(Enemy enemy, WeaponCategory category, boolean guarded, boolean windingUp,
                               CombatListener listener, double effectMultiplier) {
        PostureRules rules = PostureRules.get();
        double pressure = category.getPostureDamage() * effectMultiplier * (criticalSwing ? rules.critMultiplier() : 1)
                * (guarded ? rules.guardMultiplier() : 1);
        if (enemy.addPosture(pressure)) {
            enemy.consumeBreakEvent();
            listener.onPostureBreak(enemy);
            return;
        }
        if (windingUp && category.getInterruptPower() > 0
                && category.getInterruptPower() >= enemy.getInterruptResistance()
                && enemy.interrupt(rules.interruptStaggerSeconds())) {
            listener.onEnemyInterrupted(enemy);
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
            Direction facing = player.getFacing();
            int strike = (int) Math.round(enemy.getStrikeAttack() * enemy.strikeMultiplier(player.getCenterX(),
                    player.getCenterY(), facing.getDx(), facing.getDy()));
            AttackOutcome outcome = resolveIncoming(new IncomingAttack(enemy.getStrikeId(), strike,
                    enemy.getCenterX(), enemy.getCenterY(), enemy.guardBreak()), player, room, listener);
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
                if (p.getOwner() != null) {
                    p.getOwner().onProjectileResolved(false);
                }
            }
            if (p.isAlive() && !p.isResolved() && player.isAlive() && dodge.wouldHit(player, p.getBounds())) {
                double speed = Math.hypot(p.getVelocityX(), p.getVelocityY());
                double sourceX = p.getCenterX() - p.getVelocityX() / speed * 64;
                double sourceY = p.getCenterY() - p.getVelocityY() / speed * 64;
                AttackOutcome outcome = resolveIncoming(
                        new IncomingAttack(p.getAttackId(), p.getDamage(), sourceX, sourceY), player, room, listener);
                p.markResolved();
                reportProjectile(p, outcome, listener);
                if (p.getOwner() != null) {
                    p.getOwner().onProjectileResolved(outcome == AttackOutcome.HIT);
                }
                if (p.isHarpoon() && outcome == AttackOutcome.HIT && p.getOwner() != null) {
                    lastPull = pullToward(player, p.getOwner(), room);
                }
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

    /** Distância máxima do puxão do arpão. */
    public static final double HARPOON_PULL = 72;
    /** Distância mínima que o puxão deixa entre o jogador e o Arpoador. */
    public static final double HARPOON_KEEP = 34;
    private double lastPull;

    /**
     * Puxa o jogador em direção ao dono do arpão em passos curtos com colisão: para na primeira parede ou obstáculo,
     * nunca deixa o jogador em posição inválida e não tira o controle por mais que o próprio deslocamento.
     *
     * @return distância efetivamente percorrida
     */
    public double pullToward(Player player, Enemy owner, Room room) {
        double dx = owner.getCenterX() - player.getCenterX();
        double dy = owner.getCenterY() - player.getCenterY();
        double dist = Math.hypot(dx, dy);
        double travel = Math.min(HARPOON_PULL, dist - HARPOON_KEEP);
        if (travel <= 0 || dist < 1) {
            return 0;
        }
        double ux = dx / dist;
        double uy = dy / dist;
        double moved = 0;
        for (int i = 0; i < 40 && moved < travel; i++) { // limite de passos: nunca prende o laço
            double step = Math.min(6, travel - moved);
            double bx = player.getX();
            double by = player.getY();
            boolean blocked = collision.move(player, ux * step, uy * step, room);
            double d = Math.hypot(player.getX() - bx, player.getY() - by);
            moved += d;
            if (blocked || d < 0.05) {
                break; // parede, obstáculo ou sem avanço (canto): o puxão termina aqui
            }
        }
        return moved;
    }

    /** Distância do último puxão de arpão (testes e telemetria). */
    public double getLastPull() {
        return lastPull;
    }
}
