package dungeonzero.entities;

import java.util.Random;

/**
 * Dungeon Keeper, o chefe do 5º andar. Base: 480 HP, ataque 15, defesa 2.
 * Resistências declaradas (sempre visíveis no comportamento, nunca criadas durante o combate):
 * lentidão máxima de 20% e imunidade a repulsão.
 * <p>
 * Fases por vida: 1 (Observação) acima de 70%, 2 (Adaptação) até 35%, 3 (Ruptura) abaixo de 35%.
 * Os ataques (golpe, impacto em área, rajada de projéteis, investida e guarda com contra-ataque)
 * são escolhidos pela IA; aqui ficam atributos e estado físico.
 * <p>
 * Carapaça do Guardião (teste dos fundamentos): fora das brechas, golpes de arma causam só
 * {@link #ARMORED_FACTOR} do dano. Brechas: {@link #PUNISH_WINDOW} s depois de cada golpe dele, durante a rajada de
 * projéteis, com a postura quebrada ou exposta e atordoado — nelas o dano é {@link #OPENING_FACTOR}. Atacar sem
 * parar rende pouco; esperar o golpe, esquivar ou bloquear e punir rende muito. Habilidades de Ressonância
 * ignoram a carapaça.
 */
public class DungeonKeeper extends Enemy {

    public static final int BASE_HP = 520;
    public static final int BASE_ATTACK = 17;
    /** Abaixo desta fração de vida começa a fase 2 ("A Fúria do Guardião"). */
    public static final double PHASE_TWO_THRESHOLD = 0.50;
    public static final double MAX_SLOW = 0.20;
    private static final double FRAME_DURATION = 0.3;

    public static final double ARMORED_FACTOR = 0.3;
    public static final double OPENING_FACTOR = 1.25;
    public static final double PUNISH_WINDOW = 1.1;

    private boolean casting;
    private double openingTimer;
    private boolean wasWinding;
    private int armoredHits;
    private int openingHits;

    public DungeonKeeper(double x, double y) {
        super(x, y, 28, 20, BASE_HP, BASE_ATTACK, 72, 520, 1.1, 0.55, 22);
    }

    @Override
    public void update(double deltaSeconds) {
        super.update(deltaSeconds);
        openingTimer = Math.max(0, openingTimer - deltaSeconds);
        boolean winding = isWindingUp();
        if (wasWinding && !winding && isAlive() && !isStunned()) {
            openingTimer = PUNISH_WINDOW; // golpe solto: a carapaça se abre por um instante
        }
        wasWinding = winding;
    }

    /** Em brecha: depois do golpe, conjurando, atordoado ou com a postura quebrada/exposta. */
    public boolean isOpen() {
        return openingTimer > 0 || casting || isStunned() || isPostureBroken() || isPostureExposed();
    }

    @Override
    public double incomingDamageFactor(double sourceX, double sourceY) {
        double base = super.incomingDamageFactor(sourceX, sourceY);
        if (isOpen()) {
            openingHits++;
            return base * OPENING_FACTOR;
        }
        armoredHits++;
        return base * ARMORED_FACTOR;
    }

    public int getArmoredHits() {
        return armoredHits;
    }

    public int getOpeningHits() {
        return openingHits;
    }

    @Override
    public boolean isBoss() {
        return true;
    }

    /** Fase atual pela vida: 1 ("O Guardião", 100–50%) ou 2 ("A Fúria do Guardião", abaixo de 50%). */
    public int getPhase() {
        return getHpRatio() > PHASE_TWO_THRESHOLD ? 1 : 2;
    }

    /** Pose de conjuração (rajada de projéteis), apenas visual. */
    public void setCasting(boolean casting) {
        this.casting = casting;
    }

    public boolean isCasting() {
        return casting;
    }

    @Override
    public boolean canGuardAbility() {
        return true;
    }

    @Override
    public int getDefense() {
        return 2;
    }

    @Override
    public double getMaxSlow() {
        return MAX_SLOW;
    }

    @Override
    public boolean isKnockbackImmune() {
        return true;
    }

    @Override
    public String getName() {
        return "Dungeon Keeper";
    }

    @Override
    public String getSpriteKey() {
        if (casting || isWindingUp()) {
            return "keeper_cast";
        }
        return "keeper_" + ((int) (getAnimationTime() / FRAME_DURATION) % 2);
    }

    @Override
    public int rollGold(Random random) {
        return 60 + random.nextInt(21);
    }
}
