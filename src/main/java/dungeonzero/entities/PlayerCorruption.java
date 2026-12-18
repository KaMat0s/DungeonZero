package dungeonzero.entities;

import dungeonzero.utils.Balance;

/**
 * Corrupção cristalina acumulada pelo jogador (Cavernas da Corrupção). Sobe enquanto ele está sobre áreas
 * contaminadas, desce fora delas. Ao chegar ao limite, aplica o efeito "Corrompido" por alguns segundos
 * (defesa e cura reduzidas, Ressonância instável) e a barra volta a um valor intermediário — nunca tira o
 * controle do personagem. A Poção de Purificação zera a barra e dá imunidade temporária.
 */
public final class PlayerCorruption {

    private final double limit;
    private final double warning;
    private final double effectSeconds;
    private final double resetTo;
    private final double decay;
    private final double defenseMultiplier;
    private final double healingMultiplier;
    private final double instability;

    private double value;
    private double corruptedTimer;
    private double immunity;
    private boolean gainingThisFrame;

    public PlayerCorruption() {
        Balance b = Balance.get();
        limit = b.number("corruption.limit");
        warning = b.number("corruption.warning");
        effectSeconds = b.number("corruption.effectSeconds");
        resetTo = b.number("corruption.resetTo");
        decay = b.number("corruption.decay");
        defenseMultiplier = b.number("corruption.defenseMultiplier");
        healingMultiplier = b.number("corruption.healingMultiplier");
        instability = b.number("corruption.resonanceInstability");
    }

    /**
     * Acumula corrupção (já reduzida pela resistência).
     *
     * @return verdadeiro se o limite foi atingido agora (início do efeito)
     */
    public boolean gain(double amount) {
        if (amount <= 0 || immunity > 0) {
            return false;
        }
        gainingThisFrame = true;
        value += amount;
        if (value < limit) {
            return false;
        }
        value = resetTo;
        corruptedTimer = effectSeconds;
        return true;
    }

    /** Fim do quadro: sem ganho, a corrupção diminui. */
    public void update(double dt) {
        corruptedTimer = Math.max(0, corruptedTimer - dt);
        immunity = Math.max(0, immunity - dt);
        if (!gainingThisFrame) {
            value = Math.max(0, value - decay * dt);
        }
        gainingThisFrame = false;
    }

    /** Purificação: zera a barra e o efeito e protege por alguns segundos. */
    public void purify(double immunitySeconds) {
        value = 0;
        corruptedTimer = 0;
        immunity = Math.max(immunity, immunitySeconds);
    }

    public void reset() {
        value = 0;
        corruptedTimer = 0;
        immunity = 0;
        gainingThisFrame = false;
    }

    /** Restaura a barra gravada no ponto de salvamento (sem efeito ativo). */
    public void restore(double savedValue) {
        reset();
        value = Math.max(0, Math.min(limit, savedValue));
    }

    public double getValue() {
        return value;
    }

    public double getFraction() {
        return value / limit;
    }

    public boolean isWarning() {
        return value >= warning;
    }

    public boolean isCorrupted() {
        return corruptedTimer > 0;
    }

    public double getCorruptedRemaining() {
        return corruptedTimer;
    }

    public boolean isImmune() {
        return immunity > 0;
    }

    public double getImmunityRemaining() {
        return immunity;
    }

    /** Multiplicador de defesa atual (1 fora do efeito). */
    public double defenseMultiplier() {
        return isCorrupted() ? defenseMultiplier : 1.0;
    }

    /** Multiplicador de cura atual. */
    public double healingMultiplier() {
        return isCorrupted() ? healingMultiplier : 1.0;
    }

    /** Eficiência de Ressonância perdida enquanto corrompido. */
    public double resonanceInstability() {
        return isCorrupted() ? instability : 0;
    }
}
