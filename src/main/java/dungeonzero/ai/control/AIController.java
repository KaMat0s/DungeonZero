package dungeonzero.ai.control;

import dungeonzero.ai.behavior.BehaviorEvent;
import dungeonzero.ai.behavior.BehaviorPattern;
import dungeonzero.ai.behavior.PlayStyle;
import dungeonzero.ai.behavior.PlayerBehaviorProfile;
import dungeonzero.ai.behavior.PlayerBehaviorTracker;
import dungeonzero.ai.behavior.PlayerSample;
import dungeonzero.ai.core.AIConfig;
import dungeonzero.ai.core.AIState;
import dungeonzero.ai.core.CombatRole;
import dungeonzero.ai.core.Personality;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.coordination.EnemyCoordinator;
import dungeonzero.ai.decision.AIContext;
import dungeonzero.ai.decision.AIDecision;
import dungeonzero.ai.decision.AdaptiveWeightSystem;
import dungeonzero.ai.memory.EnemyMemory;
import dungeonzero.ai.navigation.NavigationPath;
import dungeonzero.combat.AttackOutcome;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.systems.AreaEffectSystem;
import dungeonzero.systems.LineOfSight;
import dungeonzero.utils.GameConfig;

import java.awt.Point;
import java.awt.geom.Point2D;
import java.util.Random;

/**
 * Cérebro de um inimigo: percepção, decisão por utilidade em intervalos e execução por máquina de estados.
 * <p>
 * Separação: a percepção decide o que o inimigo sabe; a {@code UtilityEvaluator} escolhe a estratégia;
 * este controlador a executa (movimento com colisão, preparação de golpes, guarda) e registra o resultado
 * (aprendizado). Movimento e golpes são atualizados todo quadro; decisões só a cada 0,2–0,5 s.
 */
public final class AIController {

    /** Indicadores visuais discretos sobre o inimigo. */
    public enum Indicator { NONE, ALERT, INVESTIGATING, OBSERVING, GUARDING }

    private static final double STRIKE_STOP_DISTANCE = 6;
    private static final double FLANK_DISTANCE = 58;
    private static final double ATTACK_READY_SOON = 0.4;
    private static final double AREA_MARGIN = 16;
    /** Limite de segurança: sem rever o jogador por esse tempo, desiste mesmo a caminho da última posição. */
    private static final double LOSE_TRACK_SECONDS = 20;
    private static final double STUCK_WINDOW = 1.0;
    private static final double STUCK_DISTANCE = 1.5;
    private static final int T = GameConfig.TILE_SIZE;

    private final Enemy enemy;
    private final EnemyBehavior behavior;
    private final Personality personality;
    private final AIConfig config;
    private final EnemyMemory memory = new EnemyMemory();
    private final AdaptiveWeightSystem weights;
    private final PlayerBehaviorTracker witness;
    private final PlayerBehaviorProfile prior;
    private final Random random;

    private AIState state = AIState.PATROL;
    private Strategy strategy = Strategy.PATROL;
    private Strategy strikeStrategy;
    private double strategyTime;
    private double decisionTimer;
    private boolean needDecision = true;
    private double recoveryTimer;
    private double strategyDuration;

    private boolean aware;
    private boolean visible;
    private double spottedTime = -1;
    private double investigateTimer;

    private NavigationPath path;
    private double pathTimer;
    private double targetX;
    private double targetY;
    private boolean moving;
    private double stuckTimer;
    private double stuckRefX;
    private double stuckRefY;
    private int stuckCount;
    private int stuckRecoveries;
    private double unstuckTimer;
    private double unstuckX;
    private double unstuckY;

    private AIDecision lastDecision;
    private CombatRole role = CombatRole.NONE;
    private int flankSide = 1;
    /** Lados das últimas esquivas vistas (1.4: hábito de esquivar sempre para o mesmo lado). */
    private final int[] dodgeSides = new int[DODGE_MEMORY];
    private int dodgeSideIndex;
    private int dodgeSamples;
    public static final int DODGE_MEMORY = 6;
    /** Esquivas do mesmo lado (das últimas {@link #DODGE_MEMORY}) para o hábito contar. */
    public static final int DODGE_HABIT = 4;

    /**
     * Lado para o qual o herói costuma esquivar (+1/-1), ou 0 sem hábito: pelo menos {@link #DODGE_HABIT} das
     * últimas {@link #DODGE_MEMORY} esquivas vistas para o mesmo lado. Só usa esquivas já presenciadas (entregues
     * depois do tempo de reação); a resposta é de posição (o flanco fecha aquele lado), nunca um golpe instantâneo.
     */
    public int dodgeLean() {
        if (dodgeSamples < DODGE_HABIT) {
            return 0;
        }
        int sum = 0;
        int n = Math.min(dodgeSamples, DODGE_MEMORY);
        for (int i = 0; i < n; i++) {
            sum += dodgeSides[i];
        }
        int same = (n + Math.abs(sum)) / 2;
        return same >= DODGE_HABIT ? Integer.signum(sum) : 0;
    }
    /** Aliado frágil protegido (papel PROTECTOR), ou null. */
    private Enemy ward;
    private double feintStart = -1;
    private boolean feintProvokedDodge;
    private double counterReadyTimer;
    private boolean guardedHit;
    private boolean flankHitDuringGuard;
    private boolean damagedDuringRetreat;
    private Indicator indicator = Indicator.NONE;
    private double indicatorTimer;
    private double homeX;
    private double homeY;
    private double patrolTimer;
    private double lastWitnessAttack = -100;
    /** Leitura da arma do jogador (1.3): categoria vista nos golpes e quantos golpes seguidos com ela. */
    private int seenCategory = Integer.MIN_VALUE;
    private int seenSwings;
    private boolean reloadSeen;
    /** Tempo vendo o jogador recarregar a besta: só conta como "viu a recarga" depois do tempo de reação. */
    private double reloadWatch;
    private double lastGuardBreak = -100;
    private int weaponReads;
    private int reportedReads;
    private double lastWitnessDodge = -100;
    private double appliedAdaptation;
    private final double turnRate;

