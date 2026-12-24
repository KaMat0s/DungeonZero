package dungeonzero.ai;

import dungeonzero.ai.behavior.BehaviorEvent;
import dungeonzero.ai.behavior.BehaviorPattern;
import dungeonzero.ai.behavior.PlayStyle;
import dungeonzero.ai.behavior.PlayerBehaviorProfile;
import dungeonzero.ai.behavior.PlayerBehaviorTracker;
import dungeonzero.ai.behavior.PlayerSample;
import dungeonzero.ai.control.AIController;
import dungeonzero.ai.control.AIEvents;
import dungeonzero.ai.control.AIWorld;
import dungeonzero.ai.control.EnemyBehavior;
import dungeonzero.ai.coordination.AttackReservationSystem;
import dungeonzero.ai.coordination.EnemyCoordinator;
import dungeonzero.ai.core.AIConfig;
import dungeonzero.ai.core.AIState;
import dungeonzero.ai.core.AIStatistics;
import dungeonzero.ai.core.Personality;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.AdaptiveWeightSystem;
import dungeonzero.ai.decision.UtilityEvaluator;
import dungeonzero.ai.enemies.AxiomaAI;
import dungeonzero.ai.enemies.BellAI;
import dungeonzero.ai.enemies.BellowsAI;
import dungeonzero.ai.enemies.CrawlerAI;
import dungeonzero.ai.enemies.DesecratedKnightAI;
import dungeonzero.ai.enemies.DungeonKeeperAI;
import dungeonzero.ai.enemies.FungalKeeperAI;
import dungeonzero.ai.enemies.MalakarAI;
import dungeonzero.ai.enemies.GoblinArcherAI;
import dungeonzero.ai.enemies.GolemAI;
import dungeonzero.ai.enemies.KnightAI;
import dungeonzero.ai.enemies.MirrorAI;
import dungeonzero.ai.enemies.SentinelAI;
import dungeonzero.ai.enemies.SkeletonAI;
import dungeonzero.ai.enemies.SlimeAI;
import dungeonzero.ai.enemies.StalkerAI;
import dungeonzero.ai.enemies.VoidCasterAI;
import dungeonzero.ai.enemies.VarkosAI;
import dungeonzero.ai.enemies.WeaverAI;
import dungeonzero.ai.memory.DungeonMemory;
import dungeonzero.ai.memory.StrategyHistory;
import dungeonzero.ai.navigation.NavigationSystem;
import dungeonzero.ai.perception.PerceptionSystem;
import dungeonzero.combat.AttackOutcome;
import dungeonzero.combat.ResonanceCombination;
import dungeonzero.combat.ResonanceType;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.DungeonKeeper;
import dungeonzero.entities.EliteModifier;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.GoblinArcher;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import dungeonzero.entities.caverns.CorruptedGolem;
import dungeonzero.entities.caverns.DesecratedKnight;
import dungeonzero.entities.caverns.FungalKeeper;
import dungeonzero.entities.caverns.Malakar;
import dungeonzero.entities.caverns.CorruptedKnight;
import dungeonzero.entities.caverns.CorruptedStalker;
import dungeonzero.entities.caverns.CrystalCrawler;
import dungeonzero.entities.caverns.CrystalSentinel;
import dungeonzero.entities.caverns.VoidCaster;
import dungeonzero.systems.AreaEffectSystem;
import dungeonzero.systems.CollisionSystem;
import dungeonzero.systems.LineOfSight;
import dungeonzero.utils.GameConfig;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Fachada da inteligência artificial adaptativa: cria e atualiza os controladores dos inimigos,
 * observa o jogador (somente estado e eventos reais do jogo, nunca a entrada do teclado), distribui o que
 * cada inimigo presenciou após o tempo de reação e consolida a memória coletiva ao fim de cada combate.
 * <p>
 * Níveis de memória:
 * <ul>
 *   <li>Imediata (≈10 s): padrões recentes de cada observador.</li>
 *   <li>Individual: o que cada inimigo presenciou; descartada quando ele morre.</li>
 *   <li>Coletiva ({@link DungeonMemory}): atualizada só ao fim de cada combate, preservada entre andares e
 *       zerada em um novo jogo. Nada é gravado em disco.</li>
 * </ul>
 */
