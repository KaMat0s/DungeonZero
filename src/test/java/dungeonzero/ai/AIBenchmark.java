package dungeonzero.ai;

import dungeonzero.dungeon.RoomLayouts;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.DungeonKeeper;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.GoblinArcher;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import dungeonzero.entities.Slime;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Medição do custo da IA sem renderização (não é um teste JUnit; não roda com {@code mvn test}).
 * Uso: {@code java -cp target/classes:target/test-classes dungeonzero.ai.AIBenchmark}
 * (no Windows, separe com ';'). Resultados de referência em {@code docs/DESEMPENHO.md}.
 */
public final class AIBenchmark {

    private static final int FRAMES = 60 * 90;
    private static final int WARMUP_FRAMES = 600;

    private AIBenchmark() {
    }

    public static void main(String[] args) {
        for (int count : new int[]{3, 6, 10, 16}) {
            run(count, false);
        }
        run(1, true);
    }

    private static void run(int count, boolean boss) {
        Player player = new Player(AITestSupport.px(15), AITestSupport.py(10));
        AITestSupport.Arena arena = new AITestSupport.Arena(9,
                boss ? RoomLayouts.BOSS_ARENA : RoomLayouts.COMBAT_PILLARS, player).floor(5);
        Random random = new Random(1);
        List<Enemy> enemies = new ArrayList<>();
        if (boss) {
            enemies.add(arena.add(new DungeonKeeper(AITestSupport.px(15), AITestSupport.py(5))));
        }
        while (!boss && enemies.size() < count) {
            int col = 2 + random.nextInt(26);
            int row = 2 + random.nextInt(16);
            if (arena.room.isSolid(col, row)) {
                continue;
            }
            double x = AITestSupport.px(col);
            double y = AITestSupport.py(row);
            Enemy enemy = switch (enemies.size() % 3) {
                case 0 -> new Skeleton(x, y, Difficulty.NORMAL);
                case 1 -> new Slime(x, y, Difficulty.NORMAL);
                default -> new GoblinArcher(x, y, Difficulty.NORMAL);
            };
            enemies.add(arena.add(enemy));
        }
        for (Enemy enemy : enemies) {
            arena.alert(enemy);
        }
        double[] samples = new double[FRAMES];
        int recorded = 0;
        for (int f = 0; f < FRAMES && player.isAlive(); f++) {
            if (f % 30 == 0) {
                player.beginAttack();
            }
            if (f % 70 == 0) {
                player.startDodge(random.nextBoolean() ? 1 : -1, random.nextBoolean() ? 1 : 0, false);
            }
            player.setMoveInput(Math.sin(f / 50.0), Math.cos(f / 70.0));
            arena.collision.move(player, player.getVelocityX() / 120.0, player.getVelocityY() / 120.0, arena.room);
            long start = System.nanoTime();
            arena.ai.update(AITestSupport.DT, arena.room, player, arena.areas);
            double millis = (System.nanoTime() - start) / 1e6;
            player.update(AITestSupport.DT);
            arena.combat.update(AITestSupport.DT, player, arena.room, arena.listener);
            arena.room.getProjectiles().removeIf(p -> !p.isAlive());
            if (f >= WARMUP_FRAMES) {
                samples[recorded++] = millis;
            }
        }
        double[] sorted = Arrays.copyOf(samples, recorded);
        Arrays.sort(sorted);
        double sum = 0;
        for (double value : sorted) {
            sum += value;
        }
        System.out.printf(Locale.ROOT,
                "%s inimigos=%d quadros=%d média %.3f ms p50 %.3f p95 %.3f p99 %.3f máx %.3f buscas A* %d%n",
                boss ? "CHEFE" : "SALA ", enemies.size(), recorded, sum / Math.max(1, recorded),
                percentile(sorted, 0.50), percentile(sorted, 0.95), percentile(sorted, 0.99),
                recorded == 0 ? 0 : sorted[recorded - 1], arena.ai.getNavigation().getTotalSearches());
    }

    private static double percentile(double[] sorted, double p) {
        return sorted.length == 0 ? 0 : sorted[(int) Math.min(sorted.length - 1, Math.floor(p * sorted.length))];
    }
}
