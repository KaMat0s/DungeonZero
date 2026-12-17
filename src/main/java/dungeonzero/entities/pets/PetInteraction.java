package dungeonzero.entities.pets;

/**
 * Resultado de uma interação com o animal. É apenas narrativa e visual: não há ouro, itens nem efeitos.
 *
 * @param accepted verdadeiro se a reação começou agora (falso enquanto a reação anterior ainda toca)
 */
public record PetInteraction(boolean accepted) {
}
