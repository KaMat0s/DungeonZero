package dungeonzero.ai.enemies;

import dungeonzero.ai.control.AIController;
import dungeonzero.ai.control.AIWorld;
import dungeonzero.ai.core.AIState;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.AIContext;
import dungeonzero.combat.CombatEchoSystem;
import dungeonzero.entities.foundry.MercuryMirror;

/**
 * Espelho de Mercúrio — observa (luta como o esqueleto tático), reproduz e se recupera. Reproduzir: tremula por
 * {@link #CAST_SECONDS} s e pede ao {@link CombatEchoSystem} que transforme as ações já concluídas pelo jogador em
 * ecos anunciados, com o dano do Espelho. Depois fica exposto por {@link MercuryMirror#RECOVERY_EXPOSED} s.
 */
public final class MirrorAI extends SkeletonAI {

    public static final double CAST_SECONDS = 0.5;
    /** Aviso do primeiro eco (os seguintes vêm em sequência). */
    public static final double ECHO_WARNING = 0.85;

    private static final Strategy[] STRATEGIES = {
            Strategy.CHASE, Strategy.ATTACK, Strategy.FEINT, Strategy.DEFEND, Strategy.FLANK, Strategy.RETREAT,
            Strategy.WAIT, Strategy.REPOSITION, Strategy.AVOID_AREA, Strategy.ECHO
    };

    private double cooldown = 3.0;
    private double castTimer;
    private boolean casting;
    private boolean echoReady;
    private int replays;

    @Override
    public Strategy[] strategies() {
        return STRATEGIES;
    }

    @Override
    public boolean isAvailable(Strategy s, AIContext c) {
        if (s == Strategy.ECHO) {
            return echoReady && cooldown <= 0 && c.playerVisible() && c.distance() < 320;
        }
        return super.isAvailable(s, c);
    }

    @Override
    public double baseUtility(Strategy s, AIContext c) {
        return s == Strategy.ECHO ? 0.9 : super.baseUtility(s, c);
    }

    @Override
    public double adaptiveUtility(Strategy s, AIContext c) {
        return s == Strategy.ECHO ? 0 : super.adaptiveUtility(s, c);
    }

    @Override
    public double windupSeconds(Strategy s, AIController ctl) {
        return s == Strategy.ECHO ? CAST_SECONDS : super.windupSeconds(s, ctl);
    }

    @Override
    public double recoverySeconds(Strategy s) {
        return s == Strategy.ECHO ? MercuryMirror.RECOVERY_EXPOSED : super.recoverySeconds(s);
    }

    @Override
    public boolean startSpecial(Strategy s, AIController ctl, AIWorld w) {
        if (s != Strategy.ECHO || w.echoes() == null || !w.echoes().canEcho(w.time())) {
            return false;
        }
        MercuryMirror mirror = (MercuryMirror) ctl.getEnemy();
        casting = true;
        castTimer = CAST_SECONDS;
        mirror.enterPhase(MercuryMirror.Phase.REPLAYING, CAST_SECONDS + 0.1);
        mirror.playSpecialAnimation();
        mirror.resetAttackCooldown();
        ctl.setState(AIState.WINDUP);
        ctl.setStrikeStrategy(s);
        return true;
    }

    @Override
    public boolean updateSpecial(AIController ctl, AIWorld w, double dt) {
        cooldown = Math.max(0, cooldown - dt);
        echoReady = w.echoes() != null && w.echoes().canEcho(w.time());
        if (!casting) {
            return false;
        }
        MercuryMirror mirror = (MercuryMirror) ctl.getEnemy();
        castTimer -= dt;
        if (castTimer > 0 && mirror.isAlive()) {
            return true;
        }
        casting = false;
        if (mirror.isAlive()) {
            int damage = Math.max(1, (int) Math.round(mirror.getRangedAttack() * 0.8));
            if (w.echoes().replay(w.room(), w.time(), damage, ECHO_WARNING) > 0) {
                replays++;
            }
            mirror.enterPhase(MercuryMirror.Phase.RECOVERING, MercuryMirror.RECOVERY_EXPOSED);
        }
        cooldown = MercuryMirror.ECHO_COOLDOWN;
        ctl.enterRecovery(Strategy.ECHO, w);
        return false;
    }

    public int getReplays() {
        return replays;
    }
}
