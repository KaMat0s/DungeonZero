package dungeonzero.entities.caverns;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Skeleton;

import java.util.Random;

/**
 * Corrupted Knight — cavaleiro pesado especializado em defesa: bloqueia de frente, contra-ataca e desfere golpes
 * pesados. Postura elevada (precisa de quebra) e vulnerável depois dos golpes poderosos: a recuperação longa
 * expõe a postura. Herda a guarda frontal limitada do esqueleto (os lados continuam abertos).
 */
public class CorruptedKnight extends Skeleton {

    public static final int BASE_HP = 120;
    public static final int BASE_ATTACK = 15;
    /** Defesa contra golpes do jogador (armas de impacto perfuram). */
    public static final int DEFENSE = 4;

    public CorruptedKnight(double x, double y, Difficulty difficulty) {
        super(x, y, 22, 16, difficulty.scaleHp(BASE_HP), difficulty.scaleDamage(BASE_ATTACK), 72, 340, 1.4, 0.5, 24);
        useAnimation("knight");
    }

    @Override
    public int getDefense() {
        return DEFENSE;
    }

    @Override
    public String getName() {
        return "Corrupted Knight";
    }

    @Override
    public String getSpriteKey() {
        return CavernSprites.key("knight", getAnimationTime(), 0.45);
    }

    @Override
    public int rollGold(Random random) {
        return 14 + random.nextInt(8);
    }
}
