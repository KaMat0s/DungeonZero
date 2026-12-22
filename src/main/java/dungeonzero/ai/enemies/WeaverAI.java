package dungeonzero.ai.enemies;

import dungeonzero.ai.control.AIWorld;
import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.caverns.VoidCaster;
import dungeonzero.utils.GameConfig;

import java.awt.geom.Point2D;

/**
 * Tecelão de Correntes — sobre o comportamento do conjurador (distância média, disparo com previsão limitada, recuo
 * quando pressionado, área anunciada): a área vira uma armadilha de correntes (só lentidão, ver
 * {@code Player#updateSnare}) e, se o jogador estiver perto de uma passagem, a armadilha fecha a passagem.
 */
public final class WeaverAI extends VoidCasterAI {

    /** Distância até uma passagem para preferi-la como alvo da armadilha. */
    public static final double DOOR_PULL = 90;

    @Override
    protected Hazard zoneHazard(VoidCaster caster, double x, double y, int damage) {
        return Hazard.snare(x, y, caster.zoneRadius(), caster.zoneWarning(), caster.zoneSeconds());
    }

    @Override
    protected Point2D.Double zoneTarget(AIWorld w, double x, double y) {
        Room room = w.room();
        int t = GameConfig.TILE_SIZE;
        double best = DOOR_PULL;
        Point2D.Double choice = new Point2D.Double(x, y);
        for (var door : room.getDoors().entrySet()) {
            Point2D.Double p = doorApproach(room, door.getKey(), t);
            double d = Math.hypot(p.x - x, p.y - y);
            if (d < best) {
                best = d;
                choice = p;
            }
        }
        return choice;
    }

    private static Point2D.Double doorApproach(Room room, dungeonzero.entities.Direction side, int t) {
        double midX = room.getCols() * t / 2.0;
        double midY = room.getRows() * t / 2.0;
        return switch (side) {
            case UP -> new Point2D.Double(midX, 2.5 * t);
            case DOWN -> new Point2D.Double(midX, (room.getRows() - 2.5) * t);
            case LEFT -> new Point2D.Double(2.5 * t, midY);
            case RIGHT -> new Point2D.Double((room.getCols() - 2.5) * t, midY);
        };
    }
}
