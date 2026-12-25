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

    /** Habilidades de arma e virotes da besta (1.3). */
    private final WeaponAbilitySystem weaponAbilities = new WeaponAbilitySystem(this);
    private final WeaponEffectRules rules = new WeaponEffectRules();

    /** Efeitos das armas (testes e HUD). */
    WeaponEffectRules getEffectRules() {
        return rules;
    }
    /** Janelas de contra-ataque abertas por inimigo (1.3) e se o último golpe recebido foi perfeito. */
    private final java.util.Map<Enemy, Double> counterWindows = new java.util.IdentityHashMap<>();
    private boolean lastIncomingPerfect;
    private boolean lastIncomingPerfectBlock;
    /** Duração da janela de contra-ataque e bônus do golpe que a aproveita. */
    public static final double COUNTER_WINDOW = 1.2;
    public static final double COUNTER_DAMAGE = 1.5;
    public static final double COUNTER_POSTURE = 1.5;
    /** Postura (fração do máximo) que o bloqueio perfeito tira do atacante. */
    public static final double PERFECT_BLOCK_POSTURE = 0.25;
    private int counters;
    public static final double BOSS_EXECUTE = 0.5;
    /** Encantamento e sinergias da build (1.3). */
    private BuildTuning tuning = BuildTuning.NEUTRAL;
    /** Abertura da armadura média: +15% de dano por um tempo depois de quebrar uma postura. */
    private double openingTimer;
    public static final double OPENING_SECONDS = 2.0;
    public static final double OPENING_DAMAGE = 1.15;

    public void setTuning(BuildTuning tuning) {
        this.tuning = tuning == null ? BuildTuning.NEUTRAL : tuning;
    }

    public BuildTuning getTuning() {
        return tuning;
    }

    private double synergyDamage(Player player) {
        return openingTimer > 0 ? OPENING_DAMAGE : 1.0;
    }

    public boolean isOpeningActive() {
        return openingTimer > 0;
    }

    /** Abre (ou renova) a janela de contra-ataque contra o inimigo. */
    public void openCounter(Enemy enemy) {
        if (enemy != null && enemy.isAlive() && !enemy.isStructure()) {
            counterWindows.put(enemy, COUNTER_WINDOW);
        }
    }

    public boolean hasCounterWindow(Enemy enemy) {
        return counterWindows.containsKey(enemy);
    }

    public int getCounters() {
        return counters;
    }

    /** Golpe de um inimigo conhecido: resolve e aplica as consequências (contra-ataque, postura no bloqueio perfeito). */
    AttackOutcome resolveEnemyAttack(Enemy enemy, IncomingAttack attack, Player player, Room room,
                                     CombatListener listener) {
        player.setDamageSource(enemy.getDisplayName());
        AttackOutcome outcome = resolveIncoming(attack, player, room, listener);
        player.setDamageSource(null);
        afterIncoming(enemy, outcome);
        return outcome;
    }

    /** Depois de um golpe inimigo resolvido: janelas abertas por esquiva/bloqueio perfeitos e erros de inimigo pesado. */
    private void afterIncoming(Enemy enemy, AttackOutcome outcome) {
        if (enemy == null) {
            return;
        }
        if (lastIncomingPerfect) {
            openCounter(enemy);
            if (lastIncomingPerfectBlock && enemy.isAlive() && !enemy.isStructure()) {
                enemy.addPosture(enemy.getMaxPosture() * PERFECT_BLOCK_POSTURE); // o golpe bate na guarda perfeita
            }
        } else if (outcome == AttackOutcome.MISSED && enemy.getInterruptResistance() >= 2) {
            openCounter(enemy); // golpe pesado no vazio: recuperação longa
        }
        lastIncomingPerfect = false;
        lastIncomingPerfectBlock = false;
    }

    public WeaponEffectRules getWeaponEffects() {
        return rules;
    }

    public WeaponAbilitySystem getWeaponAbilities() {
        return weaponAbilities;
    }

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
        boolean ranged = player.getWeaponCategory().isRanged();
        boolean bash = ranged && weaponAbilities.isBashReady()
                && (player.getBolts() <= 0 || weaponAbilities.enemyInBashRange(player, lastRoom));
        if (ranged && !bash && player.getBolts() <= 0) {
            return false; // besta vazia com a coronhada recarregando: nada a fazer
        }
        if (!player.beginAttack(false)) {
            return false;
        }
        if (player.getWeaponCategory().isRanged()) {
            activeAttack = null; // a besta dispara um virote no lugar do golpe de perto
            pendingLunge = 0;
            criticalSwing = false;
            // 1.4 — coronhada: inimigo colado na frente, ou besta vazia, vira um golpe curto com a coronha
            if (bash) {
                pendingBash = true;
                weaponAbilities.startBashCooldown();
            } else {
                weaponAbilities.fireBolt(player, lastRoom);
            }
            return true;
        }
        activeAttack = Attack.forPlayer(player);
        pendingLunge = activeAttack.getStep().lunge();
        double chance = player.getAttributes().value(Attribute.CRIT_CHANCE);
        // Um sorteio por golpe: o golpe inteiro é crítico ou não. Sem chance, não consome o gerador.
        criticalSwing = rules.consumeGuaranteedCrit(player) || (chance > 0 && critRandom.nextDouble() < chance);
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

    /**
     * Adagas (1.4): golpe que chega por fora do cone frontal do inimigo (flanco ou costas) causa +25%. A adaga não
     * ganhou dano bruto: ganhou um motivo para andar em volta do inimigo — e a esquiva mais curta para chegar lá.
     */
    public static final double DAGGER_FLANK = 1.25;
    /** Fator de dano recebido a partir do qual o golpe conta como "resistido" (aviso visual, 1.4). */
    public static final double RESIST_CUE = 0.8;
    /** Cosseno do cone frontal do inimigo para o flanco (~70° para cada lado da frente). */
    public static final double FLANK_COS = 0.35;
    private int flankHits;

    /** O ponto (de onde vem o golpe) está fora do cone frontal do inimigo. */
    public static boolean isFlank(Enemy enemy, double fromX, double fromY) {
        double dx = fromX - enemy.getCenterX();
        double dy = fromY - enemy.getCenterY();
        double len = Math.hypot(dx, dy);
        double flen = Math.hypot(enemy.getFacingX(), enemy.getFacingY());
        if (len < 1e-6 || flen < 1e-6) {
            return false;
        }
        return (dx * enemy.getFacingX() + dy * enemy.getFacingY()) / (len * flen) < FLANK_COS;
    }

    public int getFlankHits() {
        return flankHits;
    }

    /** Fração do dano de golpe comum que atravessa a guarda frontal de um inimigo. */
    public static final double ENEMY_GUARD_PASS = 0.4;

    /** Coronhada da besta pedida neste quadro (aplicada no update, com o ouvinte). */
    private boolean pendingBash;

    /** Sala da última atualização (efeitos do circuito da Fundição sobre o dano). */
    private Room lastRoom;

    /** Avanço do corpo do golpe atual da sequência, aplicado no primeiro quadro com a sala (respeita colisões). */
    private double pendingLunge;

    public void update(double deltaSeconds, Player player, Room room, CombatListener listener) {
        lastRoom = room;
        if (pendingLunge > 0 && activeAttack != null) {
            Direction d = activeAttack.getDirection();
            collision.move(player, d.getDx() * pendingLunge, d.getDy() * pendingLunge, room);
            pendingLunge = 0;
        }
        resolvePlayerAttack(player, room, listener);
        if (pendingBash) {
            pendingBash = false;
            weaponAbilities.bash(player, room, listener);
        }
        weaponAbilities.update(deltaSeconds, player, room, listener);
        rules.update(deltaSeconds, player, listener);
        openingTimer = Math.max(0, openingTimer - deltaSeconds);
        if (!counterWindows.isEmpty()) {
            counterWindows.replaceAll((e, t) -> t - deltaSeconds);
            counterWindows.entrySet().removeIf(en -> en.getValue() <= 0 || !en.getKey().isAlive());
        }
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
        pendingLunge = 0;
        weaponAbilities.reset();
        rules.reset();
        counterWindows.clear();
        openingTimer = 0;
    }

    /**
     * Resolve um ataque inimigo que alcançaria o jogador.
     */
    public AttackOutcome resolveIncoming(IncomingAttack attack, Player player, Room room, CombatListener listener) {
        lastIncomingPerfect = false;
        lastIncomingPerfectBlock = false;
        if (player.isParrying() && weaponAbilities.tryParry(player, room, attack.sourceX(), attack.sourceY(),
                listener)) {
            listener.onAttackBlocked(attack.id(), 0, player.getCenterX(), player.getCenterY());
            return AttackOutcome.BLOCKED; // aparo perfeito: sem dano, resposta no atacante
        }
        if (player.isDodgeInvulnerable()) {
            double window = config.perfectDodgeWindow() + tuning.perfectDodgeBonus();
            if (player.getDodgeElapsed() <= window && player.markPerfectDodge()) {
                if (player.getDodgeElapsed() <= window * 0.5 && !player.isSpecialDodge()) {
                    listener.onPrecisePerfectDodge(); // ressonância perfeita: frequência estável
                }
                listener.onPerfectDodge(player.isSpecialDodge(), player.getCenterX(), player.getCenterY());
                rules.onPerfectDodge(player);
                lastIncomingPerfect = true;
            }
            return AttackOutcome.DODGED;
        }
        int raw = DamageCalculator.damage(attack.attack(), player.getDefense());
        if (block.isProtected(player, attack.sourceX(), attack.sourceY()) && player.isPerfectBlockTiming()
                && attack.guardBreak() <= 0) {
            // bloqueio perfeito: nada atravessa, o atacante perde postura e fica aberto a um contra-ataque
            pushBack(player, attack, room);
            rules.onBlock();
            lastIncomingPerfect = true;
            lastIncomingPerfectBlock = true;
            listener.onPerfectBlock(attack.id(), player.getCenterX(), player.getCenterY());
            return AttackOutcome.BLOCKED;
        }
        if (block.isProtected(player, attack.sourceX(), attack.sourceY())) {
            double factor = player.getWeapon() == null ? 1 : player.getWeapon().getWeaponCategory().getBlockFactor();
            double efficiency = player.getAttributes().value(Attribute.BLOCK_EFFICIENCY) * factor
                    + (player.getBuffs().has(dungeonzero.items.BuffType.STABILITY)
                    ? dungeonzero.items.BuffType.STABILITY_BLOCK : 0);
            int passed = block.reduce(raw, Math.min(0.9, efficiency) * (1 - attack.guardBreak()));
            passed = (int) Math.round(passed * tuning.blockLeak()); // Guarda Exata: bloqueio comum vaza mais
            int damage = player.takeBlockedDamage(passed);
            pushBack(player, attack, room);
            rules.onBlock();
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
        dungeonzero.items.ComboSystem.ComboStep step = activeAttack.getStep();
        boolean finisher = player.getComboIndex() == dungeonzero.items.ComboSystem.length(activeAttack.getCategory()) - 1
                && dungeonzero.items.ComboSystem.length(activeAttack.getCategory()) > 1;
        applyStrike(player, room, listener, activeAttack, new StrikeMods(step.damage(), step.posture(),
                step.knockback(), false, 0, true, finisher));
    }

    /**
     * Modificadores de um golpe do jogador sobre a arma: dano, postura e empurrão (×), atravessar a guarda, dano de
     * execução (fração extra contra alvos com até 30% de vida ou postura quebrada) e se conta para a Ressonância.
     */
    public record StrikeMods(double damage, double posture, double knockback, boolean ignoreGuard, double execute,
                             boolean countsForResonance, boolean finisher) {
        public static final StrikeMods BASE = new StrikeMods(1, 1, 1, false, 0, true, false);

        public StrikeMods(double damage, double posture, double knockback, boolean ignoreGuard, double execute,
                          boolean countsForResonance) {
            this(damage, posture, knockback, ignoreGuard, execute, countsForResonance, false);
        }
    }

    /**
     * Aplica um golpe do jogador (golpe comum, golpe de sequência, habilidade de arma ou virote): candidatos na área,
     * sem parede no caminho, do mais próximo ao mais distante, até o limite de alvos do golpe.
     *
     * @return inimigos atingidos agora
     */
    public java.util.List<Enemy> applyStrike(Player player, Room room, CombatListener listener, Attack attack,
                                             StrikeMods mods) {
        java.util.List<Enemy> candidates = new java.util.ArrayList<>();
        for (Enemy enemy : room.getEnemies()) {
            if (!enemy.isAlive() || attack.hasHit(enemy) || !attack.touches(player, enemy.getHurtBounds())) {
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
        return damageTargets(player, room, listener, attack, mods, candidates, player.getCenterX(),
                player.getCenterY());
    }

    /** Dano, postura, efeitos de arma e empurrão nos alvos já escolhidos (em ordem), vindos do ponto dado. */
    java.util.List<Enemy> damageTargets(Player player, Room room, CombatListener listener, Attack attack,
                                        StrikeMods mods, java.util.List<Enemy> candidates, double fromX, double fromY) {
        java.util.List<Enemy> hit = new java.util.ArrayList<>();
        int lastDamage = 0;
        for (Enemy enemy : candidates) {
            if (attack.getHitCount() >= attack.getMaxTargets()) {
                break;
            }
            if (!attack.registerHit(enemy)) {
                continue;
            }
            WeaponCategory category = attack.getCategory();
            // Armas de impacto ignoram parte da defesa (vantagem contra inimigos protegidos).
            int defense = (int) Math.round(enemy.getTotalDefense() * (1 - category.getArmorPierce()));
            int raw = DamageCalculator.damage(player.getAttack(), defense);
            if (criticalSwing) {
                raw = (int) Math.round(raw * player.getAttributes().value(Attribute.CRIT_DAMAGE));
            }
            raw = (int) Math.round(raw * player.momentumMultiplier()); // ímpeto de esquiva
            raw = Math.max(1, (int) Math.round(raw * mods.damage()));
            raw = Math.max(1, (int) Math.round(raw * rules.damageFactor(player, enemy, hit.size(), fromX, fromY)));
            boolean flank = category == WeaponCategory.DAGGER && isFlank(enemy, fromX, fromY);
            if (flank) {
                raw = Math.max(1, (int) Math.round(raw * DAGGER_FLANK)); // 1.4: a adaga vive de posição
            }
            rules.setFlankStrike(flank);
            boolean counter = !enemy.isPostureBroken() && counterWindows.remove(enemy) != null;
            if (counter) {
                raw = Math.max(1, (int) Math.round(raw * COUNTER_DAMAGE * tuning.counterDamage()));
            }
            if (mods.execute() > 0 && (enemy.isPostureBroken() || enemy.getHp() <= enemy.getMaxHp() * 0.30)) {
                // chefes: execução pela metade, para a luta não acabar num golpe só (1.3)
                raw = (int) Math.round(raw * (1 + mods.execute() * (enemy.isBoss() ? BOSS_EXECUTE : 1)));
            }
            if (enemy.isPostureBroken()) {
                raw = (int) Math.round(raw * PostureRules.get().vulnerableMultiplier());
            }
            if (weaponEffect(player) == dungeonzero.items.WeaponEffect.SHATTER
                    && (enemy.isPostureBroken() || enemy.isStunned())) {
                raw = (int) Math.round(raw * dungeonzero.items.WeaponEffect.SHATTER_MULTIPLIER);
            }
            double incoming = enemy.incomingDamageFactor(fromX, fromY);
            raw = Math.max(1, (int) Math.round(raw * incoming));
            raw = Math.max(1, (int) Math.round(raw * FoundrySystem.weaknessFor(lastRoom, enemy)));
            if (weaponEffect(player) == dungeonzero.items.WeaponEffect.CONDUCTOR && enemy.isMetallic()) {
                raw = (int) Math.round(raw * dungeonzero.items.WeaponEffect.CONDUCTOR_MULTIPLIER);
            }
            if (enemy.isMetallic() && player.getBuffs().has(dungeonzero.items.BuffType.CONDUCTION)) {
                raw = (int) Math.round(raw * dungeonzero.items.BuffType.CONDUCTION_METAL); // Poção de Condução
            }
            raw = Math.max(1, (int) Math.round(raw * tuning.strikeDamage() * synergyDamage(player)));
            boolean guarded = !mods.ignoreGuard() && enemy.guardCovers(fromX, fromY);
            if (guarded) {
                raw = Math.max(1, (int) Math.round(raw * rules.guardPass(player)));
            }
            boolean windingUp = enemy.isWindingUp();
            int damage = enemy.takeDamage(raw);
            if (damage <= 0) {
                continue;
            }
            hit.add(enemy);
            lastDamage = damage;
            if (guarded) {
                listener.onEnemyGuarded(enemy, damage);
            } else if (incoming <= RESIST_CUE) {
                listener.onStrikeResisted(enemy, incoming); // 1.4: o jogador vê que bateu na parte blindada
            }
            if (enemy.isAlive()) {
                boolean wasBroken = enemy.isPostureBroken();
                applyPressure(enemy, category, guarded, windingUp, listener,
                        (weaponEffect(player) == dungeonzero.items.WeaponEffect.SUNDER
                                ? dungeonzero.items.WeaponEffect.SUNDER_MULTIPLIER : 1) * mods.posture()
                                * rules.postureFactor(player, guarded) * (counter ? COUNTER_POSTURE : 1)
                                * tuning.strikePosture()
                                * (player.getBuffs().has(dungeonzero.items.BuffType.POSTURE)
                                ? dungeonzero.items.BuffType.POSTURE_BONUS : 1));
                if (!wasBroken && enemy.isPostureBroken()
                        && weaponEffect(player) == dungeonzero.items.WeaponEffect.AFTERSHOCK) {
                    aftershock(player, enemy, room, listener);
                }
                if (!wasBroken && enemy.isPostureBroken()) {
                    rules.onPostureBroken(player, enemy, room);
                    if (tuning.openingOnBreak()) {
                        openingTimer = OPENING_SECONDS;
                    }
                }
            }
            rules.afterHit(player, enemy, windingUp, listener);
            if (flank) {
                flankHits++;
                listener.onFlankStrike(enemy, damage);
            }
            if (counter) {
                counters++;
                listener.onCounterAttack(enemy);
            }
            if (weaponEffect(player) == dungeonzero.items.WeaponEffect.RELAY_CHARGE && enemy.isMetallic()
                    && room.getCircuit() != null) {
                for (dungeonzero.dungeon.ResonanceRelay relay : room.getCircuit().getRelays()) {
                    relay.reduceCooldown(dungeonzero.items.WeaponEffect.RELAY_CHARGE_SECONDS);
                }
            }
            boolean pinned = applyKnockback(enemy, fromX, fromY, category.getKnockback() * mods.knockback(), room);
            if (pinned && enemy.isAlive() && !enemy.isBoss()
                    && weaponEffect(player) == dungeonzero.items.WeaponEffect.PIN) {
                enemy.stun(dungeonzero.items.WeaponEffect.PIN_STUN); // contra a parede ou o pilar
            }
            if (mods.countsForResonance() && attack.markCountedAsValid()) {
                listener.onValidPlayerAttack();
            }
            listener.onEnemyDamaged(enemy, damage);
            if (criticalSwing) {
                listener.onCriticalHit(enemy, damage);
            }
            if (!enemy.isAlive()) {
                listener.onEnemyKilled(enemy);
                rules.onKill();
            }
        }
        rules.afterStrike(this, player, room, listener, hit, lastDamage, mods.finisher());
        if (mods.finisher() && !hit.isEmpty()) {
            listener.onComboFinisher();
        }
        return hit;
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
            openCounter(enemy); // interrupção: janela de contra-ataque
            listener.onEnemyInterrupted(enemy);
        }
    }

    /** Sistema de colisão usado para deslocamentos forçados (repulsão e atração). */
    public CollisionSystem getCollision() {
        return collision;
    }

    /** Empurra o inimigo para longe do ponto, respeitando colisões e imunidade a repulsão. */
    /** @return verdadeiro se o empurrão bateu em parede ou pilar */
    public boolean applyKnockback(Enemy enemy, double fromX, double fromY, double distance, Room room) {
        if (enemy.isKnockbackImmune() || distance <= 0) {
            return false;
        }
        double dx = enemy.getCenterX() - fromX;
        double dy = enemy.getCenterY() - fromY;
        double length = Math.hypot(dx, dy);
        if (length < 1e-6) {
            return false;
        }
        return collision.move(enemy, dx / length * distance, dy / length * distance, room);
    }

    private void resolveEnemyStrikes(Player player, Room room, CombatListener listener) {
        for (Enemy enemy : room.getEnemies()) {
            if (enemy.isRanged() || !enemy.isAlive() || !enemy.consumeStrike()) {
                continue;
            }
            if (!player.isAlive() || !dodge.wouldHit(player, enemy.getStrikeArea())) {
                afterIncoming(enemy, AttackOutcome.MISSED);
                listener.onEnemyAttackResolved(enemy, AttackOutcome.MISSED); // golpe no vazio
                continue;
            }
            Direction facing = player.getFacing();
            int strike = (int) Math.round(enemy.getStrikeAttack() * enemy.strikeMultiplier(player.getCenterX(),
                    player.getCenterY(), facing.getDx(), facing.getDy()));
            player.setDamageSource(enemy.getDisplayName());
            AttackOutcome outcome = resolveIncoming(new IncomingAttack(enemy.getStrikeId(), strike,
                    enemy.getCenterX(), enemy.getCenterY(), enemy.guardBreak()), player, room, listener);
            player.setDamageSource(null);
            afterIncoming(enemy, outcome);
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
                player.setDamageSource(enemy.getDisplayName());
                AttackOutcome outcome = resolveIncoming(new IncomingAttack(enemy.getContactAttackId(),
                        enemy.getContactAttack(), enemy.getCenterX(), enemy.getCenterY()), player, room, listener);
                player.setDamageSource(null);
                afterIncoming(enemy, outcome);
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
                player.setDamageSource(p.getOwner() == null ? null : p.getOwner().getDisplayName());
                AttackOutcome outcome = resolveIncoming(
                        new IncomingAttack(p.getAttackId(), p.getDamage(), sourceX, sourceY), player, room, listener);
                player.setDamageSource(null);
                afterIncoming(p.getOwner(), outcome);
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
