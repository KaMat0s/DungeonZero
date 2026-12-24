package dungeonzero.entities;

import java.util.Random;

/**
 * Goblin Archer: mantém distância e dispara flechas após uma breve mira (aviso visual).
 * Base: 35 HP, ataque 8.
 */
public class GoblinArcher extends Enemy {

    public static final int BASE_HP = 35;
    public static final int BASE_ATTACK = 8;
    public static final double MIN_DISTANCE = 150;
    public static final double MAX_DISTANCE = 240;
    public static final double AIM_SECONDS = 0.45;
    public static final double ARROW_SPEED = 240;
    private static final double FRAME_DURATION = 0.25;

    private double aimTimer;
    private boolean shotReady;

    public GoblinArcher(double x, double y, Difficulty difficulty) {
        super(x, y, 18, 14, difficulty.scaleHp(BASE_HP), difficulty.scaleDamage(BASE_ATTACK),
                85, 340, 1.8, 0, 0);
        useAnimation("crypt_goblin"); // 1.4: folha por estado (as Cavernas trocam pela própria)
    }

    /** Variantes (Cavernas) com tamanho e atributos próprios e o mesmo comportamento. */
    protected GoblinArcher(double x, double y, int width, int height, int maxHp, int attack, double speed,
                    double detectionRange, double attackInterval, double windupSeconds, double strikeReach) {
        super(x, y, width, height, maxHp, attack, speed, detectionRange, attackInterval, windupSeconds, strikeReach);
    }

    @Override
    public void update(double deltaSeconds) {
        super.update(deltaSeconds);
        if (aimTimer > 0) {
            aimTimer -= deltaSeconds;
            if (aimTimer <= 0) {
                aimTimer = 0;
                shotReady = true;
            }
        }
    }

    @Override
    public boolean isRanged() {
        return true;
    }

    /** Velocidade do projétil disparado. */
    public double getProjectileSpeed() {
        return ARROW_SPEED;
    }

    /** Dispara estilhaços de cristal (visual) em vez de flechas. */
    public boolean firesCrystal() {
        return false;
    }

    /** Troca de posição logo depois de cada disparo (Corrupted Goblin, Void Caster). */
    /** Dispara um arpão preso por corrente (Arpoador de Cobre). */
    public boolean firesHarpoon() {
        return false;
    }

    /** Dispara elos de corrente (Tecelão de Correntes; só aparência). */
    public boolean firesChain() {
        return false;
    }

    public boolean repositionsAfterShot() {
        return false;
    }

    /** Distância mínima e máxima que tenta manter do jogador. */
    public double getMinDistance() {
        return MIN_DISTANCE;
    }

    public double getMaxDistance() {
        return MAX_DISTANCE;
    }

    /** Começa a mirar com a duração padrão, se o intervalo entre disparos permitir. */
    public boolean beginAim() {
        return beginAim(AIM_SECONDS);
    }

    /** Começa a mirar com duração variável (nunca abaixo do mínimo de reação). */
    public boolean beginAim(double seconds) {
        if (!canAttack() || isAiming() || shotReady) {
            return false;
        }
        aimTimer = Math.max(MIN_WINDUP_SECONDS, seconds);
        resetAttackCooldown();
        return true;
    }

    public boolean isAiming() {
        return aimTimer > 0;
    }

    /** Retorna verdadeiro uma única vez quando a mira termina e a flecha deve ser disparada. */
    public boolean consumeShot() {
        if (!shotReady) {
            return false;
        }
        shotReady = false;
        return true;
    }

    @Override
    public boolean canAttack() {
        return super.canAttack() && !isAiming() && !shotReady;
    }

    /** Cancela a mira (ex.: perdeu a linha de visão). */
    public void cancelAim() {
        aimTimer = 0;
        shotReady = false;
    }

    @Override
    public String getName() {
        return "Goblin Archer";
    }

    @Override
    public String getSpriteKey() {
        if (isAiming() || shotReady) {
            return "goblin_aim";
        }
        return "goblin_" + ((int) (getAnimationTime() / FRAME_DURATION) % 2);
    }

    @Override
    public int rollGold(Random random) {
        return 3 + random.nextInt(4);
    }
}
