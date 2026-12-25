package dungeonzero.combat;

import java.util.ArrayList;
import java.util.List;

/**
 * Regras da Ressonância:
 * <ul>
 *   <li>Fúria: golpes válidos consecutivos; Reflexo: esquiva perfeita; Fortaleza: bloqueios distintos.</li>
 *   <li>Cada frequência dura {@code frequencyDuration}; gerar de novo renova a duração.</li>
 *   <li>Duas frequências diferentes são consumidas na hora e formam a habilidade (a ordem não importa).</li>
 *   <li>Só uma habilidade preparada por vez, válida por {@code abilityDuration}; enquanto ela existe,
 *       nenhuma frequência é gerada e o progresso fica parado.</li>
 *   <li>A habilidade é consumida pela próxima ação correspondente.</li>
 * </ul>
 * Os temporizadores só avançam em {@link #update(double)}, que o jogo chama apenas no estado PLAYING.
 */
public class ResonanceSystem {

    /** Balanceamento, não estado da partida: transient para um salvo antigo não trazer números antigos (1.4.4). */
    private final transient ResonanceConfig config;
    private final ResonanceState state = new ResonanceState();
    private final CombatActionTracker tracker;
    private final ResonanceListener listener;
    private double frequencyBonusSeconds;
    /** Eficiência de ressonância do jogador menos 1 (atributo; 0 = base). */
    private double efficiencyBonus;
    private double potionFrequencyFraction;
    private ResonanceLoadout loadout = new ResonanceLoadout();

    /**
     * Habilidade preparada consumida, com a modificação fixada na preparação. {@code harmonized} (1.4.4): formada com
     * pelo menos uma frequência estável (esquiva perfeita precisa ou bloqueio perfeito) — ao acertar, abre a guarda do
     * alvo por {@link ResonanceConfig#harmonyExposure()} segundos (postura exposta: os golpes pressionam em dobro, a
     * mesma exposição das janelas de quebra dos chefes; nenhum multiplicador de dano mudou). Ver docs/BALANCEAMENTO.md,
     * seção 1.4.4.
     */
    public record PreparedAbility(ResonanceCombination combination, ResonanceModifier modifier, boolean harmonized) {

        public PreparedAbility(ResonanceCombination combination, ResonanceModifier modifier) {
            this(combination, modifier, false);
        }
    }

    /** Frequências ativas geradas por uma ação perfeita (estáveis). */
    /** Frequências ativas estáveis, um bit por tipo (inteiro para ir ao salvo; antes um EnumSet que não era gravado). */
    private int stableActive;
    private boolean preparedHarmonized;

    private static int bit(ResonanceType type) {
        return 1 << type.ordinal();
    }
    private int harmonizedPrepared;

    /** Habilidade preparada agora é harmonizada (1.4.4). */
    public boolean isPreparedHarmonized() {
        return state.getPrepared() != null && preparedHarmonized;
    }

    /** Habilidades harmonizadas preparadas na partida (medição). */
    public int getHarmonizedPrepared() {
        return harmonizedPrepared;
    }

    public ResonanceSystem(ResonanceConfig config, ResonanceListener listener) {
        this.config = config;
        this.tracker = new CombatActionTracker(config);
        this.listener = listener;
    }

    public void update(double deltaSeconds) {
        tracker.update(deltaSeconds);
        List<ResonanceType> expired = new ArrayList<>();
        for (ResonanceType type : ResonanceType.values()) {
            if (state.isActive(type)) {
                double remaining = state.getRemaining(type) - deltaSeconds;
                if (remaining <= 0) {
                    expired.add(type);
                } else {
                    state.setRemaining(type, remaining);
                }
            }
        }
        for (ResonanceType type : expired) {
            state.remove(type);
            stableActive &= ~bit(type);
            listener.onFrequencyExpired(type);
        }
        ResonanceCombination prepared = state.getPrepared();
        if (prepared != null) {
            double remaining = state.getPreparedRemaining() - deltaSeconds;
            if (remaining <= 0) {
                state.clearPrepared();
                preparedHarmonized = false;
                listener.onAbilityExpired(prepared);
            } else {
                state.setPreparedRemaining(remaining);
            }
        }
    }

    // ---------- Ações do combate ----------

    /** Golpe comum que causou dano (cada golpe é informado uma única vez). */
    public void onValidAttack() {
        if (isGenerationBlocked()) {
            return;
        }
        if (tracker.registerValidAttack()) {
            generate(ResonanceType.RED);
        }
    }

