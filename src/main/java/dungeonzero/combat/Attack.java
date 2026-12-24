package dungeonzero.combat;

import dungeonzero.entities.Direction;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.items.HitboxShape;
import dungeonzero.items.WeaponCategory;

import java.awt.geom.Arc2D;
import java.awt.geom.Rectangle2D;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Golpe comum do jogador (a área atingida, ou "hitbox"). Guarda quais inimigos já foram atingidos
 * para que cada golpe aplique dano no máximo uma vez a cada inimigo, e se já contou para a Ressonância.
 * A forma vem da categoria da arma, fixada no início do golpe: retângulo frontal, estocada estreita ou arco amplo.
 */
public class Attack {

    /** Altura aproximada do tronco acima da caixa de colisão (que fica nos pés). */
    public static final double BODY_OFFSET_Y = 8;

    private final Direction direction;
    private final WeaponCategory category;
    private final double reach;
    private final boolean leftHand;
    /** Golpe da sequência (1.3): forma, abertura e alvos próprios. */
    private final dungeonzero.items.ComboSystem.ComboStep step;
    private final HitboxShape shape;
    private final double lateral;
    private final Set<Enemy> hitEnemies = Collections.newSetFromMap(new IdentityHashMap<>());
    private boolean countedAsValid;

    /** Golpe padrão (espada, 30 px), usado sem arma. */
    public Attack(Direction direction) {
        this(direction, WeaponCategory.SWORD, 30, false);
    }

    /**
     * @param reach    alcance da arma (px)
     * @param leftHand lado do golpe nas lâminas duplas
     */
    public Attack(Direction direction, WeaponCategory category, double reach, boolean leftHand) {
        this(direction, category, reach, leftHand, dungeonzero.items.ComboSystem.moveset(category).get(0));
    }

    public Attack(Direction direction, WeaponCategory category, double reach, boolean leftHand,
                  dungeonzero.items.ComboSystem.ComboStep step) {
        this(direction, category, reach, leftHand, step, Double.NaN);
    }

    /** @param lateral abertura explícita (graus no arco, px nas demais; NaN = calculada pela categoria e o golpe) */
    public Attack(Direction direction, WeaponCategory category, double reach, boolean leftHand,
                  dungeonzero.items.ComboSystem.ComboStep step, double lateral) {
        this.direction = direction;
        this.category = category;
        this.reach = reach;
        this.leftHand = leftHand;
        this.step = step;
        this.shape = step.shape() == null ? category.getShape() : step.shape();
        this.lateral = Double.isNaN(lateral) ? resolveLateral(category, shape, step.width()) : lateral;
    }

    /** Abertura do golpe: graus no arco, pixels nos demais; formas próprias do golpe têm abertura padrão. */
    static double resolveLateral(WeaponCategory category, HitboxShape shape, double width) {
        if (shape == category.getShape()) {
            return shape == HitboxShape.ARC ? Math.min(360, category.getLateral() * width)
                    : category.getLateral() * width;
        }
        return switch (shape) {
            case ARC -> Math.min(360, 360 * width);
            case LINE -> 12 * width;
            case FRONT -> 30 * width;
        };
    }

    /** Golpe com os parâmetros da arma equipada e do golpe atual da sequência. */
    public static Attack forPlayer(Player player) {
        return new Attack(player.getAttackDirection(), player.getWeaponCategory(), player.getStepReach(),
                player.isLeftHandStrike(), player.getComboStep());
    }

    public dungeonzero.items.ComboSystem.ComboStep getStep() {
        return step;
    }

    public HitboxShape getShape() {
        return shape;
    }

    public double getLateral() {
        return lateral;
    }

    public WeaponCategory getCategory() {
        return category;
    }

    public double getReach() {
        return reach;
    }

    public boolean isLeftHand() {
        return leftHand;
    }

    /** Máximo de inimigos por golpe. */
    public int getMaxTargets() {
        return step.maxTargets() > 0 ? step.maxTargets() : category.getMaxTargets();
    }

    public int getHitCount() {
        return hitEnemies.size();
    }

    public Direction getDirection() {
        return direction;
    }

    /**
     * Caixa que envolve a área atingida (depuração e pré-filtro), recalculada a partir da posição do jogador.
     * No arco, é o quadrado do raio em volta do corpo.
     */
    public Rectangle2D.Double hitbox(Player player) {
        double bodyX = player.getCenterX();
        double bodyY = player.getCenterY() - BODY_OFFSET_Y;
        if (shape == HitboxShape.ARC) {
            double r = reach + player.getWidth() / 2.0;
            return new Rectangle2D.Double(bodyX - r, bodyY - r, r * 2, r * 2);
        }
        double range = reach;
        double width = lateral;
        double side = category.isAlternating() ? (leftHand ? -1 : 1) * width * 0.35 : 0;
        if (direction == Direction.LEFT || direction == Direction.RIGHT) {
            double cx = bodyX + direction.getDx() * (player.getWidth() / 2.0 + range / 2.0 - 2);
            return new Rectangle2D.Double(cx - range / 2.0, bodyY - width / 2.0 + side, range, width);
        }
        double cy = bodyY + direction.getDy() * (10 + range / 2.0);
        return new Rectangle2D.Double(bodyX - width / 2.0 + side, cy - range / 2.0, width, range);
    }

    /** Verdadeiro se a área do golpe toca a caixa informada (no arco, testa o setor circular real). */
    public boolean touches(Player player, Rectangle2D bounds) {
        // Inimigo colado no corpo (sobreposto ao centro do golpe) sempre é atingido, para qualquer direção.
        if (bounds.contains(player.getCenterX(), player.getCenterY() - BODY_OFFSET_Y)
                || player.getBounds().contains(bounds.getCenterX(), bounds.getCenterY())) {
            return true;
        }
        Rectangle2D.Double box = hitbox(player);
        if (!box.intersects(bounds)) {
            return false;
        }
        if (shape != HitboxShape.ARC) {
            return true;
        }
        if (lateral >= 359) {
            return new java.awt.geom.Ellipse2D.Double(box.x, box.y, box.width, box.height).intersects(bounds);
        }
        return arc(player).intersects(bounds);
    }

    /** Setor circular do golpe em arco (centrado na direção do golpe). */
    public Arc2D.Double arc(Player player) {
        double r = reach + player.getWidth() / 2.0;
        double bodyX = player.getCenterX();
        double bodyY = player.getCenterY() - BODY_OFFSET_Y;
        double angle = switch (direction) {
            case RIGHT -> 0;
            case UP -> 90;
            case LEFT -> 180;
            case DOWN -> 270;
        };
        double extent = lateral;
        return new Arc2D.Double(bodyX - r, bodyY - r, r * 2, r * 2, angle - extent / 2, extent, Arc2D.PIE);
    }

    /** Registra o acerto. Retorna falso se o inimigo já tinha sido atingido por este golpe. */
    public boolean registerHit(Enemy enemy) {
        return hitEnemies.add(enemy);
    }

    public boolean hasHit(Enemy enemy) {
        return hitEnemies.contains(enemy);
    }

    /**
     * Marca o golpe como válido para a Ressonância.
     *
     * @return verdadeiro apenas na primeira vez
     */
    public boolean markCountedAsValid() {
        if (countedAsValid) {
            return false;
        }
        countedAsValid = true;
        return true;
    }
}
