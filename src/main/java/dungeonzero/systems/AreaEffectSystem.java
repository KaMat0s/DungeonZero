package dungeonzero.systems;

import dungeonzero.entities.Entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

/**
 * Áreas de efeito temporárias no cenário (ex.: Véu Glacial). Guarda posição, raio e duração;
 * as consequências (lentidão) são aplicadas pelo {@link StatusEffectSystem}.
 */
public class AreaEffectSystem {

    public enum Kind { GLACIAL_VEIL }

    /** Área circular com duração limitada. */
    public static final class AreaEffect {
        private final Kind kind;
        private final double x;
        private final double y;
        private final double radius;
        private final double duration;
        private final double slow;
        private double remaining;

        AreaEffect(Kind kind, double x, double y, double radius, double duration, double slow) {
            this.kind = kind;
            this.x = x;
            this.y = y;
            this.radius = radius;
            this.duration = duration;
            this.slow = slow;
            this.remaining = duration;
        }

        /** Verdadeiro se o centro da entidade está dentro da área. */
        public boolean contains(Entity entity) {
            return Math.hypot(entity.getCenterX() - x, entity.getCenterY() - y) <= radius;
        }

        public Kind getKind() {
            return kind;
        }

        public double getX() {
            return x;
        }

        public double getY() {
            return y;
        }

        public double getRadius() {
            return radius;
        }

        public double getSlow() {
            return slow;
        }

        public double getRemaining() {
            return remaining;
        }

        /** Fração da vida já decorrida (0 a 1). */
        public double getProgress() {
            return 1 - remaining / duration;
        }
    }

    private final List<AreaEffect> areas = new ArrayList<>();

    public AreaEffect add(Kind kind, double x, double y, double radius, double duration, double slow) {
        if (radius <= 0 || duration <= 0) {
            throw new IllegalArgumentException("Área inválida");
        }
        AreaEffect area = new AreaEffect(kind, x, y, radius, duration, slow);
        areas.add(area);
        return area;
    }

    public void update(double deltaSeconds) {
        for (int i = areas.size() - 1; i >= 0; i--) { // índice: sem iterador por quadro
            AreaEffect area = areas.get(i);
            area.remaining -= deltaSeconds;
            if (area.remaining <= 0) {
                areas.remove(i);
            }
        }
    }

    public void clear() {
        areas.clear();
    }

    public List<AreaEffect> getAreas() {
        return view;
    }

    /** Visão só de leitura guardada (a lista é consultada muitas vezes por quadro pela navegação). */
    private final List<AreaEffect> view = Collections.unmodifiableList(areas);
}