public final class AISystem {

    private static final int T = GameConfig.TILE_SIZE;

    private final AIConfig config;
    private final CollisionSystem collision;
    private final PerceptionSystem perception = new PerceptionSystem();
    private final NavigationSystem navigation;
    private final AttackReservationSystem reservations;
    /** Ecos de combate do jogador (compartilhados pelo Espelho de Mercúrio e por Axioma). */
    private final dungeonzero.combat.CombatEchoSystem echoes = new dungeonzero.combat.CombatEchoSystem();
    private final EnemyCoordinator coordinator = new EnemyCoordinator();
    private final UtilityEvaluator evaluator;
    private final AINotices notices = new AINotices();
    private final Map<Enemy, AIController> controllers = new IdentityHashMap<>();
    private final List<Pending> pending = new ArrayList<>();
    private final Events events = new Events();

    private Random random;
    private DungeonMemory dungeonMemory;
    private PlayerBehaviorTracker tracker;
    private AIStatistics stats;
    private StrategyHistory combatHistory;
    private Room currentRoom;
    private Player lastPlayer;
    private int floor = 1;
    private double time;
    private boolean combatActive;
    private PlayStyle lastDominant = PlayStyle.UNKNOWN;

    private boolean prevAttacking;
    private boolean prevDodging;
    private boolean prevBlocking;
    private long eventCounter;
    private long swingId;
    private int recentAdaptedSuccesses;
    private double adaptedWindowStart;

    private int adaptedDecisions;
    private int leadShots;
    private int guardSuccesses;

    private double lastFrameMillis;
    private double averageFrameMillis;
    private double maxFrameMillis;
    private long frames;

    public AISystem(long seed, CollisionSystem collision) {
        this(seed, AIConfig.DEFAULT, collision);
    }

    public AISystem(long seed, AIConfig config, CollisionSystem collision) {
        this.config = config;
        this.collision = collision;
        this.navigation = new NavigationSystem(config.maxPathSearchesPerFrame());
        this.reservations = new AttackReservationSystem();
        this.reservations.setLimit(config.baseMeleeAttackers());
        this.evaluator = new UtilityEvaluator(config);
        newGame(seed);
    }

    // =====================================================================================
    // Ciclo de vida
    // =====================================================================================

    /** Novo jogo: toda a memória (inclusive a coletiva) é descartada. */
    public void newGame(long seed) {
        random = new Random(seed ^ 0x5DEECE66DL);
        dungeonMemory = new DungeonMemory();
        tracker = new PlayerBehaviorTracker(config);
        stats = new AIStatistics();
        combatHistory = new StrategyHistory();
        controllers.clear();
        pending.clear();
        reservations.clear();
        coordinator.clear();
        notices.reset();
        currentRoom = null;
        floor = 1;
        time = 0;
        combatActive = false;
        lastDominant = PlayStyle.UNKNOWN;
        prevAttacking = false;
        prevDodging = false;
        prevBlocking = false;
        recentAdaptedSuccesses = 0;
        adaptedDecisions = 0;
        leadShots = 0;
        guardSuccesses = 0;
        lastFrameMillis = 0;
        averageFrameMillis = 0;
        maxFrameMillis = 0;
        frames = 0;
    }

    /** Novo andar: o combate atual é consolidado; a memória coletiva é preservada. */
    public void setFloor(int floorNumber) {
        endCombat();
        controllers.clear();
        pending.clear();
        reservations.clear();
        coordinator.clear();
        currentRoom = null;
        floor = Math.max(1, floorNumber);
        notices.newFloor();
    }

    // =====================================================================================
    // Partida salva: memória adaptativa e estado de cada inimigo
    // =====================================================================================

    private static final java.util.Set<Class<?>> MEMORY_PARTS = java.util.Set.of(DungeonMemory.class,
            StrategyHistory.class, PlayerBehaviorTracker.class, AIStatistics.class);

    /**
     * Grava a memória adaptativa: o que a masmorra aprendeu sobre o jogador (perfil, estratégias que funcionaram,
     * habilidades vistas), o combate em andamento (contagens do rastreador) e as estatísticas da IA.
     */
    public void exportMemory(java.util.Properties out) {
        dungeonzero.utils.FieldState.export(this, "ai.", out, MEMORY_PARTS);
    }

