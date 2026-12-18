package dungeonzero.ai.enemies;

import dungeonzero.ai.behavior.PlayerBehaviorProfile;
import dungeonzero.ai.control.AIController;
import dungeonzero.ai.control.AIWorld;
import dungeonzero.ai.core.AIState;
import dungeonzero.ai.core.Personality;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.AIContext;
import dungeonzero.ai.memory.StrategyHistory;
import dungeonzero.combat.AttackOutcome;
import dungeonzero.entities.DungeonKeeper;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.Projectile;

import java.util.EnumMap;
import java.util.Map;

/**
 * Dungeon Keeper — chefe adaptativo do quinto andar (miniboss). Usa a memória coletiva da masmorra (o que os
 * inimigos dos andares anteriores observaram) como predisposição e passa a confiar mais no que vê na fase 2:
 * <ul>
 *   <li>Fase 1 (100–50%) — O Guardião: golpe horizontal, golpe vertical pesado, investida, onda de impacto,
 *       guarda temporária e contra-ataque quando o jogador insiste de frente. Adaptação moderada.</li>
 *   <li>Fase 2 (abaixo de 50%) — A Fúria do Guardião: combos (investida que termina em onda de impacto),
 *       onda maior, rajadas de projéteis em duas levas, fintas, decisões mais rápidas e adaptação total.
 *       Cada combo deixa a postura exposta (pressão em dobro): é a nova janela de quebra.</li>
 * </ul>
 * Todos os ataques têm aviso (preparação mínima de 0,3 s ou mais), recarga e janela de vulnerabilidade.
 * A dificuldade vem das mecânicas, não da vida: a quebra de postura e os combos abrem janelas de dano.
 */
public final class DungeonKeeperAI extends BaseBehavior {

    public static final double SLAM_RADIUS = 90;
    /** Onda de impacto da fase 2 (ataque em área maior). */
    public static final double FURY_SLAM_RADIUS = 115;
    /** Preparação da onda que encerra o combo da investida (ainda acima do mínimo de reação). */
    public static final double COMBO_SLAM_WINDUP = 0.55;
    /** Tempo extra de postura exposta depois do combo. */
    public static final double COMBO_EXPOSURE = 1.4;
    /** Intervalo entre as duas levas da rajada na fase 2. */
    public static final double SECOND_VOLLEY_DELAY = 0.45;
    public static final double CHARGE_SPEED = 320;
    public static final double CHARGE_SECONDS = 0.7;
    public static final double BOLT_SPEED = 210;

    private static final Strategy[] STRATEGIES = {
            Strategy.CHASE, Strategy.ATTACK, Strategy.HEAVY_ATTACK, Strategy.FEINT, Strategy.COUNTER,
            Strategy.DEFEND, Strategy.SLAM, Strategy.BOLTS, Strategy.CHARGE, Strategy.RETREAT,
            Strategy.REPOSITION, Strategy.WAIT, Strategy.AVOID_AREA
    };
    private static final Personality BIAS = new Personality(0.6, 0.85, 0.6, 0.7, 0.6, 0.3, 0.8);

    private AIController controller;
    private int lastPhase = 1;
    private final Map<Strategy, Integer> phaseFailures = new EnumMap<>(Strategy.class);
    private final Map<Strategy, Integer> phaseSuccesses = new EnumMap<>(Strategy.class);

    private double slamCooldown = 1.5;
    private double boltCooldown = 2.0;
    private double chargeCooldown = 3.0;

    private Strategy special;
    private double castTimer;
    private double dashTimer;
    private double chargeDirX;
    private double chargeDirY;
    private double telegraphTotal;
    private int phaseChanges;
    private double secondVolley;
    private int combos;

    @Override
    public Strategy[] strategies() {
        return STRATEGIES;
    }

    @Override
    public Personality speciesBias() {
        return BIAS;
    }

    @Override
    public int phase(AIController ctl) {
        return ((DungeonKeeper) ctl.getEnemy()).getPhase();
    }

    @Override
    public double adaptationMultiplier(AIController ctl) {
        return phase(ctl) == 1 ? 0.6 : 1.0;
    }

    @Override
    public double decisionIntervalFactor(AIController ctl) {
        return phase(ctl) == 2 ? 0.8 : 1.0;
    }

    @Override
    public PlayerBehaviorProfile combineProfile(PlayerBehaviorProfile prior, PlayerBehaviorProfile witnessed) {
        if (prior.confidence() <= 0) {
            return witnessed;
        }
        double live = lastPhase == 1 ? 0.5 : 0.85;
        return prior.blend(witnessed, live);
    }

