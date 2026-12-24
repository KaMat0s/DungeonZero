package dungeonzero.dungeon;

/**
 * Diretor de encontros da Fundição: transforma o estilo observado pela memória da masmorra em pequenos ajustes na
 * composição dos andares seguintes. Regras:
 * <ul>
 *   <li>Limitado: só o estilo dominante conta; uma espécie de contrajogada ganha ×{@link #COUNTER} e uma espécie
 *       favorável ao estilo ganha ×{@link #FAVOR} — nenhuma espécie nova aparece antes do andar dela.</li>
 *   <li>Sinalizado: o ajuste vem com um texto anunciado ao entrar no andar.</li>
 *   <li>Reproduzível: o plano é gravado com o andar e a geração usa só ele e a seed.</li>
 *   <li>Não punitivo: sempre há uma espécie favorável junto da contrajogada; sem confiança suficiente, nada muda.</li>
 *   <li>1.3 — arma preferida: quando o estilo de jogo não é decisivo, a categoria de arma mais usada (mais da metade
 *       dos acertos) escolhe o ajuste, com a mesma força limitada e também anunciado.</li>
 * </ul>
 */
public final class EncounterDirector {

    public static final double COUNTER = 1.3;
    public static final double FAVOR = 1.25;
    /** Confiança mínima no perfil e combates observados para ajustar. */
    public static final double MIN_CONFIDENCE = 0.4;
    public static final int MIN_COMBATS = 3;

    /** Plano do andar: multiplicador por espécie e o aviso ao jogador (null = sem ajuste). */
    public record Plan(double[] species, String notice) {
        public static Plan neutral() {
            double[] w = new double[FoundryRoster.Species.values().length];
            java.util.Arrays.fill(w, 1.0);
            return new Plan(w, null);
        }

        public boolean isNeutral() {
            return notice == null;
        }

        /** Texto gravado no salvamento. */
        public String encode() {
            StringBuilder b = new StringBuilder();
            for (double v : species) {
                b.append(b.length() == 0 ? "" : ";").append(v);
            }
            return b + "|" + (notice == null ? "" : notice);
        }

        public static Plan decode(String raw) {
            if (raw == null || raw.isBlank()) {
                return neutral();
            }
            String[] parts = raw.split("\\|", 2);
            String[] f = parts[0].split(";");
            double[] w = new double[FoundryRoster.Species.values().length];
            java.util.Arrays.fill(w, 1.0);
            for (int i = 0; i < Math.min(w.length, f.length); i++) {
                w[i] = Math.max(0.5, Math.min(1.5, Double.parseDouble(f[i])));
            }
            String notice = parts.length > 1 && !parts[1].isBlank() ? parts[1] : null;
            return new Plan(w, notice);
        }
    }

    private EncounterDirector() {
    }

    /** Estilo dominante → (contrajogada, favorável, aviso). */
    public static Plan plan(double aggression, double defense, double evasion, double caution, double confidence,
                            int combatsObserved) {
        return plan(aggression, defense, evasion, caution, confidence, combatsObserved, null);
    }

    /**
     * Como {@link #plan(double, double, double, double, double, int)}, e com a categoria de arma preferida (nome do
     * enum, ou null) usada quando o estilo não decide.
     */
    public static Plan plan(double aggression, double defense, double evasion, double caution, double confidence,
                            int combatsObserved, String weaponPreference) {
        Plan plan = Plan.neutral();
        if (combatsObserved < MIN_COMBATS) {
            return plan;
        }
        if (confidence < MIN_CONFIDENCE || Math.max(Math.max(aggression, defense), Math.max(evasion, caution))
                < 0.35) {
            return weaponPlan(weaponPreference);
        }
        double[] s = {aggression, defense, evasion, caution};
        int top = 0;
        for (int i = 1; i < s.length; i++) {
            if (s[i] > s[top]) {
                top = i;
            }
        }
        FoundryRoster.Species counter;
        FoundryRoster.Species favor;
        String text;
        switch (top) {
            case 0 -> {
                counter = FoundryRoster.Species.WARDEN;
                favor = FoundryRoster.Species.BELL;
                text = "A Fundição notou seu ímpeto: mais Vigias de escudo — e mais Sinos frágeis para punir.";
            }
            case 1 -> {
                counter = FoundryRoster.Species.PRESSER;
                favor = FoundryRoster.Species.BELLOWS;
                text = "A Fundição notou sua guarda: mais Prensadores que furam bloqueios — e Foles lentos e previsíveis.";
            }
            case 2 -> {
                counter = FoundryRoster.Species.WEAVER;
                favor = FoundryRoster.Species.PRESSER;
                text = "A Fundição notou suas esquivas: mais Tecelões de correntes — e Prensadores de golpes lentos.";
            }
            default -> {
                counter = FoundryRoster.Species.HARPOONER;
                favor = FoundryRoster.Species.RIVETER;
                text = "A Fundição notou sua distância: mais Arpoadores que puxam — e Rastejantes leves.";
            }
        }
        plan.species()[counter.ordinal()] = COUNTER;
        plan.species()[favor.ordinal()] = FAVOR;
        return new Plan(plan.species(), text);
    }

    /** Ajuste pela arma preferida (1.3); categoria desconhecida ou equilibrada: nada muda. */
    static Plan weaponPlan(String category) {
        Plan plan = Plan.neutral();
        if (category == null) {
            return plan;
        }
        FoundryRoster.Species counter;
        FoundryRoster.Species favor;
        String text;
        switch (category) {
            case "HAMMER", "GREATSWORD", "AXE", "FLAIL" -> {
                counter = FoundryRoster.Species.RIVETER;
                favor = FoundryRoster.Species.PRESSER;
                text = "A Fundição notou suas armas pesadas: mais Rastejantes ágeis — e Prensadores lentos.";
            }
            case "DAGGER", "DUAL_BLADES", "RAPIER", "GAUNTLETS", "SABER" -> {
                counter = FoundryRoster.Species.WARDEN;
                favor = FoundryRoster.Species.BELLOWS;
                text = "A Fundição notou suas lâminas rápidas: mais Vigias de escudo — e Foles sem defesa.";
            }
            case "SPEAR", "HALBERD", "SCYTHE" -> {
                counter = FoundryRoster.Species.RIVETER;
                favor = FoundryRoster.Species.BELL;
                text = "A Fundição notou seu alcance: mais Rastejantes que entram por dentro — e Sinos parados.";
            }
            case "CROSSBOW" -> {
                counter = FoundryRoster.Species.HARPOONER;
                favor = FoundryRoster.Species.BELL;
                text = "A Fundição notou sua besta: mais Arpoadores que puxam — e Sinos para mirar.";
            }
            default -> {
                return plan;
            }
        }
        plan.species()[counter.ordinal()] = COUNTER;
        plan.species()[favor.ordinal()] = FAVOR;
        return new Plan(plan.species(), text);
    }
}
