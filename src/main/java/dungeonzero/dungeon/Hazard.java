package dungeonzero.dungeon;

/**
 * Perigo no chão da sala (Cavernas da Corrupção):
 * <ul>
 *   <li>{@link Kind#CRYSTAL_PATCH}: região contaminada fixa, gerada com a sala (só corrompe);</li>
 *   <li>{@link Kind#POOL}: poça temporária deixada por um Corrupted Slime (só corrompe);</li>
 *   <li>{@link Kind#VOID_ZONE}: área do Void Caster: anunciada (sem efeito) e depois ativa (fere e corrompe);</li>
 *   <li>{@link Kind#SPIKE}: cristais que brotam do chão (chefes): aviso e depois um golpe único;</li>
 *   <li>{@link Kind#BLAST}: cogumelo explosivo (Mantenedor Fúngico): aviso longo e explosão única em área;</li>
 *   <li>{@link Kind#SHOCKWAVE}: onda de choque (Malakar): anel que se expande e fere uma vez quem ele cruzar
 *       (esquivar no momento certo atravessa a onda).</li>
 * </ul>
 * Os efeitos sobre o jogador ficam no sistema de corrupção; aqui só há forma e tempo.
 */
public final class Hazard {

    /** Tipo de perigo. */
    /**
     * Tipos. Fundição: HEAT (área de calor temporária com dano por pulso, some sozinha), SNARE (corrente no chão: só
     * reduz a velocidade e se solta sozinha), PRESS (golpe de prensa: aviso e um único impacto).
     */
    public enum Kind { CRYSTAL_PATCH, POOL, VOID_ZONE, SPIKE, BLAST, SHOCKWAVE, HEAT, SNARE, PRESS, ECHO }

    /** Espessura do anel da onda de choque. */
    public static final double WAVE_THICKNESS = 16;

    private final Kind kind;
    private final double x;
    private final double y;
    private double radius;
    private final double growth;
    private boolean hitDone;
    private final int damage;
    private double warning;
    private double remaining;
    private final double total;
    private double age;

    private Hazard(Kind kind, double x, double y, double radius, double warning, double seconds, int damage) {
        this(kind, x, y, radius, warning, seconds, damage, 0);
    }

    private Hazard(Kind kind, double x, double y, double radius, double warning, double seconds, int damage,
                   double growth) {
        if (radius <= 0) {
            throw new IllegalArgumentException("Raio inválido");
        }
        this.kind = kind;
        this.x = x;
        this.y = y;
        this.radius = radius;
        this.warning = warning;
        this.remaining = seconds;
        this.total = seconds;
        this.damage = damage;
        this.growth = growth;
        this.totalWarning = warning;
    }

    private final double totalWarning;
    private boolean slag;

    /** Explosão de escória (cone do Fole de Escória): mesma regra do BLAST, desenho da Fundição. */
    public Hazard markSlag() {
        slag = true;
        return this;
    }

    public boolean isSlag() {
        return slag;
    }

    private boolean mycelium;

    /** Micélio do Mantenedor Fúngico (1.4.1): poça temporária com desenho de fios de fungo. */
    public Hazard markMycelium() {
        mycelium = true;
        return this;
    }

    public boolean isMycelium() {
        return mycelium;
    }

    private boolean sweep;

    /** Varredura da Recalibração do Axioma (1.4.1): eco desenhado como faixa de varredura (célula cheia). */
    public Hazard markSweep() {
        sweep = true;
        return this;
    }

    public boolean isSweep() {
        return sweep;
    }

    private boolean crystal;

    /** Implosão de cristal (Malakar, 1.4.1): mesma regra do BLAST, desenho de cristal em vez de cogumelo. */
    public Hazard markCrystal() {
        crystal = true;
        return this;
    }

    public boolean isCrystal() {
        return crystal;
    }

    /** Cristais que brotam: aviso curto e um golpe. */
    public static Hazard spike(double x, double y, double radius, double warning, int damage) {
        return new Hazard(Kind.SPIKE, x, y, radius, warning, 0.45, damage);
    }

    /** Cogumelo explosivo: aviso e explosão. */
    public static Hazard blast(double x, double y, double radius, double warning, int damage) {
        return new Hazard(Kind.BLAST, x, y, radius, warning, 0.3, damage);
    }

    /** Onda de choque que cresce de {@code startRadius} a {@code speed} px/s por {@code seconds}. */
    public static Hazard shockwave(double x, double y, double startRadius, double speed, double seconds, int damage) {
        return new Hazard(Kind.SHOCKWAVE, x, y, startRadius, 0, seconds, damage, speed);
    }