    public AIController(Enemy enemy, EnemyBehavior behavior, Personality personality, AIConfig config,
                        PlayerBehaviorProfile prior, AdaptiveWeightSystem weights, Random random) {
        this.enemy = enemy;
        this.behavior = behavior;
        this.personality = personality;
        this.config = config;
        this.prior = prior;
        this.weights = weights;
        this.random = random;
        this.witness = new PlayerBehaviorTracker(config);
        this.homeX = enemy.getCenterX();
        this.homeY = enemy.getCenterY();
        this.turnRate = Math.toRadians(behavior.turnRateDegrees());
        this.decisionTimer = random.nextDouble() * config.maxDecisionInterval();
    }

    // =====================================================================================
    // Atualização
    // =====================================================================================

    public void update(AIWorld w, double dt) {
        while (reportedReads < weaponReads) {
            reportedReads++;
            w.stats().recordWeaponRead();
        }
        memory.update(dt);
        weights.decay(dt);
        witness.update(dt, w.time());
        strategyTime += dt;
        counterReadyTimer = Math.max(0, counterReadyTimer - dt);
        indicatorTimer = Math.max(0, indicatorTimer - dt);
        if (indicatorTimer == 0 && indicator != Indicator.GUARDING) {
            indicator = Indicator.NONE;
        }
        if (!enemy.isAlive()) {
            state = AIState.DEAD;
            w.reservations().release(enemy);
            return;
        }
        perceive(w, dt);
        reloadWatch = visible && w.player().isReloading() ? reloadWatch + dt : 0;
        reloadSeen = reloadWatch >= config.reactionTime();
        if (enemy.isStunned()) {
            if (state != AIState.STUNNED) {
                w.reservations().release(enemy);
                path = null;
            }
            state = AIState.STUNNED;
            needDecision = true;
            return;
        }
        if (state == AIState.STUNNED) {
            state = AIState.RECOVERY;
            recoveryTimer = 0.1;
        }
        boolean specialBusy = behavior.updateSpecial(this, w, dt);
        if (!specialBusy) {
            advanceCombatStates(w, dt);
        }
        decisionTimer -= dt;
        boolean locked = specialBusy || state == AIState.WINDUP || state == AIState.DEFEND
                || (state == AIState.RECOVERY && recoveryTimer > 0);
        if (!locked && (needDecision || decisionTimer <= 0)) {
            decide(w);
        }
        if (!specialBusy) {
            execute(w, dt);
        } else {
            moving = false;
        }
        detectStuck(w, dt);
    }

    /** Fim de golpe, de finta, de guarda e de recuperação. */
    private void advanceCombatStates(AIWorld w, double dt) {
        if (enemy.consumeFeint()) {
            reward(Strategy.FEINT, feintProvokedDodge, 1.0, w);
            feintStart = -1;
            // A finta é seguida de um golpe real, também anunciado.
            if (w.reservations().holds(enemy) && enemy.beginWindup(Enemy.StrikeKind.NORMAL,
                    behavior.windupSeconds(Strategy.ATTACK, this))) {
                strikeStrategy = Strategy.FEINT;
                state = AIState.WINDUP;
            } else {
                enterRecovery(Strategy.FEINT, w);
            }
            return;
        }
        if (state == AIState.WINDUP && !enemy.isWindingUp() && !enemy.isRanged()) {
            enterRecovery(strikeStrategy, w);
        } else if (state == AIState.DEFEND && !enemy.isGuarding()) {
            reward(Strategy.DEFEND, guardedHit, guardedHit || flankHitDuringGuard ? 1.0 : 0.4, w);
            indicator = Indicator.NONE;
            state = AIState.RECOVERY;
            recoveryTimer = 0.15;
            needDecision = true;
        } else if (state == AIState.RECOVERY) {
            recoveryTimer -= dt;
            if (recoveryTimer <= 0) {
                needDecision = true;
            }
        }
    }

    /** Entra na janela de vulnerabilidade após um ataque e libera a permissão de ataque. */
    public void enterRecovery(Strategy used, AIWorld w) {
        state = AIState.RECOVERY;
        recoveryTimer = behavior.recoverySeconds(used == null ? Strategy.ATTACK : used);
        w.reservations().release(enemy);
        needDecision = true;
    }

    // =====================================================================================
    // Percepção
    // =====================================================================================

    private void perceive(AIWorld w, double dt) {
        Player player = w.player();
        visible = player.isAlive() && w.perception().canSee(enemy, player, w.room(), aware);
        if (visible) {
            memory.setLastKnown(player.getCenterX(), player.getCenterY(), w.time());
            if (!aware) {
                if (spottedTime < 0) {
                    spottedTime = w.time();
                    state = AIState.ALERT;
                    setIndicator(Indicator.ALERT, 0.7);
                }
                // Tempo mínimo de reação antes de agir.
                if (w.time() - spottedTime >= config.reactionTime()) {
                    aware = true;
                    enemy.setAggro(true);
                    needDecision = true;
                }
            }
        } else if (!aware) {
            spottedTime = -1;
            if (enemy.isAggro() && memory.hasLastKnown()) {
                aware = true; // foi atingido: entra em combate e procura de onde veio
                needDecision = true;
            }
        }
        if (aware && !visible && memory.hasLastKnown()
                && w.time() - memory.getLastKnownTime() > LOSE_TRACK_SECONDS) {
            loseTrack();
        }
        if (state != AIState.WINDUP && state != AIState.DEFEND && state != AIState.RECOVERY
                && memory.hasLastKnown() && (visible || state == AIState.INVESTIGATE)) {
            turnToward(memory.getLastKnownX(), memory.getLastKnownY(), dt);
        }
    }

