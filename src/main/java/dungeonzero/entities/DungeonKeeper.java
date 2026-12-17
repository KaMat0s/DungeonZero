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
    public static final double PHASE_TWO_THRESHOLD = 0.70;
    public static final double PHASE_THREE_THRESHOLD = 0.35;
    public static final double MAX_SLOW = 0.20;
    private static final double FRAME_DURATION = 0.3;

    private boolean casting;

    public DungeonKeeper(double x, double y) {
        super(x, y, 28, 20, BASE_HP, BASE_ATTACK, 72, 520, 1.1, 0.55, 22);
    }

    /** Fase atual pela vida: 1, 2 ou 3. */
    public int getPhase() {
        double ratio = getHpRatio();
        if (ratio > PHASE_TWO_THRESHOLD) {
            return 1;
        }
        return ratio > PHASE_THREE_THRESHOLD ? 2 : 3;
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
