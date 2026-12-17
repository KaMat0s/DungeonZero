package dungeonzero.entities;

import java.awt.geom.Rectangle2D;

/**
 * Classe-base das entidades do mundo. A posição (x, y) é o canto superior esquerdo da
 * caixa de colisão; o sprite é desenhado com deslocamento pelo renderizador.
 */
public abstract class Entity {

    protected double x;
    protected double y;
    protected final int width;
    protected final int height;

    protected Entity(double x, double y, int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Dimensões inválidas: " + width + "x" + height);
        }
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    /** Atualiza o estado interno da entidade (timers, animação) com base no tempo decorrido. */
    public abstract void update(double deltaSeconds);

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public void setX(double x) {
        this.x = x;
    }

    public void setY(double y) {
        this.y = y;
    }

    public void setPosition(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public double getCenterX() {
        return x + width / 2.0;
    }

    public double getCenterY() {
        return y + height / 2.0;
    }

    public Rectangle2D.Double getBounds() {
        return new Rectangle2D.Double(x, y, width, height);
    }

    public boolean intersects(Entity other) {
        return x < other.x + other.width && x + width > other.x
                && y < other.y + other.height && y + height > other.y;
    }

    public double distanceTo(Entity other) {
        return Math.hypot(other.getCenterX() - getCenterX(), other.getCenterY() - getCenterY());
    }
}
