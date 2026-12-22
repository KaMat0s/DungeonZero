package dungeonzero.entities.caverns;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;

import java.util.Random;

/**
 * Corrupted Golem — criatura de pedra corrompida: lenta e resistente, golpeia com impacto em área. Perigosa em
 * grupo: cada outro golem perto aumenta o dano dela (o jogo atualiza a quantidade a cada quadro).
 */
public class CorruptedGolem extends Enemy {

    public static final int BASE_HP = 135;
    public static final int BASE_ATTACK = 17;
    public static final double SLAM_RADIUS = 48;
    public static final double PACK_RADIUS = 170;
    /** Dano extra por golem vizinho e limite. */
    public static final double PACK_BONUS = 0.2;
    public static final int PACK_MAX = 2;

    private int packMates;

    public CorruptedGolem(double x, double y, Difficulty difficulty) {
        super(x, y, 26, 16, difficulty.scaleHp(BASE_HP), difficulty.scaleDamage(BASE_ATTACK), 48, 300, 2.3, 0.7, 20);
        useAnimation("golem");
    }

    /** Variantes (Fundição) com tamanho e atributos próprios e o mesmo comportamento. */
    protected CorruptedGolem(double x, double y, int width, int height, int maxHp, int attack, double speed,
                             double attackInterval, double windup, double reach) {
        super(x, y, width, height, maxHp, attack, speed, 300, attackInterval, windup, reach);
    }

    /** Raio do impacto em área (o Prensador de Ferro alcança mais). */
    public double slamRadius() {
        return SLAM_RADIUS;
    }

    public void setPackMates(int mates) {
        packMates = Math.max(0, Math.min(PACK_MAX, mates));
    }

    public int getPackMates() {
        return packMates;
    }

    @Override
    public double strikeMultiplier(double playerX, double playerY, double facingX, double facingY) {
        return 1 + PACK_BONUS * packMates;
    }

    @Override
    public int getDefense() {
        return 3;
    }

    @Override
    public boolean isKnockbackImmune() {
        return true;
    }

    @Override
    public String getName() {
        return "Corrupted Golem";
    }

    @Override
    public String getSpriteKey() {
        return CavernSprites.key("golem", getAnimationTime(), 0.6);
    }

    @Override
    public int rollGold(Random random) {
        return 12 + random.nextInt(8);
    }
}
