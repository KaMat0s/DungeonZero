package dungeonzero.ai;

import dungeonzero.ai.behavior.BehaviorEvent;
import dungeonzero.ai.behavior.PlayerBehaviorTracker;
import dungeonzero.ai.behavior.PlayerSample;
import dungeonzero.ai.control.AIController;
import dungeonzero.ai.core.AIConfig;
import dungeonzero.combat.AttackOutcome;
import dungeonzero.combat.BlockSystem;
import dungeonzero.combat.CombatListener;
import dungeonzero.combat.CombatSystem;
import dungeonzero.combat.DodgeSystem;
import dungeonzero.combat.ResonanceConfig;
import dungeonzero.combat.ResonanceType;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomType;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.systems.AreaEffectSystem;
import dungeonzero.systems.CollisionSystem;

/**
 * Cenários e simuladores de estilo de jogador usados pelos testes da IA adaptativa.
 * Os simuladores produzem apenas eventos e amostras que o jogo real produziria.
 */
final class AITestSupport {

    static final double DT = 1 / 60.0;

    /** Sala aberta 30x20. */
    static final String[] OPEN = {
            "##############################",
            "##############################",
            "#............................#",
            "#............................#",
            "#............................#",
            "#............................#",
            "#............................#",
            "#............................#",
            "#............................#",
            "#............................#",
            "#............................#",
            "#............................#",
            "#............................#",
            "#............................#",
            "#............................#",
            "#............................#",
            "#............................#",
            "#............................#",
            "#............................#",
            "##############################"
    };

    /** Muro vertical na coluna 9 (linhas 2–14); passagem pelas linhas 15–18. */
    static final String[] WALLED = {
            "##############################",
            "##############################",
            "#........#...................#",
            "#........#...................#",
            "#........#...................#",
            "#........#...................#",
            "#........#...................#",
            "#........#...................#",
            "#........#...................#",
            "#........#...................#",
            "#........#...................#",
            "#........#...................#",
            "#........#...................#",
            "#........#...................#",
            "#........#...................#",
            "#............................#",
            "#............................#",
            "#............................#",
            "#............................#",
            "##############################"
    };

    /** Sala com uma câmara fechada (colunas 20–24, linhas 6–10) inacessível. */
    static final String[] SEALED = {
            "##############################",
            "##############################",
            "#............................#",
            "#............................#",
            "#............................#",
            "#...................#######..#",
            "#...................#.....#..#",
            "#...................#.....#..#",
            "#...................#.....#..#",
            "#...................#.....#..#",
            "#...................#.....#..#",
            "#...................#######..#",
            "#............................#",
            "#............................#",
            "#............................#",
            "#............................#",
            "#............................#",
            "#............................#",
            "#............................#",
            "##############################"
    };

    /** Configuração padrão sem ruído de decisão (comparações exatas de utilidade). */
    static final AIConfig NO_NOISE = withNoise(0);

    private AITestSupport() {
    }

    static AIConfig withNoise(double noise) {
        AIConfig d = AIConfig.DEFAULT;
        return new AIConfig(d.minDecisionInterval(), d.maxDecisionInterval(), d.minStateTime(), d.switchPenalty(),
                noise, d.reactionTime(), d.minPathInterval(), d.maxPathInterval(), d.maxPathSearchesPerFrame(),
                d.baseMeleeAttackers(), d.immediateMemorySeconds(), d.historyLimit(), d.minObservations(),
                d.profileHalfLife(), d.weightMin(), d.weightMax(), d.weightReward(), d.weightPenalty(),
                d.weightRecoverySeconds(), d.maxLeadPixels(), d.investigateSeconds(), d.hearingRadius(),
                d.adaptationCaps());
    }

    static Room room(String[] layout) {
        return Room.fromLayout(RoomType.COMBAT, layout);
    }

    static double px(int col) {
        return col * 32 + 6;
    }

    static double py(int row) {
        return row * 32 + 9;
    }

    /** Vira o jogador para a direção sem deslocá-lo. */
    static void face(Player player, double dx, double dy) {
        player.setMoveInput(dx, dy);
        player.setMoveInput(0, 0);
    }

    /** Mundo mínimo: IA + combate real (golpes, bloqueios e projéteis resolvidos pelas regras do jogo). */
    static final class Arena {
        final CollisionSystem collision = new CollisionSystem();
        final CombatSystem combat;
        final AISystem ai;
        final AreaEffectSystem areas = new AreaEffectSystem();
        final Room room;
        final Player player;
        final Forwarder listener;
        boolean combatEnabled = true;

        Arena(long seed, String[] layout, Player player) {
            this(seed, AIConfig.DEFAULT, layout, player);
        }

        Arena(long seed, AIConfig config, String[] layout, Player player) {
            this.combat = new CombatSystem(collision, new DodgeSystem(collision), new BlockSystem(), ResonanceConfig.DEFAULT);
            this.ai = new AISystem(seed, config, collision);
            this.room = room(layout);
            this.player = player;
            this.listener = new Forwarder(ai);
        }

        Arena floor(int floor) {
            ai.setFloor(floor);
            return this;
        }

        <E extends Enemy> E add(E enemy) {
            room.addEnemy(enemy);
            return enemy;
        }

        void step() {
            player.update(DT);
            ai.update(DT, room, player, areas);
            if (combatEnabled) {
                combat.update(DT, player, room, listener);
            }
            areas.update(DT);
            room.getProjectiles().removeIf(p -> !p.isAlive());
        }

        void run(double seconds) {
            int frames = (int) Math.round(seconds / DT);
            for (int i = 0; i < frames; i++) {
                step();
            }
        }

