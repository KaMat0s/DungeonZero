package dungeonzero.systems;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.GoldCoin;
import dungeonzero.entities.Player;

import java.util.Iterator;

/**
 * Coleta de objetos no chão. Cada objeto é coletado uma única vez e removido da sala.
 */
public class PickupSystem {

    /**
     * Atualiza as moedas da sala e coleta as que o jogador tocar.
     *
     * @return total de ouro coletado neste quadro
     */
    public int update(double deltaSeconds, Room room, Player player, EffectSystem effects) {
        int total = 0;
        Iterator<GoldCoin> it = room.getCoins().iterator();
        while (it.hasNext()) {
            GoldCoin coin = it.next();
            coin.update(deltaSeconds);
            if (!coin.isCollected() && player.isAlive() && coin.intersects(player)) {
                int amount = coin.collect();
                player.addGold(amount);
                total += amount;
                effects.spawn("+" + amount, coin.getCenterX(), coin.getY(), EffectSystem.Kind.GOLD);
            }
            if (coin.isCollected()) {
                it.remove();
            }
        }
        return total;
    }
}
