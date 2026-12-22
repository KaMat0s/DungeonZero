package dungeonzero.animation;

/** Marcos de um clipe, disparados quando o quadro que os contém começa. */
public enum AnimationEvent {
    /** Pé tocou o chão (passo). */
    FOOTSTEP,
    /** Início da preparação do golpe. */
    WINDUP_START,
    /** Último quadro da preparação: a área do golpe passa a valer no próximo quadro. */
    HITBOX_ON,
    /** Quadro do impacto: é o quadro em que o golpe é resolvido pela lógica de combate. */
    IMPACT,
    /** A área do golpe deixa de valer. */
    HITBOX_OFF,
    /** Começo da recuperação (janela de punição). */
    RECOVERY_START,
    /** Liberação da habilidade característica. */
    RELEASE,
    /** Último quadro de um clipe que não se repete. */
    END
}
