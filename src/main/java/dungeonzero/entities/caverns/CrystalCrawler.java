package dungeonzero.entities.caverns;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;

import java.util.Random;

/**
 * Crystal Crawler — criatura ágil de perseguição. Faz investidas curtas mirando onde o jogador vai estar
 * (interceptação limitada), muda de direção entre elas e fica exposta na recuperação depois de cada investida.
 */
public class CrystalCrawler extends Enemy {

    public static final int BASE_HP = 44;
    public static final int BASE_ATTACK = 11;
    public static final double DASH_SPEED = 300;
    public static final double DASH_SECONDS = 0.42;

    public CrystalCrawler(double x, double y, Difficulty difficulty) {
        super(x, y, 26, 14, difficulty.scaleHp(BASE_HP), difficulty.scaleDamage(BASE_ATTACK), 125, 360, 1.5, 0.4, 18);
        useAnimation("crawler");
    }

    /** Variantes (Fundição) com tamanho e atributos próprios e o mesmo comportamento. */
    protected CrystalCrawler(double x, double y, Difficulty difficulty, int width, int height, int baseHp,
                             int baseAttack, double speed) {
        super(x, y, width, height, difficulty.scaleHp(baseHp), difficulty.scaleDamage(baseAttack), speed, 360, 1.5,
                0.4, 18);
    }

    @Override
    public String getName() {
        return "Crystal Crawler";
    }

    @Override
    public String getSpriteKey() {
        return CavernSprites.key("crawler", getAnimationTime(), 0.16);
    }

    @Override
    public int rollGold(Random random) {
        return 7 + random.nextInt(5);
    }
}
