package dungeonzero.combat;

import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.EliteModifier;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Projectile;

import java.util.ArrayList;
import java.util.List;

/**
 * Efeitos de elite que dependem da sala: aura do Comandante, vacilo quando ele cai e estilhaços do Corrompido.
 * Os números ficam em {@link EliteModifier}.
 */
public final class EliteSystem {

    /** O que aconteceu na morte de um elite (para efeitos visuais e sonoros). */
    public record DeathResult(int shards, List<Enemy> staggered) {
        public static final DeathResult NONE = new DeathResult(0, List.of());
    }

    /** Marca quem está sob a aura de um Comandante vivo. Chamado a cada quadro de combate. */
    public void updateAuras(Room room) {
        List<Enemy> commanders = new ArrayList<>();
        for (Enemy e : room.getEnemies()) {
            if (e.isAlive() && e.getElite() == EliteModifier.COMMANDER) {
                commanders.add(e);
            }
        }
        for (Enemy e : room.getEnemies()) {
            boolean commanded = false;
            for (Enemy c : commanders) {
                if (c != e && Math.hypot(c.getCenterX() - e.getCenterX(), c.getCenterY() - e.getCenterY())
                        <= EliteModifier.COMMAND_RADIUS) {
                    commanded = true;
                    break;
                }
            }
            e.setCommanded(commanded);
        }
    }

    /** Há um Comandante vivo na sala (o grupo coordena mais atacantes). */
    public static boolean hasCommander(Room room) {
        for (Enemy e : room.getEnemies()) {
            if (e.isAlive() && e.getElite() == EliteModifier.COMMANDER) {
                return true;
            }
        }
        return false;
    }

    /** Efeitos da morte de um elite. Inimigos comuns não fazem nada. */
    public DeathResult onDeath(Enemy dead, Room room) {
        if (dead.getElite() == EliteModifier.CORRUPTED) {
            int damage = Math.max(1, (int) Math.round(dead.getAttack() * EliteModifier.CORRUPTED_SHARD_DAMAGE));
            int n = EliteModifier.CORRUPTED_SHARDS;
            double cx = dead.getCenterX();
            double cy = dead.getCenterY() - 6;
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n + Math.PI / n;
                room.getProjectiles().add(new Projectile(cx, cy, cx + Math.cos(a) * 100, cy + Math.sin(a) * 100,
                        EliteModifier.CORRUPTED_SHARD_SPEED, damage, Enemy.nextAttackId()).markCrystal());
            }
            // Interação com o ambiente: deixa uma poça de corrupção onde caiu.
            room.getHazards().add(Hazard.pool(dead.getCenterX(), dead.getY() + dead.getHeight(), 42, 6.0));
            return new DeathResult(n, List.of());
        }
        if (dead.getElite() == EliteModifier.TEMPERED) {
            int damage = Math.max(1, (int) Math.round(dead.getAttack() * EliteModifier.TEMPERED_HEAT_DAMAGE));
            room.getHazards().add(Hazard.heat(dead.getCenterX(), dead.getY() + dead.getHeight(), 40,
                    EliteModifier.TEMPERED_HEAT_WARNING, EliteModifier.TEMPERED_HEAT_SECONDS, damage));
            return DeathResult.NONE;
        }
        if (dead.getElite() == EliteModifier.COMMANDER) {
            List<Enemy> staggered = new ArrayList<>();
            for (Enemy e : room.getEnemies()) {
                if (e != dead && e.isAlive() && Math.hypot(e.getCenterX() - dead.getCenterX(),
                        e.getCenterY() - dead.getCenterY()) <= EliteModifier.COMMAND_RADIUS * 1.5) {
                    e.setCommanded(false);
                    e.stun(EliteModifier.COMMAND_LOSS_STUN);
                    staggered.add(e);
                }
            }
            return new DeathResult(0, staggered);
        }
        return DeathResult.NONE;
    }
}
