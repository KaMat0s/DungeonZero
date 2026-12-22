package dungeonzero.animation;

/**
 * O que o controlador precisa saber do inimigo neste quadro (lido da lógica, nunca o contrário).
 *
 * @param alive          vivo
 * @param moving         deslocou-se desde o quadro anterior
 * @param running        avançando rápido (investida, perseguição acelerada)
 * @param windingUp      preparando um golpe
 * @param windupProgress progresso da preparação (0 a 1)
 * @param feint          a preparação atual é uma finta (não golpeia)
 * @param hurt           recebeu dano desde o quadro anterior
 * @param staggered      atordoado ou com a postura quebrada
 * @param guarding       em guarda / habilidade sustentada
 * @param facingX        direção para onde olha (x)
 * @param facingY        direção para onde olha (y; negativo = para cima)
 */
public record AnimationInput(boolean alive, boolean moving, boolean running, boolean windingUp,
                             double windupProgress, boolean feint, boolean hurt, boolean staggered,
                             boolean guarding, double facingX, double facingY) {
}
