package dungeonzero.entities.caverns;

import dungeonzero.entities.Enemy;

/**
 * Base dos chefes das Cavernas: fases pela vida, imunidade a repulsão, lentidão limitada e a pose atual (definida
 * pela inteligência) usada para escolher o quadro da animação recortada da folha oficial.
 */
public abstract class CavernBoss extends Enemy {

    /** Pose atual além das que o próprio inimigo conhece (preparação, golpe). */
    public enum Pose { NONE, CAST, CHARGE_WINDUP, CHARGING }

    public static final double MAX_SLOW = 0.20;

    private final double[] thresholds;
    private Pose pose = Pose.NONE;
    private double poseProgress;
    private double strikeFlash;

    /**
     * @param thresholds frações de vida em que cada nova fase começa, em ordem decrescente (ex.: 0.7 e 0.35)
     */
    protected CavernBoss(double x, double y, int width, int height, int maxHp, int attack, double speed,
                         double attackInterval, double windupSeconds, double strikeReach, double... thresholds) {
        super(x, y, width, height, maxHp, attack, speed, 640, attackInterval, windupSeconds, strikeReach);
        this.thresholds = thresholds.clone();
    }

    @Override
    public void update(double deltaSeconds) {
        boolean wasWinding = isWindingUp();
        super.update(deltaSeconds);
        strikeFlash = Math.max(0, strikeFlash - deltaSeconds);
        if (wasWinding && !isWindingUp() && isAlive()) {
            strikeFlash = 0.28; // quadro do golpe aparece logo depois da preparação
        }
    }

    /** Fase atual: 1 + número de limiares já cruzados. */
    public int getPhase() {
        int phase = 1;
        for (double t : thresholds) {
            if (getHpRatio() <= t) {
                phase++;
            }
        }
        return phase;
    }

    /** Frações de vida em que cada nova fase começa (1.4.3: marcas na barra do chefe). */
    public double[] getThresholds() {
        return thresholds.clone();
    }

    public int getPhaseCount() {
        return thresholds.length + 1;
    }

    /** Nome da fase para avisos (fase 1 a {@link #getPhaseCount()}). */
    public abstract String getPhaseName(int phase);

    /** Estado da mecânica do chefe para a barra (postura, regeneração, núcleo); null quando não há o que mostrar. */
    public String getStatusLabel() {
        return null;
    }

    /** Chefe principal (andares 10, 20...) ou intermediário (5, 15...). */
    public abstract boolean isMainBoss();

    public void setPose(Pose pose, double progress) {
        this.pose = pose;
        this.poseProgress = Math.max(0, Math.min(1, progress));
    }

    public Pose getPose() {
        return pose;
    }

    /** Direção travada da investida em andamento (1.4.4: o quadro e o rastro seguem a direção real). */
    private double chargeDirX = 1;
    private double chargeDirY;

    public void setChargeDirection(double dx, double dy) {
        double len = Math.hypot(dx, dy);
        if (len > 1e-6) {
            chargeDirX = dx / len;
            chargeDirY = dy / len;
        }
    }

    public double getChargeDirX() {
        return chargeDirX;
    }

    public double getChargeDirY() {
        return chargeDirY;
    }

    /** Investida mais vertical que horizontal: os quadros de perfil não servem (rastro de lado). */
    public boolean isVerticalCharge() {
        return Math.abs(chargeDirY) > Math.abs(chargeDirX) * 1.2;
    }

    public double getPoseProgress() {
        return poseProgress;
    }

    /** Logo depois de um golpe liberado (para mostrar o quadro do impacto). */
    public boolean isShowingStrike() {
        return strikeFlash > 0;
    }

    @Override
    public boolean isBoss() {
        return true;
    }

    @Override
    public boolean isKnockbackImmune() {
        return true;
    }

    @Override
    public double getMaxSlow() {
        return MAX_SLOW;
    }

    @Override
    public boolean canGuardAbility() {
        return false;
    }
}
