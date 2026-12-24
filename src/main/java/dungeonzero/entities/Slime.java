package dungeonzero.entities;

import java.util.Random;

/**
 * Slime: persegue lentamente e golpeia corpo a corpo após 0,45 s de preparação. Base: 25 HP, ataque 5.
 */
public class Slime extends Enemy {

    public static final int BASE_HP = 25;
    public static final int BASE_ATTACK = 5;
    private static final double FRAME_DURATION = 0.32;

    public Slime(double x, double y, Difficulty difficulty) {
        super(x, y, 22, 14, difficulty.scaleHp(BASE_HP), difficulty.scaleDamage(BASE_ATTACK),
                55, 260, 1.1, 0.45, 10);
        useAnimation("crypt_slime"); // 1.4: folha por estado (as Cavernas trocam pela própria)
    }

    /** Variantes (Cavernas) com tamanho e atributos próprios e o mesmo comportamento. */
    protected Slime(double x, double y, int width, int height, int maxHp, int attack, double speed,
                    double detectionRange, double attackInterval, double windupSeconds, double strikeReach) {
        super(x, y, width, height, maxHp, attack, speed, detectionRange, attackInterval, windupSeconds, strikeReach);
    }

    @Override
    public String getName() {
        return "Slime";
    }

    @Override
    public String getSpriteKey() {
        return "slime_" + ((int) (getAnimationTime() / FRAME_DURATION) % 2);
    }

    @Override
    public int rollGold(Random random) {
        return 2 + random.nextInt(3);
    }
}
