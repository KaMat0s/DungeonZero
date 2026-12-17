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
        double collapseKnockback) {

    /** Valores iniciais do documento de expansão. */
    public static final ResonanceConfig DEFAULT = new ResonanceConfig(
            3, 2.0, 0.15, 2, 5.0, 8.0, 10.0,
            1.5, 120, 28,
            64, 4.0, 0.45,
            96, 1.3, 40);

    public ResonanceConfig {
        if (redHitsRequired < 1 || grayBlocksRequired < 1) {
            throw new IllegalArgumentException("Quantidades devem ser positivas");
        }
        if (redMaxInterval <= 0 || perfectDodgeWindow <= 0 || grayWindow <= 0
                || frequencyDuration <= 0 || abilityDuration <= 0 || veilDuration <= 0) {
            throw new IllegalArgumentException("Tempos devem ser positivos");
        }
        if (veilSlow < 0 || veilSlow >= 1) {
            throw new IllegalArgumentException("Lentidão deve estar em [0, 1)");
        }
    }

    /** Cópia com outra janela de esquiva perfeita. */
    public ResonanceConfig withPerfectDodgeWindow(double seconds) {
        return new ResonanceConfig(redHitsRequired, redMaxInterval, seconds, grayBlocksRequired, grayWindow,
                frequencyDuration, abilityDuration, ruptureDamageMultiplier, ruptureRange, ruptureWidth,
                veilRadius, veilDuration, veilSlow, collapseRadius, collapseDamageMultiplier, collapseKnockback);
    }
}
