package dungeonzero.combat;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Player;
import dungeonzero.systems.CollisionSystem;
import dungeonzero.utils.GameConfig;

import java.awt.Shape;
import java.awt.geom.Rectangle2D;

/**
 * Esquiva: deslocamento rápido com colisão, invulnerabilidade inicial e intervalo de recarga.
 * Também decide se um ataque "teria atingido" o jogador, comparando a área do ataque com a posição
 * atual e com a posição de onde a esquiva começou (durante a invulnerabilidade).
 */
public class DodgeSystem {

    private final CollisionSystem collision;

    public DodgeSystem(CollisionSystem collision) {
        this.collision = collision;
    }

    /**
     * Inicia a esquiva na direção da entrada de movimento ou, sem entrada, na direção em que o jogador olha.
     *
     * @param special verdadeiro quando a esquiva dispara uma habilidade (não gera Ressonância)
     * @return verdadeiro se a esquiva começou
     */
    public boolean tryStart(Player player, double inputX, double inputY, boolean special) {
        if (!player.canDodge()) {
            return false;
        }
        double dx = inputX;
        double dy = inputY;
        if (dx == 0 && dy == 0) {
            dx = player.getFacing().getDx();
            dy = player.getFacing().getDy();
        }
        double length = Math.hypot(dx, dy);
        player.startDodge(dx / length, dy / length, special);
        return true;
    }

    /** Desloca o jogador durante a esquiva, sem atravessar paredes, obstáculos ou portas trancadas. */
    public void move(Player player, double deltaSeconds, Room room) {
        if (!player.isDodging()) {
            return;
        }
        double time = Math.min(deltaSeconds, player.getDodgeRemaining());
        double step = player.getSpeed() * GameConfig.DODGE_SPEED_MULTIPLIER * time;
        collision.move(player, player.getDodgeDirX() * step, player.getDodgeDirY() * step, room);
    }

    /**
     * Verdadeiro se a área do ataque alcança o jogador, ou alcançaria a posição de onde a esquiva começou
     * enquanto a invulnerabilidade estiver ativa.
     */
    public boolean wouldHit(Player player, Shape area) {
        if (area.intersects(player.getBounds())) {
            return true;
        }
        Rectangle2D origin = player.getDodgeOrigin();
        return player.isDodgeInvulnerable() && origin != null && area.intersects(origin);
    }
}
