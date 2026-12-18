package dungeonzero.entities.caverns;

/** Chaves dos sprites recortados da folha oficial das Cavernas ({@code enemies/caverns}): pose e respiração. */
final class CavernSprites {

    private CavernSprites() {
    }

    /** Alterna pose e respiração no ritmo dado (o corpo sobe 1 px no segundo quadro). */
    static String key(String name, double animationTime, double frameSeconds) {
        return "cav_" + name + "_" + ((int) (animationTime / frameSeconds) % 2);
    }
}
