package dungeonzero.combat;

/**
 * Ataque inimigo que alcançaria o jogador (golpe ou projétil), antes de esquiva e bloqueio.
 *
 * @param id      identificador único do ataque
 * @param attack  valor de ataque do inimigo (a defesa é aplicada na resolução)
 * @param sourceX ponto de onde o ataque vem (centro do inimigo, ou origem da trajetória do projétil)
 * @param sourceY ponto de onde o ataque vem
 */
public record IncomingAttack(long id, int attack, double sourceX, double sourceY) {
}
