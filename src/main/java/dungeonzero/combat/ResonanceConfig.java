package dungeonzero.combat;

/**
 * Parâmetros de balanceamento da Ressonância e das habilidades especiais, centralizados e ajustáveis.
 * Tempos em segundos, distâncias em pixels, multiplicadores sobre o ataque do jogador.
 *
 * @param redHitsRequired          golpes válidos consecutivos para gerar Fúria
 * @param redMaxInterval           intervalo máximo entre golpes válidos da sequência
 * @param perfectDodgeWindow       janela de esquiva perfeita contada a partir do início da esquiva
 * @param grayBlocksRequired       bloqueios distintos para gerar Fortaleza
 * @param grayWindow               janela em que os bloqueios precisam ocorrer
 * @param frequencyDuration        duração de cada frequência disponível
 * @param abilityDuration          duração da habilidade preparada
 * @param ruptureDamageMultiplier  dano da Ruptura Carmesim
 * @param ruptureRange             alcance da Ruptura Carmesim
 * @param ruptureWidth             largura da Ruptura Carmesim
 * @param veilRadius               raio do Véu Glacial
 * @param veilDuration             duração do Véu Glacial
 * @param veilSlow                 redução de velocidade dentro do Véu
 * @param collapseRadius           raio do Colapso Titânico
 * @param collapseDamageMultiplier dano do Colapso Titânico
 * @param collapseKnockback        repulsão do Colapso Titânico
 * @param harmonyExposure          1.4.4: segundos de guarda aberta da habilidade harmonizada (0 desliga a harmonia —
 *                                 usado só no experimento controlado {@code ResonanceArena})
 */
public record ResonanceConfig(
        int redHitsRequired,
        double redMaxInterval,
        double perfectDodgeWindow,
        int grayBlocksRequired,
        double grayWindow,
        double frequencyDuration,
        double abilityDuration,
        double ruptureDamageMultiplier,
        double ruptureRange,
        double ruptureWidth,
        double veilRadius,
        double veilDuration,
        double veilSlow,
        double collapseRadius,
        double collapseDamageMultiplier,
        double collapseKnockback,
        double harmonyExposure) {

    /**
     * Valores do jogo. 1.4.2: dano da Ruptura 1,5 → 3,0 e do Colapso 1,3 → 2,6 × ataque — medido com o bot, as
     * habilidades eram 3,4–5,1% do dano total (uma habilidade valia um golpe comum, embora pedisse duas frequências
     * diferentes) e jogar buscando ressonâncias não dava vantagem nenhuma. Ver {@code docs/BALANCEAMENTO.md}, 1.4.2.
     */
    public static final ResonanceConfig DEFAULT = new ResonanceConfig(
            3, 2.0, 0.15, 2, 5.0, 8.0, 10.0,
            3.0, 120, 28,
            64, 4.0, 0.45,
            96, 2.6, 40,
            2.5);

    public ResonanceConfig {
        if (redHitsRequired < 1 || grayBlocksRequired < 1) {
            throw new IllegalArgumentException("Quantidades devem ser positivas");
        }
        if (redMaxInterval <= 0 || perfectDodgeWindow <= 0 || grayWindow <= 0
                || frequencyDuration <= 0 || abilityDuration <= 0 || veilDuration <= 0) {
            throw new IllegalArgumentException("Tempos devem ser positivos");
        }
        if (harmonyExposure < 0) {
            throw new IllegalArgumentException("Exposição da harmonia não pode ser negativa");
        }
        if (veilSlow < 0 || veilSlow >= 1) {
            throw new IllegalArgumentException("Lentidão deve estar em [0, 1)");
        }
    }

    /** Cópia com outros multiplicadores de dano da Ruptura Carmesim e do Colapso Titânico (1.4.2). */
    public ResonanceConfig withAbilityDamage(double rupture, double collapse) {
        return new ResonanceConfig(redHitsRequired, redMaxInterval, perfectDodgeWindow, grayBlocksRequired, grayWindow,
                frequencyDuration, abilityDuration, rupture, ruptureRange, ruptureWidth,
                veilRadius, veilDuration, veilSlow, collapseRadius, collapse, collapseKnockback, harmonyExposure);
    }

    /** Cópia com outra janela de esquiva perfeita. */
    public ResonanceConfig withPerfectDodgeWindow(double seconds) {
        return new ResonanceConfig(redHitsRequired, redMaxInterval, seconds, grayBlocksRequired, grayWindow,
                frequencyDuration, abilityDuration, ruptureDamageMultiplier, ruptureRange, ruptureWidth,
                veilRadius, veilDuration, veilSlow, collapseRadius, collapseDamageMultiplier, collapseKnockback,
                harmonyExposure);
    }

    /** Cópia com outra duração da guarda aberta da habilidade harmonizada (0 desliga; 1.4.4, experimento). */
    public ResonanceConfig withHarmonyExposure(double seconds) {
        return new ResonanceConfig(redHitsRequired, redMaxInterval, perfectDodgeWindow, grayBlocksRequired, grayWindow,
                frequencyDuration, abilityDuration, ruptureDamageMultiplier, ruptureRange, ruptureWidth,
                veilRadius, veilDuration, veilSlow, collapseRadius, collapseDamageMultiplier, collapseKnockback,
                seconds);
    }
}
