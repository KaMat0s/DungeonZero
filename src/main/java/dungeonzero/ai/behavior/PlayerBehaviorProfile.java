package dungeonzero.ai.behavior;

/**
 * Pontuações independentes de estilo (0 a 1, não somam 100%), já multiplicadas pela confiança.
 *
 * @param aggression agressividade
 * @param defense    defesa
 * @param evasion    evasão
 * @param caution    cautela
 * @param healing    dependência de cura
 * @param confidence confiança nas observações (0 a 1; 1 após o mínimo de observações)
 */
public record PlayerBehaviorProfile(double aggression, double defense, double evasion, double caution,
                                    double healing, double confidence) {

    /** Pontuação mínima para uma tendência ser considerada relevante. */
    public static final double RELEVANT = 0.35;
    /** Perfil sem informação. */
    public static final PlayerBehaviorProfile UNKNOWN = new PlayerBehaviorProfile(0, 0, 0, 0, 0, 0);

    public double score(PlayStyle style) {
        return switch (style) {
            case AGGRESSIVE -> aggression;
            case DEFENSIVE -> defense;
            case EVASIVE -> evasion;
            case CAUTIOUS -> caution;
            case HEALING -> healing;
            case BALANCED, UNKNOWN -> 0;
        };
    }

    /**
     * Tendência dominante. Sem confiança suficiente: UNKNOWN. Várias tendências relevantes e próximas: BALANCED.
     */
    public PlayStyle dominant() {
        if (confidence < 1) {
            return PlayStyle.UNKNOWN;
        }
        PlayStyle best = PlayStyle.UNKNOWN;
        double bestScore = 0;
        int relevant = 0;
        double secondScore = 0;
        for (PlayStyle s : new PlayStyle[]{PlayStyle.AGGRESSIVE, PlayStyle.DEFENSIVE, PlayStyle.EVASIVE,
                PlayStyle.CAUTIOUS, PlayStyle.HEALING}) {
            double v = score(s);
            if (v >= RELEVANT) {
                relevant++;
            }
            if (v > bestScore) {
                secondScore = bestScore;
                bestScore = v;
                best = s;
            } else if (v > secondScore) {
                secondScore = v;
            }
        }
        if (bestScore < RELEVANT) {
            return PlayStyle.BALANCED;
        }
        if (relevant >= 3 && bestScore - secondScore < 0.12) {
            return PlayStyle.BALANCED;
        }
        return best;
    }

    /** Segunda tendência relevante, ou null. */
    public PlayStyle secondary() {
        PlayStyle first = dominant();
        PlayStyle best = null;
        double bestScore = RELEVANT;
        for (PlayStyle s : new PlayStyle[]{PlayStyle.AGGRESSIVE, PlayStyle.DEFENSIVE, PlayStyle.EVASIVE,
                PlayStyle.CAUTIOUS, PlayStyle.HEALING}) {
            if (s != first && score(s) >= bestScore) {
                best = s;
                bestScore = score(s);
            }
        }
        return best;
    }

    /** Mistura com outro perfil (peso do outro de 0 a 1), usada para combinar memória coletiva e observação. */
    public PlayerBehaviorProfile blend(PlayerBehaviorProfile other, double otherWeight) {
        double w = Math.max(0, Math.min(1, otherWeight));
        double k = 1 - w;
        return new PlayerBehaviorProfile(aggression * k + other.aggression * w, defense * k + other.defense * w,
                evasion * k + other.evasion * w, caution * k + other.caution * w, healing * k + other.healing * w,
                Math.max(confidence, other.confidence));
    }

    /** Variedade de estilo (0 = previsível, 1 = muito variado): reduz a confiança das previsões. */
    public double diversity() {
        double[] v = {aggression, defense, evasion, caution};
        double max = 0;
        double min = 1;
        for (double x : v) {
            max = Math.max(max, x);
            min = Math.min(min, x);
        }
        return max <= 0 ? 0 : 1 - (max - min) / max;
    }
}
