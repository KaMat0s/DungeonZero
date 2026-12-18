package dungeonzero.entities;

import java.util.Random;

/**
 * Dungeon Keeper, o chefe do 5º andar. Base: 350 HP, ataque 15, defesa 2.
 * Resistências declaradas (sempre visíveis no comportamento, nunca criadas durante o combate):
 * lentidão máxima de 20% e imunidade a repulsão.
 * <p>
 * Fases por vida: 1 (Observação) acima de 70%, 2 (Adaptação) até 35%, 3 (Ruptura) abaixo de 35%.
 * Os ataques (golpe, impacto em área, rajada de projéteis, investida e guarda com contra-ataque)
 * são escolhidos pela IA; aqui ficam atributos e estado físico.
 */
public class DungeonKeeper extends Enemy {

    public static final int BASE_HP = 350;
    public static final int BASE_ATTACK = 15;
    /** Abaixo desta fração de vida começa a fase 2 ("A Fúria do Guardião"). */
    public static final double PHASE_TWO_THRESHOLD = 0.50;
    public static final double MAX_SLOW = 0.20;
    private static final double FRAME_DURATION = 0.3;

    private boolean casting;

    public DungeonKeeper(double x, double y) {
        super(x, y, 28, 20, BASE_HP, BASE_ATTACK, 72, 520, 1.1, 0.55, 22);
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
