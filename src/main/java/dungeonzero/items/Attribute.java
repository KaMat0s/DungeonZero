package dungeonzero.items;

/**
 * Atributos do jogador. O valor final de cada um é calculado num lugar só
 * (PlayerAttributes, no pacote de entidades) a partir das fontes: base, evolução da partida, equipamentos,
 * acessórios, efeitos temporários e encantamentos. Base e limites ficam em balance.properties ({@code attr.<chave>}).
 */
public enum Attribute {
    MAX_HP("maxHp", "Vida máxima", false),
    ATTACK("attack", "Poder de ataque", false),
    DEFENSE("defense", "Defesa", false),
    MOVE_SPEED("moveSpeed", "Velocidade de movimento", false),
    ATTACK_SPEED("attackSpeed", "Velocidade de ataque", true),
    CRIT_CHANCE("critChance", "Chance de crítico", true),
    CRIT_DAMAGE("critDamage", "Dano crítico", true),
    STATUS_RESIST("statusResist", "Resistência a efeitos", true),
    BLOCK_EFFICIENCY("blockEfficiency", "Eficiência de bloqueio", true),
    DODGE_RECOVERY("dodgeRecovery", "Recarga da esquiva", false),
    RESONANCE_EFFICIENCY("resonanceEfficiency", "Eficiência de ressonância", true);

    private final String key;
    private final String displayName;
    private final boolean fractional;

    Attribute(String key, String displayName, boolean fractional) {
        this.key = key;
        this.displayName = displayName;
        this.fractional = fractional;
    }

    /** Chave em balance.properties ({@code attr.<key>}). */
    public String getKey() {
        return key;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** Valor fracionário (ex.: 0,05 = 5%) em vez de inteiro. */
    public boolean isFractional() {
        return fractional;
    }
}