    /** Restaura a memória gravada (depois de {@link #newGame} e {@link #setFloor}). */
    public void importMemory(java.util.Properties in) {
        int keepFloor = floor;
        dungeonzero.utils.FieldState.restore(this, "ai.", in, MEMORY_PARTS);
        floor = keepFloor;
        currentRoom = null; // a sala é reconhecida no próximo quadro
    }

    /**
     * Grava o estado de um inimigo: o próprio inimigo (vida, postura, preparação, tempos de recarga, elite…), o
     * controlador (estado, estratégia, pesos aprendidos) e o comportamento da espécie (fase vista, recargas
     * especiais, cristais invocados…).
     */
    public void exportEnemy(Enemy enemy, String prefix, java.util.Properties out) {
        dungeonzero.utils.FieldState.export(enemy, prefix, out);
        AIController controller = controllers.get(enemy);
        if (controller != null) {
            out.setProperty(prefix + "ctl", "1");
            dungeonzero.utils.FieldState.export(controller, prefix + "c.", out,
                    java.util.Set.of(AdaptiveWeightSystem.class));
            dungeonzero.utils.FieldState.export(controller.getBehavior(), prefix + "b.", out);
        }
    }

    /**
     * Retoma a sala em que a partida foi salva: a IA não trata o primeiro quadro como "entrada numa sala nova" (o
     * que descartaria os controladores restaurados e faria um chefe repetir a troca de fase).
     */
    public void resumeRoom(Room room) {
        currentRoom = room;
    }

    /**
     * Restaura o que {@link #exportEnemy} gravou. O controlador (estado de combate) só é recriado para inimigos da
     * sala atual: nas outras salas a IA recomeça ao entrar, como no jogo normal.
     */
    public void importEnemy(Enemy enemy, String prefix, java.util.Properties in, boolean inCurrentRoom) {
        dungeonzero.utils.FieldState.restore(enemy, prefix, in);
        if (inCurrentRoom && in.getProperty(prefix + "ctl") != null) {
            AIController controller = controllerFor(enemy);
            dungeonzero.utils.FieldState.restore(controller, prefix + "c.", in,
                    java.util.Set.of(AdaptiveWeightSystem.class));
            dungeonzero.utils.FieldState.restore(controller.getBehavior(), prefix + "b.", in);
        }
    }

    /** Fim da partida (derrota ou vitória): consolida o combate em andamento para o relatório final. */
    public void endRun() {
        endCombat();
    }

    public void setNoticeSink(AINotices.Sink sink) {
        notices.setSink(sink);
    }

    // =====================================================================================
    // Atualização por quadro (somente em PLAYING: pausa e inventário congelam a IA)
    // =====================================================================================

    public void update(double dt, Room room, Player player, AreaEffectSystem areas) {
        long start = System.nanoTime();
        time += dt;
        lastPlayer = player;
        if (room != currentRoom) {
            endCombat();
            controllers.clear();
            pending.clear();
            reservations.clear();
            coordinator.clear();
            echoes.reset();
            currentRoom = room;
        }
        navigation.beginFrame();
        tracker.update(dt, time);
        observePlayer(player, room);
        echoes.observe(player, time);
        deliverPending();

        List<Enemy> enemies = room.getEnemies();
        int alive = 0;
        boolean commander = false;
        for (Enemy enemy : enemies) {
            if (enemy.isAlive()) {
                alive++;
                commander |= enemy.getElite() == EliteModifier.COMMANDER;
            }
        }
        reservations.setLimit(config.meleeAttackerLimit(floor, alive, commander));
        reservations.update(dt);
        AIWorld world = new AIWorld(room, player, time, floor, config, areas, collision, perception, navigation,
                reservations, coordinator, evaluator, stats, events, echoes);

        PlayerSample sample = sample(player, room);
        tracker.tick(dt, sample);

        boolean anyAware = false;
        for (Enemy enemy : enemies) {
            if (!enemy.isAlive()) {
                continue;
            }
            enemy.update(dt);
            if (enemy.isStructure()) {
                continue; // cristais de chefe: só o tempo corre
            }
            AIController controller = controllerFor(enemy);
            controller.update(world, dt);
            controller.witnessSample(dt, sample);
            anyAware |= controller.isAware();
        }
        room.flushSpawns();
        discardDead();
        if (coordinator.tick(dt)) {
            assignRoles();
        }
        separate(enemies, room);

        if (anyAware) {
            combatActive = true;
        } else if (combatActive && alive == 0) {
            endCombat();
        }
        checkProfile();
        recordTiming(start);
    }

