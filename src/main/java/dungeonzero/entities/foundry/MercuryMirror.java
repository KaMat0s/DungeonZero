package dungeonzero.entities.foundry;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Skeleton;

import java.util.Random;

/**
 * Espelho de Mercúrio — inimigo adaptativo experimental. Alterna observação, reprodução e recuperação: observa (luta
 * como um duelista leve), reproduz como ecos anunciados algumas ações já concluídas pelo jogador
 * ({@code CombatEchoSystem}: só o passado, com atraso, aviso e limite de frequência, com o dano do próprio Espelho)
 * e depois fica exposto. Nunca copia comandos em tempo real nem os atributos do jogador.
 */
public class MercuryMirror extends Skeleton {

    public static final int BASE_HP = 80;
    public static final int BASE_ATTACK = 12;
    public static final double ECHO_COOLDOWN = 6.0;
    public static final double RECOVERY_EXPOSED = 1.6;

    /** Fase visível do ciclo (HUD e animação). */
    public enum Phase { OBSERVING, REPLAYING, RECOVERING }

    private Phase phase = Phase.OBSERVING;
    private double phaseTimer;

    public MercuryMirror(double x, double y, Difficulty difficulty) {
        super(x, y, 18, 14, difficulty.scaleHp(BASE_HP), difficulty.scaleDamage(BASE_ATTACK), 92, 360, 1.3, 0.42, 18);
        useAnimation("fdy_mirror");
    }

    @Override
    public void update(double deltaSeconds) {
        super.update(deltaSeconds);
        if (phaseTimer > 0) {
            phaseTimer -= deltaSeconds;
            if (phaseTimer <= 0) {
                phaseTimer = 0;
                phase = Phase.OBSERVING;
            }
        }
    }

    /** Entra numa fase por alguns segundos (volta sozinho a observar). */
    public void enterPhase(Phase next, double seconds) {
        phase = next;
        phaseTimer = Math.max(0, seconds);
        if (next == Phase.RECOVERING) {
            exposePosture(seconds);
        }
    }

    public Phase getPhase() {
        return phase;
    }

    @Override
    public double getEffectiveSpeed() {
        return phase == Phase.REPLAYING ? 0 : super.getEffectiveSpeed();
    }

    @Override
    public boolean isMetallic() {
        return true;
    }

    @Override
    public String getName() {
        return "Espelho de Mercúrio";
    }

    @Override
    public String getSpriteKey() {
        return FoundrySprites.key("mirror");
    }

    @Override
    public int rollGold(Random random) {
        return 16 + random.nextInt(8);
    }
}
