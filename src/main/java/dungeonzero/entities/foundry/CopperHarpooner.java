package dungeonzero.entities.foundry;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.GoblinArcher;

import java.util.Random;

/**
 * Arpoador de Cobre — manipula o posicionamento. Prepara o arpão de forma visível (mira longa), dispara em linha reta
 * e, se acertar, puxa o jogador até perto de si (o puxão para em paredes e obstáculos, ver
 * {@code CombatSystem#pullToward}). Depois recolhe a corrente (recuperação). Se errar — esquiva, bloqueio, parede ou
 * fim do alcance — fica exposto: postura vulnerável e recarga longa. Obstáculos bloqueiam o arpão.
 */
public class CopperHarpooner extends GoblinArcher {

    public static final int BASE_HP = 52;
    public static final int BASE_ATTACK = 11;
    public static final double AIM_SECONDS = 0.8;
    public static final double HARPOON_SPEED = 300;
    /** Janela de vulnerabilidade ao errar e tempo para recolher a corrente ao acertar. */
    public static final double MISS_EXPOSED = 1.6;
    public static final double REEL_SECONDS = 0.9;

    private double reelTimer;
    private int misses;
    private int hits;

    public CopperHarpooner(double x, double y, Difficulty difficulty) {
        super(x, y, 20, 14, difficulty.scaleHp(BASE_HP), difficulty.scaleDamage(BASE_ATTACK), 80, 360, 2.6, 0, 0);
        useAnimation("fdy_harpooner");
    }

    @Override
    public void update(double deltaSeconds) {
        super.update(deltaSeconds);
        reelTimer = Math.max(0, reelTimer - deltaSeconds);
    }

    @Override
    public boolean beginAim(double seconds) {
        return reelTimer <= 0 && super.beginAim(Math.max(AIM_SECONDS, seconds));
    }

    @Override
    public void onProjectileResolved(boolean hit) {
        if (hit) {
            hits++;
            reelTimer = REEL_SECONDS;
            playSpecialAnimation(); // recolhe a corrente
        } else {
            misses++;
            exposePosture(MISS_EXPOSED);
            setAttackCooldown(getAttackInterval() * 1.5);
            reelTimer = MISS_EXPOSED;
        }
    }

    /** Recolhendo a corrente (não dispara). */
    public boolean isReeling() {
        return reelTimer > 0;
    }

    public int getMisses() {
        return misses;
    }

    public int getHits() {
        return hits;
    }

    @Override
    public boolean firesHarpoon() {
        return true;
    }

    @Override
    public double getProjectileSpeed() {
        return HARPOON_SPEED;
    }

    @Override
    public double getMinDistance() {
        return 120;
    }

    @Override
    public double getMaxDistance() {
        return 230;
    }

    @Override
    public boolean isMetallic() {
        return true;
    }

    @Override
    public String getName() {
        return "Arpoador de Cobre";
    }

    @Override
    public String getSpriteKey() {
        return FoundrySprites.key("harpooner");
    }

    @Override
    public int rollGold(Random random) {
        return 11 + random.nextInt(6);
    }
}
