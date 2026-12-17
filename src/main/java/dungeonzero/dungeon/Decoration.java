package dungeonzero.dungeon;

/**
 * Elemento visual independente de uma sala (cenário em camadas): tapetes, placas, prateleiras, balcões,
 * barris, braseiros, lanternas... A colisão não depende da decoração: fica nos tiles {@link Tile#BLOCKED}
 * do layout, para que a arte possa ser trocada sem mudar a jogabilidade.
 * <p>
 * Animações são quadro a quadro, calculadas a partir de um relógio central (sem temporizadores por objeto).
 */
public final class Decoration {

    /** Ordem de desenho. */
    public enum Layer {
        /** No chão, antes de tudo (tapetes). */
        FLOOR,
        /** Presa à parede do fundo (placas, prateleiras, estandartes, armas penduradas). */
        WALL,
        /** Objeto no ambiente, ordenado pela base junto com as entidades (balcões, barris, braseiros). */
        OBJECT
    }

    /**
     * Luz emitida pela decoração.
     *
     * @param offsetX deslocamento do centro da luz a partir do canto da decoração (px)
     * @param glowRgb cor do brilho (0xRRGGBB)
     */
    public record Light(double offsetX, double offsetY, double radius, double intensity, int glowRgb) {
    }

    private final String spriteKey;
    private final int frames;
    private final double framesPerSecond;
    private final double x;
    private final double y;
    private final Layer layer;
    private final double sortY;
    private final Light light;

    /**
     * @param spriteKey chave do sprite; com mais de um quadro, os quadros são {@code chave_0}, {@code chave_1}...
     * @param x         canto superior esquerdo (px)
     * @param sortY     base usada na ordenação com as entidades (px; só em {@link Layer#OBJECT})
     * @param light     luz emitida, ou null
     */
    public Decoration(String spriteKey, int frames, double framesPerSecond, double x, double y, Layer layer,
                      double sortY, Light light) {
        if (spriteKey == null || frames < 1 || (frames > 1 && framesPerSecond <= 0) || layer == null) {
            throw new IllegalArgumentException("Decoração inválida: " + spriteKey);
        }
        this.spriteKey = spriteKey;
        this.frames = frames;
        this.framesPerSecond = framesPerSecond;
        this.x = x;
        this.y = y;
        this.layer = layer;
        this.sortY = sortY;
        this.light = light;
    }

    /** Decoração estática. */
    public static Decoration still(String key, double x, double y, Layer layer, double sortY) {
        return new Decoration(key, 1, 0, x, y, layer, sortY, null);
    }

    /** Chave do quadro para o instante informado (o deslocamento pela posição evita animações sincronizadas). */
    public String frameKey(double time) {
        if (frames == 1) {
            return spriteKey;
        }
        int frame = (int) Math.floor(time * framesPerSecond + (x * 0.013 + y * 0.007)) % frames;
        return spriteKey + "_" + Math.floorMod(frame, frames);
    }

    public String getSpriteKey() {
        return spriteKey;
    }

    public int getFrames() {
        return frames;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public Layer getLayer() {
        return layer;
    }

    public double getSortY() {
        return sortY;
    }

    public Light getLight() {
        return light;
    }
}
