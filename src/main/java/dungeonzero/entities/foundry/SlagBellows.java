package dungeonzero.entities.foundry;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;

import java.util.Random;

/**
 * Fole de Escória — controle territorial. Lento; abre e expande o fole (preparação visível) e expele escória num cone
 * à frente: o cone aparece no chão durante toda a preparação, com a direção travada no início. Deixa pequenas áreas
 * de calor que somem depois de {@link #HEAT_SECONDS} s. A frente é blindada; os lados e as costas são vulneráveis.
 */
public class SlagBellows extends Enemy {

    public static final int BASE_HP = 95;
    public static final int BASE_ATTACK = 13;
    public static final double CONE_REACH = 120;
    public static final double CONE_WINDUP = 0.95;
    public static final double HEAT_SECONDS = 3.5;
    public static final double FRONT_DAMAGE = 0.7;
    public static final double SIDE_DAMAGE = 1.35;
    public static final double FRONT_COS = 0.45;

    private double coneDirX = 1;
    private double coneDirY;
    private boolean venting;

    public SlagBellows(double x, double y, Difficulty difficulty) {
        super(x, y, 26, 16, difficulty.scaleHp(BASE_HP), difficulty.scaleDamage(BASE_ATTACK), 40, 320, 3.0, 0.9, 0);
        useAnimation("fdy_bellows");
    }

    /** Começa a expelir escória na direção dada (travada até o fim). */
    public void beginVent(double dirX, double dirY) {
        double len = Math.hypot(dirX, dirY);
        coneDirX = len < 1e-6 ? 1 : dirX / len;
        coneDirY = len < 1e-6 ? 0 : dirY / len;
        venting = true;
        faceToward(getCenterX() + coneDirX * 10, getCenterY() + coneDirY * 10);
    }

    public void endVent() {
        venting = false;
    }

    public boolean isVenting() {
        return venting;
    }

    public double getConeDirX() {
        return coneDirX;
    }

    public double getConeDirY() {
        return coneDirY;
    }

    @Override
    public double getEffectiveSpeed() {
        return venting ? 0 : super.getEffectiveSpeed();
    }

    @Override
    public double incomingDamageFactor(double sourceX, double sourceY) {
        double base = super.incomingDamageFactor(sourceX, sourceY);
        if (isPostureBroken() || isStunned()) {
            return base;
        }
        boolean front = FoundrySprites.isFrontal(getCenterX(), getCenterY(), getFacingX(), getFacingY(), sourceX,
                sourceY, FRONT_COS);
        return base * (front ? FRONT_DAMAGE : SIDE_DAMAGE);
    }

    @Override
    public boolean isKnockbackImmune() {
        return true;
    }

    @Override
    public int getDefense() {
        return 2;
    }

    @Override
    public boolean isMetallic() {
        return true;
    }

    @Override
    public String getName() {
        return "Fole de Escória";
    }

    @Override
    public String getSpriteKey() {
        return FoundrySprites.key("bellows");
    }

    @Override
    public int rollGold(Random random) {
        return 14 + random.nextInt(7);
    }
}
