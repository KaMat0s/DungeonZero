package dungeonzero.entities.foundry;

/** Chaves dos recortes oficiais da Fundição ({@code enemies/foundry/fdy_<nome>_0}): pose fixa sem animação. */
final class FoundrySprites {

    private FoundrySprites() {
    }

    static String key(String name) {
        return "fdy_" + name + "_0";
    }

    /** O golpe vindo de (sourceX, sourceY) acerta a frente de quem olha para (facingX, facingY). */
    static boolean isFrontal(double cx, double cy, double facingX, double facingY, double sourceX, double sourceY,
                             double cosLimit) {
        double dx = sourceX - cx;
        double dy = sourceY - cy;
        double len = Math.hypot(dx, dy);
        if (len < 1) {
            return true;
        }
        return (dx * facingX + dy * facingY) / len >= cosLimit;
    }
}
