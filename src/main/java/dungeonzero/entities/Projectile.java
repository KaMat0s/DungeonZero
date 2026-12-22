package dungeonzero.entities;

/**
 * Projétil disparado por inimigos (flecha). Move-se em linha reta até atingir parede, jogador
 * ou esgotar o tempo de vida.
 */
public class Projectile extends Entity {

    public static final int SIZE = 8;
    private static final double LIFETIME_SECONDS = 3.0;

    private final double velocityX;
    private final double velocityY;
    private final int damage;
    private final long attackId;
    private final Enemy owner;
    private double age;
    private boolean alive = true;
    private boolean resolved;
    private boolean crystal;
    private boolean harpoon;
    private boolean chain;

    /**
     * @param centerX centro inicial
     * @param centerY centro inicial
     * @param targetX ponto mirado
     * @param targetY ponto mirado
     * @param attackId identificador único do ataque (ver {@link Enemy#nextAttackId()})
     */
    public Projectile(double centerX, double centerY, double targetX, double targetY, double speed, int damage,
                      long attackId) {
        this(centerX, centerY, targetX, targetY, speed, damage, attackId, null);
    }

    /**
     * @param owner inimigo que disparou (recebe o resultado do disparo para aprender); pode ser null
     */
    public Projectile(double centerX, double centerY, double targetX, double targetY, double speed, int damage,
                      long attackId, Enemy owner) {
        super(centerX - SIZE / 2.0, centerY - SIZE / 2.0, SIZE, SIZE);
        double dx = targetX - centerX;
        double dy = targetY - centerY;
        double length = Math.hypot(dx, dy);
        if (length == 0) {
            dx = 1;
            dy = 0;
            length = 1;
        }
        this.velocityX = dx / length * speed;
        this.velocityY = dy / length * speed;
        this.damage = damage;
        this.attackId = attackId;
        this.owner = owner;
    }

    /** Inimigo que disparou, ou null. */
    public Enemy getOwner() {
        return owner;
    }

    @Override
    public void update(double deltaSeconds) {
        x += velocityX * deltaSeconds;
        y += velocityY * deltaSeconds;
        age += deltaSeconds;
        if (age >= LIFETIME_SECONDS) {
            alive = false;
        }
    }

    public void destroy() {
        alive = false;
    }

    public boolean isAlive() {
        return alive;
    }

    public int getDamage() {
        return damage;
    }

    public long getAttackId() {
        return attackId;
    }

    /**
     * Marca o projétil como já resolvido contra o jogador (ex.: esquivado). Ele segue voando, mas não
     * atinge mais o jogador nem gera novos eventos.
     */
    public void markResolved() {
        resolved = true;
    }

    public boolean isResolved() {
        return resolved;
    }

    public double getAngle() {
        return Math.atan2(velocityY, velocityX);
    }

    public double getVelocityX() {
        return velocityX;
    }

    public double getVelocityY() {
        return velocityY;
    }

    /** Estilhaço de cristal (elite Corrompido e inimigos das Cavernas): muda só o visual. */
    public Projectile markCrystal() {
        crystal = true;
        return this;
    }

    public boolean isCrystal() {
        return crystal;
    }

    /** Arpão do Arpoador de Cobre: preso por corrente ao dono; ao acertar, puxa o jogador (sem atravessar paredes). */
    public Projectile markHarpoon() {
        harpoon = true;
        return this;
    }

    public boolean isHarpoon() {
        return harpoon;
    }

    /** Elo de corrente do Tecelão de Correntes (só aparência). */
    public Projectile markChain() {
        chain = true;
        return this;
    }

    public boolean isChain() {
        return chain;
    }
}
