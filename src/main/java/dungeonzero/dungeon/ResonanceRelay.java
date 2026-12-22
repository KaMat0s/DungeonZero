package dungeonzero.dungeon;

/**
 * Relé de um circuito de ressonância da Fundição. Cada relé reage a uma das três frequências do jogo e tem símbolo
 * próprio além da cor (triângulo = ofensiva/vermelha, círculo = esquiva/azul, quadrado = defensiva/cinza).
 */
public final class ResonanceRelay {

    /** Frequência que alimenta o relé. */
    public enum Frequency {
        OFFENSIVE("ofensiva", "triângulo", "red"),
        DODGE("de esquiva", "círculo", "blue"),
        DEFENSIVE("defensiva", "quadrado", "gray");

        private final String displayName;
        private final String symbol;
        private final String spriteColor;

        Frequency(String displayName, String symbol, String spriteColor) {
            this.displayName = displayName;
            this.symbol = symbol;
            this.spriteColor = spriteColor;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getSymbol() {
            return symbol;
        }

        public String getSpriteColor() {
            return spriteColor;
        }
    }

    /** Recarga entre usos do mesmo relé. */
    public static final double COOLDOWN = 14;

    private Frequency frequency;
    private final int col;
    private final int row;
    private double cooldown;
    private double jammed;
    private int uses;

    public ResonanceRelay(Frequency frequency, int col, int row) {
        this.frequency = frequency;
        this.col = col;
        this.row = row;
    }

    public void update(double dt) {
        cooldown = Math.max(0, cooldown - dt);
        jammed = Math.max(0, jammed - dt);
    }

    /** Pronto para receber a frequência (fora da recarga e sem interferência). */
    public boolean isReady() {
        return cooldown <= 0 && jammed <= 0;
    }

    /** Usa o relé (começa a recarga). */
    public void trigger(double cooldownSeconds) {
        cooldown = cooldownSeconds;
        uses++;
    }

    /** Adianta a recarga (Lâminas de Relé). */
    public void reduceCooldown(double seconds) {
        cooldown = Math.max(0, cooldown - Math.max(0, seconds));
    }

    /** Interferência do Sino Rachado: o relé fica inutilizável por alguns segundos (sem acumular além disso). */
    public void jam(double seconds) {
        jammed = Math.max(jammed, Math.min(seconds, 4));
    }

    public boolean isJammed() {
        return jammed > 0;
    }

    /** Retune do relé (Axioma altera o funcionamento dos relés da arena na fase de Reprodução). */
    public void retune(Frequency next) {
        frequency = next;
    }

    public Frequency getFrequency() {
        return frequency;
    }

    public int getCol() {
        return col;
    }

    public int getRow() {
        return row;
    }

    public double getCenterX() {
        return col * 32 + 16;
    }

    public double getCenterY() {
        return row * 32 + 16;
    }

    public double getCooldown() {
        return cooldown;
    }

    public int getUses() {
        return uses;
    }

    public String spriteKey() {
        return "foundry_relay_" + frequency.getSpriteColor() + (isReady() ? "_on" : "_off");
    }
}
