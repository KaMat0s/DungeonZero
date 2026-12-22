package dungeonzero.entities.foundry;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Skeleton;

import java.util.Random;

/**
 * Vigia de Bronze — defensor de linha de frente com escudo metálico e espada. Defesa direcional (o escudo absorve
 * parte dos golpes frontais), guarda e contra-ataques sinalizados (comportamento do cavaleiro), protetor preferido
 * de aliados frágeis (Sino Rachado, Tecelão) e vulnerável depois do golpe pesado e na quebra de postura: aí o escudo
 * não protege. Contorná-lo (lados e costas) também ignora o escudo.
 */
public class BronzeWarden extends Skeleton {

    public static final int BASE_HP = 115;
    public static final int BASE_ATTACK = 14;
    public static final int DEFENSE = 4;
    /** Fração do dano recebida de frente, fora das janelas de vulnerabilidade. */
    public static final double FRONT_DAMAGE = 0.6;
    public static final double FRONT_COS = 0.3;

    public BronzeWarden(double x, double y, Difficulty difficulty) {
        super(x, y, 22, 16, difficulty.scaleHp(BASE_HP), difficulty.scaleDamage(BASE_ATTACK), 74, 340, 1.4, 0.5, 26);
        useAnimation("fdy_warden");
    }

    @Override
    public double incomingDamageFactor(double sourceX, double sourceY) {
        double base = super.incomingDamageFactor(sourceX, sourceY);
        if (isPostureBroken() || isPostureExposed() || isStunned() || isWindingUp()
                || !FoundrySprites.isFrontal(getCenterX(), getCenterY(), getFacingX(), getFacingY(), sourceX, sourceY,
                FRONT_COS)) {
            return base;
        }
        return base * FRONT_DAMAGE;
    }

    @Override
    public int getDefense() {
        return DEFENSE;
    }

    @Override
    public boolean isMetallic() {
        return true;
    }

    @Override
    public boolean isGuardian() {
        return true;
    }

    @Override
    public String getName() {
        return "Vigia de Bronze";
    }

    @Override
    public String getSpriteKey() {
        return FoundrySprites.key("warden");
    }

    @Override
    public int rollGold(Random random) {
        return 18 + random.nextInt(8);
    }
}
