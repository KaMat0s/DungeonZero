package dungeonzero.entities.caverns;

import java.util.Random;

/**
 * Mantenedor Fúngico — chefe intermediário do 15º andar. Feiticeiro corrompido: lança esporos, faz brotar
 * cogumelos explosivos e espalha a infestação (corrupção) pelo chão. Vida média, defesa baixa; controle de área.
 * Duas fases (100–50% e abaixo de 50%). Quadros da folha oficial: parado, movimento, preparação, ataque, dano e
 * morte.
 */
public class FungalKeeper extends CavernBoss {

    public static final int BASE_HP = 1500; // 1.4: era 1000 (arena: luta mediana de 29 s, dano 0,25 da vida)
    public static final int BASE_ATTACK = 28;

    private double hurtTimer;

    public FungalKeeper(double x, double y) {
        super(x, y, 28, 20, BASE_HP, BASE_ATTACK, 70, 1.6, 0.6, 22, 0.50);
        setVisualHeight(113); // 1.4.3: corpo desenhado atingível (getHurtBounds)
        useAnimation("boss_fungal"); // 1.4.3: folha articulada
    }

    @Override
    public void update(double deltaSeconds) {
        super.update(deltaSeconds);
        hurtTimer = Math.max(0, hurtTimer - deltaSeconds);
    }

    @Override
    public int takeDamage(int amount) {
        int applied = super.takeDamage(amount);
        if (applied > 0) {
            hurtTimer = 0.18;
        }
        return applied;
    }

    private boolean regenerating;
    private int linkedPods;

    /** Estado da regeneração (definido pela inteligência a cada quadro). */
    public void setRegeneration(boolean regenerating, int linkedPods) {
        this.regenerating = regenerating;
        this.linkedPods = linkedPods;
    }

    public boolean isRegenerating() {
        return regenerating;
    }

    public int getLinkedPods() {
        return linkedPods;
    }

    @Override
    public String getStatusLabel() {
        if (linkedPods <= 0) {
            return null;
        }
        String pods = linkedPods + (linkedPods == 1 ? " esporângio" : " esporângios");
        return regenerating ? "regenerando (" + pods + ")" : pods;
    }

    @Override
    public String getPhaseName(int phase) {
        return phase == 1 ? "O Zelador" : "A Infestação";
    }

    @Override
    public boolean isMainBoss() {
        return false;
    }

    @Override
    public int getDefense() {
        return 2;
    }

    @Override
    public String getName() {
        return "Mantenedor Fúngico";
    }

    /** Quadros da conjuração (1.4.4, tools/art/boss144.py). */
    public static final int CAST_FRAMES = 4;

    @Override
    public String poseSpriteOverride() {
        // preparação e golpe continuam com as poses desenhadas à mão
        return isAlive() && (getPose() == Pose.CAST || isWindingUp() || isShowingStrike()) ? getSpriteKey() : null;
    }

    @Override
    public String getSpriteKey() {
        if (!isAlive()) {
            return "boss_fungal_death";
        }
        if (getPose() == Pose.CAST || isWindingUp()) {
            // 1.4.4: 4 quadros pelo progresso real (invocação ou preparação do golpe): o braço ergue o orbe, que acende
            double progress = isWindingUp() ? getWindupProgress() : getPoseProgress();
            return "boss_fungal_cast_" + Math.max(0, Math.min(CAST_FRAMES - 1, (int) Math.floor(progress * CAST_FRAMES)));
        }
        if (isShowingStrike()) {
            return "boss_fungal_attack";
        }
        if (hurtTimer > 0) {
            return "boss_fungal_hurt";
        }
        return isMoving() && (int) (getAnimationTime() / 0.3) % 2 == 1 ? "boss_fungal_move" : "boss_fungal_idle";
    }

    @Override
    public int rollGold(Random random) {
        return 90 + random.nextInt(40);
    }
}
