package dungeonzero.ai.perception;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.systems.LineOfSight;

/**
 * Percepção limitada: distância de detecção, campo de visão (enquanto o inimigo não está alerta),
 * linha de visão (paredes, pilares e portas trancadas bloqueiam) e audição de sons de combate próximos.
 * O inimigo só sabe a posição do jogador quando o vê; caso contrário, usa a última posição conhecida.
 */
public class PerceptionSystem {

    /** Campo de visão de um inimigo desatento (graus). */
    public static final double UNAWARE_FIELD_OF_VIEW = 140;
    /** Inimigos em combate enxergam um pouco mais longe. */
    public static final double AWARE_RANGE_FACTOR = 1.3;

    /**
     * Verdadeiro se o inimigo vê o jogador agora.
     *
     * @param aware inimigo já em combate (visão em 360° e alcance maior)
     */
    public boolean canSee(Enemy enemy, Player player, Room room, boolean aware) {
        double dx = player.getCenterX() - enemy.getCenterX();
        double dy = player.getCenterY() - enemy.getCenterY();
        double distance = Math.hypot(dx, dy);
        double range = enemy.getDetectionRange() * (aware ? AWARE_RANGE_FACTOR : 1);
        if (distance > range) {
            return false;
        }
        if (!aware && distance > 1e-6) {
            double cos = (dx * enemy.getFacingX() + dy * enemy.getFacingY()) / distance;
            if (cos < Math.cos(Math.toRadians(UNAWARE_FIELD_OF_VIEW / 2))) {
                return false;
            }
        }
        return LineOfSight.isClear(room, enemy.getCenterX(), enemy.getCenterY(),
                player.getCenterX(), player.getCenterY());
    }

    /** Verdadeiro se um som de combate na posição indicada é ouvido pelo inimigo. */
    public boolean canHear(Enemy enemy, double soundX, double soundY, double radius) {
        return Math.hypot(soundX - enemy.getCenterX(), soundY - enemy.getCenterY()) <= radius;
    }
}
