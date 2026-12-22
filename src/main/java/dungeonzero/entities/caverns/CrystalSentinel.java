package dungeonzero.entities.caverns;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;

import java.util.Random;

/**
 * Crystal Sentinel — protetor cristalino. Ataques lentos (impacto em área com o escudo), alta resistência frontal
 * e vulnerável pelos lados, por trás ou durante a recuperação. Protege temporariamente os aliados próximos com
 * uma camada de cristal (recebem metade do dano) e se coloca entre o jogador e quem protege.
 */
public class CrystalSentinel extends Enemy {

    public static final int BASE_HP = 150;
    public static final int BASE_ATTACK = 16;
    /** Fração do dano recebida de frente (fora da recuperação e da quebra de postura). */
    public static final double FRONT_DAMAGE = 0.35;
    /** Ângulo (cosseno) a partir do qual um golpe conta como frontal. */
    public static final double FRONT_COS = 0.35;
    public static final double SLAM_RADIUS = 54;
    public static final double WARD_RADIUS = 150;
    public static final double WARD_SECONDS = 3.5;
    public static final double WARD_COOLDOWN = 8.0;

    private double recovering;

    public CrystalSentinel(double x, double y, Difficulty difficulty) {
        super(x, y, 26, 18, difficulty.scaleHp(BASE_HP), difficulty.scaleDamage(BASE_ATTACK), 52, 320, 2.2, 0.75, 22);
        useAnimation("sentinel");
    }

    @Override
    public void update(double deltaSeconds) {
        super.update(deltaSeconds);
        recovering = Math.max(0, recovering - deltaSeconds);
    }

    /** Janela de recuperação depois do impacto (sem resistência frontal). */
    public void startRecovery(double seconds) {
        recovering = Math.max(recovering, seconds);
    }

    public boolean isRecovering() {
        return recovering > 0;
    }

    /** O golpe vindo de (x, y) acerta a frente do escudo. */
    public boolean isFrontal(double sourceX, double sourceY) {
        double dx = sourceX - getCenterX();
        double dy = sourceY - getCenterY();
        double len = Math.hypot(dx, dy);
        if (len < 1) {
            return true;
        }
        return (dx * getFacingX() + dy * getFacingY()) / len >= FRONT_COS;
    }

    @Override
    public double incomingDamageFactor(double sourceX, double sourceY) {
        double base = super.incomingDamageFactor(sourceX, sourceY);
        if (recovering > 0 || isPostureBroken() || isStunned() || !isFrontal(sourceX, sourceY)) {
            return base;
        }
        return base * FRONT_DAMAGE;
    }

    @Override
    public boolean isKnockbackImmune() {
        return true;
    }

    @Override
    public String getName() {
        return "Crystal Sentinel";
    }

    @Override
    public String getSpriteKey() {
        return CavernSprites.key("sentinel", getAnimationTime(), 0.55);
    }

    @Override
    public int rollGold(Random random) {
        return 16 + random.nextInt(8);
    }
}