    /** Perigo que fere uma só vez (cristal, explosão, onda) e ainda não feriu. */
    public boolean canHitOnce() {
        return isSingleHit() && !hitDone;
    }

    public void markHit() {
        hitDone = true;
    }

    public boolean isSingleHit() {
        return kind == Kind.SPIKE || kind == Kind.BLAST || kind == Kind.SHOCKWAVE || kind == Kind.PRESS
                || kind == Kind.ECHO;
    }

    /** Área de calor: aviso, depois dano por pulso enquanto durar (some ao fim de {@code seconds}). */
    public static Hazard heat(double x, double y, double radius, double warning, double seconds, int damage) {
        return new Hazard(Kind.HEAT, x, y, radius, warning, seconds, damage);
    }

    /** Corrente no chão: reduz a velocidade enquanto o jogador está dentro (nunca imobiliza). */
    public static Hazard snare(double x, double y, double radius, double warning, double seconds) {
        return new Hazard(Kind.SNARE, x, y, radius, warning, seconds, 0);
    }

    /** Golpe de prensa: aviso visível e um único impacto. */
    /** Eco de combate (Espelho de Mercúrio, Axioma): golpe único anunciado onde o jogador agiu antes. */
    public static Hazard echo(double x, double y, double radius, double warning, int damage) {
        return new Hazard(Kind.ECHO, x, y, radius, warning, 0.3, damage);
    }

    public static Hazard press(double x, double y, double radius, double warning, int damage) {
        return new Hazard(Kind.PRESS, x, y, radius, warning, 0.25, damage);
    }

    /** Encerra a área agora (relé de esquiva redireciona o calor; relé defensivo estabiliza). */
    public void extinguish() {
        warning = 0;
        remaining = 0;
    }

    /** Duração total do aviso (para o desenho). */
    public double getTotalWarning() {
        return totalWarning;
    }

    /** Região contaminada permanente. */
    public static Hazard patch(double x, double y, double radius) {
        return new Hazard(Kind.CRYSTAL_PATCH, x, y, radius, 0, Double.POSITIVE_INFINITY, 0);
    }

    /** Poça temporária. */
    public static Hazard pool(double x, double y, double radius, double seconds) {
        return new Hazard(Kind.POOL, x, y, radius, 0, seconds, 0);
    }

    /** Área do vazio: aviso e depois efeito por {@code seconds}, com {@code damage} por pulso. */
    public static Hazard voidZone(double x, double y, double radius, double warning, double seconds, int damage) {
        return new Hazard(Kind.VOID_ZONE, x, y, radius, warning, seconds, damage);
    }

    /** Avança o tempo. */
    /** Véu Glacial sobre um trecho corrompido (1.3): congelado, não corrompe por um tempo. */
    private double frozen;

    public void freeze(double seconds) {
        frozen = Math.max(frozen, seconds);
    }

    public boolean isFrozen() {
        return frozen > 0;
    }

    public void update(double dt) {
        age += dt;
        frozen = Math.max(0, frozen - dt);
        if (warning > 0) {
            warning = Math.max(0, warning - dt);
            return;
        }
        remaining -= dt;
        radius += growth * dt;
    }

    public boolean isExpired() {
        return remaining <= 0;
    }

    /** Ainda no aviso (sem efeito). */
    public boolean isWarning() {
        return warning > 0;
    }

    public boolean isActive() {
        return warning <= 0 && remaining > 0;
    }

    public boolean contains(double px, double py) {
        double dx = px - x;
        double dy = (py - y) * 1.35; // elipse achatada, como o desenho no chão
        double d2 = dx * dx + dy * dy;
        if (kind == Kind.SHOCKWAVE) {
            double inner = Math.max(0, radius - WAVE_THICKNESS);
            return d2 <= radius * radius && d2 >= inner * inner; // só o anel fere
        }
        return d2 <= radius * radius;
    }

    public Kind getKind() {
        return kind;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getRadius() {
        return radius;
    }

    public int getDamage() {
        return damage;
    }

    public double getAge() {
        return age;
    }

    /** Fração restante da duração (1 = recém-criada; perigos permanentes sempre 1). */
    public double getLifeFraction() {
        return Double.isInfinite(total) ? 1 : Math.max(0, remaining / total);
    }

    /** Progresso do aviso (0 a 1). */
    public double getWarningProgress(double totalWarning) {
        return totalWarning <= 0 ? 1 : 1 - warning / totalWarning;
    }
}
