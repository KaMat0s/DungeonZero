package dungeonzero.combat;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Acompanha as ações que constroem frequências:
 * <ul>
 *   <li>sequência de golpes válidos (Fúria), com intervalo máximo entre eles;</li>
 *   <li>bloqueios de ataques distintos dentro de uma janela de tempo (Fortaleza).</li>
 * </ul>
 * Cada ataque inimigo bloqueado é identificado por um id e só pode contar uma vez.
 */
public class CombatActionTracker {

    /** Quantos ids de ataques já contados são lembrados (suficiente para qualquer combate). */
    private static final int REMEMBERED_IDS = 128;

    /** Balanceamento, não estado da partida (1.4.4: não vai mais ao salvo). */
    private final transient ResonanceConfig config;
    private int attackStreak;
    private double sinceLastValidAttack;
    private final Deque<Double> blockAges = new ArrayDeque<>();
    private final Set<Long> countedAttackIds = new LinkedHashSet<>();

    public CombatActionTracker(ResonanceConfig config) {
        this.config = config;
    }

    public void update(double deltaSeconds) {
        if (attackStreak > 0) {
            sinceLastValidAttack += deltaSeconds;
            if (sinceLastValidAttack > config.redMaxInterval()) {
                resetAttackStreak();
            }
        }
        if (!blockAges.isEmpty()) {
            Deque<Double> aged = new ArrayDeque<>();
            for (double age : blockAges) {
                double next = age + deltaSeconds;
                if (next <= config.grayWindow()) {
                    aged.add(next);
                }
            }
            blockAges.clear();
            blockAges.addAll(aged);
        }
    }

    /**
     * Registra um golpe que causou dano.
     *
     * @return verdadeiro quando a sequência completa a Fúria (a sequência é então reiniciada)
     */
    public boolean registerValidAttack() {
        attackStreak++;
        sinceLastValidAttack = 0;
        if (attackStreak >= config.redHitsRequired()) {
            resetAttackStreak();
            return true;
        }
        return false;
    }

    public void resetAttackStreak() {
        attackStreak = 0;
        sinceLastValidAttack = 0;
    }

    /**
     * Registra o bloqueio de um ataque.
     *
     * @return verdadeiro quando os bloqueios completam a Fortaleza (o progresso é então reiniciado);
     *         falso também se este ataque já tinha sido contado
     */
    public boolean registerBlock(long attackId) {
        if (!countedAttackIds.add(attackId)) {
            return false;
        }
        if (countedAttackIds.size() > REMEMBERED_IDS) {
            Iterator<Long> oldest = countedAttackIds.iterator();
            oldest.next();
            oldest.remove();
        }
        blockAges.add(0.0);
        if (blockAges.size() >= config.grayBlocksRequired()) {
            blockAges.clear();
            return true;
        }
        return false;
    }

    /** Zera todo o progresso (habilidade preparada, troca de andar, nova partida). */
    public void resetAll() {
        resetAttackStreak();
        blockAges.clear();
    }

    public int getAttackStreak() {
        return attackStreak;
    }

    /** Tempo restante para o próximo golpe válido manter a sequência (0 sem sequência). */
    public double getStreakTimeRemaining() {
        return attackStreak == 0 ? 0 : Math.max(0, config.redMaxInterval() - sinceLastValidAttack);
    }

    public int getBlockProgress() {
        return blockAges.size();
    }

    /** Tempo restante da janela de bloqueios, contado a partir do bloqueio mais antigo (0 sem progresso). */
    public double getBlockWindowRemaining() {
        return blockAges.isEmpty() ? 0 : Math.max(0, config.grayWindow() - blockAges.peekFirst());
    }
}
