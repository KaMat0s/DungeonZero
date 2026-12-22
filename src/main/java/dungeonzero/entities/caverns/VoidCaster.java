package dungeonzero.entities.caverns;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.GoblinArcher;

import java.util.Random;

/**
 * Void Caster — conjurador de longa distância. Dispara projéteis corrompidos (estilhaços de cristal) e cria áreas
 * temporárias de perigo no chão: um círculo anunciado que, depois do aviso, fere e corrompe quem estiver dentro
 * (controle de espaço). Reposiciona-se depois de conjurar. As áreas são criadas pela inteligência, que conhece a
 * sala.
 */
public class VoidCaster extends GoblinArcher {

    public static final int BASE_HP = 56;
    public static final int BASE_ATTACK = 12;
    /** Área do vazio: raio, aviso antes de ativar e duração ativa. */
    public static final double ZONE_RADIUS = 44;
    public static final double ZONE_WARNING = 0.9;
    public static final double ZONE_SECONDS = 3.2;
    public static final double ZONE_COOLDOWN = 5.5;

    public VoidCaster(double x, double y, Difficulty difficulty) {
        super(x, y, 20, 14, difficulty.scaleHp(BASE_HP), difficulty.scaleDamage(BASE_ATTACK), 78, 380, 2.0, 0, 0);
        useAnimation("caster");
    }

    /** Variantes (Fundição) com tamanho e atributos próprios e o mesmo comportamento. */
    protected VoidCaster(double x, double y, int width, int height, int maxHp, int attack, double speed,
                         double attackInterval) {
        super(x, y, width, height, maxHp, attack, speed, 380, attackInterval, 0, 0);
    }

    /** Raio, aviso, duração e recarga da área conjurada (as variantes mudam). */
    public double zoneRadius() {
        return ZONE_RADIUS;
    }

    public double zoneWarning() {
        return ZONE_WARNING;
    }

    public double zoneSeconds() {
        return ZONE_SECONDS;
    }

    public double zoneCooldown() {
        return ZONE_COOLDOWN;
    }

    /** Conjurador frágil: protegido pelos aliados corpo a corpo. */
    @Override
    public boolean isFragileSupport() {
        return true;
    }

    @Override
    public boolean repositionsAfterShot() {
        return true;
    }

    @Override
    public boolean firesCrystal() {
        return true;
    }

    @Override
    public double getProjectileSpeed() {
        return 205;
    }

    @Override
    public double getMinDistance() {
        return 170;
    }

    @Override
    public double getMaxDistance() {
        return 280;
    }

    @Override
    public String getName() {
        return "Void Caster";
    }

    @Override
    public String getSpriteKey() {
        return CavernSprites.key("caster", getAnimationTime(), 0.4);
    }

    @Override
    public int rollGold(Random random) {
        return 12 + random.nextInt(7);
    }
}