    // ---------- pontuação ----------

    @Override
    public boolean isAvailable(Strategy s, AIContext c) {
        int phase = c.phase();
        boolean abandoned = phase >= 2 && s != Strategy.ATTACK && s != Strategy.CHASE && isAbandoned(s);
        if (abandoned) {
            return false;
        }
        return switch (s) {
            case SLAM -> slamCooldown <= 0 && c.playerVisible() && c.canAttack() && c.distance() < 130;
            case BOLTS -> phase >= 2 && boltCooldown <= 0 && c.playerVisible() && c.canAttack();
            case CHARGE -> chargeCooldown <= 0 && c.playerVisible() && c.canAttack()
                    && c.distance() > 90 && c.distance() < 320;
            case FEINT -> phase >= 2 && super.isAvailable(s, c);
            case FLANK -> false;
            default -> super.isAvailable(s, c);
        };
    }

    @Override
    public double baseUtility(Strategy s, AIContext c) {
        double aggressionBonus = c.phase() == 2 && s.isOffensive() ? 0.12 : 0;
        double value = switch (s) {
            case CHASE -> c.inStrikeRange() ? 0.1 : 0.5;
            case ATTACK -> c.inStrikeRange() ? 0.75 : 0.3;
            case HEAVY_ATTACK -> c.inStrikeRange() ? 0.45 : 0.15;
            case SLAM -> c.distance() < 100 ? 0.55 : 0.15;
            case BOLTS -> c.distance() > 110 ? 0.6 : 0.2;
            case CHARGE -> c.distance() > 140 ? 0.55 : 0.25;
            case DEFEND -> c.playerAttackingTowardMe() ? 0.45 : 0.1;
            case COUNTER -> 0.95;
            case FEINT -> 0.15;
            case RETREAT -> c.phase() == 1 ? 0.12 : 0.04;
            case REPOSITION -> 0.12;
            case WAIT -> c.phase() == 1 ? 0.3 : 0.05;
            case AVOID_AREA -> 0.8;
            default -> 0;
        };
        return value + aggressionBonus;
    }

    @Override
    public double adaptiveUtility(Strategy s, AIContext c) {
        PlayerBehaviorProfile p = c.profile();
        double conf = Math.min(1, p.confidence());
        return switch (s) {
            // Agressivo: guarda, contra-ataque e golpe em área quando ele encosta.
            case DEFEND -> conf * p.aggression() * 0.8 + Math.min(0.4, c.frontalPressure() * 0.15);
            case COUNTER -> conf * p.aggression() * 0.5;
            case SLAM -> conf * (p.aggression() * 0.6 + p.defense() * 0.4);
            // Defensivo: golpes pesados e investida (pressão contra quem fica parado bloqueando).
            case HEAVY_ATTACK -> conf * p.defense() * 0.8 + (c.playerBlockingTowardMe() ? 0.4 : 0);
            case CHARGE -> conf * (p.defense() * 0.5 + p.caution() * 0.7);
            // Evasivo ou distante: leque de projéteis cobre as rotas de esquiva; finta contra padrões previsíveis.
            case BOLTS -> conf * (p.evasion() * 0.7 + p.caution() * 0.6);
            case FEINT -> conf * p.evasion() * 0.7 + c.predictionConfidence() * 0.4;
            case ATTACK -> -conf * p.evasion() * 0.3 - (c.playerBlockingTowardMe() ? 0.5 : 0)
                    + (c.playerRecovering() ? 0.4 : 0);
            case WAIT -> conf * p.evasion() * (c.playerRecovering() ? -0.5 : 0.3);
            default -> 0;
        };
    }

    @Override
    public double windupSeconds(Strategy s, AIController ctl) {
        boolean rupture = phase(ctl) == 2;
        return switch (s) {
            case HEAVY_ATTACK -> rupture ? 0.65 : 0.75;
            case FEINT -> 0.28;
            case COUNTER -> 0.35;
            case SLAM -> rupture ? 0.75 : 0.9;
            case BOLTS -> 0.6;
            case CHARGE -> rupture ? 0.65 : 0.8;
            default -> rupture ? 0.42 : 0.5;
        };
    }

    @Override
    public double recoverySeconds(Strategy s) {
        return switch (s) {
            case HEAVY_ATTACK -> 0.7;
            case SLAM, CHARGE -> 0.9;
            case BOLTS -> 0.5;
            case FEINT -> 0.3;
            case COUNTER -> 0.4;
            default -> 0.45;
        };
    }

    @Override
    public double turnRateDegrees() {
        return 180;
    }

