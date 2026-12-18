package dungeonzero.ai.enemies;

import dungeonzero.ai.behavior.PlayerBehaviorProfile;
import dungeonzero.ai.control.AIController;
import dungeonzero.ai.control.AIWorld;
import dungeonzero.ai.core.Personality;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.AIContext;
import dungeonzero.entities.Enemy;

/**
 * Corrupted Knight — defensor pesado. Sobre a base tática do esqueleto: guarda e contra-ataque mais frequentes,
 * golpe pesado como ameaça principal (preparação longa, bem anunciada) e uma janela de vulnerabilidade real
 * depois dele: recuperação longa e postura exposta (pressão em dobro).
 */
public final class KnightAI extends SkeletonAI {

    /** Postura exposta depois do golpe pesado. */
    public static final double HEAVY_EXPOSURE = 1.3;
    private static final Personality BIAS = new Personality(0.45, 0.8, 0.65, 0.4, 0.8, 0.4, 0.6);

    private boolean heavyPending;

    @Override
    public Personality speciesBias() {
        return BIAS;
    }

    @Override
    public double baseUtility(Strategy s, AIContext c) {
        double v = super.baseUtility(s, c);
        return switch (s) {
            case HEAVY_ATTACK -> v + 0.3; // ameaça principal: golpe pesado bem anunciado
            case ATTACK -> v - 0.15;
            case DEFEND -> v + (c.playerAttackingTowardMe() ? 0.2 : 0.05);
            case COUNTER -> v + 0.05;
            case FLANK, RETREAT -> v * 0.4; // cavaleiro não foge nem rodeia: segura a linha
            default -> v;
        };
    }

    @Override
    public double adaptiveUtility(Strategy s, AIContext c) {
        double v = super.adaptiveUtility(s, c);
        PlayerBehaviorProfile p = c.profile();
        double conf = Math.min(1, p.confidence());
        return s == Strategy.HEAVY_ATTACK ? v + conf * p.defense() * 0.3 : v;
    }

    @Override
    public double windupSeconds(Strategy s, AIController ctl) {
        return s == Strategy.HEAVY_ATTACK ? Math.max(0.75, variedWindup(ctl, 0.6, 0.95) + 0.25)
                : super.windupSeconds(s, ctl);
    }

    @Override
    public double recoverySeconds(Strategy s) {
        return s == Strategy.HEAVY_ATTACK ? 1.05 : super.recoverySeconds(s) + 0.1;
    }

    @Override
    public double turnRateDegrees() {
        return 170;
    }

    @Override
    public boolean updateSpecial(AIController ctl, AIWorld w, double dt) {
        Enemy knight = ctl.getEnemy();
        if (knight.isWindingUp() && knight.getWindupKind() == Enemy.StrikeKind.HEAVY) {
            heavyPending = true;
        } else if (heavyPending && !knight.isWindingUp()) {
            heavyPending = false;
            knight.exposePosture(HEAVY_EXPOSURE); // golpe poderoso: guarda aberta
        }
        return false;
    }
}
