package dungeonzero.ai.enemies;

import dungeonzero.ai.control.AIController;
import dungeonzero.ai.control.AIWorld;
import dungeonzero.ai.core.AIState;
import dungeonzero.ai.core.Strategy;
import dungeonzero.combat.AttackOutcome;
import dungeonzero.entities.Player;
import dungeonzero.entities.caverns.CavernBoss;

import java.util.EnumMap;
import java.util.Map;

/**
 * Base das inteligências dos chefes das Cavernas: recargas por estratégia, conjurações anunciadas (o efeito sai
 * quando a conjuração termina), investidas com direção travada no aviso, troca de fase com aviso ao jogador e a
 * pose da animação. Cada chefe define o que cada estratégia faz e quando ela está liberada.
 */
public abstract class BossBehavior extends BaseBehavior {

    private final Map<Strategy, Double> cooldowns = new EnumMap<>(Strategy.class);
    private Strategy casting;
    private double castTimer;
    private double castTotal;
    private boolean charging;
    private double dashTimer;
    private double dashSpeed;
    private double dashSeconds;
    private double dirX;
    private double dirY;
    private int lastPhase = 1;
    private int phaseChanges;

    protected boolean ready(Strategy s) {
        return cooldowns.getOrDefault(s, 0.0) <= 0;
    }

    protected void cooldown(Strategy s, double seconds) {
        cooldowns.put(s, seconds);
    }

    protected static int phaseOf(AIController ctl) {
        return ((CavernBoss) ctl.getEnemy()).getPhase();
    }

    @Override
    public int phase(AIController ctl) {
        return phaseOf(ctl);
    }

    @Override
    public double adaptationMultiplier(AIController ctl) {
        return 0.6 + 0.2 * (phaseOf(ctl) - 1);
    }

    @Override
    public double decisionIntervalFactor(AIController ctl) {
        return phaseOf(ctl) >= 3 ? 0.75 : phaseOf(ctl) == 2 ? 0.9 : 1.0;
    }

    /** Começa uma conjuração anunciada; o efeito sai em {@link #release}. */
    protected boolean startCast(Strategy s, AIController ctl, AIWorld w, double seconds) {
        CavernBoss boss = (CavernBoss) ctl.getEnemy();
        casting = s;
        castTimer = seconds;
        castTotal = seconds;
        boss.faceToward(w.player().getCenterX(), w.player().getCenterY());
        boss.resetAttackCooldown();
        ctl.setState(AIState.WINDUP);
        ctl.setStrikeStrategy(s);
        return true;
    }

    /** Dano do contato da investida em curso (fração do ataque; 1,3 nas investidas normais). */
    private double chargeDamage = 1.3;

    /**
     * Investida com dano próprio (1.4.1): respostas curtas (punição, emenda do recuo) ferem menos que a investida
     * cheia, para a leitura do erro não virar golpe desproporcional.
     */
    protected boolean startCharge(AIController ctl, AIWorld w, double windup, double speed, double seconds,
                                  double damageFactor) {
        boolean started = startCharge(ctl, w, windup, speed, seconds);
        if (started) {
            chargeDamage = damageFactor;
        }
        return started;
    }

    /** Começa uma investida anunciada, mirando a posição atual do jogador (direção travada). */
    protected boolean startCharge(AIController ctl, AIWorld w, double windup, double speed, double seconds) {
        chargeDamage = 1.3;
        CavernBoss boss = (CavernBoss) ctl.getEnemy();
        Player p = w.player();
        double dx = p.getCenterX() - boss.getCenterX();
        double dy = p.getCenterY() - boss.getCenterY();
        double len = Math.hypot(dx, dy);
        if (len < 1) {
            return false;
        }
        dirX = dx / len;
        dirY = dy / len;
        boss.setChargeDirection(dirX, dirY);
        charging = true;
        castTimer = windup;
        castTotal = windup;
        dashTimer = 0;
        dashSpeed = speed;
        dashSeconds = seconds;
        boss.faceToward(p.getCenterX(), p.getCenterY());
        boss.resetAttackCooldown();
        ctl.setState(AIState.WINDUP);
        ctl.setStrikeStrategy(Strategy.CHARGE);
        return true;
    }

