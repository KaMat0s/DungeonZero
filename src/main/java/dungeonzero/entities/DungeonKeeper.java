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
 * <p>
 * 1.3 — defesa direcional e placas: a carapaça cobre a frente ({@link #ARMORED_FACTOR}); pelas costas e pelos lados
 * ela protege menos ({@link #REAR_FACTOR}), então posicionamento conta. São {@link #PLATES} placas: cada quebra de
 * postura arranca uma, o deixa exposto por {@link #SHATTER_WINDOW} s e afina a frente para sempre. Golpear a carapaça
 * sem parar (três golpes na frente em {@link #MASH_WINDOW} s) prepara uma réplica curta: apertar botão é punido,
 * esperar a brecha é premiado.
 */
public class DungeonKeeper extends Enemy {

    /** 1.4: era 520 — a arena de armas mediu lutas de 7 a 18 s; um chefe precisa de tempo para ensinar. */
    public static final int BASE_HP = 860;
    public static final int BASE_ATTACK = 17;
    /** Abaixo desta fração de vida começa a fase 2 ("A Fúria do Guardião"). */
    public static final double PHASE_TWO_THRESHOLD = 0.50;
    public static final double MAX_SLOW = 0.20;
    private static final double FRAME_DURATION = 0.3;

    public static final double ARMORED_FACTOR = 0.3;
    public static final double OPENING_FACTOR = 1.15; // 1.4: era 1,25
    /** Brecha depois de um golpe pesado, de uma onda ou da réplica (1.4: era 1,1 s depois de qualquer golpe). */
    public static final double PUNISH_WINDOW = 0.9;
    /** Golpes pelos lados e pelas costas fora das brechas. */
    public static final double REAR_FACTOR = 0.6;
    /** Ângulo (cos) a partir do qual o golpe conta como frontal: até ~60° da frente. */
    public static final double FRONT_COS = 0.5;
    public static final int PLATES = 3;
    /** Exposição depois de perder uma placa. */
    public static final double SHATTER_WINDOW = 2.5;
    /** Cada placa perdida acrescenta isto ao fator da frente. */
    public static final double PLATE_STEP = 0.12;
    public static final double MASH_WINDOW = 1.5;
    public static final int MASH_HITS = 3;

    private boolean casting;
    private StrikeKind lastWindupKind = StrikeKind.NORMAL;
    private double openingTimer;
    private boolean wasWinding;
    private int armoredHits;
    private int openingHits;
    private int rearHits;
    private int platesLost;
    private double shatterTimer;
    private boolean wasBroken;
    private double time;
    private double mashA = -100;
    private double mashB = -100;
    private boolean riposteReady;
    private int ripostes;

    public DungeonKeeper(double x, double y) {
        super(x, y, 28, 20, BASE_HP, BASE_ATTACK, 72, 520, 1.1, 0.55, 22);
        useAnimation("crypt_keeper"); // 1.4: folha por estado (a conjuração usa o clipe da habilidade)
    }

    @Override
    public void update(double deltaSeconds) {
        super.update(deltaSeconds);
        time += deltaSeconds;
        openingTimer = Math.max(0, openingTimer - deltaSeconds);
        shatterTimer = Math.max(0, shatterTimer - deltaSeconds);
        boolean broken = isPostureBroken();
        if (broken && !wasBroken && platesLost < PLATES && isAlive()) {
            platesLost++; // a quebra de postura arranca uma placa
            shatterTimer = SHATTER_WINDOW;
        }
        wasBroken = broken;
        boolean winding = isWindingUp();
        if (winding) {
            lastWindupKind = getWindupKind();
        }
        if (wasWinding && !winding && isAlive() && !isStunned() && lastWindupKind != StrikeKind.NORMAL) {
            // 1.4: só o golpe comprometido (pesado, onda) abre a carapaça; o golpe rápido não deixa brecha
            openingTimer = PUNISH_WINDOW;
        }
        wasWinding = winding;
    }

    /** Em brecha: depois do golpe, conjurando, atordoado ou com a postura quebrada/exposta. */
    public boolean isOpen() {
        return openingTimer > 0 || shatterTimer > 0 || casting || isStunned() || isPostureBroken()
                || isPostureExposed();
    }

    /** Fator da frente com as placas que já caíram. */
    public double frontFactor() {
        return ARMORED_FACTOR + PLATE_STEP * platesLost;
    }

    /** O golpe vem da frente (até ~60° da direção em que ele olha)? */
    public boolean isFrontal(double sourceX, double sourceY) {
        double dx = sourceX - getCenterX();
        double dy = sourceY - getCenterY();
        double length = Math.hypot(dx, dy);
        if (length < 1e-6) {
            return true;
        }
        return (dx * getFacingX() + dy * getFacingY()) / length >= FRONT_COS;
    }

    @Override
    public double incomingDamageFactor(double sourceX, double sourceY) {
        double base = super.incomingDamageFactor(sourceX, sourceY);
        if (isOpen()) {
            openingHits++;
            return base * OPENING_FACTOR;
        }
        if (!isFrontal(sourceX, sourceY)) {
            rearHits++;
            return base * REAR_FACTOR;
        }
        armoredHits++;
        noteMash();
        return base * frontFactor();
    }

    /** Três golpes na carapaça em pouco tempo: réplica preparada (a IA decide quando usar, com aviso). */
    private void noteMash() {
        if (time - mashA <= MASH_WINDOW) {
            riposteReady = true;
            mashA = -100;
            mashB = -100;
            return;
        }
        mashA = mashB;
        mashB = time;
    }

    /** Consome a réplica preparada (uma vez). */
    public boolean consumeRiposte() {
        boolean ready = riposteReady;
        riposteReady = false;
        if (ready) {
            ripostes++;
        }
        return ready;
    }

    public boolean isRiposteReady() {
        return riposteReady;
    }

    public int getRipostes() {
        return ripostes;
    }

    public int getPlatesLost() {
        return platesLost;
    }

    public int getRearHits() {
        return rearHits;
    }

    public double getShatterTimer() {
        return shatterTimer;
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
        if (casting && !this.casting) {
            playSpecialAnimation();
        }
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