    /** Cria o controlador na primeira vez em que o inimigo é atualizado (personalidade a partir da semente). */
    private AIController controllerFor(Enemy enemy) {
        AIController controller = controllers.get(enemy);
        if (controller != null) {
            return controller;
        }
        EnemyBehavior behavior = behaviorFor(enemy);
        Personality personality = Personality.generate(behavior.speciesBias(), random);
        AdaptiveWeightSystem weights = new AdaptiveWeightSystem(config);
        for (Strategy s : behavior.strategies()) {
            weights.seed(s, dungeonMemory.initialWeight(s));
        }
        controller = new AIController(enemy, behavior, personality, config, dungeonMemory.predisposition(), weights,
                new Random(random.nextLong()));
        controllers.put(enemy, controller);
        return controller;
    }

    /** Comportamento de cada espécie. */
    public static EnemyBehavior behaviorFor(Enemy enemy) {
        if (enemy instanceof DungeonKeeper) {
            return new DungeonKeeperAI();
        }
        if (enemy instanceof dungeonzero.entities.foundry.Varkos) {
            return new VarkosAI();
        }
        if (enemy instanceof dungeonzero.entities.foundry.Axioma) {
            return new AxiomaAI();
        }
        // Fundição das Frequências: antes das Cavernas (algumas espécies herdam classes das Cavernas).
        if (enemy instanceof dungeonzero.entities.foundry.SlagBellows) {
            return new BellowsAI();
        }
        if (enemy instanceof dungeonzero.entities.foundry.CrackedBell) {
            return new BellAI();
        }
        if (enemy instanceof dungeonzero.entities.foundry.ChainWeaver) {
            return new WeaverAI();
        }
        if (enemy instanceof dungeonzero.entities.foundry.MercuryMirror) {
            return new MirrorAI();
        }
        if (enemy instanceof dungeonzero.entities.foundry.BronzeWarden) {
            return new KnightAI();
        }
        // Rastejante (Crawler), Prensador (Golem) e Arpoador (arqueiro) seguem pelas classes-base abaixo.
        // Cavernas da Corrupção: espécies com comportamento próprio (as variantes corrompidas de slime,
        // esqueleto e goblin herdam o da espécie original).
        if (enemy instanceof DesecratedKnight) {
            return new DesecratedKnightAI();
        }
        if (enemy instanceof FungalKeeper) {
            return new FungalKeeperAI();
        }
        if (enemy instanceof Malakar) {
            return new MalakarAI();
        }
        if (enemy instanceof VoidCaster) {
            return new VoidCasterAI();
        }
        if (enemy instanceof CorruptedKnight) {
            return new KnightAI();
        }
        if (enemy instanceof CrystalCrawler) {
            return new CrawlerAI();
        }
        if (enemy instanceof CrystalSentinel) {
            return new SentinelAI();
        }
        if (enemy instanceof CorruptedStalker) {
            return new StalkerAI();
        }
        if (enemy instanceof CorruptedGolem) {
            return new GolemAI();
        }
        if (enemy instanceof GoblinArcher) {
            return new GoblinArcherAI();
        }
        if (enemy instanceof Skeleton) {
            return new SkeletonAI();
        }
        return new SlimeAI();
    }