    private void loseTrack() {
        aware = false;
        spottedTime = -1;
        enemy.setAggro(false);
        memory.forgetLastKnown();
        needDecision = true;
    }

    /** Ouviu um som de combate: vai investigar o local (não recebe a posição do jogador). */
    public void hear(double x, double y, double time) {
        if (aware || visible || !enemy.isAlive()) {
            return;
        }
        memory.setLastKnown(x, y, time);
        strategy = Strategy.INVESTIGATE;
        state = AIState.INVESTIGATE;
        investigateTimer = config.investigateSeconds();
        strategyTime = 0;
        path = null;
        setIndicator(Indicator.INVESTIGATING, 1.2);
    }

    private void turnToward(double x, double y, double dt) {
        double desired = Math.atan2(y - enemy.getCenterY(), x - enemy.getCenterX());
        double current = Math.atan2(enemy.getFacingY(), enemy.getFacingX());
        double diff = Math.atan2(Math.sin(desired - current), Math.cos(desired - current));
        double maxStep = turnRate * dt;
        double step = Math.max(-maxStep, Math.min(maxStep, diff));
        double angle = current + step;
        enemy.faceToward(enemy.getCenterX() + Math.cos(angle) * 10, enemy.getCenterY() + Math.sin(angle) * 10);
    }

    // =====================================================================================
    // Decisão
    // =====================================================================================

    private void decide(AIWorld w) {
        needDecision = false;
        decisionTimer = (config.minDecisionInterval()
                + random.nextDouble() * (config.maxDecisionInterval() - config.minDecisionInterval()))
                * behavior.decisionIntervalFactor(this);
        if (!aware) {
            Strategy next = memory.hasLastKnown() ? Strategy.INVESTIGATE : Strategy.PATROL;
            if (next != strategy || state == AIState.ALERT || state == AIState.RECOVERY) {
                startStrategy(next, w);
            }
            return;
        }
        if (!visible && state == AIState.INVESTIGATE) {
            return; // procurando na última posição conhecida: só volta a decidir quando reencontrar o jogador
        }
        boolean currentValid = state != AIState.RECOVERY && state != AIState.ALERT;
        if (currentValid && strategyTime < config.minStateTime() && lastDecision != null && !emergencyPending(w)) {
            return; // permanência mínima na estratégia atual
        }
        AIContext context = buildContext(w);
        PlayStyle style = context.profile().dominant();
        AIDecision decision = w.evaluator().evaluate(behavior, context, personality, weights, style,
                currentValid ? strategy : null, random);
        boolean changed = decision.strategy() != strategy || !currentValid;
        w.stats().recordDecision(decision.strategy(), changed, decision.adapted());
        lastDecision = decision;
        if (decision.strategy() == Strategy.HEAVY_ATTACK && context.playerBlockingTowardMe()) {
            lastGuardBreak = w.time();
        }
        appliedAdaptation = context.adaptation() * context.profile().confidence();
        if (decision.adapted()) {
            w.events().onAdaptedDecision(this);
            if (changed) {
                setIndicator(Indicator.OBSERVING, 0.9);
            }
        }
        BehaviorPattern pattern = context.pattern();
        if (pattern != null && pattern.confidence() >= 0.55
                && !pattern.describe().equals(memory.getObservedPattern())) {
            memory.setObservedPattern(pattern.describe());
            w.events().onPatternRecognized(this, pattern);
        }
        boolean arrived = state == AIState.REPOSITION
                && Math.hypot(targetX - enemy.getCenterX(), targetY - enemy.getCenterY()) < 10;
        if (changed || arrived) {
            startStrategy(decision.strategy(), w); // mesma estratégia com destino alcançado: escolhe novo destino
        }
    }

    private boolean emergencyPending(AIWorld w) {
        return insideArea(w.areas(), enemy.getCenterX(), enemy.getCenterY()) && strategy != Strategy.AVOID_AREA
                || (enemy.getHpRatio() < 0.25 && strategy != Strategy.RETREAT && personality.courage() < 0.5);
    }

