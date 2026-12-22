package dungeonzero.entities;

/**
 * Modificadores de elite (a partir do 6º andar, chance na coluna "eliteChance" do balanceamento).
 * Cada um muda o jeito de lutar contra o inimigo, não só os números:
 * <ul>
 *   <li><b>Guardião</b>: muita vida, postura e defesa; lento. Pede armas de impacto e quebra de postura.</li>
 *   <li><b>Frenético</b>: rápido, ataca mais vezes com preparação mais curta (nunca abaixo do mínimo de reação).</li>
 *   <li><b>Corrompido</b>: bate mais forte e, ao morrer, explode em estilhaços de cristal que voam em leque.</li>
 *   <li><b>Ressonante</b>: metade do dano das habilidades de Ressonância e quase imune a lentidão.</li>
 *   <li><b>Comandante</b>: fortalece os aliados próximos (dano e ritmo); quando cai, os aliados vacilam.</li>
 *   <li><b>Temperado</b> (Fundição): postura e defesa altas; ao cair, deixa calor no chão por pouco tempo.</li>
 * </ul>
 * O pacote de entidades não lê o balanceamento por elite: os números de cada modificador ficam aqui, juntos.
 */
public enum EliteModifier {
    GUARDIAN("Guardião", 1.60, 1.00, 0.88, 1.00, 1.00, 4, 1.80, 0xFF8FB8E8),
    FRENZIED("Frenético", 0.90, 1.00, 1.30, 0.70, 0.85, 0, 1.00, 0xFFFF6A3A),
    CORRUPTED("Corrompido", 1.15, 1.25, 1.00, 1.00, 1.00, 0, 1.00, 0xFFB45CFF),
    RESONANT("Ressonante", 1.25, 1.00, 1.00, 1.00, 1.00, 1, 1.20, 0xFF6AE0E0),
    COMMANDER("Comandante", 1.40, 1.10, 1.00, 1.00, 1.00, 2, 1.40, 0xFFFFD45C),
    /** Fundição (21+): metal temperado — postura e defesa altas; ao cair, deixa uma poça de calor anunciada. */
    TEMPERED("Temperado", 1.30, 1.10, 0.95, 1.00, 1.00, 2, 1.50, 0xFFFF9A3C);

    /** Calor deixado pelo Temperado ao cair (aviso, duração, fração do ataque por pulso). */
    public static final double TEMPERED_HEAT_WARNING = 0.6;
    public static final double TEMPERED_HEAT_SECONDS = 3.0;
    public static final double TEMPERED_HEAT_DAMAGE = 0.25;

    /** Fração do dano recebido de habilidades de Ressonância pelo elite Ressonante. */
    public static final double RESONANT_ABILITY_DAMAGE = 0.5;
    /** Lentidão máxima aceita pelo elite Ressonante. */
    public static final double RESONANT_MAX_SLOW = 0.15;
    /** Alcance da aura do Comandante. */
    public static final double COMMAND_RADIUS = 170;
    /** Bônus de dano dos aliados sob comando. */
    public static final double COMMAND_DAMAGE = 1.15;
    /** Multiplicador do intervalo entre ataques dos aliados sob comando (menor = mais ataques). */
    public static final double COMMAND_INTERVAL = 0.80;
    /** Vacilo dos aliados próximos quando o Comandante cai. */
    public static final double COMMAND_LOSS_STUN = 0.8;
    /** Estilhaços do Corrompido ao morrer. */
    public static final int CORRUPTED_SHARDS = 6;
    public static final double CORRUPTED_SHARD_SPEED = 150;
    public static final double CORRUPTED_SHARD_DAMAGE = 0.6;
    /** Ouro e XP extras de qualquer elite (o XP usa o multiplicador do balanceamento). */
    public static final double GOLD_MULTIPLIER = 2.0;

    private final String displayName;
    private final double hp;
    private final double damage;
    private final double speed;
    private final double attackInterval;
    private final double windup;
    private final int defenseBonus;
    private final double posture;
    private final int color;

    EliteModifier(String displayName, double hp, double damage, double speed, double attackInterval, double windup,
                  int defenseBonus, double posture, int color) {
        this.displayName = displayName;
        this.hp = hp;
        this.damage = damage;
        this.speed = speed;
        this.attackInterval = attackInterval;
        this.windup = windup;
        this.defenseBonus = defenseBonus;
        this.posture = posture;
        this.color = color;
    }

    public String getDisplayName() {
        return displayName;
    }

    public double hpMultiplier() {
        return hp;
    }

    public double damageMultiplier() {
        return damage;
    }

    public double speedMultiplier() {
        return speed;
    }

    public double attackIntervalMultiplier() {
        return attackInterval;
    }

    public double windupMultiplier() {
        return windup;
    }

    public int defenseBonus() {
        return defenseBonus;
    }

    public double postureMultiplier() {
        return posture;
    }

    /** Cor do contorno e do nome (ARGB). */
    public int color() {
        return color;
    }
}
