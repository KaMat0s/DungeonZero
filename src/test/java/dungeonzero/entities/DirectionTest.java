package dungeonzero.entities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DirectionTest {

    @Test
    @DisplayName("Eixo único define a direção")
    void singleAxis() {
        assertEquals(Direction.UP, Direction.fromInput(0, -1, Direction.DOWN));
        assertEquals(Direction.DOWN, Direction.fromInput(0, 1, Direction.UP));
        assertEquals(Direction.LEFT, Direction.fromInput(-1, 0, Direction.UP));
        assertEquals(Direction.RIGHT, Direction.fromInput(1, 0, Direction.UP));
    }

    @Test
    @DisplayName("Sem entrada mantém a direção atual")
    void noInputKeepsCurrent() {
        assertEquals(Direction.LEFT, Direction.fromInput(0, 0, Direction.LEFT));
    }

    @Test
    @DisplayName("Diagonal mantém a atual se ela fizer parte do movimento")
    void diagonalKeepsCompatibleCurrent() {
        assertEquals(Direction.UP, Direction.fromInput(1, -1, Direction.UP));
        assertEquals(Direction.RIGHT, Direction.fromInput(1, -1, Direction.RIGHT));
    }

    @Test
    @DisplayName("Diagonal sem relação com a atual prioriza a horizontal")
    void diagonalPrefersHorizontal() {
        assertEquals(Direction.LEFT, Direction.fromInput(-1, 1, Direction.UP));
    }
}
