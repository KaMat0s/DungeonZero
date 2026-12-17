package dungeonzero.ai.coordination;

import dungeonzero.entities.Enemy;

import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Permissões de ataque corpo a corpo: limita quantos inimigos podem golpear ao mesmo tempo.
 * Uma permissão é liberada após o golpe, por interrupção, mudança de estado, morte, troca de sala
 * ou, por segurança, após um tempo máximo.
 */
public class AttackReservationSystem {

    /** Tempo máximo de uma reserva (evita permissões presas). */
    public static final double MAX_HOLD_SECONDS = 3.0;

    private final Map<Enemy, Double> holders = new IdentityHashMap<>();
    private int limit = 2;

    public void setLimit(int limit) {
        this.limit = Math.max(1, limit);
    }

    public int getLimit() {
        return limit;
    }

    /** Reserva (ou mantém) a permissão do inimigo. */
    public boolean tryReserve(Enemy enemy) {
        if (holders.containsKey(enemy)) {
            return true;
        }
        if (holders.size() >= limit || !enemy.isAlive()) {
            return false;
        }
        holders.put(enemy, 0.0);
        return true;
    }

    public boolean canReserve(Enemy enemy) {
        return holders.containsKey(enemy) || (holders.size() < limit && enemy.isAlive());
    }

    public boolean holds(Enemy enemy) {
        return holders.containsKey(enemy);
    }

    public void release(Enemy enemy) {
        holders.remove(enemy);
    }

    /** Envelhece as reservas e remove as de inimigos mortos ou que excederam o tempo máximo. */
    public void update(double deltaSeconds) {
        Iterator<Map.Entry<Enemy, Double>> it = holders.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Enemy, Double> e = it.next();
            double age = e.getValue() + deltaSeconds;
            if (!e.getKey().isAlive() || age > MAX_HOLD_SECONDS) {
                it.remove();
            } else {
                e.setValue(age);
            }
        }
    }

    public void clear() {
        holders.clear();
    }

    public int activeCount() {
        return holders.size();
    }
}