    /** Monta o contexto apenas com informação observável. */
    public AIContext buildContext(AIWorld w) {
        Player player = w.player();
        Room room = w.room();
        double px = visible ? player.getCenterX() : memory.getLastKnownX();
        double py = visible ? player.getCenterY() : memory.getLastKnownY();
        double distance = memory.hasLastKnown() || visible ? Math.hypot(px - enemy.getCenterX(), py - enemy.getCenterY())
                : 999;
        boolean inRange = visible && enemy.getStrikeArea().intersects(player.getBounds());
        int alliesNear = 0;
        boolean clustered = false;
        boolean aligned = false;
        for (Enemy other : room.getEnemies()) {
            if (other == enemy || !other.isAlive()) {
                continue;
            }
            double d = other.distanceTo(enemy);
            if (d <= 96) {
                alliesNear++;
            }
            if (d <= 64) {
                clustered = true;
            }
            if (visible && isAligned(px, py, other)) {
                aligned = true;
            }
        }
        boolean blockingTowardMe = visible && player.isBlocking() && facingToward(player.getBlockDirection().getDx(),
                player.getBlockDirection().getDy(), player.getCenterX(), player.getCenterY());
        boolean attackingTowardMe = visible && w.time() - lastWitnessAttack < 0.6
                && facingToward(player.getFacing().getDx(), player.getFacing().getDy(),
                player.getCenterX(), player.getCenterY());
        boolean recovering = visible && (w.time() - lastWitnessAttack < 0.45 || w.time() - lastWitnessDodge < 0.4);
        PlayerBehaviorProfile profile = behavior.combineProfile(prior, witness.profile());
        // Nunca acima do limite do andar: a personalidade e a fase só podem reduzir a influência.
        double adaptation = Math.min(w.adaptationCap(), w.adaptationCap() * personality.adaptationFactor()
                * behavior.adaptationMultiplier(this));
        EnemyCoordinator.Assignment assignment = w.coordinator().get(enemy);
        role = assignment.role();
        ward = assignment.ward();
        if (assignment.flankSide() != 0) {
            flankSide = assignment.flankSide();
        } else if (dodgeLean() != 0 && w.adaptationCap() > 0.2) {
            flankSide = dodgeLean(); // 1.4: o herói sempre esquiva para o mesmo lado — o flanco fecha esse lado
        }
        boolean permission = enemy.isRanged() || w.reservations().canReserve(enemy);
        boolean canGuard = enemy.canGuardAbility() && enemy.getGuardCooldown() <= 0 && !enemy.isGuarding();
        // Corpo a corpo: um golpe que fica pronto em instantes já conta como disponível (aproxima e espera).
        boolean attackSoon = enemy.canAttack() || (!enemy.isRanged() && enemy.isAlive()
                && enemy.getAttackCooldown() <= ATTACK_READY_SOON && !enemy.isWindingUp() && !enemy.isGuarding()
                && !enemy.isStunned());
        return new AIContext(distance, enemy.getHpRatio(), visible, attackSoon, canGuard, inRange, permission,
                role, alliesNear, profile, witness.currentPattern(), witness.dodgeTendency(), blockingTowardMe,
                attackingTowardMe, recovering, memory.getRecentFrontalHits(), memory.getRecentFlankHits(),
                memory.getRecentDamage() / enemy.getMaxHp(), memory.getRecentDodgedByPlayer(),
                insideArea(w.areas(), enemy.getCenterX(), enemy.getCenterY()), aligned, clustered,
                memory.sawRupture(), memory.sawCollapse(), adaptation, memory.hasLastKnown(), counterReadyTimer > 0,
                freeTilesAround(room) < 5, behavior.phase(this), getWeaponStyle(), visible && reloadSeen,
                w.time() - lastGuardBreak < dungeonzero.ai.decision.WeaponAdaptation.GUARD_BREAK_INTERVAL);
    }

    /** Outro inimigo na mesma linha jogador → este inimigo (alvo duplo de um golpe perfurante). */
    private boolean isAligned(double px, double py, Enemy other) {
        double ax = enemy.getCenterX() - px;
        double ay = enemy.getCenterY() - py;
        double bx = other.getCenterX() - px;
        double by = other.getCenterY() - py;
        double lenA = Math.hypot(ax, ay);
        double lenB = Math.hypot(bx, by);
        if (lenA < 1 || lenB < 1 || lenA > 160 || lenB > 160) {
            return false;
        }
        double cross = Math.abs(ax * by - ay * bx) / Math.max(lenA, lenB);
        return cross < 24 && (ax * bx + ay * by) > 0;
    }

    private boolean facingToward(double dirX, double dirY, double fromX, double fromY) {
        double dx = enemy.getCenterX() - fromX;
        double dy = enemy.getCenterY() - fromY;
        double length = Math.hypot(dx, dy);
        return length > 1e-6 && (dx * dirX + dy * dirY) / length >= Math.cos(Math.toRadians(60));
    }

