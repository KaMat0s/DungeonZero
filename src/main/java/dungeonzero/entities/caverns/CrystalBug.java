package dungeonzero.entities.caverns;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Slime;

import java.util.Random;

/**
 * Crystal Bug — pequena criatura cristalina: rápida, com caixa de colisão pequena (difícil de acertar) e quase
 * sempre em grupo (a geração cria bandos). Instinto simples, como o do slime.
 */
public class CrystalBug extends Slime {

    public static final int BASE_HP = 18;
    public static final int BASE_ATTACK = 6;
    /** Quantos aparecem juntos por sorteio. */
    public static final int GROUP_SIZE = 3;

    public CrystalBug(double x, double y, Difficulty difficulty) {
        super(x, y, 12, 9, difficulty.scaleHp(BASE_HP), difficulty.scaleDamage(BASE_ATTACK), 165, 300, 1.0, 0.32, 10);
        useAnimation("bug");
    }

    @Override
    public String getName() {
        return "Crystal Bug";
    }

    @Override
    public String getSpriteKey() {
        return CavernSprites.key("bug", getAnimationTime(), 0.12);
    }

    @Override
    public int rollGold(Random random) {
        return 2 + random.nextInt(3);
    }
}
