package dungeonzero.combat;

import java.util.List;

/**
 * As nove modificações da Tecelagem de Ressonâncias (três por combinação). Cada uma tem benefícios e
 * penalidades; todos os parâmetros ficam aqui.
 * <ul>
 *   <li>{@code damage}: multiplicador do dano da habilidade (1 = original);</li>
 *   <li>{@code size}: multiplicador do alcance (Ruptura) ou do raio (Véu e Colapso);</li>
 *   <li>{@code duration}: multiplicador da duração da área (Véu);</li>
 *   <li>{@code slowDelta}: pontos percentuais somados à lentidão do Véu (negativo = menos lentidão).</li>
 * </ul>
 */
public enum ResonanceModifier {
    RUPTURE_VORACIOUS("Ruptura Voraz", ResonanceCombination.CRIMSON_RUPTURE, 140, 1, Behavior.NONE,
            1.25, 0.80, 1, 0,
            "Corte vermelho intenso com brasas.",
            List.of("+25% de dano"), List.of("-20% de alcance")),
    RUPTURE_SPECTRAL("Ruptura Espectral", ResonanceCombination.CRIMSON_RUPTURE, 120, 2, Behavior.NONE,
            0.85, 1.40, 1, 0,
            "Corte azul e roxo com rastro espectral. Não atravessa paredes.",
            List.of("+40% de alcance", "Continua atingindo vários inimigos"), List.of("-15% de dano")),
    RUPTURE_VITAL("Ruptura Vital", ResonanceCombination.CRIMSON_RUPTURE, 170, 3, Behavior.LIFESTEAL,
            0.80, 1, 1, 0,
            "Energia carmesim volta ao jogador depois de atingir inimigos vivos.",
            List.of("Recupera 10% do dano causado", "Limite: 15% da vida máxima por uso"), List.of("-20% de dano")),
    VEIL_ETERNAL("Véu Eterno", ResonanceCombination.GLACIAL_VEIL, 120, 1, Behavior.NONE,
            1, 1, 1.75, -0.10,
            "Runas persistentes em névoa azul e prateada.",
            List.of("+75% de duração da área"), List.of("-10 pontos de lentidão")),
    VEIL_EXPANSIVE("Véu Expansivo", ResonanceCombination.GLACIAL_VEIL, 140, 2, Behavior.NONE,
            1, 1.50, 0.75, 0,
            "Círculo mágico maior, com expansão inicial das runas.",
            List.of("+50% de raio"), List.of("-25% de duração")),
    VEIL_SHATTERED("Véu Estilhaçado", ResonanceCombination.GLACIAL_VEIL, 160, 3, Behavior.TWIN_AREAS,
            1, 0.65, 0.75, -0.05,
            "Duas áreas: no início e no fim da esquiva. Sobreposição não acumula lentidão.",
            List.of("Duas áreas (início e fim da esquiva)"),
            List.of("65% do raio em cada área", "-25% de duração", "-5 pontos de lentidão")),
    COLLAPSE_BRUTAL("Colapso Brutal", ResonanceCombination.TITANIC_COLLAPSE, 160, 1, Behavior.NONE,
            1.40, 0.70, 1, 0,
            "Explosão vermelha concentrada. O chefe continua imune à repulsão.",
            List.of("+40% de dano"), List.of("-30% de raio")),
    COLLAPSE_GRAVITATIONAL("Colapso Gravitacional", ResonanceCombination.TITANIC_COLLAPSE, 180, 2, Behavior.PULL,
            0.75, 1, 1, 0,
            "Onda roxa e prateada que puxa os inimigos para perto. Respeita paredes e imunidades.",
            List.of("Atrai inimigos em vez de repelir"), List.of("-25% de dano")),
    COLLAPSE_ECHOING("Colapso Ecoante", ResonanceCombination.TITANIC_COLLAPSE, 200, 3, Behavior.ECHO,
            1, 1, 1, 0,
            "Duas ondas no mesmo local: 60% do dano e, 0,6 s depois, 40%.",
            List.of("Segunda onda no mesmo ponto", "Cada onda acerta cada inimigo uma vez"),
            List.of("Dano dividido: 60% + 40%", "Segunda onda é cancelada ao sair da sala")),
    // ---------- Fundição (andar 21+): interações com relés e máquinas ----------
    RUPTURE_CONDUCTIVE("Ruptura Condutora", ResonanceCombination.CRIMSON_RUPTURE, 210, 21, Behavior.RELAY_CHARGE,
            0.90, 1, 1, 0,
            "Corte cor de cobre que corre pelo metal até os relés.",
            List.of("Cada inimigo metálico atingido adianta 2 s a recarga dos relés da sala"), List.of("-10% de dano")),
    COLLAPSE_STABILIZING("Colapso Estabilizador", ResonanceCombination.TITANIC_COLLAPSE, 220, 21, Behavior.STABILIZE,
            0.80, 1, 1, 0,
            "Onda cinzenta que trava engrenagens e apaga brasas.",
            List.of("Prensas e dutos da sala parados por 5 s", "Apaga calor e correntes dentro do raio"),
            List.of("-20% de dano"));

