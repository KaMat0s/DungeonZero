package dungeonzero.entities.caverns;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Slime;

import java.util.Random;

/**
 * Corrupted Slime — versão corrompida do slime. Mais resistente; ao ser derrotado, deixa uma poça de corrupção
 * no chão (a poça é criada pelo jogo, que conhece a sala). Usa a inteligência instintiva do slime.
 */
public class CorruptedSlime extends Slime {

    public static final int BASE_HP = 48;
    public static final int BASE_ATTACK = 8;
    /** Poça deixada ao morrer: raio e duração. */
    public static final double POOL_RADIUS = 38;
    public static final double POOL_SECONDS = 5.0;

    public CorruptedSlime(double x, double y, Difficulty difficulty) {
        super(x, y, 24, 14, difficulty.scaleHp(BASE_HP), difficulty.scaleDamage(BASE_ATTACK), 95, 300, 1.3, 0.42, 14);
        useAnimation("slime");
    }

    @Override
    public String getName() {
        return "Corrupted Slime";
    }

    @Override
    public String getSpriteKey() {
        return CavernSprites.key("slime", getAnimationTime(), 0.32);
    }

    @Override
    public int rollGold(Random random) {
        return 5 + random.nextInt(4);
    }
}
