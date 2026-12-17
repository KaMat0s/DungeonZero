package dungeonzero.entities;

import dungeonzero.utils.GameConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerTest {

    @Test
    @DisplayName("Atributos iniciais seguem a especificação")
    void initialStats() {
        Player p = new Player(0, 0);
        assertEquals(100, p.getHp());
        assertEquals(100, p.getMaxHp());
        assertEquals(10, p.getAttack());
        assertEquals(2, p.getDefense());
        assertEquals(180.0, p.getSpeed(), 1e-9, "3 px/quadro a 60 FPS");
    }

    @Test
    @DisplayName("atTile centraliza a caixa de colisão no tile")
    void atTileCentersHitbox() {
        Player p = Player.atTile(15, 10);
        int t = GameConfig.TILE_SIZE;
        assertEquals(15 * t + (t - Player.HITBOX_WIDTH) / 2.0, p.getX(), 1e-9);
        assertEquals(10 * t + (t - Player.HITBOX_HEIGHT) / 2.0, p.getY(), 1e-9);
    }

    @Test
    @DisplayName("Diagonal é normalizada (não é mais rápida)")
    void diagonalNormalized() {
        Player p = new Player(0, 0);
        p.setMoveInput(1, 1);
        assertEquals(p.getSpeed(), Math.hypot(p.getVelocityX(), p.getVelocityY()), 1e-9);
    }

    @Test
    @DisplayName("Sem entrada: parado, velocidade zero e quadro 0")
    void idleWithoutInput() {
        Player p = new Player(0, 0);
        p.setMoveInput(1, 0);
        p.update(0.3);
        p.setMoveInput(0, 0);
        p.update(0.1);
        assertFalse(p.isMoving());
        assertEquals(0, p.getVelocityX(), 1e-9);
        assertEquals(0, p.getAnimationFrame());
    }

    @Test
    @DisplayName("Mantém a última direção válida ao parar")
    void keepsLastFacing() {
        Player p = new Player(0, 0);
        assertEquals(Direction.DOWN, p.getFacing());
        p.setMoveInput(-1, 0);
        p.setMoveInput(0, 0);
        assertEquals(Direction.LEFT, p.getFacing());
    }

    @Test
    @DisplayName("Animação de caminhada alterna passo A, parado, passo B")
    void walkCycle() {
        Player p = new Player(0, 0);
        p.setMoveInput(0, 1);
        assertTrue(p.isMoving());
        assertEquals(1, p.getAnimationFrame());
        p.update(0.15);
        assertEquals(0, p.getAnimationFrame());
        p.update(0.14);
        assertEquals(2, p.getAnimationFrame());
    }
}
