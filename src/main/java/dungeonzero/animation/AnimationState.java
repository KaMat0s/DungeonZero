package dungeonzero.animation;

/** Estados de animação de um inimigo. Cada um corresponde a um clipe (com variantes de direção no ataque). */
public enum AnimationState {
    IDLE("idle"), WALK("walk"), RUN("run"), WINDUP("windup"), ATTACK("attack"), RECOVERY("recovery"),
    HURT("hurt"), STAGGER("stagger"), DEATH("death"), SPECIAL("special"),
    /** 1.4.1: o tranco da quebra de postura, tocado uma vez antes do atordoamento ({@link #STAGGER}). */
    POSTURE("posture");

    private final String clip;

    AnimationState(String clip) {
        this.clip = clip;
    }

    /** Nome do clipe na folha (sem sufixo de direção). */
    public String clipName() {
        return clip;
    }
}
