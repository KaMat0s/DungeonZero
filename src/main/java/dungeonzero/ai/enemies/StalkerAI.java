package dungeonzero.ai.enemies;

import dungeonzero.ai.control.AIController;
import dungeonzero.ai.control.AIWorld;
import dungeonzero.ai.core.Personality;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.AIContext;
import dungeonzero.entities.Direction;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.caverns.CorruptedStalker;

/**
 * Corrupted Stalker — flanqueamento. Aproxima-se por fora (flanco), ataca quando o jogador está de costas ou se
 * recuperando (golpe pelas costas causa mais dano) e recua logo depois de atacar, antes do contra-ataque.
 * De frente e com o jogador pronto, prefere rodear a trocar golpes.
 */
public final class StalkerAI extends BaseBehavior {

    public static final double RETREAT_URGE = 1.1;
    /** Tempo de reação depois de ver a poção. */
    public static final double POTION_REACTION = 0.35;
    /** Janela em que o Stalker prefere atacar depois de ver a poção. */
    public static final double POTION_WINDOW = 1.4;

    private static final Strategy[] STRATEGIES = {
            Strategy.CHASE, Strategy.ATTACK, Strategy.FLANK, Strategy.RETREAT, Strategy.REPOSITION, Strategy.WAIT,
            Strategy.AVOID_AREA
    };
    private static final Personality BIAS = new Personality(0.6, 0.45, 0.55, 0.95, 0.2, 0.6, 0.65);

    private boolean behind;
    private double retreatUrge;
    private boolean striking;
    /** Viu o jogador beber uma poção há pouco (tempo de reação humano incluído): aproveita a pausa. */
    private boolean potionOpening;
    private int potionPunishes;

    @Override
    public Strategy[] strategies() {
        return STRATEGIES;
    }

    @Override
    public Personality speciesBias() {
        return BIAS;
    }

    @Override
    public double baseUtility(Strategy s, AIContext c) {
        double v = super.baseUtility(s, c);
        return switch (s) {
            case ATTACK -> behind || c.playerRecovering() || potionOpening ? v + 0.35 : v - 0.3;
            case FLANK -> behind ? 0.1 : v + 0.45;
            case RETREAT -> retreatUrge > 0 ? 0.95 : v;
            case CHASE -> v * 0.8;
            default -> v;
        };
    }

    @Override
    public boolean isEmergency(Strategy s, AIContext c) {
        return super.isEmergency(s, c) || s == Strategy.RETREAT && retreatUrge > 0 && c.playerVisible();
    }

    @Override
    public double windupSeconds(Strategy s, AIController ctl) {
        return variedWindup(ctl, 0.32, 0.55);
    }

    @Override
    public double recoverySeconds(Strategy s) {
        return 0.25;
    }

    @Override
    public double turnRateDegrees() {
        return 420;
    }

    @Override
    public boolean updateSpecial(AIController ctl, AIWorld w, double dt) {
        Enemy stalker = ctl.getEnemy();
        Player p = w.player();
        Direction f = p.getFacing();
        behind = CorruptedStalker.isBehind(stalker.getCenterX(), stalker.getCenterY(), p.getCenterX(), p.getCenterY(),
                f.getDx(), f.getDy());
        retreatUrge = Math.max(0, retreatUrge - dt);
        // Resposta ao uso de consumível: só depois de ver a poção e de um tempo de reação (nunca antes do gole).
        double sincePotion = ctl.getWitness().secondsSincePotion();
        boolean opening = sincePotion >= POTION_REACTION && sincePotion <= POTION_REACTION + POTION_WINDOW
                && ctl.isAware();
        if (opening && !potionOpening) {
            potionPunishes++;
            stalker.playSpecialAnimation(); // postura de caça: o castigo ao gole é anunciado
            ctl.requestDecision();
        }
        potionOpening = opening;
        if (stalker.isWindingUp()) {
            striking = true;
        } else if (striking) {
            striking = false;
            retreatUrge = RETREAT_URGE; // golpeou: some antes da resposta
            ctl.requestDecision();
        }
        return false;
    }

    public int getPotionPunishes() {
        return potionPunishes;
    }

    /** O Stalker está nas costas do jogador neste quadro. */
    public boolean isBehind() {
        return behind;
    }
}
