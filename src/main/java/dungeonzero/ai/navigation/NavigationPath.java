package dungeonzero.ai.navigation;

import java.awt.geom.Point2D;
import java.util.Collections;
import java.util.List;

/**
 * Caminho calculado: pontos (centros de tiles) a seguir, destino e se o destino real era alcançável.
 */
public class NavigationPath {

    private final List<Point2D.Double> points;
    private final double targetX;
    private final double targetY;
    private final boolean complete;
    private int index;

    public NavigationPath(List<Point2D.Double> points, double targetX, double targetY, boolean complete) {
        this.points = List.copyOf(points);
        this.targetX = targetX;
        this.targetY = targetY;
        this.complete = complete;
    }

    /** Ponto atual a perseguir, ou null se o caminho terminou. */
    public Point2D.Double current() {
        return index < points.size() ? points.get(index) : null;
    }

    /** Avança quando o seguidor chega perto do ponto atual. */
    public void advanceIfReached(double x, double y, double tolerance) {
        while (index < points.size() && points.get(index).distance(x, y) <= tolerance) {
            index++;
        }
    }

    public boolean isFinished() {
        return index >= points.size();
    }

    /** Falso quando o destino era inalcançável e o caminho leva ao ponto alcançável mais próximo. */
    public boolean isComplete() {
        return complete;
    }

    public double getTargetX() {
        return targetX;
    }

    public double getTargetY() {
        return targetY;
    }

    public List<Point2D.Double> getPoints() {
        return Collections.unmodifiableList(points);
    }

    public int getIndex() {
        return index;
    }
}
