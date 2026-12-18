package dungeonzero.combat;

import dungeonzero.entities.Player;
import dungeonzero.utils.GameConfig;

/**
 * Bloqueio: postura mantida enquanto a tecla está pressionada, com direção travada, proteção apenas no arco
 * frontal e redução de dano. Ataques pelas costas ou pelos lados fora do arco não são bloqueados.
 */
public class BlockSystem {

    private static final double HALF_ARC_RADIANS = Math.toRadians(GameConfig.BLOCK_ARC_DEGREES / 2);

    /** Atualiza a postura a partir da tecla de bloqueio. */
    public void update(Player player, boolean held) {
        if (held && !player.isBlocking() && player.canStartBlock()) {
            player.setBlocking(true);
        } else if (!held && player.isBlocking()) {
            player.setBlocking(false);
        }
    }

    /** Verdadeiro se o jogador está bloqueando e o ataque vem de dentro do arco frontal. */
    public boolean isProtected(Player player, double sourceX, double sourceY) {
        if (!player.isBlocking()) {
            return false;
        }
        double toX = sourceX - player.getCenterX();
        double toY = sourceY - player.getCenterY();
        double length = Math.hypot(toX, toY);
        if (length < 1e-6) {
            return false;
        }
        double faceX = player.getBlockDirection().getDx();
        double faceY = player.getBlockDirection().getDy();
        double cos = (toX * faceX + toY * faceY) / length;
        return cos >= Math.cos(HALF_ARC_RADIANS) - 1e-9;
    }

    /** Dano que atravessa o bloqueio com a eficiência base. */
    public int reduce(int damage) {
        return reduce(damage, GameConfig.BLOCK_DAMAGE_REDUCTION);
    }

    /** Dano que atravessa o bloqueio com a eficiência informada (atributo do jogador, 0–1). */
    public int reduce(int damage, double efficiency) {
        return Math.max(0, (int) Math.round(damage * (1 - efficiency)));
    }
}
