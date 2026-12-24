package dungeonzero.combat;

/**
 * Encantamentos de frequência vendidos pela Chrys. Apenas um fica equipado por vez. Nenhum altera as condições
 * de geração (golpes válidos, esquivas perfeitas e bloqueios continuam iguais): só prolongam durações.
 */
public enum ResonanceEnchantment {
    PERSISTENT_FURY("Fúria Persistente", ResonanceType.RED, 0.5, 0, 90, 1,
            "Frequência Vermelha dura 50% mais. Ainda exige os mesmos golpes válidos."),
    ARCANE_REFLEX("Reflexo Arcano", ResonanceType.BLUE, 0.5, 0, 110, 1,
            "Frequência Azul dura 50% mais. Não concede esquivas perfeitas nem altera a invulnerabilidade."),
    ANCESTRAL_FORTITUDE("Fortaleza Ancestral", ResonanceType.GRAY, 0.5, 0, 90, 1,
            "Frequência Cinza dura 50% mais. Não concede bloqueios automáticos."),
    ABYSS_HARMONY("Harmonia do Abismo", null, 0, 0.3, 200, 4,
            "Habilidades preparadas duram 30% mais. Só nos andares avançados."),
    // 1.3: técnicas com vantagem e desvantagem claras
    CADENCE_ECHO("Eco da Cadência", null, 0, 0, 160, 3,
            "Pulso da Cadência a cada 9 s (em vez de 12). Parado, a cadência cai duas vezes mais rápido."),
    EXACT_STEP("Passo Exato", null, 0, 0, 150, 2,
            "Janela da esquiva perfeita +0,05 s. A esquiva demora 15% mais para recarregar."),
    EXACT_GUARD("Guarda Exata", null, 0, 0, 150, 2,
            "Janela do bloqueio perfeito +0,10 s. O bloqueio comum deixa passar 15% a mais de dano."),
    TERRAIN_DOMINION("Domínio do Terreno", null, 0, 0, 170, 6,
            "Véus 25% maiores. Duram 20% menos."),
    POSTURE_BREAKER("Quebra-Postura", null, 0, 0, 170, 6,
            "Golpes derrubam 25% mais postura. Causam 10% menos dano."),
    SCENE_ATTUNEMENT("Sintonia do Cenário", null, 0, 0, 180, 4,
            "Reações do cenário (selos, cristais, máquinas) causam 50% mais dano. Combinações causam 10% menos.");

    private final String displayName;
    private final ResonanceType frequency;
    private final double frequencyBonus;
    private final double abilityBonus;
    private final int price;
    private final int minFloor;
    private final String description;

    ResonanceEnchantment(String displayName, ResonanceType frequency, double frequencyBonus, double abilityBonus,
                         int price, int minFloor, String description) {
        this.displayName = displayName;
        this.frequency = frequency;
        this.frequencyBonus = frequencyBonus;
        this.abilityBonus = abilityBonus;
        this.price = price;
        this.minFloor = minFloor;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** Frequência prolongada, ou null (Harmonia do Abismo). */
    public ResonanceType getFrequency() {
        return frequency;
    }

    /** Fração extra de duração da frequência indicada. */
    public double frequencyBonus(ResonanceType type) {
        return type == frequency ? frequencyBonus : 0;
    }

    /** Fração extra de duração das habilidades preparadas. */
    public double getAbilityBonus() {
        return abilityBonus;
    }

    public int getPrice() {
        return price;
    }

    public int getMinFloor() {
        return minFloor;
    }

    public String getDescription() {
        return description;
    }

    public String getIconKey() {
        return "ench_" + name().toLowerCase(java.util.Locale.ROOT);
    }
}
