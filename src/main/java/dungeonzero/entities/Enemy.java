package dungeonzero.entities;

import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Atributos e estado físico/de combate comuns dos inimigos. As decisões ficam no pacote ai;
 * aqui ficam apenas as capacidades e seus temporizadores (preparação, guarda, atordoamento, lentidão).
 * <p>
 * Todo golpe é anunciado: preparação visível ({@link #isWindingUp()}) com duração mínima de
 * {@link #MIN_WINDUP_SECONDS}, seguida do golpe com identificador único. Variações:
 * <ul>
 *   <li>{@link StrikeKind#NORMAL}: área ao redor da caixa de colisão;</li>
 *   <li>{@link StrikeKind#HEAVY}: preparação longa, alcance e dano maiores (indicador "!!");</li>
 *   <li>{@link StrikeKind#FEINT}: preparação curta que não golpeia (finta);</li>
 *   <li>{@link StrikeKind#SLAM}: área circular ao redor do inimigo (chefe).</li>
 * </ul>
 */
public abstract class Enemy extends Entity {

    /** Menor preparação permitida para qualquer golpe (justiça: sempre há tempo de reação). */
    public static final double MIN_WINDUP_SECONDS = 0.30;
    public static final double HEAVY_DAMAGE_MULTIPLIER = 1.5;
    private static final double HURT_FLASH_SECONDS = 0.15;
    private static final AtomicLong NEXT_ATTACK_ID = new AtomicLong(1);

    /** Tipos de golpe anunciado. */
    public enum StrikeKind { NORMAL, HEAVY, FEINT, SLAM }

    private final int maxHp;
    private int hp;
    private final int attack;
    private final double speed;
    private final double detectionRange;
    private final double attackInterval;
    private final double windupSeconds;
    private final double strikeReach;

    private double attackCooldown;
    private double hurtTimer;
    private double animationTime;
    private boolean aggro;
    private boolean facingLeft;
    private double facingX = 1;
    private double facingY;

    private double windupTimer;
    private double windupTotal;
    private StrikeKind windupKind = StrikeKind.NORMAL;
    private boolean strikeReady;
    private boolean feintCompleted;
    private StrikeKind strikeKind = StrikeKind.NORMAL;
    private long strikeId;
    private double slamRadius;

    private double guardTimer;
    private double guardCooldown;
    private double guardDirX = 1;
    private double guardDirY;

    private double stunTimer;
    private double slowFactor;

    private boolean contactAttackActive;
    private boolean contactAttackResolved;
    private long contactAttackId;
    private double contactMultiplier = 1;

    protected Enemy(double x, double y, int width, int height, int maxHp, int attack,
                    double speed, double detectionRange, double attackInterval,
                    double windupSeconds, double strikeReach) {
        super(x, y, width, height);
        if (maxHp <= 0 || attack <= 0) {
            throw new IllegalArgumentException("Inimigo com atributos inválidos");
        }
        this.maxHp = maxHp;
        this.hp = maxHp;
        this.attack = attack;
        this.speed = speed;
        this.detectionRange = detectionRange;
        this.attackInterval = attackInterval;
        this.windupSeconds = windupSeconds;
        this.strikeReach = strikeReach;
    }

    /** Gera um identificador único para um ataque inimigo (golpe ou projétil). */
    public static long nextAttackId() {
        return NEXT_ATTACK_ID.getAndIncrement();
    }

    /** Nome exibido. */
    public abstract String getName();

    /** Chave do sprite (sem sufixos de direção/flash) para o quadro atual. */
    public abstract String getSpriteKey();

    /** Ouro deixado ao morrer. */
    public abstract int rollGold(Random random);

    /** Inimigos à distância mantêm distância e disparam projéteis em vez de golpear. */
    public boolean isRanged() {
        return false;
    }

    /** Pode assumir postura de guarda (defesa frontal limitada). */
    public boolean canGuardAbility() {
        return false;
    }

    /** Defesa contra golpes do jogador. */
    public int getDefense() {
        return 0;
    }

    /** Lentidão máxima que o inimigo aceita (1 = sem resistência). O chefe sobrescreve. */
    public double getMaxSlow() {
        return 1.0;
    }

    /** Imune a efeitos de repulsão (empurrão). O chefe sobrescreve. */
    public boolean isKnockbackImmune() {
        return false;
    }

    @Override
    public void update(double deltaSeconds) {
        animationTime += deltaSeconds;
        attackCooldown = Math.max(0, attackCooldown - deltaSeconds);
        hurtTimer = Math.max(0, hurtTimer - deltaSeconds);
        guardCooldown = Math.max(0, guardCooldown - deltaSeconds);
        stunTimer = Math.max(0, stunTimer - deltaSeconds);
        if (guardTimer > 0) {
            guardTimer = Math.max(0, guardTimer - deltaSeconds);
        }
        if (windupTimer > 0) {
            windupTimer -= deltaSeconds;
            if (windupTimer <= 0) {
                windupTimer = 0;
                if (windupKind == StrikeKind.FEINT) {
                    feintCompleted = true;
                } else {
                    strikeReady = true;
                    strikeKind = windupKind;
                    strikeId = nextAttackId();
                }
            }
        }
    }

    /**
     * Aplica dano já calculado. Atacar um inimigo o coloca em perseguição. Inimigos mortos não recebem dano.
     *
     * @return dano efetivamente aplicado
     */
    public int takeDamage(int amount) {
        if (amount <= 0 || !isAlive()) {
            return 0;
        }
        int applied = Math.min(amount, hp);
        hp -= applied;
        hurtTimer = HURT_FLASH_SECONDS;
        aggro = true;
        if (hp == 0) {
            windupTimer = 0;
            strikeReady = false;
            guardTimer = 0;
            contactAttackActive = false;
        }
        return applied;
    }

    public boolean isAlive() {
        return hp > 0;
    }

    /** Pode iniciar um ataque: vivo, fora da recarga, sem preparar, sem guarda e sem atordoamento. */
    public boolean canAttack() {
        return isAlive() && attackCooldown <= 0 && !isWindingUp() && !strikeReady && !isGuarding() && !isStunned();
    }

    public void resetAttackCooldown() {
        attackCooldown = attackInterval;
    }

    /** Define a recarga do próximo ataque (variação de ritmo). */
    public void setAttackCooldown(double seconds) {
        attackCooldown = Math.max(0, seconds);
    }

    public double getAttackCooldown() {
        return attackCooldown;
    }

    public double getAttackInterval() {
        return attackInterval;
    }

    // ---------- Golpe anunciado ----------

    /** Golpe normal com a preparação padrão. */
    public boolean beginWindup() {
        return beginWindup(StrikeKind.NORMAL, windupSeconds);
    }

    /**
     * Começa a preparar um golpe. A preparação nunca é menor que {@link #MIN_WINDUP_SECONDS}
     * (exceto a finta, que não golpeia).
     */
    public boolean beginWindup(StrikeKind kind, double seconds) {
        if (!canAttack()) {
            return false;
        }
        double duration = kind == StrikeKind.FEINT ? Math.max(0.2, seconds) : Math.max(MIN_WINDUP_SECONDS, seconds);
        windupKind = kind;
        windupTimer = duration;
        windupTotal = duration;
        feintCompleted = false;
        resetAttackCooldown();
        if (kind == StrikeKind.FEINT) {
            attackCooldown = Math.min(attackCooldown, duration + 0.1);
        }
        return true;
    }

    public boolean isWindingUp() {
        return windupTimer > 0;
    }

    public StrikeKind getWindupKind() {
        return windupKind;
    }

    /** Progresso da preparação (0 a 1). */
    public double getWindupProgress() {
        return windupTotal <= 0 ? 0 : 1 - windupTimer / windupTotal;
    }

    public double getDefaultWindup() {
        return windupSeconds;
    }

    /** Retorna verdadeiro uma única vez quando a preparação termina e o golpe deve ser resolvido. */
    public boolean consumeStrike() {
        if (!strikeReady) {
            return false;
        }
        strikeReady = false;
        return true;
    }

    /** Retorna verdadeiro uma única vez quando uma finta termina. */
    public boolean consumeFeint() {
        if (!feintCompleted) {
            return false;
        }
        feintCompleted = false;
        return true;
    }

    public StrikeKind getStrikeKind() {
        return strikeKind;
    }

    public long getStrikeId() {
        return strikeId;
    }

    /** Ataque do golpe liberado (golpe pesado e investida causam mais dano, de forma explícita e sinalizada). */
    public int getStrikeAttack() {
        double multiplier = strikeKind == StrikeKind.HEAVY ? HEAVY_DAMAGE_MULTIPLIER
                : strikeKind == StrikeKind.SLAM ? 1.3 : 1.0;
        return (int) Math.round(attack * multiplier);
    }

    /** Define o raio do golpe circular (SLAM). */
    public void setSlamRadius(double radius) {
        this.slamRadius = radius;
    }

    public double getSlamRadius() {
        return slamRadius;
    }

    /** Área do golpe atual (ou do que está sendo preparado). */
    public Shape getStrikeArea() {
        StrikeKind kind = isWindingUp() ? windupKind : strikeKind;
        if (kind == StrikeKind.SLAM) {
            return new Ellipse2D.Double(getCenterX() - slamRadius, getCenterY() - slamRadius,
                    slamRadius * 2, slamRadius * 2);
        }
        double reach = kind == StrikeKind.HEAVY ? strikeReach * 1.6 : strikeReach;
        return new Rectangle2D.Double(x - reach, y - reach, width + reach * 2, height + reach * 2);
    }

    public double getStrikeReach() {
        return strikeReach;
    }

    // ---------- Guarda ----------

    /**
     * Entra em guarda voltada para o ponto indicado. Duração e recarga limitadas; protege só a frente.
     *
     * @return verdadeiro se a guarda começou
     */
    public boolean startGuard(double towardX, double towardY, double duration, double cooldown) {
        if (!canGuardAbility() || !isAlive() || isGuarding() || guardCooldown > 0 || isWindingUp() || isStunned()) {
            return false;
        }
        double dx = towardX - getCenterX();
        double dy = towardY - getCenterY();
        double length = Math.hypot(dx, dy);
        guardDirX = length < 1e-6 ? (facingLeft ? -1 : 1) : dx / length;
        guardDirY = length < 1e-6 ? 0 : dy / length;
        guardTimer = duration;
        guardCooldown = duration + cooldown;
        return true;
    }

    /** Preparação concluída: o golpe será resolvido pelo sistema de combate neste quadro. */
    public boolean isStrikeReady() {
        return strikeReady;
    }

    public boolean isGuarding() {
        return guardTimer > 0;
    }

    public double getGuardCooldown() {
        return guardCooldown;
    }

    /** Verdadeiro se um golpe vindo do ponto indicado está dentro do arco frontal de 120° da guarda. */
    public boolean guardCovers(double fromX, double fromY) {
        if (!isGuarding()) {
            return false;
        }
        double dx = fromX - getCenterX();
        double dy = fromY - getCenterY();
        double length = Math.hypot(dx, dy);
        if (length < 1e-6) {
            return false;
        }
        return (dx * guardDirX + dy * guardDirY) / length >= Math.cos(Math.toRadians(60)) - 1e-9;
    }

    public double getGuardDirX() {
        return guardDirX;
    }

    public double getGuardDirY() {
        return guardDirY;
    }

    // ---------- Atordoamento ----------

    /** Atordoa por um curto período: interrompe preparação, guarda e ataques em andamento. */
    public void stun(double seconds) {
        if (!isAlive()) {
            return;
        }
        stunTimer = Math.max(stunTimer, seconds);
        windupTimer = 0;
        strikeReady = false;
        guardTimer = 0;
        contactAttackActive = false;
    }

    public boolean isStunned() {
        return stunTimer > 0;
    }

    // ---------- Ataque por contato (investida) ----------

    /** Ativa um ataque por contato que acerta no máximo uma vez (ex.: investida do chefe). */
    public void startContactAttack(double damageMultiplier) {
        contactAttackActive = true;
        contactAttackResolved = false;
        contactAttackId = nextAttackId();
        contactMultiplier = damageMultiplier;
    }

    public void endContactAttack() {
        contactAttackActive = false;
    }

    public boolean isContactAttackActive() {
        return contactAttackActive;
    }

    public boolean isContactAttackResolved() {
        return contactAttackResolved;
    }

    public void markContactAttackResolved() {
        contactAttackResolved = true;
    }

    public long getContactAttackId() {
        return contactAttackId;
    }

    public int getContactAttack() {
        return (int) Math.round(attack * contactMultiplier);
    }

    // ---------- Lentidão ----------

    /** Define a lentidão atual (0 a 1), limitada pela resistência do inimigo. Não acumula: substitui. */
    public void setSlowFactor(double slow) {
        this.slowFactor = Math.max(0, Math.min(slow, getMaxSlow()));
    }

    public double getSlowFactor() {
        return slowFactor;
    }

    public boolean isSlowed() {
        return slowFactor > 0;
    }

    /** Velocidade considerando a lentidão atual. */
    public double getEffectiveSpeed() {
        return speed * (1 - slowFactor);
    }

    // ---------- Orientação ----------

    /** Vira o inimigo para o ponto indicado (usado na percepção e na guarda). */
    public void faceToward(double px, double py) {
        double dx = px - getCenterX();
        double dy = py - getCenterY();
        double length = Math.hypot(dx, dy);
        if (length > 1e-6) {
            facingX = dx / length;
            facingY = dy / length;
            facingLeft = dx < 0;
        }
    }

    public double getFacingX() {
        return facingX;
    }

    public double getFacingY() {
        return facingY;
    }

    // ---------- Consultas ----------

    public boolean isHurtFlashing() {
        return hurtTimer > 0;
    }

    protected double getAnimationTime() {
        return animationTime;
    }

    public int getHp() {
        return hp;
    }

    public int getMaxHp() {
        return maxHp;
    }

    public double getHpRatio() {
        return hp / (double) maxHp;
    }

    public int getAttack() {
        return attack;
    }

    public double getSpeed() {
        return speed;
    }

    public double getDetectionRange() {
        return detectionRange;
    }

    public boolean isAggro() {
        return aggro;
    }

    public void setAggro(boolean aggro) {
        this.aggro = aggro;
    }

    public boolean isFacingLeft() {
        return facingLeft;
    }

    public void setFacingLeft(boolean facingLeft) {
        this.facingLeft = facingLeft;
        this.facingX = facingLeft ? -1 : 1;
        this.facingY = 0;
    }
}