    /** Comportamento especial além dos multiplicadores. */
    public enum Behavior { NONE, LIFESTEAL, TWIN_AREAS, PULL, ECHO, RELAY_CHARGE, STABILIZE }

    /** Ruptura Condutora: recarga adiantada por inimigo metálico atingido. Colapso Estabilizador: segundos parados. */
    public static final double CONDUCTIVE_SECONDS = 2.0;
    public static final double STABILIZE_SECONDS = 5.0;

    /** Ruptura Vital: fração do dano causado convertida em vida. */
    public static final double LIFESTEAL_FRACTION = 0.10;
    /** Ruptura Vital: cura máxima por ativação (fração da vida máxima). */
    public static final double LIFESTEAL_CAP = 0.15;
    /** Colapso Ecoante: fração do dano de cada onda e intervalo. */
    public static final double ECHO_FIRST = 0.60;
    public static final double ECHO_SECOND = 0.40;
    public static final double ECHO_DELAY = 0.60;
    /** Colapso Gravitacional: distância de atração e distância mínima mantida do jogador. */
    public static final double PULL_DISTANCE = 30;
    public static final double PULL_MIN_DISTANCE = 26;

    private final String displayName;
    private final ResonanceCombination combination;
    private final int price;
    private final int minFloor;
    private final Behavior behavior;
    private final double damage;
    private final double size;
    private final double duration;
    private final double slowDelta;
    private final String description;
    private final List<String> benefits;
    private final List<String> penalties;

    ResonanceModifier(String displayName, ResonanceCombination combination, int price, int minFloor,
                      Behavior behavior, double damage, double size, double duration, double slowDelta,
                      String description, List<String> benefits, List<String> penalties) {
        this.displayName = displayName;
        this.combination = combination;
        this.price = price;
        this.minFloor = minFloor;
        this.behavior = behavior;
        this.damage = damage;
        this.size = size;
        this.duration = duration;
        this.slowDelta = slowDelta;
        this.description = description;
        this.benefits = benefits;
        this.penalties = penalties;
    }

    public String getDisplayName() {
        return displayName;
    }

    public ResonanceCombination getCombination() {
        return combination;
    }

    public int getPrice() {
        return price;
    }

    /** Primeiro andar em que a Chrys oferece a modificação. */
    public int getMinFloor() {
        return minFloor;
    }

    public Behavior getBehavior() {
        return behavior;
    }

    public double getDamageMultiplier() {
        return damage;
    }

    public double getSizeMultiplier() {
        return size;
    }

    public double getDurationMultiplier() {
        return duration;
    }

    public double getSlowDelta() {
        return slowDelta;
    }

    public String getDescription() {
        return description;
    }

    public List<String> getBenefits() {
        return benefits;
    }

    public List<String> getPenalties() {
        return penalties;
    }

    /** Chave do ícone exclusivo. */
    public String getIconKey() {
        return "mod_" + name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Modificações de uma combinação, na ordem do catálogo. */
    public static List<ResonanceModifier> of(ResonanceCombination combination) {
        return java.util.Arrays.stream(values()).filter(m -> m.combination == combination).toList();
    }
}