    // ---------- execução ----------

    @Override
    public boolean startSpecial(Strategy s, AIController ctl, AIWorld w) {
        controller = ctl;
        DungeonKeeper keeper = (DungeonKeeper) ctl.getEnemy();
        Player player = w.player();
        double cooldownScale = phase(ctl) == 2 ? 0.75 : 1.0;
        switch (s) {
            case SLAM -> {
                if (!w.reservations().tryReserve(keeper)) {
                    return false;
                }
                keeper.setSlamRadius(phase(ctl) == 2 ? FURY_SLAM_RADIUS : SLAM_RADIUS);
                if (!keeper.beginWindup(Enemy.StrikeKind.SLAM, windupSeconds(s, ctl))) {
                    w.reservations().release(keeper);
                    return false;
                }
                slamCooldown = 4.0 * cooldownScale;
                ctl.setState(AIState.WINDUP);
                ctl.setStrikeStrategy(s);
                return true;
            }
            case BOLTS -> {
                special = s;
                castTimer = windupSeconds(s, ctl);
                telegraphTotal = castTimer;
                keeper.setCasting(true);
                keeper.faceToward(player.getCenterX(), player.getCenterY());
                keeper.resetAttackCooldown();
                boltCooldown = 3.5 * cooldownScale;
                ctl.setState(AIState.WINDUP);
                ctl.setStrikeStrategy(s);
                return true;
            }
            case CHARGE -> {
                double dx = player.getCenterX() - keeper.getCenterX();
                double dy = player.getCenterY() - keeper.getCenterY();
                double length = Math.hypot(dx, dy);
                if (length < 1) {
                    return false;
                }
                special = s;
                chargeDirX = dx / length; // direção fixada no início do aviso: a investida não persegue
                chargeDirY = dy / length;
                castTimer = windupSeconds(s, ctl);
                telegraphTotal = castTimer;
                dashTimer = 0;
                keeper.faceToward(player.getCenterX(), player.getCenterY());
                keeper.resetAttackCooldown();
                chargeCooldown = (phase(ctl) == 1 ? 6.0 : 5.0) * cooldownScale;
                ctl.setState(AIState.WINDUP);
                ctl.setStrikeStrategy(s);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    @Override
    public boolean updateSpecial(AIController ctl, AIWorld w, double dt) {
        controller = ctl;
        DungeonKeeper keeper = (DungeonKeeper) ctl.getEnemy();
        slamCooldown = Math.max(0, slamCooldown - dt);
        boltCooldown = Math.max(0, boltCooldown - dt);
        chargeCooldown = Math.max(0, chargeCooldown - dt);
        int phase = keeper.getPhase();
        if (phase > lastPhase) {
            lastPhase = phase;
            phaseChanges++;
            snapshotPhaseHistory(ctl.getMemory().getHistory());
            w.events().onKeeperPhase(ctl, phase);
            ctl.requestDecision();
        }
        w.stats().recordKeeperAdaptation(ctl.getAppliedAdaptation());
        if (secondVolley > 0) {
            secondVolley -= dt;
            if (secondVolley <= 0 && keeper.isAlive() && !keeper.isStunned()) {
                fireBolts(keeper, w, phase); // segunda leva da fase 2: cobre a rota da primeira esquiva
            }
        }
        if (special == null) {
            return false;
        }
        if (castTimer > 0) {
            castTimer -= dt;
            if (castTimer > 0) {
                return true;
            }
            if (special == Strategy.BOLTS) {
                fireBolts(keeper, w, phase);
                if (phase >= 2) {
                    secondVolley = SECOND_VOLLEY_DELAY;
                }
                keeper.setCasting(false);
                special = null;
                ctl.enterRecovery(Strategy.BOLTS, w);
                return false;
            }
            dashTimer = CHARGE_SECONDS;
            keeper.startContactAttack(1.2);
        }
        if (special == Strategy.CHARGE) {
            dashTimer -= dt;
            boolean blocked = w.collision().move(keeper, chargeDirX * CHARGE_SPEED * dt,
                    chargeDirY * CHARGE_SPEED * dt, w.room());
            if (dashTimer > 0 && !blocked) {
                return true;
            }
            boolean resolved = keeper.isContactAttackResolved();
            keeper.endContactAttack();
            special = null;
            if (!resolved) {
                ctl.onAttackOutcome(AttackOutcome.MISSED, w);
            }
            if (phase >= 2 && keeper.isAlive() && !keeper.isStunned() && startComboSlam(keeper, ctl)) {
                return false; // combo: a investida termina numa onda de impacto (a preparação segue o fluxo normal)
            }
            ctl.enterRecovery(Strategy.CHARGE, w);
            return false;
        }
        return false;
    }

    /**
     * Combo da fase 2: logo depois da investida, prepara uma onda de impacto ao redor de si (sem reserva de
     * atacante: é a continuação do mesmo ataque). A postura fica exposta até um pouco depois da onda.
     */
    private boolean startComboSlam(DungeonKeeper keeper, AIController ctl) {
        keeper.setSlamRadius(FURY_SLAM_RADIUS);
        if (!keeper.beginWindup(Enemy.StrikeKind.SLAM, COMBO_SLAM_WINDUP)) {
            return false;
        }
        keeper.exposePosture(COMBO_SLAM_WINDUP + COMBO_EXPOSURE);
        combos++;
        ctl.setState(AIState.WINDUP);
        ctl.setStrikeStrategy(Strategy.SLAM);
        return true;
    }

    /** Leque de cinco projéteis em linha reta, em duas levas (só na fase 2); nenhum persegue o jogador. */
    private void fireBolts(DungeonKeeper keeper, AIWorld w, int phase) {
        Player player = w.player();
        double tx = player.getCenterX();
        double ty = player.getCenterY();
        if (phase >= 2) {
            // Leve antecipação limitada, proporcional à adaptação aplicada.
            double flight = Math.hypot(tx - keeper.getCenterX(), ty - keeper.getCenterY()) / BOLT_SPEED;
            double factor = Math.min(1, controller.getAppliedAdaptation() / 0.7) * 0.6;
            double ox = player.getVelocityX() * flight * factor;
            double oy = player.getVelocityY() * flight * factor;
            double length = Math.hypot(ox, oy);
            double max = w.config().maxLeadPixels() * 0.75;
            if (length > max) {
                ox = ox / length * max;
                oy = oy / length * max;
            }
            tx += ox;
            ty += oy;
        }
        int count = phase >= 2 ? 5 : 3;
        double spread = phase >= 2 ? 0.2 : 0.26;
        double base = Math.atan2(ty - keeper.getCenterY(), tx - keeper.getCenterX());
        int damage = Math.max(1, (int) Math.round(keeper.getAttack() * 0.6));
        for (int i = 0; i < count; i++) {
            double angle = base + (i - (count - 1) / 2.0) * spread;
            w.room().getProjectiles().add(new Projectile(keeper.getCenterX(), keeper.getCenterY() - 6,
                    keeper.getCenterX() + Math.cos(angle) * 100, keeper.getCenterY() - 6 + Math.sin(angle) * 100,
                    BOLT_SPEED, damage, Enemy.nextAttackId(), keeper));
        }
    }

    private void snapshotPhaseHistory(StrategyHistory history) {
        for (Strategy s : STRATEGIES) {
            phaseFailures.put(s, history.failures(s));
            phaseSuccesses.put(s, history.successes(s));
        }
    }

    /** Falhou três vezes nesta fase sem nenhum acerto: o chefe deixa de usá-la até a próxima fase. */
    public boolean isAbandoned(Strategy s) {
        if (controller == null) {
            return false;
        }
        StrategyHistory history = controller.getMemory().getHistory();
        int failures = history.failures(s) - phaseFailures.getOrDefault(s, 0);
        int successes = history.successes(s) - phaseSuccesses.getOrDefault(s, 0);
        return failures >= 3 && successes == 0;
    }

    // ---------- consultas para renderização e diagnóstico ----------

    public boolean isTelegraphingCharge() {
        return special == Strategy.CHARGE && castTimer > 0;
    }

    public boolean isCharging() {
        return special == Strategy.CHARGE && castTimer <= 0 && dashTimer > 0;
    }

    public boolean isCastingBolts() {
        return special == Strategy.BOLTS && castTimer > 0;
    }

    /** Progresso do aviso atual (0 a 1). */
    public double getTelegraphProgress() {
        return telegraphTotal <= 0 ? 0 : 1 - Math.max(0, castTimer) / telegraphTotal;
    }

    public double getChargeDirX() {
        return chargeDirX;
    }

    public double getChargeDirY() {
        return chargeDirY;
    }

    /** Combos (investida + onda) executados. */
    public int getCombos() {
        return combos;
    }

    public int getPhaseChanges() {
        return phaseChanges;
    }

    public int getLastPhase() {
        return lastPhase;
    }

    /** Distância máxima percorrida pela investida (para desenhar a linha de aviso). */
    public static double chargeLength() {
        return CHARGE_SPEED * CHARGE_SECONDS;
    }
}
