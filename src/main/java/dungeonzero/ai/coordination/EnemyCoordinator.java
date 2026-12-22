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
 *   <li>à distância → suporte (ou reposicionamento);</li>
 *   <li>proteção de unidades frágeis: quando o jogador pressiona um aliado à distância (a menos de
 *       {@link #THREAT_DISTANCE}), o corpo a corpo mais próximo dele vira protetor (o atacante principal
 *       mais perto do jogador nunca é retirado) e se coloca entre os dois.</li>
 * </ul>
 */
public class EnemyCoordinator {

    /** Intervalo entre redistribuições de papéis. */
    public static final double INTERVAL = 0.5;
    private static final int MAX_FLANKERS = 2;
    /** Distância jogador → aliado à distância a partir da qual o aliado é considerado ameaçado. */
    public static final double THREAT_DISTANCE = 130;

    /** Inimigo participante do combate. */
    public record Participant(Enemy enemy, boolean ranged, double distance, double hpRatio, boolean repositioning) {
    }

    /** Papel, lado de flanqueamento (-1 esquerda, 1 direita, 0 nenhum) e aliado protegido (ou null). */
    public record Assignment(CombatRole role, int flankSide, Enemy ward) {
        public Assignment(CombatRole role, int flankSide) {
            this(role, flankSide, null);
        }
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
        assignProtector(participants);
    }

    /** Aliado à distância sob pressão recebe um protetor (no máximo um por vez, sem tirar o atacante principal). */
    private void assignProtector(List<Participant> participants) {
        Participant threatened = null;
        for (Participant p : participants) {
            if (p.enemy().isAlive() && p.enemy().isFragileSupport() && p.distance() < THREAT_DISTANCE
                    && (threatened == null || p.distance() < threatened.distance())) {
                threatened = p;
            }
        }
        if (threatened == null) {
            return;
        }
        Enemy ward = threatened.enemy();
        // Atacante principal mais próximo do jogador continua atacando; os demais podem proteger.
        Enemy keep = null;
        double keepDistance = Double.MAX_VALUE;
        for (Participant p : participants) {
            Assignment a = assignments.get(p.enemy());
            if (a != null && a.role() == CombatRole.PRIMARY_ATTACKER && p.distance() < keepDistance) {
                keepDistance = p.distance();
                keep = p.enemy();
            }
        }
        Enemy best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Participant p : participants) {
            Assignment a = assignments.get(p.enemy());
            if (p.ranged() || p.enemy().isFragileSupport() || a == null || p.enemy() == keep
                    || (a.role() != CombatRole.WAITING && a.role() != CombatRole.FLANKER
                    && a.role() != CombatRole.PRIMARY_ATTACKER)) {
                continue;
            }
            double d = Math.hypot(p.enemy().getCenterX() - ward.getCenterX(),
                    p.enemy().getCenterY() - ward.getCenterY());
            if (p.enemy().isGuardian()) {
                d -= 10_000; // Vigia de Bronze: protetor preferido sempre que estiver na sala
            }
            if (d < bestDistance) {
                bestDistance = d;
                best = p.enemy();
            }
        }
        if (best != null) {
            assignments.put(best, new Assignment(CombatRole.PROTECTOR, 0, ward));
            protections++;
        }
    }

    private int protections;

    /** Vezes em que um protetor foi designado (estatística e testes). */
    public int getProtections() {
        return protections;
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