    /** Esquiva perfeita (uma por esquiva, nunca a esquiva que disparou uma habilidade). */
    public void onPerfectDodge() {
        if (!isGenerationBlocked()) {
            generate(ResonanceType.BLUE);
        }
    }

    /** Ataque inimigo bloqueado, identificado pelo id do ataque. */
    public void onBlock(long attackId) {
        if (isGenerationBlocked()) {
            return;
        }
        if (tracker.registerBlock(attackId)) {
            generate(ResonanceType.GRAY);
        }
    }

    /**
     * Bloqueio perfeito (1.3): vale como os dois bloqueios da Fortaleza de uma vez e gera uma frequência estável —
     * o cinza deixa de custar vida para ser carregado.
     */
    public void onPerfectBlock(long attackId) {
        if (isGenerationBlocked()) {
            return;
        }
        tracker.registerBlock(attackId); // não conta de novo se o mesmo golpe for informado outra vez
        stableNext = true;
        generate(ResonanceType.GRAY);
    }

    /** A próxima frequência gerada é estável (ressonância perfeita: esquiva precisa ou bloqueio perfeito). */
    public void markNextStable() {
        stableNext = true;
    }

    /** Fração extra de duração de uma frequência estável (respeita o limite de 2x da base). */
    public static final double STABLE_BONUS = 0.40;
    private boolean stableNext;
    private int stableFrequencies;

    /** Vezes em que uma defesa perfeita descartou o vermelho pendente para guardar o caminho defensivo (1.4.3). */
    private int defensivePriorities;

    public int getDefensivePriorities() {
        return defensivePriorities;
    }

    public int getStableFrequencies() {
        return stableFrequencies;
    }

    /**
     * Pulso da Cadência (1.3): uma oportunidade extra de ressonância. Gera a frequência indicada; com uma habilidade
     * já preparada, renova a duração dela (sem passar do limite).
     *
     * @return verdadeiro se fez algo
     */
    public boolean grantCadencePulse(ResonanceType type) {
        if (isGenerationBlocked()) {
            double renewed = Math.min(abilityDuration(), state.getPreparedRemaining() + 3.0);
            state.setPreparedRemaining(renewed);
            return true;
        }
        if (type == null) {
            return false;
        }
        generate(type);
        return true;
    }

    /** Dano recebido sem bloqueio reinicia a sequência de golpes. */
    public void onUnblockedDamage() {
        tracker.resetAttackStreak();
    }

    /**
     * Consome a habilidade preparada se ela for ativada pela ação informada.
     *
     * @return a habilidade consumida, ou null se não houver habilidade para essa ação
     */
    public ResonanceCombination consume(CombatAction action) {
        PreparedAbility ability = consumePrepared(action);
        return ability == null ? null : ability.combination();
    }

    /** Consome a habilidade preparada, devolvendo também a modificação fixada quando ela foi preparada. */
    public PreparedAbility consumePrepared(CombatAction action) {
        ResonanceCombination prepared = state.getPrepared();
        if (prepared == null || prepared.getTrigger() != action) {
            return null;
        }
        ResonanceModifier modifier = state.getPreparedModifier();
        boolean harmonized = preparedHarmonized;
        state.clearPrepared();
        preparedHarmonized = false;
        listener.onAbilityConsumed(prepared);
        return new PreparedAbility(prepared, modifier, harmonized);
    }

    /** Modificações e encantamento usados nas próximas preparações (as já preparadas não mudam). */
    public void setLoadout(ResonanceLoadout loadout) {
        this.loadout = loadout == null ? new ResonanceLoadout() : loadout;
    }

    public ResonanceLoadout getLoadout() {
        return loadout;
    }

    /** Fração extra de duração das frequências vinda de poções (Elixir de Ressonância). */
    public void setPotionFrequencyBonus(double fraction) {
        if (fraction < 0) {
            throw new IllegalArgumentException("Bônus negativo");
        }
        this.potionFrequencyFraction = fraction;
    }

    /**
     * Duração de uma nova frequência: (base + segundos de equipamento) x (1 + poção + encantamento + eficiência),
     * limitada a 2x a base ({@link WeavingLimits}).
     */
    public double frequencyDurationFor(ResonanceType type) {
        ResonanceEnchantment enchantment = loadout.getEnchantment();
        double fraction = potionFrequencyFraction + efficiencyBonus
                + WeaponResonance.frequencyBonus(weaponCategory, type)
                + (enchantment == null ? 0 : enchantment.frequencyBonus(type));
        return WeavingLimits.duration(config.frequencyDuration(), frequencyBonusSeconds, fraction);
    }

