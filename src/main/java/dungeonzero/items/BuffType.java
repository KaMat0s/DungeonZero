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
    PURITY("Pureza", "Limpa e bloqueia a corrupção", 0, 0, 0, 0, 0, 0);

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
