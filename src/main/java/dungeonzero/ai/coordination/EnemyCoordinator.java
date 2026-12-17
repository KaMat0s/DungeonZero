package dungeonzero.ai.coordination;

import dungeonzero.ai.core.CombatRole;
import dungeonzero.entities.Enemy;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Distribui papéis complementares entre os inimigos que estão em combate (que percebem o jogador),
 * em intervalos (sem comunicação instantânea):
 * <ul>
 *   <li>corpo a corpo mais próximos, até o limite de permissões → atacantes principais;</li>
 *   <li>até dois seguintes → flanqueadores, um de cada lado (as costas do jogador nunca são designadas,
 *       preservando uma rota de fuga);</li>
 *   <li>demais corpo a corpo → aguardando vez; vida baixa → em recuperação;</li>
 *   <li>à distância → suporte (ou reposicionamento).</li>
 * </ul>
 */
public class EnemyCoordinator {

    /** Intervalo entre redistribuições de papéis. */
    public static final double INTERVAL = 0.5;
    private static final int MAX_FLANKERS = 2;

    /** Inimigo participante do combate. */
    public record Participant(Enemy enemy, boolean ranged, double distance, double hpRatio, boolean repositioning) {
    }

    /** Papel e lado de flanqueamento (-1 esquerda, 1 direita, 0 nenhum). */
    public record Assignment(CombatRole role, int flankSide) {
    }

    private final Map<Enemy, Assignment> assignments = new IdentityHashMap<>();
    private double timer;

    /** Verdadeiro quando chegou a hora de redistribuir. */
    public boolean tick(double deltaSeconds) {
        timer -= deltaSeconds;
        if (timer > 0) {
            return false;
        }
        timer = INTERVAL;
        return true;
    }

    public void assign(List<Participant> participants, int meleeLimit) {
        assignments.clear();
        List<Participant> melee = new ArrayList<>();
        for (Participant p : participants) {
            if (!p.enemy().isAlive()) {
                continue;
            }
            if (p.ranged()) {
                assignments.put(p.enemy(), new Assignment(
                        p.repositioning() ? CombatRole.REPOSITIONING : CombatRole.RANGED_SUPPORT, 0));
            } else if (p.hpRatio() < 0.3) {
                assignments.put(p.enemy(), new Assignment(CombatRole.RECOVERING, 0));
            } else {
                melee.add(p);
            }
        }
        melee.sort(Comparator.comparingDouble(Participant::distance));
        int flankers = 0;
        for (int i = 0; i < melee.size(); i++) {
            Enemy e = melee.get(i).enemy();
            if (i < meleeLimit) {
                assignments.put(e, new Assignment(CombatRole.PRIMARY_ATTACKER, 0));
            } else if (flankers < MAX_FLANKERS) {
                assignments.put(e, new Assignment(CombatRole.FLANKER, flankers % 2 == 0 ? 1 : -1));
                flankers++;
            } else {
                assignments.put(e, new Assignment(CombatRole.WAITING, 0));
            }
        }
    }

    public Assignment get(Enemy enemy) {
        return assignments.getOrDefault(enemy, new Assignment(CombatRole.NONE, 0));
    }

    public void remove(Enemy enemy) {
        assignments.remove(enemy);
    }

    public void clear() {
        assignments.clear();
        timer = 0;
    }
}