    /** Duração de uma nova habilidade preparada (Harmonia do Abismo +30%), limitada a 2x. */
    public double abilityDuration() {
        ResonanceEnchantment enchantment = loadout.getEnchantment();
        return WeavingLimits.duration(config.abilityDuration(), 0,
                enchantment == null ? 0 : enchantment.getAbilityBonus());
    }

    /** Habilidade preparada para a ação, sem consumir (ou null). */
    public ResonanceCombination peek(CombatAction action) {
        ResonanceCombination prepared = state.getPrepared();
        return prepared != null && prepared.getTrigger() == action ? prepared : null;
    }

    /** Descarta frequências, habilidade e progresso, sem emitir eventos (novo andar, morte, nova partida). */
    public void reset() {
        state.clear();
        tracker.resetAll();
        stableNext = false;
        stableActive = 0;
        preparedHarmonized = false;
    }

    /**
     * Segundos extras de duração das frequências, vindos dos equipamentos. Vale para as próximas frequências geradas;
     * não altera as janelas de esquiva perfeita, bloqueio ou sequência de golpes.
     */
    public void setFrequencyBonus(double seconds) {
        if (seconds < 0) {
            throw new IllegalArgumentException("Bônus negativo");
        }
        this.frequencyBonusSeconds = seconds;
    }

    private dungeonzero.items.WeaponCategory weaponCategory;

    /** Categoria da arma em mãos: sustenta a frequência da sua afinidade por mais tempo. */
    public void setWeaponCategory(dungeonzero.items.WeaponCategory category) {
        this.weaponCategory = category;
    }

    /** Eficiência de ressonância do jogador (atributo; 1,0 = base). */
    public void setEfficiency(double efficiency) {
        this.efficiencyBonus = Math.max(-0.5, efficiency - 1);
    }

    public double getFrequencyBonus() {
        return frequencyBonusSeconds;
    }

    public boolean isGenerationBlocked() {
        return state.getPrepared() != null;
    }

    private void generate(ResonanceType type) {
        boolean renewed = state.isActive(type);
        double duration = frequencyDurationFor(type);
        boolean stable = stableNext;
        if (stableNext) {
            stableNext = false;
            stableFrequencies++;
            duration = Math.min(config.frequencyDuration() * 2, duration * (1 + STABLE_BONUS));
        }
        if (stable && type == ResonanceType.BLUE && state.isActive(ResonanceType.RED)) {
            // 1.4.3 (§7): prioridade defensiva. O vermelho (golpes) está quase sempre ativo e combinava na hora com
            // qualquer frequência defensiva — o Véu Glacial (azul + cinza) era quase inalcançável (17 em 60 partidas
            // do bot equilibrado). Só a esquiva perfeita PRECISA (azul estável) descarta o vermelho pendente e guarda
            // o caminho defensivo: o próximo bloqueio forma o Véu. A esquiva perfeita comum continua formando a
            // Ruptura e o bloqueio perfeito continua formando o Colapso (docs/BALANCEAMENTO.md, seção 1.4.3).
            state.remove(ResonanceType.RED);
            stableActive &= ~bit(ResonanceType.RED);
            defensivePriorities++;
        }
        state.activate(type, duration);
        if (stable) {
            stableActive |= bit(type);
        } else if (!renewed) {
            stableActive &= ~bit(type);
        }
        listener.onFrequencyGenerated(type, renewed);
        for (ResonanceType other : ResonanceType.values()) {
            if (other != type && state.isActive(other)) {
                ResonanceCombination combination = ResonanceCombination.of(type, other);
                preparedHarmonized = (stableActive & (bit(type) | bit(other))) != 0;
                harmonizedPrepared += preparedHarmonized ? 1 : 0;
                stableActive &= ~bit(type);
                stableActive &= ~bit(other);
                state.remove(type);
                state.remove(other);
                state.prepare(combination, abilityDuration(), loadout.modifierFor(combination));
                tracker.resetAll();
                listener.onCombined(combination);
                return;
            }
        }
    }

    public ResonanceState getState() {
        return state;
    }

    public CombatActionTracker getTracker() {
        return tracker;
    }

    public ResonanceConfig getConfig() {
        return config;
    }
}
