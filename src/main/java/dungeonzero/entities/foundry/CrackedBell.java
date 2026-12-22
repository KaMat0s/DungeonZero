package dungeonzero.entities.foundry;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;

import java.util.Random;

/**
 * Sino Rachado — suporte. Mantém distância e badala: a conjuração dura {@link #CHANNEL_SECONDS} s, pode ser
 * interrompida (atordoamento, quebra de postura ou dano forte) e, durante a emissão, o sino recebe dano extra.
 * Ao soar, reforça os aliados próximos por alguns segundos (sem acumular: ver {@link Enemy#empower}), emite uma onda
 * de ressonância e interfere por pouco tempo no relé mais próximo (limite em {@code ResonanceRelay#jam}).
 */
public class CrackedBell extends Enemy {

    public static final int BASE_HP = 60;
    public static final int BASE_ATTACK = 10;
    public static final double CHANNEL_SECONDS = 1.2;
    public static final double RING_COOLDOWN = 7.5;
    public static final double EMPOWER_SECONDS = 4.0;
    public static final double EMPOWER_RADIUS = 180;
    public static final double JAM_RADIUS = 230;
    public static final double JAM_SECONDS = 3.0;
    public static final double CHANNEL_DAMAGE = 1.5;
    /** Dano (fração da vida máxima) que interrompe a conjuração. */
    public static final double INTERRUPT_DAMAGE = 0.12;

    private boolean channeling;

    public CrackedBell(double x, double y, Difficulty difficulty) {
        super(x, y, 18, 14, difficulty.scaleHp(BASE_HP), difficulty.scaleDamage(BASE_ATTACK), 62, 360, 2.4, 0, 0);
        useAnimation("fdy_bell");
    }

    private boolean channelInterrupted;

    public void setChanneling(boolean channeling) {
        this.channeling = channeling;
        channelInterrupted = false;
    }

    /** Golpes que interrompem preparações também interrompem a badalada. */
    @Override
    public boolean interrupt(double staggerSeconds) {
        if (channeling && isAlive()) {
            stun(staggerSeconds);
            return true;
        }
        return super.interrupt(staggerSeconds);
    }

    @Override
    public void stun(double seconds) {
        super.stun(seconds);
        if (channeling) {
            channelInterrupted = true;
        }
    }

    /** Verdadeiro uma única vez depois que a badalada foi interrompida por atordoamento. */
    public boolean consumeChannelInterrupt() {
        boolean was = channelInterrupted;
        channelInterrupted = false;
        return was;
    }

    public boolean isChanneling() {
        return channeling;
    }

    @Override
    public double incomingDamageFactor(double sourceX, double sourceY) {
        return super.incomingDamageFactor(sourceX, sourceY) * (channeling ? CHANNEL_DAMAGE : 1.0);
    }

    @Override
    public double getEffectiveSpeed() {
        return channeling ? 0 : super.getEffectiveSpeed();
    }

    @Override
    public boolean isFragileSupport() {
        return true;
    }

    @Override
    public boolean isMetallic() {
        return true;
    }

    @Override
    public String getName() {
        return "Sino Rachado";
    }

    @Override
    public String getSpriteKey() {
        return FoundrySprites.key("bell");
    }

    @Override
    public int rollGold(Random random) {
        return 12 + random.nextInt(6);
    }
}
