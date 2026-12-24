package dungeonzero.items;

import java.util.ArrayList;
import java.util.List;

/**
 * Efeitos temporários das poções do Luke. Todos os valores de balanceamento das poções de efeito ficam aqui.
 * Efeitos do mesmo tipo não acumulam: beber de novo renova a duração. Tipos diferentes somam os percentuais
 * (ver a ordem de cálculo em {@code Player}).
 */
public enum BuffType {
    FURY("Fúria", "+25% ataque", 0.25, 0, 0, 0, 0, 0),
    FORTITUDE("Fortaleza", "+30% defesa", 0, 0.30, 0, 0, 0, 0),
    AGILITY("Agilidade", "+20% velocidade", 0, 0, 0.20, 0, 0, 0),
    REFLEX("Reflexo", "-25% recarga da esquiva", 0, 0, 0, 0.25, 0, 0),
    REGENERATION("Regeneração", "+3 de vida/s", 0, 0, 0, 0, 3, 0),
    RESONANCE("Ressonância", "Frequências +50%", 0, 0, 0, 0, 0, 0.50),
    ABYSS("Abismo", "+40% atq, -20% def", 0.40, -0.20, 0, 0, 0, 0),
    /** Purificação: zera a corrupção ao beber e impede que ela suba enquanto durar. */
    PURITY("Pureza", "Limpa e bloqueia a corrupção", 0, 0, 0, 0, 0, 0),
    // 1.3: poções novas do Luke (efeitos aplicados onde cada regra mora: corrupção, esquiva, bloqueio, postura)
    /** Resistência: +30% de resistência a corrupção, calor e correntes. */
    RESISTANCE("Resistência", "+30% resistência a corrupção e calor", 0, 0, 0, 0, 0, 0),
    /** Impulso: esquiva recarrega 20% mais rápido e o ímpeto do golpe depois dela sobe +10%. */
    IMPULSE("Impulso", "Esquiva -20% recarga, ímpeto +10%", 0, 0, 0, 0.20, 0, 0),
    /** Estabilidade: bloqueio +15% e janela do bloqueio perfeito +0,08 s. */
    STABILITY("Estabilidade", "Bloqueio +15%, bloqueio perfeito mais fácil", 0, 0, 0, 0, 0, 0),
    /** Postura: golpes derrubam 30% mais postura. */
    POSTURE("Postura", "+30% de pressão na postura", 0, 0, 0, 0, 0, 0),
    /** Condução: +25% contra metal e relés da Fundição recarregam 25% mais rápido. */
    CONDUCTION("Condução", "+25% contra metal, relés mais rápidos", 0, 0, 0, 0, 0, 0);

    /** Valores das poções novas (1.3). */
    public static final double RESISTANCE_BONUS = 0.30;
    public static final double IMPULSE_MOMENTUM = 0.10;
    public static final double STABILITY_BLOCK = 0.15;
    public static final double STABILITY_PERFECT_WINDOW = 0.08;
    public static final double POSTURE_BONUS = 1.30;
    public static final double CONDUCTION_METAL = 1.25;
    public static final double CONDUCTION_RELAY = 0.75;

    private final String displayName;
    private final String shortDescription;
    private final double attackBonus;
    private final double defenseBonus;
    private final double speedBonus;
    private final double dodgeCooldownReduction;
    private final double regenPerSecond;
    private final double frequencyDurationBonus;

    BuffType(String displayName, String shortDescription, double attackBonus, double defenseBonus,
             double speedBonus, double dodgeCooldownReduction, double regenPerSecond, double frequencyDurationBonus) {
        this.displayName = displayName;
        this.shortDescription = shortDescription;
        this.attackBonus = attackBonus;
        this.defenseBonus = defenseBonus;
        this.speedBonus = speedBonus;
        this.dodgeCooldownReduction = dodgeCooldownReduction;
        this.regenPerSecond = regenPerSecond;
        this.frequencyDurationBonus = frequencyDurationBonus;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getShortDescription() {
        return shortDescription;
    }

    /** Fração somada ao multiplicador de ataque (0,25 = +25%). */
    public double getAttackBonus() {
        return attackBonus;
    }

    /** Fração somada ao multiplicador de defesa (pode ser negativa). */
    public double getDefenseBonus() {
        return defenseBonus;
    }

    public double getSpeedBonus() {
        return speedBonus;
    }

    /** Fração removida da recarga da esquiva. */
    public double getDodgeCooldownReduction() {
        return dodgeCooldownReduction;
    }

    public double getRegenPerSecond() {
        return regenPerSecond;
    }

    /** Fração extra de duração das frequências geradas enquanto o efeito está ativo. */
    public double getFrequencyDurationBonus() {
        return frequencyDurationBonus;
    }

    /** Linhas de efeito (inventário e loja). */
    public List<String> describe(double durationSeconds) {
        List<String> lines = new ArrayList<>();
        lines.add(shortDescription);
        lines.add("Dura " + Math.round(durationSeconds) + " s");
        return lines;
    }
}