    /** Efeito da conjuração terminada. */
    protected abstract void release(Strategy s, AIController ctl, AIWorld w);

    /** Fim da investida: devolve verdadeiro se outro ataque foi encadeado (combo). */
    protected boolean afterCharge(AIController ctl, AIWorld w) {
        return false;
    }

    /** Chamado a cada quadro, antes das ações em andamento. */
    protected void tick(AIController ctl, AIWorld w, double dt) {
    }

    /** Entrada em nova fase (efeitos próprios do chefe). */
    protected void onPhase(AIController ctl, AIWorld w, int phase) {
    }

    @Override
    public boolean updateSpecial(AIController ctl, AIWorld w, double dt) {
        CavernBoss boss = (CavernBoss) ctl.getEnemy();
        for (Map.Entry<Strategy, Double> e : cooldowns.entrySet()) {
            e.setValue(Math.max(0, e.getValue() - dt));
        }
        int phase = boss.getPhase();
        if (phase > lastPhase) {
            lastPhase = phase;
            phaseChanges++;
            w.events().onKeeperPhase(ctl, phase);
            boss.playClipAnimation("phase"); // 1.4.3: transição de fase animada (sem folha: nada)
            onPhase(ctl, w, phase);
            ctl.requestDecision();
        }
        tick(ctl, w, dt);
        if (boss.isStunned() || !boss.isAlive()) {
            if (casting != null || charging) {
                casting = null;
                if (charging) {
                    boss.endContactAttack();
                    charging = false;
                }
                boss.setPose(CavernBoss.Pose.NONE, 0);
                ctl.enterRecovery(Strategy.ATTACK, w);
            }
            return false;
        }
        if (casting != null) {
            castTimer -= dt;
            boss.setPose(CavernBoss.Pose.CAST, 1 - castTimer / castTotal);
            if (castTimer > 0) {
                return true;
            }
            Strategy s = casting;
            casting = null;
            boss.setPose(CavernBoss.Pose.NONE, 0);
            release(s, ctl, w);
            if (ctl.getState() == AIState.WINDUP && !boss.isWindingUp()) {
                ctl.enterRecovery(s, w);
            }
            return false;
        }
        if (charging) {
            if (castTimer > 0) {
                castTimer -= dt;
                boss.setPose(CavernBoss.Pose.CHARGE_WINDUP, 1 - castTimer / castTotal);
                if (castTimer > 0) {
                    return true;
                }
                dashTimer = dashSeconds;
                boss.startContactAttack(chargeDamage);
            }
            boss.setPose(CavernBoss.Pose.CHARGING, 1);
            dashTimer -= dt;
            boolean blocked = w.collision().move(boss, dirX * dashSpeed * dt, dirY * dashSpeed * dt, w.room());
            if (dashTimer > 0 && !blocked) {
                return true;
            }
            boolean resolved = boss.isContactAttackResolved();
            boss.endContactAttack();
            charging = false;
            boss.setPose(CavernBoss.Pose.NONE, 0);
            if (!resolved) {
                ctl.onAttackOutcome(AttackOutcome.MISSED, w);
            }
            if (!afterCharge(ctl, w)) {
                ctl.enterRecovery(Strategy.CHARGE, w);
            }
            return false;
        }
        return false;
    }

    public boolean isCasting() {
        return casting != null;
    }

    /** Interrompe a conjuração em andamento, sem efeito (1.4.1: sequências que não podem se sobrepor). */
    protected void cancelCast(AIController ctl) {
        if (casting != null) {
            casting = null;
            ((CavernBoss) ctl.getEnemy()).setPose(CavernBoss.Pose.NONE, 0);
        }
    }

    /** Conjuração em andamento (ou {@code null}). */
    protected Strategy castingStrategy() {
        return casting;
    }

    public boolean isTelegraphingCharge() {
        return charging && castTimer > 0;
    }

    public boolean isCharging() {
        return charging && castTimer <= 0;
    }

    public double getChargeDirX() {
        return dirX;
    }

    public double getChargeDirY() {
        return dirY;
    }

    public double getChargeLength() {
        return dashSpeed * dashSeconds;
    }

    public int getPhaseChanges() {
        return phaseChanges;
    }
}
