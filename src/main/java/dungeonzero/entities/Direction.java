package dungeonzero.entities;

/**
 * Direções cardeais usadas para orientação de entidades e ataques.
 */
public enum Direction {
    UP(0, -1, "up"),
    DOWN(0, 1, "down"),
    LEFT(-1, 0, "left"),
    RIGHT(1, 0, "right");

    private final int dx;
    private final int dy;
    private final String spriteKey;

    Direction(int dx, int dy, String spriteKey) {
        this.dx = dx;
        this.dy = dy;
        this.spriteKey = spriteKey;
    }

    public int getDx() {
        return dx;
    }

    public int getDy() {
        return dy;
    }

    public String getSpriteKey() {
        return spriteKey;
    }

    public Direction opposite() {
        return switch (this) {
            case UP -> DOWN;
            case DOWN -> UP;
            case LEFT -> RIGHT;
            case RIGHT -> LEFT;
        };
    }

    /**
     * Calcula a orientação a partir do vetor de entrada.
     * Sem entrada, mantém a direção atual. Na diagonal, mantém a atual se ela for um dos
     * componentes (evita "piscar" de sprite); caso contrário, prioriza a horizontal.
     */
    public static Direction fromInput(double inputX, double inputY, Direction current) {
        Direction horizontal = inputX > 0 ? RIGHT : (inputX < 0 ? LEFT : null);
        Direction vertical = inputY > 0 ? DOWN : (inputY < 0 ? UP : null);
        if (horizontal == null && vertical == null) {
            return current;
        }
        if (horizontal != null && vertical != null) {
            return (current == horizontal || current == vertical) ? current : horizontal;
        }
        return horizontal != null ? horizontal : vertical;
    }
}
