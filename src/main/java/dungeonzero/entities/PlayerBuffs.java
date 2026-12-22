package dungeonzero.entities;

import dungeonzero.items.BuffType;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Efeitos temporários ativos no jogador (poções do Luke).
 * <ul>
 *   <li>Efeitos do mesmo tipo não acumulam: aplicar de novo apenas renova a duração.</li>
 *   <li>Tipos diferentes somam percentuais, com teto: ataque até +{@value #MAX_ATTACK_BONUS}, defesa até
 *       +{@value #MAX_DEFENSE_BONUS} e velocidade até +{@value #MAX_SPEED_BONUS} (Fúria + Abismo = +50%, não
 *       +65%): misturar poções ajuda, mas não acumula sem fim.</li>
 *   <li>O tempo só avança quando o GameManager chama {@link #update(double)}: fica congelado na pausa, no
 *       inventário, nas lojas e no Santuário.</li>
 *   <li>Ao expirar, nada precisa ser desfeito: os atributos são sempre recalculados a partir da base.</li>
 * </ul>
 */
public final class PlayerBuffs {

    /** Efeito ativo: tempo restante e duração total. */
    public static final class Active {
        private final BuffType type;
        private double remaining;
        private double duration;

        Active(BuffType type, double duration) {
            this.type = type;
            this.remaining = duration;
            this.duration = duration;
        }

        public BuffType getType() {
            return type;
        }

        public double getRemaining() {
            return remaining;
        }

        public double getDuration() {
            return duration;
        }

        public double getFraction() {
            return duration <= 0 ? 0 : remaining / duration;
        }
    }

    public static final double MAX_ATTACK_BONUS = 0.5;
    public static final double MAX_DEFENSE_BONUS = 0.4;
    public static final double MAX_SPEED_BONUS = 0.3;

    private final Map<BuffType, Active> active = new EnumMap<>(BuffType.class);
    private double regenAccumulator;

    /**
     * Aplica um efeito.
     *
     * @return verdadeiro se já existia (duração renovada)
     */
    /** Restaura um efeito gravado no ponto de salvamento, com o tempo que faltava. */
    public void restore(BuffType type, double remaining, double duration) {
        if (remaining <= 0 || duration <= 0) {
            return;
        }
        Active buff = new Active(type, duration);
        buff.remaining = Math.min(remaining, duration);
        active.put(type, buff);
    }

    public boolean apply(BuffType type, double durationSeconds) {
        if (durationSeconds <= 0) {
            throw new IllegalArgumentException("Duração inválida");
        }
        boolean renewed = active.containsKey(type);
        active.put(type, new Active(type, durationSeconds));
        return renewed;
    }

    /**
     * Avança os temporizadores.
     *
     * @return vida a recuperar neste quadro pela Regeneração (inteiro; frações acumulam)
     */
    public int update(double deltaSeconds) {
        double regen = 0;
        java.util.Iterator<Active> it = active.values().iterator();
        while (it.hasNext()) {
            Active buff = it.next();
            double step = Math.min(deltaSeconds, buff.remaining);
            regen += buff.type.getRegenPerSecond() * step;
            buff.remaining -= deltaSeconds;
            if (buff.remaining <= 0) {
                it.remove();
            }
        }
        regenAccumulator += regen;
        int whole = (int) Math.floor(regenAccumulator);
        regenAccumulator -= whole;
        return whole;
    }

    public boolean has(BuffType type) {
        return active.containsKey(type);
    }

    public double remaining(BuffType type) {
        Active buff = active.get(type);
        return buff == null ? 0 : buff.remaining;
    }

    public Map<BuffType, Active> getActive() {
        return Collections.unmodifiableMap(active);
    }

    public double attackMultiplier() {
        return Math.max(0.1, 1 + Math.min(MAX_ATTACK_BONUS, sum(BuffType::getAttackBonus)));
    }

    public double defenseMultiplier() {
        return Math.max(0.1, 1 + Math.min(MAX_DEFENSE_BONUS, sum(BuffType::getDefenseBonus)));
    }

    public double speedMultiplier() {
        return 1 + Math.min(MAX_SPEED_BONUS, sum(BuffType::getSpeedBonus));
    }

    /** Multiplicador da recarga da esquiva (0,75 com Reflexo). */
    public double dodgeCooldownMultiplier() {
        return Math.max(0.25, 1 - sum(BuffType::getDodgeCooldownReduction));
    }

    /** Fração extra de duração das frequências (Elixir de Ressonância). */
    public double frequencyBonus() {
        return sum(BuffType::getFrequencyDurationBonus);
    }

    /** Remove todos os efeitos (nova partida). */
    public void clear() {
        active.clear();
        regenAccumulator = 0;
    }

    private double sum(java.util.function.ToDoubleFunction<BuffType> field) {
        double total = 0;
        for (BuffType type : active.keySet()) {
            total += field.applyAsDouble(type);
        }
        return total;
    }
}
