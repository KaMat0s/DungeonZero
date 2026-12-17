package dungeonzero.ai.memory;

/**
 * Memória individual de um inimigo durante o combate. É descartada quando o inimigo morre.
 * Contagens recentes decaem (meia-vida de 8 s) para refletir o combate atual.
 */
public class EnemyMemory {

    private static final double HALF_LIFE = 8.0;

    private final StrategyHistory history = new StrategyHistory();
    private int hitsReceived;
    private double recentFrontalHits;
    private double recentFlankHits;
    private double recentDamage;
    private int attacksBlockedByPlayer;
    private int attacksDodgedByPlayer;
    private int attacksLanded;
    private int attacksMissed;
    private double recentDodgedByPlayer;
    private int approachAttempts;
    private boolean hasLastKnown;
    private double lastKnownX;
    private double lastKnownY;
    private double lastKnownTime;
    private double ruptureSeenTime = -1;
    private double collapseSeenTime = -1;
    private double veilSeenTime = -1;
    private String observedPattern;

    public void update(double deltaSeconds) {
        double k = Math.exp(-deltaSeconds * Math.log(2) / HALF_LIFE);
        recentFrontalHits *= k;
        recentFlankHits *= k;
        recentDamage *= k;
        recentDodgedByPlayer *= k;
    }

    /** Golpe recebido; {@code frontal} se veio de dentro do campo frontal do inimigo. */
    public void recordHitReceived(int damage, boolean frontal) {
        hitsReceived++;
        recentDamage += damage;
        if (frontal) {
            recentFrontalHits++;
        } else {
            recentFlankHits++;
        }
    }

    public void recordAttackBlocked() {
        attacksBlockedByPlayer++;
    }

    public void recordAttackDodged() {
        attacksDodgedByPlayer++;
        recentDodgedByPlayer++;
    }

    public void recordAttackLanded() {
        attacksLanded++;
    }

    public void recordAttackMissed() {
        attacksMissed++;
    }

    public void recordApproach() {
        approachAttempts++;
    }

    public void setLastKnown(double x, double y, double time) {
        hasLastKnown = true;
        lastKnownX = x;
        lastKnownY = y;
        lastKnownTime = time;
    }

    public void forgetLastKnown() {
        hasLastKnown = false;
    }

    public void observeAbility(String ability, double time) {
        switch (ability) {
            case "rupture" -> ruptureSeenTime = time;
            case "collapse" -> collapseSeenTime = time;
            case "veil" -> veilSeenTime = time;
            default -> throw new IllegalArgumentException("Habilidade desconhecida: " + ability);
        }
    }

    public void setObservedPattern(String pattern) {
        this.observedPattern = pattern;
    }

    public StrategyHistory getHistory() {
        return history;
    }

    public int getHitsReceived() {
        return hitsReceived;
    }

    /** Pressão frontal recente (golpes recebidos de frente, decaídos). */
    public double getRecentFrontalHits() {
        return recentFrontalHits;
    }

    public double getRecentFlankHits() {
        return recentFlankHits;
    }

    public double getRecentDamage() {
        return recentDamage;
    }

    public double getRecentDodgedByPlayer() {
        return recentDodgedByPlayer;
    }

    public int getAttacksBlockedByPlayer() {
        return attacksBlockedByPlayer;
    }

    public int getAttacksDodgedByPlayer() {
        return attacksDodgedByPlayer;
    }

    public int getAttacksLanded() {
        return attacksLanded;
    }

    public int getAttacksMissed() {
        return attacksMissed;
    }

    public int getApproachAttempts() {
        return approachAttempts;
    }

    public boolean hasLastKnown() {
        return hasLastKnown;
    }

    public double getLastKnownX() {
        return lastKnownX;
    }

    public double getLastKnownY() {
        return lastKnownY;
    }

    public double getLastKnownTime() {
        return lastKnownTime;
    }

    public boolean sawRupture() {
        return ruptureSeenTime >= 0;
    }

    public boolean sawCollapse() {
        return collapseSeenTime >= 0;
    }

    public boolean sawVeil() {
        return veilSeenTime >= 0;
    }

    public String getObservedPattern() {
        return observedPattern;
    }
}
