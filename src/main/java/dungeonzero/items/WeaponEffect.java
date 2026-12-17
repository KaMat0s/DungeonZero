package dungeonzero.items;

/** Efeito especial de uma arma. */
public enum WeaponEffect {
    NONE("Nenhum", ResonanceBonus.NONE),
    /** Espada da Ressonância: +15% de dano nas habilidades especiais. Não gera frequências. */
    RESONANCE_FOCUS("Habilidades de Ressonância: +15% de dano", new ResonanceBonus(0, 0.15, 0));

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
