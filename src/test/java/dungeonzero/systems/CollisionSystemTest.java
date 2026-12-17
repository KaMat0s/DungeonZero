package dungeonzero.systems;

import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomLayouts;
import dungeonzero.dungeon.RoomType;
import dungeonzero.entities.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CollisionSystemTest {

    /** Sala 5x5: interior de piso entre x/y 32 e 128 (tiles de 32 px). */
    private static final String[] BOX = {
            "#####",
            "#...#",
            "#.P.#",
            "#...#",
            "#####"
    };

    private CollisionSystem collision;
    private Room box;

    @BeforeEach
    void setUp() {
        collision = new CollisionSystem();
        box = Room.fromLayout(RoomType.COMBAT, BOX);
    }

    @Test
    @DisplayName("Parede à direita: para encostado, sem sobrepor")
    void stopsFlushAgainstRightWall() {
        Player p = new Player(60, 60);
        assertTrue(collision.move(p, 100, 0, box));
        assertEquals(128 - Player.HITBOX_WIDTH, p.getX(), 1e-9);
        assertEquals(60, p.getY(), 1e-9);
    }

    @Test
    @DisplayName("Paredes à esquerda, acima e abaixo também bloqueiam")
    void stopsAtOtherWalls() {
        Player p = new Player(60, 60);
        collision.move(p, -100, 0, box);
        assertEquals(32, p.getX(), 1e-9);
        collision.move(p, 0, -100, box);
        assertEquals(32, p.getY(), 1e-9);
        collision.move(p, 0, 100, box);
        assertEquals(128 - Player.HITBOX_HEIGHT, p.getY(), 1e-9);
    }

    @Test
    @DisplayName("Jogador encostado na parede desliza no outro eixo")
    void slidesAlongWall() {
        Player p = new Player(128 - Player.HITBOX_WIDTH, 50);
        collision.move(p, 10, 5, box);
        assertEquals(128 - Player.HITBOX_WIDTH, p.getX(), 1e-9);
        assertEquals(55, p.getY(), 1e-9);
    }

    @Test
    @DisplayName("Diagonal contra o canto para nos dois eixos")
    void cornerStopsBothAxes() {
        Player p = new Player(60, 60);
        collision.move(p, 500, 500, box);
        assertEquals(128 - Player.HITBOX_WIDTH, p.getX(), 1e-9);
        assertEquals(128 - Player.HITBOX_HEIGHT, p.getY(), 1e-9);
    }

    @Test
    @DisplayName("Deslocamento grande não atravessa parede fina")
    void largeDeltaDoesNotTunnel() {
        Room corridor = Room.fromLayout(RoomType.COMBAT, new String[]{
                "#######",
                "#P.#..#",
                "#######"
        });
        Player p = Player.atTile(1, 1);
        collision.move(p, 300, 0, corridor);
        assertEquals(96 - Player.HITBOX_WIDTH, p.getX(), 1e-9);
    }

    @Test
    @DisplayName("Sem deslocamento: posição inalterada e sem bloqueio")
    void zeroMovement() {
        Player p = new Player(60, 60);
        assertFalse(collision.move(p, 0, 0, box));
        assertEquals(60, p.getX(), 1e-9);
        assertEquals(60, p.getY(), 1e-9);
    }

    @Test
    @DisplayName("Movimento livre não é marcado como bloqueado")
    void freeMovementNotBlocked() {
        Player p = new Player(40, 40);
        assertFalse(collision.move(p, 10, 10, box));
        assertEquals(50, p.getX(), 1e-9);
        assertEquals(50, p.getY(), 1e-9);
    }

    @Test
    @DisplayName("Fora dos limites da sala conta como sólido")
    void outOfBoundsIsSolid() {
        assertTrue(collision.overlapsSolid(-10, 40, 5, 5, box));
        assertTrue(collision.overlapsSolid(40, 1000, 5, 5, box));
    }

    @Test
    @DisplayName("Pilar da sala inicial bloqueia o jogador")
    void pillarBlocks() {
        Room hall = RoomLayouts.createStartRoom();
        // Pilar em (coluna 5, linha 4); jogador à esquerda, na mesma linha.
        Player p = new Player(3 * 32 + 6, 4 * 32 + 9);
        collision.move(p, 200, 0, hall);
        assertEquals(5 * 32 - Player.HITBOX_WIDTH, p.getX(), 1e-9);
    }

    @Test
    @DisplayName("Deslocamento NaN é rejeitado")
    void rejectsNaN() {
        Player p = new Player(60, 60);
        assertThrows(IllegalArgumentException.class, () -> collision.move(p, Double.NaN, 0, box));
    }
}
