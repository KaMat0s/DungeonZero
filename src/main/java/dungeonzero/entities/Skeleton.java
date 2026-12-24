package dungeonzero.entities;

import java.util.Random;

/**
 * Skeleton: persegue em velocidade média e golpeia corpo a corpo após 0,35 s de preparação; pode assumir
 * guarda frontal limitada. Base: 50 HP, ataque 10.
 */
public class Skeleton extends Enemy {

    public static final int BASE_HP = 50;
    public static final int BASE_ATTACK = 10;
    private static final double FRAME_DURATION = 0.2;

    public Skeleton(double x, double y, Difficulty difficulty) {
        super(x, y, 18, 14, difficulty.scaleHp(BASE_HP), difficulty.scaleDamage(BASE_ATTACK),
                100, 300, 0.9, 0.35, 16);
        useAnimation("crypt_skeleton"); // 1.4: folha por estado (as Cavernas trocam pela própria)
    }

    /** Variantes (Cavernas) com tamanho e atributos próprios e o mesmo comportamento. */
    protected Skeleton(double x, double y, int width, int height, int maxHp, int attack, double speed,
                    double detectionRange, double attackInterval, double windupSeconds, double strikeReach) {
        super(x, y, width, height, maxHp, attack, speed, detectionRange, attackInterval, windupSeconds, strikeReach);
    }

    @Override
    public boolean canGuardAbility() {
        return true;
    }

    @Override
    public String getName() {
        return "Skeleton";
    }

    @Override
    public String getSpriteKey() {
        return "skeleton_" + ((int) (getAnimationTime() / FRAME_DURATION) % 2);
    }

    @Override
    public int rollGold(Random random) {
        return 4 + random.nextInt(4);
    }
}