    /** Memória individual descartada na morte; os resultados vão para o histórico do combate. */
    private void discardDead() {
        Iterator<Map.Entry<Enemy, AIController>> it = controllers.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Enemy, AIController> entry = it.next();
            if (!entry.getKey().isAlive()) {
                combatHistory.addAll(entry.getValue().getMemory().getHistory());
                reservations.release(entry.getKey());
                coordinator.remove(entry.getKey());
                pending.removeIf(p -> p.controller == entry.getValue());
                it.remove();
            }
        }
    }

    private void assignRoles() {
        List<EnemyCoordinator.Participant> participants = new ArrayList<>();
        for (AIController c : controllers.values()) {
            Enemy e = c.getEnemy();
            if (!e.isAlive() || !c.isAware() || lastPlayer == null) {
                continue;
            }
            participants.add(new EnemyCoordinator.Participant(e, e.isRanged(), e.distanceTo(lastPlayer),
                    e.getHpRatio(), c.getState() == AIState.REPOSITION));
        }
        coordinator.assign(participants, reservations.getLimit());
    }

    /** Consolida o combate na memória coletiva (fim do combate, troca de sala ou de andar). */
    private void endCombat() {
        if (!combatActive) {
            return;
        }
        combatActive = false;
        StrategyHistory history = new StrategyHistory();
        history.addAll(combatHistory);
        for (AIController c : controllers.values()) {
            history.addAll(c.getMemory().getHistory());
        }
        int before = dungeonMemory.getCombatsObserved();
        dungeonMemory.commit(tracker.profile(), history);
        combatHistory = new StrategyHistory();
        if (dungeonMemory.getCombatsObserved() > before && dungeonMemory.knowledge() >= 0.3) {
            notices.request(AINotices.Notice.LEARNING,
                    "combates observados: " + dungeonMemory.getCombatsObserved(), time);
        }
    }

    // =====================================================================================
    // Observação do jogador (estado visível e eventos de combate)
    // =====================================================================================

    private void observePlayer(Player player, Room room) {
        boolean attacking = player.isAttacking() && !player.isSpecialAttack();
        if (attacking && !prevAttacking) {
            swingId++;
            double nearest = nearestEnemyDistance(player, room);
            emit(BehaviorEvent.directional(BehaviorEvent.Type.ATTACK, swingId, time,
                    player.getAttackDirection().getDx(), player.getAttackDirection().getDy(), nearest), null);
            emit(BehaviorEvent.directional(BehaviorEvent.Type.WEAPON_SEEN, swingId, time, 0, 0,
                    player.getWeapon() == null ? -1 : player.getWeapon().getWeaponCategory().ordinal()), null);
            makeNoise(player.getCenterX(), player.getCenterY());
        }
        prevAttacking = player.isAttacking();
        boolean dodging = player.isDodging();
        if (dodging && !prevDodging) {
            // 1.4: lado da esquiva em relação à frente do herói (+1/-1; 0 = para frente/trás) — é o que se vê
            double side = player.getFacing().getDx() * player.getDodgeDirY()
                    - player.getFacing().getDy() * player.getDodgeDirX();
            emit(BehaviorEvent.directional(BehaviorEvent.Type.DODGE, ++eventCounter, time,
                    player.getDodgeDirX(), player.getDodgeDirY(), Math.abs(side) < 0.3 ? 0 : Math.signum(side)),
                    null);
        }
        prevDodging = dodging;
        boolean blocking = player.isBlocking();
        if (blocking && !prevBlocking) {
            emit(BehaviorEvent.of(BehaviorEvent.Type.BLOCK_START, ++eventCounter, time), null);
        } else if (!blocking && prevBlocking) {
            emit(BehaviorEvent.of(BehaviorEvent.Type.BLOCK_END, ++eventCounter, time), null);
        }
        prevBlocking = blocking;
    }

    private PlayerSample sample(Player player, Room room) {
        Enemy nearest = null;
        double nearestDistance = -1;
        int near = 0;
        int inRoom = 0;
        for (Enemy e : room.getEnemies()) {
            if (!e.isAlive()) {
                continue;
            }
            inRoom++;
            double d = e.distanceTo(player);
            if (d <= 96) {
                near++;
            }
            if (nearest == null || d < nearestDistance) {
                nearest = e;
                nearestDistance = d;
            }
        }
        int col = (int) Math.floor(player.getCenterX() / T);
        int row = (int) Math.floor(player.getCenterY() / T);
        boolean nearWall = false;
        for (int dy = -1; dy <= 1 && !nearWall; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                if ((dx != 0 || dy != 0) && room.isSolid(col + dx, row + dy)) {
                    nearWall = true;
                    break;
                }
            }
        }
        boolean cover = nearest != null && !LineOfSight.isClear(room, player.getCenterX(), player.getCenterY(),
                nearest.getCenterX(), nearest.getCenterY());
        return new PlayerSample(player.getCenterX(), player.getCenterY(), player.getVelocityX(),
                player.getVelocityY(), player.getHp() / (double) player.getMaxHp(), player.isBlocking(),
                nearestDistance, nearest == null ? 0 : nearest.getCenterX(), nearest == null ? 0 : nearest.getCenterY(),
                near, inRoom, nearWall, cover);
    }

    private static double nearestEnemyDistance(Player player, Room room) {
        double best = -1;
        for (Enemy e : room.getEnemies()) {
            if (e.isAlive()) {
                double d = e.distanceTo(player);
                if (best < 0 || d < best) {
                    best = d;
                }
            }
        }
        return best;
    }

    /**
     * Registra um evento: imediatamente no rastreador global (estatísticas da partida) e, após o tempo
     * de reação, na memória individual de cada inimigo que o presenciou (com visão do jogador).
     *
     * @param forced inimigo que recebe o evento mesmo sem visão (ex.: quem foi atingido), ou null
     */
    private void emit(BehaviorEvent event, Enemy forced) {
        tracker.record(event);
        for (AIController c : controllers.values()) {
            if (c.getEnemy().isAlive() && (c.isVisible() || c.getEnemy() == forced)) {
                pending.add(new Pending(c, event, time + config.reactionTime()));
            }
        }
    }

    private void deliverPending() {
        Iterator<Pending> it = pending.iterator();
        while (it.hasNext()) {
            Pending p = it.next();
            if (p.deliverAt <= time) {
                p.controller.witness(p.event);
                it.remove();
            }
        }
    }

    /** Som de combate: inimigos desatentos dentro do raio de audição investigam a origem. */
    private void makeNoise(double x, double y) {
        for (AIController c : controllers.values()) {
            if (!c.isAware() && perception.canHear(c.getEnemy(), x, y, config.hearingRadius())) {
                c.hear(x, y, time);
            }
        }
    }

    private void checkProfile() {
        PlayerBehaviorProfile profile = tracker.profile();
        PlayStyle dominant = profile.dominant();
        if (dominant != lastDominant) {
            if (lastDominant != PlayStyle.UNKNOWN && dominant != PlayStyle.UNKNOWN) {
                stats.recordProfileChange();
            }
            if (lastDominant == PlayStyle.UNKNOWN && dominant != PlayStyle.UNKNOWN) {
                notices.request(AINotices.Notice.OBSERVED, "estilo percebido: " + dominant.getDisplayName(), time);
            }
            lastDominant = dominant;
        }
    }

    // ---------- eventos de combate vindos do jogo ----------

    /** Um golpe comum do jogador acertou (uma vez por golpe). */
    public void onPlayerAttackLanded(Enemy target) {
        boolean back = false;
        if (target != null && lastPlayer != null) {
            double dx = lastPlayer.getCenterX() - target.getCenterX();
            double dy = lastPlayer.getCenterY() - target.getCenterY();
            double length = Math.hypot(dx, dy);
            back = length > 1e-6 && (dx * target.getFacingX() + dy * target.getFacingY()) / length < -0.3;
        }
        emit(BehaviorEvent.flagged(BehaviorEvent.Type.ATTACK_HIT, swingId, time, 0, back), target);
    }

    public void onEnemyDamaged(Enemy enemy, int damage) {
        AIController c = controllers.get(enemy);
        if (c != null && lastPlayer != null) {
            c.onDamaged(damage, lastPlayer.getCenterX(), lastPlayer.getCenterY());
            if (!c.isAware()) {
                c.becomeAware(lastPlayer.getCenterX(), lastPlayer.getCenterY(), time);
            }
        }
        if (lastPlayer != null) {
            makeNoise(lastPlayer.getCenterX(), lastPlayer.getCenterY());
        }
    }

    public void onEnemyGuarded(Enemy enemy, int damage) {
        AIController c = controllers.get(enemy);
        if (c != null) {
            c.onGuarded(worldForEvents());
        }
    }

    public void onEnemyAttackResolved(Enemy enemy, AttackOutcome outcome) {
        AIController c = controllers.get(enemy);
        if (c == null) {
            return;
        }
        c.onAttackOutcome(outcome, worldForEvents());
        if (outcome == AttackOutcome.HIT && c.getLastDecision() != null && c.getLastDecision().adapted()) {
            if (time - adaptedWindowStart > 20) {
                adaptedWindowStart = time;
                recentAdaptedSuccesses = 0;
            }
            recentAdaptedSuccesses++;
            if (recentAdaptedSuccesses >= 3) {
                notices.request(AINotices.Notice.CHANGE, "seu padrão está sendo explorado", time);
            }
        }
    }

    /** O jogador bebeu uma poção (ação visível: só quem tem visão do jogador a observa). */
    public void onPotionUsed() {
        emit(BehaviorEvent.of(BehaviorEvent.Type.POTION_USED, ++eventCounter, time), null);
    }

    public void onPerfectDodge() {
        emit(BehaviorEvent.of(BehaviorEvent.Type.PERFECT_DODGE, ++eventCounter, time), null);
    }

    public void onBlockSuccess(long attackId) {
        emit(BehaviorEvent.of(BehaviorEvent.Type.BLOCK_SUCCESS, attackId, time), null);
    }

    public void onPlayerDamaged(int damage) {
        emit(BehaviorEvent.flagged(BehaviorEvent.Type.DAMAGE_TAKEN, ++eventCounter, time, damage, false), null);
    }

    public void onSpecialUsed(ResonanceCombination combination) {
        emit(BehaviorEvent.special(++eventCounter, time, combination), null);
        if (currentRoom != null && !controllers.isEmpty()) {
            dungeonMemory.recordAbilityObserved(switch (combination) {
                case CRIMSON_RUPTURE -> "rupture";
                case TITANIC_COLLAPSE -> "collapse";
                case GLACIAL_VEIL -> "veil";
            });
        }
    }

    public void onFrequency(ResonanceType type) {
        emit(BehaviorEvent.frequency(++eventCounter, time, type), null);
    }

    public void onCombination(ResonanceCombination combination) {
        emit(BehaviorEvent.of(BehaviorEvent.Type.COMBINATION, ++eventCounter, time), null);
    }

    private AIWorld worldForEvents() {
        return new AIWorld(currentRoom, lastPlayer, time, floor, config, null, collision, perception, navigation,
                reservations, coordinator, evaluator, stats, events, echoes);
    }

    // =====================================================================================
    // Separação física e medições
    // =====================================================================================

    /** Empurra inimigos sobrepostos para longe um do outro, respeitando paredes. */
    private void separate(List<Enemy> enemies, Room room) {
        for (int i = 0; i < enemies.size(); i++) {
            Enemy a = enemies.get(i);
            if (!a.isAlive()) {
                continue;
            }
            for (int j = i + 1; j < enemies.size(); j++) {
                Enemy b = enemies.get(j);
                if (!b.isAlive() || !a.intersects(b)) {
                    continue;
                }
                double dx = b.getCenterX() - a.getCenterX();
                double dy = b.getCenterY() - a.getCenterY();
                double length = Math.hypot(dx, dy);
                if (length < 0.001) {
                    dx = 1;
                    dy = 0;
                    length = 1;
                }
                double overlapX = (a.getWidth() + b.getWidth()) / 2.0 - Math.abs(dx);
                double overlapY = (a.getHeight() + b.getHeight()) / 2.0 - Math.abs(dy);
                double push = Math.min(Math.max(Math.min(overlapX, overlapY), 0), 4) / 2.0 + 0.5;
                boolean aFixed = a.isKnockbackImmune();
                boolean bFixed = b.isKnockbackImmune();
                if (!aFixed) {
                    collision.move(a, -dx / length * push * (bFixed ? 2 : 1), -dy / length * push * (bFixed ? 2 : 1), room);
                }
                if (!bFixed) {
                    collision.move(b, dx / length * push * (aFixed ? 2 : 1), dy / length * push * (aFixed ? 2 : 1), room);
                }
            }
        }
    }

    private void recordTiming(long start) {
        lastFrameMillis = (System.nanoTime() - start) / 1_000_000.0;
        frames++;
        averageFrameMillis = frames == 1 ? lastFrameMillis : averageFrameMillis * 0.98 + lastFrameMillis * 0.02;
        if (frames > 30) {
            maxFrameMillis = Math.max(maxFrameMillis, lastFrameMillis); // ignora o aquecimento da JVM
        }
    }

    // =====================================================================================
    // Consultas
    // =====================================================================================

    public AIController getController(Enemy enemy) {
        return controllers.get(enemy);
    }

    public Collection<AIController> getControllers() {
        return Collections.unmodifiableCollection(controllers.values());
    }

    public PlayerBehaviorTracker getTracker() {
        return tracker;
    }

    /** O jogador usou um relé da Fundição (memória da masmorra). */
    public dungeonzero.combat.CombatEchoSystem getEchoes() {
        return echoes;
    }

    public void recordCircuitUse(boolean overload) {
        dungeonMemory.recordCircuitUse(overload);
    }

    /** Um golpe do jogador acertou com a categoria de arma indicada (memória da masmorra). */
    public void recordWeaponHit(String category) {
        dungeonMemory.recordWeaponHit(category);
    }

    public DungeonMemory getDungeonMemory() {
        return dungeonMemory;
    }

    public AIStatistics getStatistics() {
        return stats;
    }

    public AIConfig getConfig() {
        return config;
    }

    public AINotices getNotices() {
        return notices;
    }

    public NavigationSystem getNavigation() {
        return navigation;
    }

    public AttackReservationSystem getReservations() {
        return reservations;
    }

    public EnemyCoordinator getCoordinator() {
        return coordinator;
    }

    public PerceptionSystem getPerception() {
        return perception;
    }

    public int getFloor() {
        return floor;
    }

    public double getTime() {
        return time;
    }

    public boolean isCombatActive() {
        return combatActive;
    }

    public int getPendingObservations() {
        return pending.size();
    }

    public int getAdaptedDecisions() {
        return adaptedDecisions;
    }

    public int getLeadShots() {
        return leadShots;
    }

    public int getGuardSuccesses() {
        return guardSuccesses;
    }

    public double getLastFrameMillis() {
        return lastFrameMillis;
    }

    public double getAverageFrameMillis() {
        return averageFrameMillis;
    }

    public double getMaxFrameMillis() {
        return maxFrameMillis;
    }

    /** Relatório "O que a masmorra aprendeu sobre você", gerado a partir dos dados reais da partida. */
    public List<String> buildReport() {
        return AIReport.build(tracker, stats, dungeonMemory, leadShots, guardSuccesses);
    }

    // =====================================================================================
    // Retorno ao jogador
    // =====================================================================================

    private final class Events implements AIEvents {

        @Override
        public void onAdaptedDecision(AIController controller) {
            adaptedDecisions++;
        }

        @Override
        public void onPatternRecognized(AIController controller, BehaviorPattern pattern) {
            notices.request(AINotices.Notice.PATTERN, pattern.describe(), time);
        }

        @Override
        public void onLeadShot(AIController controller) {
            leadShots++;
        }

        @Override
        public void onGuardSuccess(AIController controller) {
            guardSuccesses++;
        }

        @Override
        public void onKeeperPhase(AIController controller, int phase) {
            Enemy boss = controller.getEnemy();
            if (boss instanceof dungeonzero.entities.caverns.CavernBoss cb) {
                notices.request(AINotices.Notice.BOSS, cb.getName() + " — fase " + phase + ": " + cb.getPhaseName(phase),
                        time);
            } else {
                notices.request(AINotices.Notice.KEEPER, "fase 2 — a fúria do guardião", time);
            }
            if (phaseListener != null) {
                phaseListener.accept(controller.getEnemy(), phase);
            }
        }

        @Override
        public void onBossMechanic(AIController controller, String text) {
            notices.request(AINotices.Notice.MECHANIC, controller.getEnemy().getName() + " — " + text, time);
        }
    }

    /** Ouvinte de mudança de fase do chefe (efeitos visuais no jogo). */
    @FunctionalInterface
    public interface PhaseListener {
        void accept(Enemy keeper, int phase);
    }

    private PhaseListener phaseListener;

    public void setPhaseListener(PhaseListener listener) {
        this.phaseListener = listener;
    }

    private record Pending(AIController controller, BehaviorEvent event, double deliverAt) {
    }
}
