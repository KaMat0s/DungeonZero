package dungeonzero.ai.core;

import java.util.Random;

/**
 * Traços individuais (0 a 1) que diferenciam inimigos da mesma espécie. Gerados pela seed da partida
 * a partir de uma tendência da espécie com variação controlada (±0,2).
 */
public record Personality(double aggression, double courage, double patience, double precision,
                          double defensiveness, double flanking, double adaptability) {

    private static final double SPREAD = 0.2;

    public Personality {
        aggression = clamp(aggression);
        courage = clamp(courage);
        patience = clamp(patience);
        precision = clamp(precision);
        defensiveness = clamp(defensiveness);
        flanking = clamp(flanking);
        adaptability = clamp(adaptability);
    }

    /** Personalidade neutra (0,5 em tudo), útil em testes. */
    public static final Personality NEUTRAL = new Personality(0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 0.5);

    /** Sorteia variações em torno da tendência da espécie. */
    public static Personality generate(Personality speciesBias, Random random) {
        return new Personality(
                vary(speciesBias.aggression, random), vary(speciesBias.courage, random),
                vary(speciesBias.patience, random), vary(speciesBias.precision, random),
                vary(speciesBias.defensiveness, random), vary(speciesBias.flanking, random),
                vary(speciesBias.adaptability, random));
    }

    /** Fator aplicado ao limite de adaptação do andar (0,8 a 1,2). */
    public double adaptationFactor() {
        return 0.8 + 0.4 * adaptability;
    }

    /** Rótulo curto do traço mais marcante (diagnóstico). */
    public String label() {
        double[] values = {aggression, 1 - courage, patience, defensiveness, flanking};
        String[] names = {"agressivo", "medroso", "paciente", "defensivo", "flanqueador"};
        int best = 0;
        for (int i = 1; i < values.length; i++) {
            if (values[i] > values[best]) {
                best = i;
            }
        }
        return values[best] < 0.6 ? "equilibrado" : names[best];
    }

    private static double vary(double base, Random random) {
        return clamp(base + (random.nextDouble() * 2 - 1) * SPREAD);
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }
}
