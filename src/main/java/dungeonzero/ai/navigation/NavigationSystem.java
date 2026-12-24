package dungeonzero.ai.navigation;

import dungeonzero.dungeon.Room;
import dungeonzero.systems.AreaEffectSystem;
import dungeonzero.utils.GameConfig;

import java.awt.Point;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Navegação por A* na grade de tiles da sala (30 x 20), com 8 direções sem cortar cantos.
 * <ul>
 *   <li>Áreas de lentidão visíveis custam mais: o caminho as evita quando há rota alternativa razoável,
 *       mas as atravessa quando necessário.</li>
 *   <li>Destino inalcançável: o caminho leva ao tile alcançável mais próximo dele (nunca falha em silêncio).</li>
 *   <li>Limite de buscas por quadro; quem excede espera o próximo quadro e continua com o caminho antigo.</li>
 * </ul>
 */
public class NavigationSystem {

    /** Custo extra de um tile dentro de uma área de lentidão. */
    public static final double SLOW_AREA_COST = 6.0;
    private static final int T = GameConfig.TILE_SIZE;
    private static final int[][] DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
    private static final double DIAGONAL = Math.sqrt(2);

    private final int maxSearchesPerFrame;
    private int searchesThisFrame;
    private long totalSearches;

    public NavigationSystem(int maxSearchesPerFrame) {
        this.maxSearchesPerFrame = maxSearchesPerFrame;
    }

    /** Chamado no início de cada quadro. */
    public void beginFrame() {
        searchesThisFrame = 0;
    }

    /** Ainda há orçamento de busca neste quadro. */
    public boolean hasBudget() {
        return searchesThisFrame < maxSearchesPerFrame;
    }

    /**
     * Calcula um caminho de (fromX, fromY) até (toX, toY) em pixels.
     *
     * @return o caminho, ou null se o orçamento do quadro acabou ou a origem está bloqueada
     */
    public NavigationPath findPath(Room room, double fromX, double fromY, double toX, double toY,
                                   AreaEffectSystem areas) {
        if (!hasBudget()) {
            return null;
        }
        searchesThisFrame++;
        totalSearches++;
        int cols = room.getCols();
        int rows = room.getRows();
        Point start = tileOf(fromX, fromY);
        Point goal = tileOf(toX, toY);
        if (!inside(start, cols, rows)) {
            return null;
        }
        boolean goalWalkable = inside(goal, cols, rows) && !room.isSolid(goal.x, goal.y);
        double[] cost = new double[cols * rows];
        int[] parent = new int[cols * rows];
        boolean[] closed = new boolean[cols * rows];
        Arrays.fill(cost, Double.MAX_VALUE);
        Arrays.fill(parent, -1);
        int startIndex = start.y * cols + start.x;
        cost[startIndex] = 0;
        PriorityQueue<double[]> open = new PriorityQueue<>((a, b) -> Double.compare(a[0], b[0]));
        open.add(new double[]{heuristic(start.x, start.y, goal), startIndex});
        int bestIndex = startIndex;
        double bestHeuristic = heuristic(start.x, start.y, goal);
        while (!open.isEmpty()) {
            int current = (int) open.poll()[1];
            if (closed[current]) {
                continue;
            }
            closed[current] = true;
            int cx = current % cols;
            int cy = current / cols;
            double h = heuristic(cx, cy, goal);
            if (h < bestHeuristic) {
                bestHeuristic = h;
                bestIndex = current;
            }
            if (goalWalkable && cx == goal.x && cy == goal.y) {
                bestIndex = current;
                break;
            }
            for (int[] d : DIRS) {
                int nx = cx + d[0];
                int ny = cy + d[1];
                if (nx < 0 || ny < 0 || nx >= cols || ny >= rows || room.isSolid(nx, ny)) {
                    continue;
                }
                boolean diagonal = d[0] != 0 && d[1] != 0;
                if (diagonal && (room.isSolid(cx + d[0], cy) || room.isSolid(cx, cy + d[1]))) {
                    continue; // não corta cantos
                }
                int next = ny * cols + nx;
                double step = (diagonal ? DIAGONAL : 1) + tileCost(nx, ny, areas);
                double candidate = cost[current] + step;
                if (candidate < cost[next]) {
                    cost[next] = candidate;
                    parent[next] = current;
                    open.add(new double[]{candidate + heuristic(nx, ny, goal), next});
                }
            }
        }
        List<Point2D.Double> points = new ArrayList<>();
        for (int i = bestIndex; i != -1 && i != startIndex; i = parent[i]) {
            points.add(new Point2D.Double((i % cols) * T + T / 2.0, (i / cols) * T + T / 2.0));
        }
        Collections.reverse(points);
        boolean complete = goalWalkable && bestIndex == goal.y * cols + goal.x;
        if (complete && !points.isEmpty()) {
            points.set(points.size() - 1, new Point2D.Double(toX, toY));
        }
        return new NavigationPath(points, toX, toY, complete);
    }

    private static double tileCost(int col, int row, AreaEffectSystem areas) {
        if (areas == null) {
            return 0;
        }
        double cx = col * T + T / 2.0;
        double cy = row * T + T / 2.0;
        List<AreaEffectSystem.AreaEffect> list = areas.getAreas();
        for (int i = 0; i < list.size(); i++) { // índice: chamado para cada tile explorado, sem iterador
            AreaEffectSystem.AreaEffect area = list.get(i);
            if (Math.hypot(cx - area.getX(), cy - area.getY()) <= area.getRadius()) {
                return SLOW_AREA_COST;
            }
        }
        return 0;
    }

    private static double heuristic(int x, int y, Point goal) {
        int dx = Math.abs(x - goal.x);
        int dy = Math.abs(y - goal.y);
        return (dx + dy) + (DIAGONAL - 2) * Math.min(dx, dy);
    }

    private static boolean inside(Point p, int cols, int rows) {
        return p.x >= 0 && p.y >= 0 && p.x < cols && p.y < rows;
    }

    public static Point tileOf(double x, double y) {
        return new Point((int) Math.floor(x / T), (int) Math.floor(y / T));
    }

    public int getSearchesThisFrame() {
        return searchesThisFrame;
    }

    public long getTotalSearches() {
        return totalSearches;
    }
}
