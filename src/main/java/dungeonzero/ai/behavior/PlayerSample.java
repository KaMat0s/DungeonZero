package dungeonzero.ai.behavior;

/**
 * Amostra periódica do jogador e da situação ao redor, observável no mundo do jogo.
 *
 * @param x               centro do jogador
 * @param y               centro do jogador
 * @param vx              velocidade observada
 * @param vy              velocidade observada
 * @param hpRatio         vida visível (0 a 1)
 * @param blocking        em postura defensiva
 * @param nearestDistance distância ao inimigo mais próximo (negativo se não houver)
 * @param nearestX        posição do inimigo mais próximo
 * @param nearestY        posição do inimigo mais próximo
 * @param enemiesNear     inimigos a até 96 px
 * @param enemiesInRoom   inimigos vivos na sala
 * @param nearWall        encostado em parede ou obstáculo
 * @param behindCover     sem linha de visão para o inimigo mais próximo (usando obstáculo como proteção)
 */
public record PlayerSample(double x, double y, double vx, double vy, double hpRatio, boolean blocking,
                           double nearestDistance, double nearestX, double nearestY, int enemiesNear,
                           int enemiesInRoom, boolean nearWall, boolean behindCover) {

    public double speed() {
        return Math.hypot(vx, vy);
    }

    public boolean hasEnemy() {
        return nearestDistance >= 0;
    }
}
