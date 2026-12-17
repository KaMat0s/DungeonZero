package dungeonzero.systems;

import dungeonzero.entities.Enemy;

import java.util.List;

/**
 * Aplica estados temporários aos inimigos a partir das áreas ativas.
 * A lentidão é recalculada a cada quadro: vale a maior lentidão entre as áreas que cobrem o inimigo
 * (não acumula), limitada pela resistência dele, e some assim que ele sai da área.
 */
public class StatusEffectSystem {

    public void update(List<Enemy> enemies, AreaEffectSystem areas) {
        for (Enemy enemy : enemies) {
            double slow = 0;
            if (enemy.isAlive()) {
                for (AreaEffectSystem.AreaEffect area : areas.getAreas()) {
                    if (area.contains(enemy)) {
                        slow = Math.max(slow, area.getSlow());
                    }
                }
            }
            enemy.setSlowFactor(slow);
        }
    }

    /** Remove todos os estados (troca de sala, nova partida). */
    public void clear(List<Enemy> enemies) {
        for (Enemy enemy : enemies) {
            enemy.setSlowFactor(0);
        }
    }
}
