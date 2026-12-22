package dungeonzero.items;

/** Efeito especial de uma arma. */
public enum WeaponEffect {
    NONE("Nenhum", ResonanceBonus.NONE),
    /** Espada da Ressonância: +15% de dano nas habilidades especiais. Não gera frequências. */
    RESONANCE_FOCUS("Habilidades de Ressonância: +15% de dano", new ResonanceBonus(0, 0.15, 0)),
    /** Martelo Titânico: recompensa quem quebra a postura primeiro. */
    SHATTER("+35% de dano em inimigos com a postura quebrada ou atordoados", ResonanceBonus.NONE),
    /** Foice Espectral: sustento pela quebra de postura (troca dano por recuperação). */
    REAPER("Quebrar a postura de um inimigo cura 8% da vida máxima", ResonanceBonus.NONE),
    /** Lâmina do Abismo: pressão de postura muito maior. */
    SUNDER("+50% de pressão na postura dos inimigos", ResonanceBonus.NONE),
    /** Malho de Prensa (Fundição): a quebra de postura solta um impacto em volta do alvo. */
    AFTERSHOCK("Quebrar a postura solta um impacto em volta do alvo (40% do ataque)", ResonanceBonus.NONE),
    /** Lâminas de Relé (Fundição): golpes em metal recarregam os relés da sala. */
    RELAY_CHARGE("Golpes em inimigos metálicos recarregam os relés da sala (-0,8 s por golpe)", ResonanceBonus.NONE),
    /** Lança de Cobre (Fundição): conduz contra metal. */
    CONDUCTOR("+25% de dano em inimigos metálicos", ResonanceBonus.NONE);

    public static final double AFTERSHOCK_RADIUS = 70;
    public static final double AFTERSHOCK_DAMAGE = 0.4;
    public static final double RELAY_CHARGE_SECONDS = 0.8;
    public static final double CONDUCTOR_MULTIPLIER = 1.25;
    public static final double SHATTER_MULTIPLIER = 1.35;
    public static final double REAPER_HEAL = 0.08;
    public static final double SUNDER_MULTIPLIER = 1.5;

    private final String description;
    private final ResonanceBonus resonanceBonus;

    WeaponEffect(String description, ResonanceBonus resonanceBonus) {
        this.description = description;
        this.resonanceBonus = resonanceBonus;
    }

    public String getDescription() {
        return description;
    }

    public ResonanceBonus getResonanceBonus() {
        return resonanceBonus;
    }
}
