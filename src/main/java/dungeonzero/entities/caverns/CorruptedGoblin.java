package dungeonzero.entities.caverns;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.GoblinArcher;

import java.util.Random;

/** Corrupted Goblin — goblin das cavernas: atira de longe e muda de posição depois de cada disparo. */
public class CorruptedGoblin extends GoblinArcher {

    public static final int BASE_HP = 46;
    public static final int BASE_ATTACK = 10;

    public CorruptedGoblin(double x, double y, Difficulty difficulty) {
        super(x, y, 18, 14, difficulty.scaleHp(BASE_HP), difficulty.scaleDamage(BASE_ATTACK), 96, 360, 1.6, 0, 0);
        useAnimation("goblin");
    }

    @Override
    public boolean repositionsAfterShot() {
        return true;
    }

    @Override
    public double getProjectileSpeed() {
        return 255;
    }

    @Override
    public String getName() {
        return "Corrupted Goblin";
    }

    @Override
    public String getSpriteKey() {
        return CavernSprites.key("goblin", getAnimationTime(), 0.28);
    }

    @Override
    public int rollGold(Random random) {
        return 6 + random.nextInt(5);
    }
}
