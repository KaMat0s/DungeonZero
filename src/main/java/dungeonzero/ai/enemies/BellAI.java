package dungeonzero.ai.enemies;

import dungeonzero.ai.control.AIController;
import dungeonzero.ai.control.AIWorld;
import dungeonzero.ai.core.AIState;
import dungeonzero.ai.core.Personality;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.AIContext;
import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.ResonanceCircuit;
import dungeonzero.dungeon.ResonanceRelay;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.foundry.CrackedBell;

/**
 * Sino Rachado — suporte. Mantém distância (recua quando o jogador chega perto) e badala: conjuração de
 * {@link CrackedBell#CHANNEL_SECONDS} s, interrompível, com dano extra recebido durante a emissão. Ao soar: reforço
 * temporário dos aliados próximos (não acumula), onda de ressonância em volta e interferência curta no relé mais
 * próximo (limitada pelo próprio relé).
 */
public final class BellAI extends BaseBehavior {

    private static final Strategy[] STRATEGIES = {
            Strategy.RING, Strategy.RETREAT, Strategy.REPOSITION, Strategy.WAIT, Strategy.CHASE, Strategy.AVOID_AREA
    };
    private static final Personality BIAS = new Personality(0.2, 0.3, 0.7, 0.5, 0.6, 0.2, 0.5);
    public static final double WAVE_SPEED = 170;
    public static final double WAVE_SECONDS = 0.75;

    private double cooldown = 2.5;
    private double channelTimer;
    private boolean channeling;
    private int hpAtStart;
    private int rings;
    private int interrupted;
    private int jams;

    @Override
    public Strategy[] strategies() {
        return STRATEGIES;
    }

    @Override
    public Personality speciesBias() {
        return BIAS;
    }

    @Override
    public boolean isAvailable(Strategy s, AIContext c) {
        return switch (s) {
            case RING -> cooldown <= 0 && (c.playerVisible() && c.distance() < 380 || c.alliesNear() > 0 && c.hasLastKnown());
            case RETREAT -> c.playerVisible() && !c.noEscape() && c.distance() < 140;
            case REPOSITION -> c.playerVisible();
            case WAIT -> c.playerVisible();
            case CHASE -> (c.playerVisible() && c.distance() > 260) || (!c.playerVisible() && c.hasLastKnown());
            case AVOID_AREA -> c.insideSlowArea();
            default -> false;
        };
    }

    @Override
    public double baseUtility(Strategy s, AIContext c) {
        return switch (s) {
            case RING -> 0.8 + (c.alliesNear() > 0 ? 0.15 : 0);
            case RETREAT -> 0.7;
            case REPOSITION -> 0.2;
            case WAIT -> 0.35;
            case CHASE -> 0.5;
            case AVOID_AREA -> 0.9;
            default -> 0;
        };
    }

    @Override
    public double adaptiveUtility(Strategy s, AIContext c) {
        return s == Strategy.RETREAT ? Math.min(0.4, c.recentDamage()) : 0;
    }

    @Override
    public double windupSeconds(Strategy s, AIController ctl) {
        return CrackedBell.CHANNEL_SECONDS;
    }

    @Override
    public double recoverySeconds(Strategy s) {
        return 0.8;
    }

    @Override
    public double turnRateDegrees() {
        return 200;
    }

    @Override
    public boolean startSpecial(Strategy s, AIController ctl, AIWorld w) {
        if (s != Strategy.RING) {
            return false;
        }
        CrackedBell bell = (CrackedBell) ctl.getEnemy();
        channeling = true;
        channelTimer = CrackedBell.CHANNEL_SECONDS;
        hpAtStart = bell.getHp();
        bell.setChanneling(true);
        bell.playSpecialAnimation();
        bell.resetAttackCooldown();
        cooldown = CrackedBell.RING_COOLDOWN;
        ctl.setState(AIState.WINDUP);
        ctl.setStrikeStrategy(s);
        return true;
    }

    @Override
    public boolean updateSpecial(AIController ctl, AIWorld w, double dt) {
        cooldown = Math.max(0, cooldown - dt);
        if (!channeling) {
            return false;
        }
        CrackedBell bell = (CrackedBell) ctl.getEnemy();
        boolean broken = !bell.isAlive() || bell.isPostureBroken() || bell.consumeChannelInterrupt()
                || hpAtStart - bell.getHp() >= bell.getMaxHp() * CrackedBell.INTERRUPT_DAMAGE;
        if (broken) {
            channeling = false;
            bell.setChanneling(false);
            interrupted++;
            cooldown = Math.max(cooldown, 4.0);
            ctl.enterRecovery(Strategy.RING, w);
            return false;
        }
        channelTimer -= dt;
        if (channelTimer > 0) {
            return true;
        }
        ring(bell, w);
        channeling = false;
        bell.setChanneling(false);
        ctl.enterRecovery(Strategy.RING, w);
        return false;
    }

    private void ring(CrackedBell bell, AIWorld w) {
        rings++;
        for (Enemy e : w.room().getEnemies()) {
            if (e != bell && e.isAlive() && !e.isStructure() && Math.hypot(e.getCenterX() - bell.getCenterX(),
                    e.getCenterY() - bell.getCenterY()) <= CrackedBell.EMPOWER_RADIUS) {
                e.empower(CrackedBell.EMPOWER_SECONDS);
            }
        }
        w.room().getHazards().add(Hazard.shockwave(bell.getCenterX(), bell.getCenterY() + 4, 10, WAVE_SPEED,
                WAVE_SECONDS, Math.max(1, (int) Math.round(bell.getRangedAttack() * 0.8))));
        ResonanceCircuit circuit = w.room().getCircuit();
        if (circuit != null) {
            ResonanceRelay nearest = null;
            double best = CrackedBell.JAM_RADIUS;
            for (ResonanceRelay r : circuit.getRelays()) {
                double d = Math.hypot(r.getCenterX() - bell.getCenterX(), r.getCenterY() - bell.getCenterY());
                if (d <= best) {
                    best = d;
                    nearest = r;
                }
            }
            if (nearest != null) {
                nearest.jam(CrackedBell.JAM_SECONDS);
                jams++;
            }
        }
    }

    public int getRings() {
        return rings;
    }

    public int getInterrupted() {
        return interrupted;
    }

    public int getJams() {
        return jams;
    }
}
