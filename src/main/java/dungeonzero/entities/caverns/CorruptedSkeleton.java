package dungeonzero.entities.caverns;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Skeleton;

import java.util.Random;

/**
 * Corrupted Skeleton — esqueleto corrompido: mais resistente que o comum e com golpes mais rápidos (intervalo e
 * preparação menores, sempre acima do mínimo de reação). Mesma inteligência tática do Skeleton (guarda, finta,
 * contra-ataque).
 */
public class CorruptedSkeleton extends Skeleton {

    public static final int BASE_HP = 72;
    public static final int BASE_ATTACK = 12;

    public CorruptedSkeleton(double x, double y, Difficulty difficulty) {
        super(x, y, 18, 14, difficulty.scaleHp(BASE_HP), difficulty.scaleDamage(BASE_ATTACK), 108, 320, 0.68, 0.32,
                18);
        useAnimation("skeleton");
    }

    @Override
    public String getName() {
        return "Corrupted Skeleton";
    }

    @Override
    public String getSpriteKey() {
        return CavernSprites.key("skeleton", getAnimationTime(), 0.22);
    }

    @Override
    public int rollGold(Random random) {
        return 7 + random.nextInt(5);
    }
}
