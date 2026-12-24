package dungeonzero.entities.foundry;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.caverns.CorruptedGolem;

import java.util.Random;

/**
 * Prensador de Ferro — pesado. Lento, golpeia com os pistões em área (aviso longo, comportamento do golem). O golpe
 * atravessa metade da eficiência do bloqueio e empurra a guarda; depois de cada esmagamento fica exposto
 * ({@link #CRUSH_EXPOSED} s). Proteção temporária limitada: sob golpes seguidos, trava os pistões e recebe metade do
 * dano por {@link #BRACE_SECONDS} s, com recarga longa.
 */
public class IronPresser extends CorruptedGolem {

    public static final int BASE_HP = 140;
    public static final int BASE_ATTACK = 17;
    public static final double SLAM_RADIUS = 56;
    public static final double CRUSH_EXPOSED = 1.4;
    public static final double GUARD_BREAK = 0.5;
    public static final double BRACE_SECONDS = 1.5;
    public static final double BRACE_COOLDOWN = 9.0;
    public static final double BRACE_DAMAGE = 0.5;
    private static final int BRACE_HITS = 3;
    private static final double BRACE_WINDOW = 2.0;

    private double braceTimer;
    private double braceCooldown;
    private int recentHits;
    private double hitWindow;
    private int braces;

    public IronPresser(double x, double y, Difficulty difficulty) {
        super(x, y, 30, 18, difficulty.scaleHp(BASE_HP), difficulty.scaleDamage(BASE_ATTACK), 40, 2.6, 0.8, 22);
        useAnimation("fdy_presser");
    }

    @Override
    public void update(double deltaSeconds) {
        super.update(deltaSeconds);
        braceTimer = Math.max(0, braceTimer - deltaSeconds);
        braceCooldown = Math.max(0, braceCooldown - deltaSeconds);
        hitWindow = Math.max(0, hitWindow - deltaSeconds);
        if (hitWindow <= 0) {
            recentHits = 0;
        }
    }

    @Override
    public int takeDamage(int amount) {
        int dealt = super.takeDamage(amount);
        if (dealt > 0 && braceTimer <= 0) {
            recentHits++;
            hitWindow = BRACE_WINDOW;
            if (recentHits >= BRACE_HITS && braceCooldown <= 0 && !isPostureExposed() && isAlive()) {
                braceTimer = BRACE_SECONDS;
                braceCooldown = BRACE_COOLDOWN;
                recentHits = 0;
                braces++;
                playSpecialAnimation(); // trava os pistões: o clipe próprio mostra a proteção
            }
        }
        return dealt;
    }

    @Override
    public boolean consumeStrike() {
        boolean released = super.consumeStrike();
        if (released) {
            exposePosture(CRUSH_EXPOSED); // janela depois do esmagamento
        }
        return released;
    }

    @Override
    public double incomingDamageFactor(double sourceX, double sourceY) {
        return super.incomingDamageFactor(sourceX, sourceY) * (braceTimer > 0 ? BRACE_DAMAGE : 1.0);
    }

    public boolean isBracing() {
        return braceTimer > 0;
    }

    public int getBraces() {
        return braces;
    }

    @Override
    public double slamRadius() {
        return SLAM_RADIUS;
    }

    @Override
    public double guardBreak() {
        return GUARD_BREAK;
    }

    @Override
    public int getDefense() {
        return 4;
    }

    @Override
    public boolean isMetallic() {
        return true;
    }

    @Override
    public String getName() {
        return "Prensador de Ferro";
    }

    @Override
    public String getSpriteKey() {
        return FoundrySprites.key("presser");
    }

    @Override
    public int rollGold(Random random) {
        return 20 + random.nextInt(9);
    }
}