    private int freeTilesAround(Room room) {
        Point tile = new Point((int) Math.floor(enemy.getCenterX() / T), (int) Math.floor(enemy.getCenterY() / T));
        int free = 0;
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                if ((dx != 0 || dy != 0) && !room.isSolid(tile.x + dx, tile.y + dy)) {
                    free++;
                }
            }
        }
        return free;
    }

    // =====================================================================================
    // Início e execução das estratégias
    // =====================================================================================

    private void startStrategy(Strategy next, AIWorld w) {
        if (!next.isOffensive() && next != Strategy.CHASE) {
            w.reservations().release(enemy);
        }
        strategy = next;
        strategyTime = 0;
        path = null;
        moving = false;
        if (behavior.startSpecial(next, this, w)) {
            strikeStrategy = next;
            return;
        }
        Player player = w.player();
        switch (next) {
            case PATROL -> {
                state = AIState.PATROL;
                patrolTimer = 0;
            }
            case INVESTIGATE -> {
                state = AIState.INVESTIGATE;
                investigateTimer = config.investigateSeconds();
                setIndicator(Indicator.INVESTIGATING, 1.2);
            }
            case CHASE -> state = AIState.CHASE;
            case ATTACK, HEAVY_ATTACK, FEINT, COUNTER -> {
                state = AIState.CHASE;
                strikeStrategy = next;
                memory.recordApproach();
            }
            case FLANK -> {
                state = AIState.FLANK;
                strikeStrategy = Strategy.FLANK;
                strategyDuration = 2.4;
            }
            case DEFEND -> {
                if (enemy.startGuard(player.getCenterX(), player.getCenterY(), 1.0, 3.0)) {
                    state = AIState.DEFEND;
                    guardedHit = false;
                    flankHitDuringGuard = false;
                    setIndicator(Indicator.GUARDING, 1.0);
                } else {
                    strategy = Strategy.CHASE;
                    state = AIState.CHASE;
                }
            }
            case RETREAT -> {
                state = AIState.RETREAT;
                strategyDuration = 0.9 + personality.patience() * 0.6;
                damagedDuringRetreat = false;
                Point2D.Double away = pointAwayFrom(player.getCenterX(), player.getCenterY(), 140, w);
                targetX = away.x;
                targetY = away.y;
            }
            case REPOSITION, AVOID_AREA, WAIT -> {
                state = AIState.REPOSITION;
                strategyDuration = next == Strategy.WAIT ? 0.6 + personality.patience() * 0.6 : 2.5;
                Point2D.Double target = next == Strategy.AVOID_AREA ? pointOutsideAreas(w)
                        : next == Strategy.WAIT ? (protecting() ? interposePoint(w) : strafePoint(w))
                        : behavior.repositionTarget(this, w);
                if (target == null) {
                    target = spreadPoint(w);
                }
                targetX = target.x;
                targetY = target.y;
            }
            default -> state = AIState.CHASE;
        }
    }

    private void execute(AIWorld w, double dt) {
        Player player = w.player();
        moving = false;
        switch (state) {
            case PATROL -> {
                patrolTimer -= dt;
                if (patrolTimer <= 0) {
                    patrolTimer = 2.0 + random.nextDouble() * 1.5;
                    targetX = homeX + (random.nextDouble() * 2 - 1) * 2.5 * T;
                    targetY = homeY + (random.nextDouble() * 2 - 1) * 2.5 * T;
                }
                moveTo(targetX, targetY, 0.35, w, dt);
            }
            case INVESTIGATE -> {
                double lx = memory.getLastKnownX();
                double ly = memory.getLastKnownY();
                if (Math.hypot(lx - enemy.getCenterX(), ly - enemy.getCenterY()) > 20) {
                    moveTo(lx, ly, 0.8, w, dt);
                } else {
                    investigateTimer -= dt;
                    if (investigateTimer <= 0) {
                        loseTrack();
                    } else {
                        moveTo(lx + Math.cos(w.time() * 1.7) * 30, ly + Math.sin(w.time() * 1.3) * 30, 0.5, w, dt);
                    }
                }
            }
            case CHASE -> executeChase(w, dt, player);
            case FLANK -> executeFlank(w, dt, player);
            case RETREAT -> {
                moveTo(targetX, targetY, 1.0, w, dt);
                if (strategyTime >= strategyDuration) {
                    reward(Strategy.RETREAT, !damagedDuringRetreat, 0.5, w);
                    needDecision = true;
                    strategy = Strategy.CHASE;
                    state = AIState.CHASE;
                }
            }
            case REPOSITION -> {
                boolean arrived = Math.hypot(targetX - enemy.getCenterX(), targetY - enemy.getCenterY()) < 10;
                if (!arrived) {
                    moveTo(targetX, targetY, strategy == Strategy.WAIT ? 0.5 : 0.9, w, dt);
                }
                if (arrived || strategyTime >= strategyDuration) {
                    needDecision = true;
                }
            }
            default -> {
                // ALERT, WINDUP, DEFEND, RECOVERY: parado (preparação e vulnerabilidade visíveis).
            }
        }
    }

    private void executeChase(AIWorld w, double dt, Player player) {
        if (!visible) {
            if (memory.hasLastKnown()) {
                moveTo(memory.getLastKnownX(), memory.getLastKnownY(), 1.0, w, dt);
                if (Math.hypot(memory.getLastKnownX() - enemy.getCenterX(),
                        memory.getLastKnownY() - enemy.getCenterY()) < 20) {
                    strategy = Strategy.INVESTIGATE;
                    state = AIState.INVESTIGATE;
                    investigateTimer = config.investigateSeconds();
                    setIndicator(Indicator.INVESTIGATING, 1.2);
                }
            }
            return;
        }
        boolean offensive = strategy == Strategy.ATTACK || strategy == Strategy.HEAVY_ATTACK
                || strategy == Strategy.FEINT || strategy == Strategy.COUNTER;
        boolean inRange = enemy.getStrikeArea().intersects(player.getBounds());
        if (offensive && inRange && enemy.canAttack()) {
            if (w.reservations().tryReserve(enemy)) {
                beginStrike(strategy, w);
                return;
            }
            needDecision = true; // sem permissão: aguarda a vez
            return;
        }
        if (offensive && !enemy.canAttack() && inRange) {
            return;
        }
        if (enemy.distanceTo(player) > STRIKE_STOP_DISTANCE) {
            moveTo(player.getCenterX(), player.getCenterY(), 1.0, w, dt);
        }
    }

    private void executeFlank(AIWorld w, double dt, Player player) {
        if (!visible) {
            state = AIState.CHASE;
            return;
        }
        // Lado oposto à frente do jogador (fora do arco de bloqueio), sem ocupar as costas.
        double fx = player.isBlocking() ? player.getBlockDirection().getDx() : player.getFacing().getDx();
        double fy = player.isBlocking() ? player.getBlockDirection().getDy() : player.getFacing().getDy();
        double sideX = -fy * flankSide;
        double sideY = fx * flankSide;
        double tx = player.getCenterX() + sideX * FLANK_DISTANCE * 0.6;
        double ty = player.getCenterY() + sideY * FLANK_DISTANCE * 0.6;
        boolean inRange = enemy.getStrikeArea().intersects(player.getBounds());
        boolean outsideFront = !facingToward(fx, fy, player.getCenterX(), player.getCenterY());
        if (inRange && outsideFront && enemy.canAttack() && w.reservations().tryReserve(enemy)) {
            beginStrike(Strategy.FLANK, w);
            return;
        }
        if (strategyTime > strategyDuration) {
            if (inRange && enemy.canAttack() && w.reservations().tryReserve(enemy)) {
                beginStrike(Strategy.FLANK, w);
            } else {
                reward(Strategy.FLANK, false, 0.4, w);
                needDecision = true;
                state = AIState.CHASE;
                strategy = Strategy.CHASE;
            }
            return;
        }
        moveTo(tx, ty, 1.1, w, dt);
    }

    private void beginStrike(Strategy used, AIWorld w) {
        Enemy.StrikeKind kind = switch (used) {
            case HEAVY_ATTACK -> Enemy.StrikeKind.HEAVY;
            case FEINT -> Enemy.StrikeKind.FEINT;
            default -> Enemy.StrikeKind.NORMAL;
        };
        if (enemy.beginWindup(kind, behavior.windupSeconds(used, this))) {
            strikeStrategy = used;
            state = AIState.WINDUP;
            if (kind == Enemy.StrikeKind.FEINT) {
                feintStart = w.time();
                feintProvokedDodge = false;
            }
        } else {
            w.reservations().release(enemy);
        }
    }

    // =====================================================================================
    // Movimento
    // =====================================================================================

    /**
     * Move em direção ao alvo: em linha reta quando há visão livre e nenhuma área perigosa no caminho;
     * caso contrário, segue um caminho A* reaproveitado e recalculado em intervalos.
     */
    public void moveTo(double tx, double ty, double speedFactor, AIWorld w, double dt) {
        double ex = enemy.getCenterX();
        double ey = enemy.getCenterY();
        if (unstuckTimer > 0) {
            unstuckTimer -= dt;
            step(unstuckX, unstuckY, speedFactor, w, dt);
            return;
        }
        boolean direct = LineOfSight.isClear(w.room(), ex, ey, tx, ty) && !segmentCrossesArea(ex, ey, tx, ty, w.areas())
                && !insideArea(w.areas(), ex, ey);
        double gx = tx;
        double gy = ty;
        if (!direct) {
            pathTimer -= dt;
            boolean targetMoved = path != null && Math.hypot(path.getTargetX() - tx, path.getTargetY() - ty) > 48;
            if ((path == null || path.isFinished() || pathTimer <= 0 || targetMoved) && w.navigation().hasBudget()) {
                NavigationPath fresh = w.navigation().findPath(w.room(), ex, ey, tx, ty, w.areas());
                if (fresh != null) {
                    path = fresh;
                    pathTimer = config.minPathInterval()
                            + random.nextDouble() * (config.maxPathInterval() - config.minPathInterval());
                }
            }
            if (path != null) {
                path.advanceIfReached(ex, ey, 6);
                Point2D.Double next = path.current();
                if (next != null) {
                    gx = next.x;
                    gy = next.y;
                } else if (!path.isComplete()) {
                    return; // destino inalcançável: parou no ponto alcançável mais próximo
                }
            }
        } else {
            path = null;
        }
        step(gx - ex, gy - ey, speedFactor, w, dt);
    }

    private void step(double dx, double dy, double speedFactor, AIWorld w, double dt) {
        double length = Math.hypot(dx, dy);
        if (length < 0.5) {
            return;
        }
        moving = true;
        if (!aware) {
            turnToward(enemy.getCenterX() + dx, enemy.getCenterY() + dy, dt);
        }
        double distance = Math.min(length, enemy.getEffectiveSpeed() * speedFactor * dt);
        w.collision().move(enemy, dx / length * distance, dy / length * distance, w.room());
    }

    /** Detecta inimigo preso e reage: recalcula, desvia lateralmente e, se persistir, muda de posição. */
    private void detectStuck(AIWorld w, double dt) {
        if (!moving) {
            stuckTimer = 0;
            stuckRefX = enemy.getX();
            stuckRefY = enemy.getY();
            return;
        }
        stuckTimer += dt;
        if (stuckTimer < STUCK_WINDOW) {
            return;
        }
        double moved = Math.hypot(enemy.getX() - stuckRefX, enemy.getY() - stuckRefY);
        stuckTimer = 0;
        stuckRefX = enemy.getX();
        stuckRefY = enemy.getY();
        if (moved >= STUCK_DISTANCE) {
            stuckCount = 0;
            return;
        }
        stuckCount++;
        stuckRecoveries++;
        path = null;
        pathTimer = 0;
        double angle = random.nextDouble() * Math.PI * 2;
        unstuckX = Math.cos(angle);
        unstuckY = Math.sin(angle);
        unstuckTimer = 0.35;
        if (stuckCount >= 3) {
            stuckCount = 0;
            startStrategy(Strategy.REPOSITION, w);
        }
    }

    // =====================================================================================
    // Pontos de destino
    // =====================================================================================

    private Point2D.Double pointAwayFrom(double fromX, double fromY, double distance, AIWorld w) {
        double ex = enemy.getCenterX();
        double ey = enemy.getCenterY();
        double dx = ex - fromX;
        double dy = ey - fromY;
        double length = Math.hypot(dx, dy);
        if (length < 1e-6) {
            dx = 1;
            dy = 0;
            length = 1;
        }
        Point2D.Double best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int i = -3; i <= 3; i++) {
            double angle = Math.atan2(dy, dx) + i * 0.35;
            double x = ex + Math.cos(angle) * distance;
            double y = ey + Math.sin(angle) * distance;
            Point tile = new Point((int) Math.floor(x / T), (int) Math.floor(y / T));
            if (w.room().isSolid(tile.x, tile.y)) {
                continue;
            }
            double score = Math.hypot(x - fromX, y - fromY) - Math.abs(i) * 6;
            if (score > bestScore) {
                bestScore = score;
                best = new Point2D.Double(x, y);
            }
        }
        return best != null ? best : new Point2D.Double(ex + dx / length * 40, ey + dy / length * 40);
    }

    /** Ponto que afasta este inimigo dos aliados (contra golpes em linha e em área). */
    public Point2D.Double spreadPoint(AIWorld w) {
        double sx = 0;
        double sy = 0;
        for (Enemy other : w.room().getEnemies()) {
            if (other != enemy && other.isAlive() && other.distanceTo(enemy) < 120) {
                double dx = enemy.getCenterX() - other.getCenterX();
                double dy = enemy.getCenterY() - other.getCenterY();
                double len = Math.max(1, Math.hypot(dx, dy));
                sx += dx / len;
                sy += dy / len;
            }
        }
        Player p = w.player();
        if (Math.hypot(sx, sy) < 0.1) {
            double dx = enemy.getCenterX() - p.getCenterX();
            double dy = enemy.getCenterY() - p.getCenterY();
            sx = -dy;
            sy = dx;
        }
        double len = Math.max(1e-6, Math.hypot(sx, sy));
        double x = enemy.getCenterX() + sx / len * 56;
        double y = enemy.getCenterY() + sy / len * 56;
        if (w.room().isSolid((int) Math.floor(x / T), (int) Math.floor(y / T))) {
            return pointAwayFrom(p.getCenterX(), p.getCenterY(), 60, w);
        }
        return new Point2D.Double(x, y);
    }

    private boolean protecting() {
        return role == CombatRole.PROTECTOR && ward != null && ward.isAlive();
    }

    /** Ponto entre o aliado protegido e o jogador (45% do caminho a partir do aliado). */
    private Point2D.Double interposePoint(AIWorld w) {
        Player p = w.player();
        double x = ward.getCenterX() + (p.getCenterX() - ward.getCenterX()) * 0.45;
        double y = ward.getCenterY() + (p.getCenterY() - ward.getCenterY()) * 0.45;
        if (w.room().isSolid((int) Math.floor(x / T), (int) Math.floor(y / T))) {
            return null;
        }
        return new Point2D.Double(x, y);
    }

    /** Aliado protegido no momento (ou null). */
    public Enemy getWard() {
        return protecting() ? ward : null;
    }

    private Point2D.Double strafePoint(AIWorld w) {
        Player p = w.player();
        double dx = enemy.getCenterX() - p.getCenterX();
        double dy = enemy.getCenterY() - p.getCenterY();
        double length = Math.max(1e-6, Math.hypot(dx, dy));
        double keep = Math.max(70, length);
        double angle = Math.atan2(dy, dx) + flankSide * 0.5;
        return new Point2D.Double(p.getCenterX() + Math.cos(angle) * keep, p.getCenterY() + Math.sin(angle) * keep);
    }

    private Point2D.Double pointOutsideAreas(AIWorld w) {
        Point tile = new Point((int) Math.floor(enemy.getCenterX() / T), (int) Math.floor(enemy.getCenterY() / T));
        Point2D.Double best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int dy = -4; dy <= 4; dy++) {
            for (int dx = -4; dx <= 4; dx++) {
                int c = tile.x + dx;
                int r = tile.y + dy;
                double x = c * T + T / 2.0;
                double y = r * T + T / 2.0;
                if (w.room().isSolid(c, r) || insideArea(w.areas(), x, y, AREA_MARGIN)) {
                    continue;
                }
                double d = Math.hypot(x - enemy.getCenterX(), y - enemy.getCenterY());
                if (d < bestDistance) {
                    bestDistance = d;
                    best = new Point2D.Double(x, y);
                }
            }
        }
        return best;
    }

    private static boolean insideArea(AreaEffectSystem areas, double x, double y) {
        return insideArea(areas, x, y, 0);
    }

    /** Ponto dentro de alguma área (com margem extra para o corpo do inimigo ficar inteiro fora). */
    private static boolean insideArea(AreaEffectSystem areas, double x, double y, double margin) {
        if (areas == null) {
            return false;
        }
        for (AreaEffectSystem.AreaEffect a : areas.getAreas()) {
            if (Math.hypot(x - a.getX(), y - a.getY()) <= a.getRadius() + margin) {
                return true;
            }
        }
        return false;
    }

    private static boolean segmentCrossesArea(double x0, double y0, double x1, double y1, AreaEffectSystem areas) {
        if (areas == null) {
            return false;
        }
        for (AreaEffectSystem.AreaEffect a : areas.getAreas()) {
            double dx = x1 - x0;
            double dy = y1 - y0;
            double len2 = dx * dx + dy * dy;
            double t = len2 < 1e-9 ? 0 : Math.max(0, Math.min(1, ((a.getX() - x0) * dx + (a.getY() - y0) * dy) / len2));
            if (Math.hypot(x0 + dx * t - a.getX(), y0 + dy * t - a.getY()) <= a.getRadius()) {
                return true;
            }
        }
        return false;
    }

    // =====================================================================================
    // Aprendizado e eventos
    // =====================================================================================

    /** Resultado de um ataque deste inimigo. */
    public void onAttackOutcome(AttackOutcome outcome, AIWorld w) {
        Strategy used = strikeStrategy == null ? Strategy.ATTACK : strikeStrategy;
        switch (outcome) {
            case HIT -> {
                memory.recordAttackLanded();
                reward(used, true, 1.0, w);
            }
            case BLOCKED -> {
                memory.recordAttackBlocked();
                reward(used, false, 1.0, w);
            }
            case DODGED -> {
                memory.recordAttackDodged();
                reward(used, false, 1.0, w);
            }
            case MISSED -> {
                memory.recordAttackMissed();
                reward(used, false, 0.5, w);
            }
            case IGNORED -> {
                // Jogador ainda invulnerável por outro golpe: sem aprendizado.
            }
        }
    }

    /** O jogador acertou este inimigo. */
    public void onDamaged(int damage, double fromX, double fromY) {
        double dx = fromX - enemy.getCenterX();
        double dy = fromY - enemy.getCenterY();
        double length = Math.hypot(dx, dy);
        boolean frontal = length < 1e-6 || (dx * enemy.getFacingX() + dy * enemy.getFacingY()) / length
                >= Math.cos(Math.toRadians(60));
        memory.recordHitReceived(damage, frontal);
        if (state == AIState.DEFEND && !frontal) {
            flankHitDuringGuard = true;
        }
        if (state == AIState.RETREAT) {
            damagedDuringRetreat = true;
        }
        needDecision = needDecision || memory.getRecentDamage() > enemy.getMaxHp() * 0.3;
    }

    /** Estilo da arma do jogador reconhecido (só depois de ver golpes suficientes com a mesma arma). */
    public dungeonzero.ai.behavior.WeaponStyle getWeaponStyle() {
        if (seenSwings < dungeonzero.ai.behavior.WeaponStyle.SWINGS_TO_RECOGNIZE) {
            return dungeonzero.ai.behavior.WeaponStyle.UNKNOWN;
        }
        return seenCategory < 0 ? dungeonzero.ai.behavior.WeaponStyle.BALANCED
                : dungeonzero.ai.behavior.WeaponStyle.of(dungeonzero.items.WeaponCategory.values()[seenCategory]);
    }

    public boolean isReloadSeen() {
        return reloadSeen;
    }

    /** Vezes em que este inimigo reconheceu a arma do jogador. */
    public int getWeaponReads() {
        return weaponReads;
    }

    /** A guarda defendeu um golpe: contra-ataque disponível por um instante. */
    public void onGuarded(AIWorld w) {
        guardedHit = true;
        counterReadyTimer = 0.8;
        w.events().onGuardSuccess(this);
    }

    /** Evento do jogador presenciado por este inimigo (entregue após o tempo de reação). */
    public void witness(BehaviorEvent event) {
        witness.record(event);
        if (event.type() == BehaviorEvent.Type.ATTACK) {
            lastWitnessAttack = event.time();
        } else if (event.type() == BehaviorEvent.Type.WEAPON_SEEN) {
            int category = (int) event.value();
            if (category == seenCategory) {
                seenSwings++;
                if (seenSwings == dungeonzero.ai.behavior.WeaponStyle.SWINGS_TO_RECOGNIZE) {
                    weaponReads++;
                }
            } else {
                seenCategory = category;
                seenSwings = 1; // arma nova: precisa ver de novo
            }
        } else if (event.type() == BehaviorEvent.Type.DODGE) {
            lastWitnessDodge = event.time();
            if (event.value() != 0) {
                dodgeSides[dodgeSideIndex++ % dodgeSides.length] = (int) event.value();
                dodgeSamples++;
            }
            if (feintStart >= 0 && event.time() - feintStart <= 0.6) {
                feintProvokedDodge = true;
            }
        } else if (event.type() == BehaviorEvent.Type.SPECIAL_USED && event.combination() != null) {
            switch (event.combination()) {
                case CRIMSON_RUPTURE -> memory.observeAbility("rupture", event.time());
                case TITANIC_COLLAPSE -> memory.observeAbility("collapse", event.time());
                case GLACIAL_VEIL -> memory.observeAbility("veil", event.time());
            }
        }
    }

    /** Amostra de movimento presenciada. */
    public void witnessSample(double dt, PlayerSample sample) {
        if (visible) {
            witness.tick(dt, sample);
        }
    }

    private void reward(Strategy used, boolean success, double intensity, AIWorld w) {
        PlayStyle style = behavior.combineProfile(prior, witness.profile()).dominant();
        weights.reward(used, style, success, intensity);
        memory.getHistory().record(used, success);
        w.stats().recordOutcome(success);
    }

    private void setIndicator(Indicator value, double seconds) {
        indicator = value;
        indicatorTimer = seconds;
    }

    // =====================================================================================
    // Consultas (diagnóstico, renderização, testes)
    // =====================================================================================

    public Enemy getEnemy() {
        return enemy;
    }

    public EnemyBehavior getBehavior() {
        return behavior;
    }

    public Personality getPersonality() {
        return personality;
    }

    public EnemyMemory getMemory() {
        return memory;
    }

    public AdaptiveWeightSystem getWeights() {
        return weights;
    }

    public PlayerBehaviorTracker getWitness() {
        return witness;
    }

    public PlayerBehaviorProfile getPrior() {
        return prior;
    }

    public AIState getState() {
        return state;
    }

    /** Altera o estado de execução (usado pelos comportamentos próprios das espécies). */
    public void setState(AIState state) {
        this.state = state;
    }

    public Strategy getStrategy() {
        return strategy;
    }

    public Strategy getStrikeStrategy() {
        return strikeStrategy;
    }

    public void setStrikeStrategy(Strategy strategy) {
        this.strikeStrategy = strategy;
    }

    public AIDecision getLastDecision() {
        return lastDecision;
    }

    public CombatRole getRole() {
        return role;
    }

    public boolean isAware() {
        return aware;
    }

    public boolean isVisible() {
        return visible;
    }

    public NavigationPath getPath() {
        return path;
    }

    public Indicator getIndicator() {
        return enemy.isGuarding() ? Indicator.GUARDING : indicator;
    }

    public double getAppliedAdaptation() {
        return appliedAdaptation;
    }

    public int getStuckRecoveries() {
        return stuckRecoveries;
    }

    public Random getRandom() {
        return random;
    }

    public void requestDecision() {
        needDecision = true;
    }

    /** Força o estado de alerta conhecido (testes de cenário e sons de combate do chefe). */
    public void becomeAware(double x, double y, double time) {
        memory.setLastKnown(x, y, time);
        aware = true;
        enemy.setAggro(true);
        needDecision = true;
    }
}
