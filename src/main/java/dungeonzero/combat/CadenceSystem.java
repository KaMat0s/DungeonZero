package dungeonzero.combat;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Cadência de Combate (1.3): cresce quando o jogador alterna ações significativas numa luta — atacar, esquivar na hora
 * certa, contra-atacar, bloquear no tempo exato, quebrar a postura, usar a habilidade da arma. Repetir a mesma ação
 * rende cada vez menos; ficar parado ou sair da luta faz a cadência cair. Cheia, ela solta um <b>pulso</b>: uma
 * oportunidade extra de ressonância (no máximo um a cada {@link #PULSE_COOLDOWN} s).
 * <p>
 * Armas lentas não são punidas: cada golpe delas vale mais ({@link #SLOW_WEAPON_BONUS}), porque elas golpeiam menos.
 */
public final class CadenceSystem {

    /** Ações que contam para a cadência. */
    public enum Beat {
        HIT(10, ResonanceType.RED),
        COMBO_FINISHER(16, ResonanceType.RED),
        RANGED_HIT(9, ResonanceType.RED),
        ABILITY(14, ResonanceType.RED),
        COUNTER(22, ResonanceType.RED),
        POSTURE_BREAK(18, ResonanceType.RED),
        PERFECT_DODGE(22, ResonanceType.BLUE),
        BLOCK(8, ResonanceType.GRAY),
        PERFECT_BLOCK(24, ResonanceType.GRAY);

        private final double points;
        private final ResonanceType frequency;

        Beat(double points, ResonanceType frequency) {
            this.points = points;
            this.frequency = frequency;
        }

        public double getPoints() {
            return points;
        }

        /** Frequência que esta ação representa (usada pelo pulso). */
        public ResonanceType getFrequency() {
            return frequency;
        }
    }

    public static final double MAX = 100;
    public static final double PULSE_COOLDOWN = 12.0;
    public static final double IDLE_GRACE = 2.5;
    public static final double IDLE_DECAY = 15;
    public static final double OUT_OF_COMBAT_DECAY = 40;
    public static final double SLOW_WEAPON_BONUS = 1.5;
    /** Repetir a ação anterior rende só isto; repetir uma das três últimas, isto. */
    public static final double REPEAT_LAST = 0.2;
    public static final double REPEAT_RECENT = 0.6;

    private final Deque<Beat> recent = new ArrayDeque<>();
    private double level;
    private double idle;
    private double pulseCooldown;
    private boolean pulseReady;
    private int pulses;
    private int beats;
    /** Ajustes do Eco da Cadência e dos acessórios de ressonância (1.3). */
    private double pulseCooldownSeconds = PULSE_COOLDOWN;
    private double decayScale = 1.0;

    public void setTuning(double pulseCooldown, double decay) {
        pulseCooldownSeconds = Math.max(4, pulseCooldown);
        decayScale = Math.max(0.5, decay);
    }

    /**
     * Registra uma ação.
     *
     * @param inCombat há inimigos vivos na sala (ações fora de luta não contam)
     * @param slowWeapon arma com intervalo de golpe longo (vale mais por golpe)
     * @return pontos ganhos
     */
    public double record(Beat beat, boolean inCombat, boolean slowWeapon) {
        if (!inCombat) {
            return 0;
        }
        double factor = 1.0;
        if (!recent.isEmpty() && recent.peekLast() == beat) {
            factor = REPEAT_LAST;
        } else if (recent.contains(beat)) {
            factor = REPEAT_RECENT;
        }
        if (slowWeapon && (beat == Beat.HIT || beat == Beat.COMBO_FINISHER)) {
            factor *= SLOW_WEAPON_BONUS;
        }
        double gained = beat.getPoints() * factor;
        recent.addLast(beat);
        while (recent.size() > 3) {
            recent.removeFirst();
        }
        level = Math.min(MAX, level + gained);
        idle = 0;
        beats++;
        if (level >= MAX && pulseCooldown <= 0) {
            pulseReady = true;
            pulseCooldown = pulseCooldownSeconds;
            level = 0;
            pulses++;
        }
        return gained;
    }

    /** Avança o tempo: queda por inatividade e fora de combate; recarga do pulso. */
    public void update(double dt, boolean inCombat) {
        pulseCooldown = Math.max(0, pulseCooldown - dt);
        idle += dt;
        if (!inCombat) {
            level = Math.max(0, level - OUT_OF_COMBAT_DECAY * dt);
        } else if (idle > IDLE_GRACE) {
            level = Math.max(0, level - IDLE_DECAY * decayScale * dt);
        }
    }

    /** Consome o pulso pronto (uma vez). */
    public boolean consumePulse() {
        boolean ready = pulseReady;
        pulseReady = false;
        return ready;
    }

    /**
     * Frequência que o pulso deve dar: a de uma ação recente que ainda não está ativa (recompensa a variedade);
     * null se todas as recentes já estão ativas.
     */
    public ResonanceType pulseFrequency(java.util.Set<ResonanceType> active) {
        java.util.Iterator<Beat> it = recent.descendingIterator();
        while (it.hasNext()) {
            ResonanceType t = it.next().getFrequency();
            if (!active.contains(t)) {
                return t;
            }
        }
        return null;
    }

    public void reset() {
        recent.clear();
        level = 0;
        idle = 0;
        pulseReady = false;
    }

    /** 0–1, para o HUD (discreto: só aparece quando há algo). */
    public double getFraction() {
        return level / MAX;
    }

    public double getLevel() {
        return level;
    }

    public double getPulseCooldown() {
        return pulseCooldown;
    }

    public int getPulses() {
        return pulses;
    }

    public int getBeats() {
        return beats;
    }
}
