package dungeonzero.entities.caverns;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;

import java.util.Random;

/**
 * Corrupted Stalker — predador de flanco: rápido, aproxima-se por caminhos indiretos, ataca quando o jogador está
 * de costas (golpe pelas costas causa mais dano) e recua depois de atacar, antes do contra-ataque.
 */
public class CorruptedStalker extends Enemy {

    public static final int BASE_HP = 58;
    public static final int BASE_ATTACK = 13;
    /** Dano do golpe pelas costas. */
    public static final double BACKSTAB = 1.5;

    public CorruptedStalker(double x, double y, Difficulty difficulty) {
        super(x, y, 20, 14, difficulty.scaleHp(BASE_HP), difficulty.scaleDamage(BASE_ATTACK), 150, 380, 1.25, 0.32,
                18);
        useAnimation("stalker");
    }

    /** O jogador está de costas para o Stalker (olhando para o lado oposto). */
    public static boolean isBehind(double stalkerX, double stalkerY, double playerX, double playerY, double facingX,
                                   double facingY) {
        double dx = stalkerX - playerX;
        double dy = stalkerY - playerY;
        double len = Math.hypot(dx, dy);
        return len > 0 && (dx * facingX + dy * facingY) / len < -0.3;
    }

    @Override
    public double strikeMultiplier(double playerX, double playerY, double facingX, double facingY) {
        return isBehind(getCenterX(), getCenterY(), playerX, playerY, facingX, facingY) ? BACKSTAB : 1.0;
    }

    @Override
    public String getName() {
        return "Corrupted Stalker";
    }

    @Override
    public String getSpriteKey() {
        return CavernSprites.key("stalker", getAnimationTime(), 0.2);
    }

    @Override
    public int rollGold(Random random) {
        return 10 + random.nextInt(6);
    }
}