        AIController ctl(Enemy enemy) {
            return ai.getController(enemy);
        }

        /** Deixa o inimigo em combate (como se tivesse visto o jogador). */
        void alert(Enemy enemy) {
            if (ai.getController(enemy) == null) {
                step();
            }
            ai.getController(enemy).becomeAware(player.getCenterX(), player.getCenterY(), ai.getTime());
        }
    }

    /** Repassa os eventos de combate à IA, como o CombatEventHandler do jogo. */
    static final class Forwarder implements CombatListener {
        private final AISystem ai;
        int playerDamage;
        int blocks;
        int perfectDodges;
        int validAttacks;
        int kills;

        Forwarder(AISystem ai) {
            this.ai = ai;
        }

        @Override
        public void onValidPlayerAttack() {
            validAttacks++;
        }

        @Override
        public void onEnemyDamaged(Enemy enemy, int damage) {
            ai.onPlayerAttackLanded(enemy);
            ai.onEnemyDamaged(enemy, damage);
        }

        @Override
        public void onEnemyKilled(Enemy enemy) {
            kills++;
        }

        @Override
        public void onPlayerDamaged(int damage, double x, double y) {
            playerDamage += damage;
            ai.onPlayerDamaged(damage);
        }

        @Override
        public void onAttackBlocked(long attackId, int damage, double x, double y) {
            blocks++;
            ai.onBlockSuccess(attackId);
        }

        @Override
        public void onPerfectDodge(boolean special, double x, double y) {
            perfectDodges++;
            ai.onPerfectDodge();
        }

        @Override
        public void onEnemyAttackResolved(Enemy enemy, AttackOutcome outcome) {
            ai.onEnemyAttackResolved(enemy, outcome);
        }

        @Override
        public void onEnemyGuarded(Enemy enemy, int damage) {
            ai.onEnemyGuarded(enemy, damage);
        }
    }

    // =====================================================================================
    // Simuladores de estilo (eventos e amostras observáveis)
    // =====================================================================================

    enum Style { AGGRESSIVE, DEFENSIVE, EVASIVE, CAUTIOUS }

    /** Gerador de identificadores únicos de eventos. */
    static final class Ids {
        long next = 1;

        long get() {
            return next++;
        }
    }

    /**
     * Alimenta o rastreador com {@code seconds} de jogo no estilo indicado, a partir de {@code start}.
     *
     * @return o tempo final
     */
    static double simulate(PlayerBehaviorTracker t, Style style, double start, double seconds, Ids ids) {
        double time = start;
        double end = start + seconds;
        double nextAction = start;
        int step = 0;
        while (time < end) {
            t.update(PlayerBehaviorTracker.SAMPLE_INTERVAL, time);
            if (time >= nextAction) {
                switch (style) {
                    case AGGRESSIVE -> {
                        t.record(BehaviorEvent.directional(BehaviorEvent.Type.ATTACK, ids.get(), time, 1, 0, 40));
                        t.record(BehaviorEvent.flagged(BehaviorEvent.Type.ATTACK_HIT, ids.next - 1, time, 0, false));
                        if (step % 5 == 0) {
                            t.record(BehaviorEvent.frequency(ids.get(), time, ResonanceType.RED));
                        }
                        nextAction = time + 0.5;
                    }
                    case DEFENSIVE -> {
                        t.record(BehaviorEvent.of(BehaviorEvent.Type.BLOCK_START, ids.get(), time));
                        t.record(BehaviorEvent.of(BehaviorEvent.Type.BLOCK_SUCCESS, ids.get(), time + 0.4));
                        t.record(BehaviorEvent.of(BehaviorEvent.Type.BLOCK_END, ids.get(), time + 1.2));
                        if (step % 4 == 0) {
                            t.record(BehaviorEvent.frequency(ids.get(), time, ResonanceType.GRAY));
                        }
                        nextAction = time + 1.5;
                    }
                    case EVASIVE -> {
                        double dx = step % 4 == 3 ? 1 : -1;
                        t.record(BehaviorEvent.directional(BehaviorEvent.Type.DODGE, ids.get(), time, dx, 0, 0));
                        if (step % 3 == 0) {
                            t.record(BehaviorEvent.of(BehaviorEvent.Type.PERFECT_DODGE, ids.get(), time));
                        }
                        nextAction = time + 0.7;
                    }
                    case CAUTIOUS -> {
                        if (step % 6 == 0) {
                            t.record(BehaviorEvent.directional(BehaviorEvent.Type.ATTACK, ids.get(), time, 1, 0, 60));
                        }
                        nextAction = time + 0.5;
                    }
                }
                step++;
            }
            t.sample(sampleFor(style, time, step));
            time += PlayerBehaviorTracker.SAMPLE_INTERVAL;
        }
        return time;
    }

    private static PlayerSample sampleFor(Style style, double time, int step) {
        return switch (style) {
            case AGGRESSIVE -> new PlayerSample(300, 300, 40, 0, 0.9, false, 40, 340, 300, 1, 2, false, false);
            case DEFENSIVE -> new PlayerSample(300, 300, 0, 0, 0.9, true, 80, 380, 300, 1, 2, false, false);
            case EVASIVE -> new PlayerSample(300 + Math.sin(time) * 60, 300, Math.cos(time) * 150, 90, 0.9, false,
                    110, 300, 200, 0, 2, false, false);
            case CAUTIOUS -> {
                // Mantém distância e se afasta logo após cada ataque.
                double distance = step % 6 == 1 ? 260 : 210;
                yield new PlayerSample(300, 300, 0, 0, 0.9, false, distance, 300 + distance, 300, 0, 2, true,
                        step % 2 == 0);
            }
        };
    }
}
