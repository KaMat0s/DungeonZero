package dungeonzero.entities;

/**
 * Ouro deixado por inimigos. Coletado uma única vez ao encostar.
 */
public class GoldCoin extends Entity {

    public static final int SIZE = 12;
    private static final double FRAME_DURATION = 0.18;

    private final int amount;
    private boolean collected;
    private double animationTime;

    public GoldCoin(double centerX, double centerY, int amount) {
        super(centerX - SIZE / 2.0, centerY - SIZE / 2.0, SIZE, SIZE);
        if (amount <= 0) {
            throw new IllegalArgumentException("Moeda sem valor");
        }
        this.amount = amount;
    }

    @Override
    public void update(double deltaSeconds) {
        animationTime += deltaSeconds;
    }

    /**
     * Marca como coletada.
     *
     * @return quantidade de ouro, ou 0 se já tinha sido coletada
     */
    public int collect() {
        if (collected) {
            return 0;
        }
        collected = true;
        return amount;
    }

    public boolean isCollected() {
        return collected;
    }

    public int getAmount() {
        return amount;
    }

    /** Alterna entre a moeda de frente e de perfil (efeito de giro). */
    public int getAnimationFrame() {
        return (int) (animationTime / FRAME_DURATION) % 2;
    }

    /** Deslocamento vertical do efeito de flutuação, em pixels. */
    public double getBobOffset() {
        return Math.sin(animationTime * 4) * 2;
    }
}
