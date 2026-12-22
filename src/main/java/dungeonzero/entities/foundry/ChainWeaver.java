package dungeonzero.entities.foundry;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.caverns.VoidCaster;

import java.util.Random;

/**
 * Tecelão de Correntes — controle de movimento. Mantém média distância, arremessa elos de corrente e lança
 * armadilhas de corrente em regiões anunciadas (o círculo aparece antes de prender), preferindo portas e corredores
 * próximos do jogador. Dentro da armadilha o jogador fica mais lento — nunca imobilizado — e se solta sozinho depois
 * de {@code Player#SNARE_MAX_HOLD} s (fica imune por um tempo). Recua quando pressionado; atingi-lo durante o
 * lançamento interrompe a armadilha.
 */
public class ChainWeaver extends VoidCaster {

    public static final int BASE_HP = 52;
    public static final int BASE_ATTACK = 10;
    public static final double SNARE_RADIUS = 40;
    public static final double SNARE_WARNING = 0.9;
    public static final double SNARE_SECONDS = 3.0;
    public static final double SNARE_COOLDOWN = 6.5;

    public ChainWeaver(double x, double y, Difficulty difficulty) {
        super(x, y, 20, 14, difficulty.scaleHp(BASE_HP), difficulty.scaleDamage(BASE_ATTACK), 76, 2.1);
        useAnimation("fdy_weaver");
    }

    @Override
    public double zoneRadius() {
        return SNARE_RADIUS;
    }

    @Override
    public double zoneWarning() {
        return SNARE_WARNING;
    }

    @Override
    public double zoneSeconds() {
        return SNARE_SECONDS;
    }

    @Override
    public double zoneCooldown() {
        return SNARE_COOLDOWN;
    }

    @Override
    public boolean firesCrystal() {
        return false;
    }

    @Override
    public boolean firesChain() {
        return true;
    }

    @Override
    public double getProjectileSpeed() {
        return 220;
    }

    @Override
    public double getMinDistance() {
        return 130;
    }

    @Override
    public double getMaxDistance() {
        return 220;
    }

    @Override
    public boolean isMetallic() {
        return true;
    }

    @Override
    public String getName() {
        return "Tecelão de Correntes";
    }

    @Override
    public String getSpriteKey() {
        return FoundrySprites.key("weaver");
    }

    @Override
    public int rollGold(Random random) {
        return 12 + random.nextInt(6);
    }
}
