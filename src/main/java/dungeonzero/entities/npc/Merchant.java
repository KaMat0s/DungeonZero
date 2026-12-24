package dungeonzero.entities.npc;

import dungeonzero.entities.Entity;
import dungeonzero.shop.MerchantId;

import java.util.Random;

/**
 * Mercador do Santuário, atrás do balcão (o sprite é o busto, apoiado no balcão). Não é inimigo: nunca entra na lista de inimigos da sala,
 * não recebe dano e não morre. Guarda apenas o estado da animação:
 * respiração contínua, gestos secundários em intervalos sorteados, fala enquanto a loja está aberta
 * e uma reação curta após cada compra. Tudo avança pelo {@link #update(double)} chamado pelo GameLoop.
 */
public class Merchant extends Entity {

    public static final int HITBOX_WIDTH = 20;
    public static final int HITBOX_HEIGHT = 8;
    public static final double BREATH_SECONDS = 1.6;
    public static final double GESTURE_SECONDS = 1.4;
    public static final double REACTION_SECONDS = 1.0;
    public static final double MIN_GESTURE_INTERVAL = 4.0;
    public static final double MAX_GESTURE_INTERVAL = 8.0;

    /** Animação atual. */
    public enum Pose { IDLE, GESTURE, TALKING, REACTING }

    private final MerchantProfile profile;
    private final double interactionX;
    private final double interactionY;
    private final double sortY;
    private final Random random;

    private Pose pose = Pose.IDLE;
    private String gesture;
    private double poseTime;
    private double nextGesture;
    private double clock;
    private boolean talking;

    /**
     * @param anchorX      centro do sprite (px)
     * @param anchorY      base do sprite (px): o busto fica apoiado no balcão
     * @param interactionX ponto de atendimento à frente do balcão (px)
     * @param sortY        ordem de desenho (logo depois do balcão, para as mãos ficarem sobre ele)
     * @param seed         sorteio dos intervalos entre gestos (reprodutível)
     */
    public Merchant(MerchantId id, double anchorX, double anchorY, double interactionX, double interactionY,
                    double sortY, long seed) {
        super(anchorX - HITBOX_WIDTH / 2.0, anchorY - HITBOX_HEIGHT, HITBOX_WIDTH, HITBOX_HEIGHT);
        this.profile = MerchantProfile.of(id);
        this.interactionX = interactionX;
        this.interactionY = interactionY;
        this.sortY = sortY;
        this.random = new Random(seed);
        this.nextGesture = rollInterval();
    }

    @Override
    public void update(double deltaSeconds) {
        clock += deltaSeconds;
        poseTime += deltaSeconds;
        switch (pose) {
            case TALKING -> {
                if (!talking) {
                    setPose(Pose.IDLE);
                }
            }
            case GESTURE, REACTING -> {
                double limit = pose == Pose.GESTURE ? GESTURE_SECONDS : REACTION_SECONDS;
                if (poseTime >= limit) {
                    setPose(talking ? Pose.TALKING : Pose.IDLE);
                }
            }
            case IDLE -> {
                if (talking) {
                    setPose(Pose.TALKING);
                } else {
                    nextGesture -= deltaSeconds;
                    if (nextGesture <= 0) {
                        gesture = profile.getGestures().get(random.nextInt(profile.getGestures().size()));
                        setPose(Pose.GESTURE);
                        nextGesture = rollInterval();
                    }
                }
            }
        }
    }

    /** Liga ou desliga a animação de fala (loja aberta com este mercador). */
    public void setTalking(boolean talking) {
        this.talking = talking;
        if (talking && pose == Pose.IDLE) {
            setPose(Pose.TALKING);
        }
    }

    /** Reação a uma compra. */
    public void react() {
        setPose(Pose.REACTING);
    }

    /** Chave do sprite do quadro atual. */
    public String getSpriteKey() {
        String prefix = profile.getSpritePrefix();
        return switch (pose) {
            case IDLE -> prefix + "_idle_" + frame(BREATH_SECONDS, MerchantProfile.LONG_FRAMES);
            case GESTURE -> MerchantProfile.WORK_GESTURES.contains(gesture)
                    ? prefix + "_" + gesture + "_" + frame(GESTURE_SECONDS, MerchantProfile.LONG_FRAMES)
                    : prefix + "_" + gesture + "_" + frame(GESTURE_SECONDS / 2, MerchantProfile.FRAMES);
            case TALKING -> prefix + "_talk_" + frame(0.5, MerchantProfile.FRAMES);
            case REACTING -> prefix + "_react_0";
        };
    }

    /** Quadro de uma animação de {@code frames} quadros que dura {@code cycleSeconds}. */
    private int frame(double cycleSeconds, int frames) {
        double t = pose == Pose.IDLE ? clock : poseTime;
        return (int) Math.floor(t / (cycleSeconds / frames)) % frames;
    }

    private void setPose(Pose newPose) {
        pose = newPose;
        poseTime = 0;
    }

    private double rollInterval() {
        return MIN_GESTURE_INTERVAL + random.nextDouble() * (MAX_GESTURE_INTERVAL - MIN_GESTURE_INTERVAL);
    }

    public MerchantId getId() {
        return profile.getId();
    }

    public MerchantProfile getProfile() {
        return profile;
    }

    public Pose getPose() {
        return pose;
    }

    public String getGesture() {
        return gesture;
    }

    public double getInteractionX() {
        return interactionX;
    }

    public double getInteractionY() {
        return interactionY;
    }

    /** Base do sprite (px). */
    public double getAnchorY() {
        return y + height;
    }

    /** Ordem de desenho entre objetos e entidades. */
    public double getSortY() {
        return sortY;
    }

    /** Mercadores nunca recebem dano. */
    public boolean isDamageable() {
        return false;
    }
}
