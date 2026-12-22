package dungeonzero.animation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Metadados de uma folha de animação gerada por {@code tools/art/cavern_anim.py}: tamanho da célula, âncora dos pés
 * (na arte virada para a direita), tamanho do recorte oficial e clipes.
 */
public final class AnimationSet {

    private final String name;
    private final int cellWidth;
    private final int cellHeight;
    private final int anchorX;
    private final int anchorY;
    private final int sourceWidth;
    private final int sourceHeight;
    private final Map<String, AnimationClip> clips;

    private AnimationSet(String name, int cellWidth, int cellHeight, int anchorX, int anchorY,
                         int sourceWidth, int sourceHeight, Map<String, AnimationClip> clips) {
        this.name = name;
        this.cellWidth = cellWidth;
        this.cellHeight = cellHeight;
        this.anchorX = anchorX;
        this.anchorY = anchorY;
        this.sourceWidth = sourceWidth;
        this.sourceHeight = sourceHeight;
        this.clips = Collections.unmodifiableMap(clips);
    }

    /**
     * Lê os metadados ({@code cell=WxH}, {@code anchor=x,y}, {@code source=WxH},
     * {@code clip.<nome>=linha;quadros;segundos;loop|once;quadro:EVENTO,...}).
     *
     * @throws IllegalArgumentException se faltar algo ou um valor for inválido
     */
    public static AnimationSet parse(String name, Properties p) {
        int[] cell = pair(p, "cell", "x");
        int[] anchor = pair(p, "anchor", ",");
        int[] source = pair(p, "source", "x");
        Map<String, AnimationClip> clips = new LinkedHashMap<>();
        String list = p.getProperty("clips");
        if (list == null || list.isBlank()) {
            throw new IllegalArgumentException(name + ": sem clipes");
        }
        for (String clipName : list.split(",")) {
            String spec = p.getProperty("clip." + clipName.strip());
            if (spec == null) {
                throw new IllegalArgumentException(name + ": clipe sem definição: " + clipName);
            }
            String[] parts = spec.split(";", -1);
            if (parts.length < 4) {
                throw new IllegalArgumentException(name + ": clipe malformado: " + spec);
            }
            Map<Integer, AnimationEvent> events = new LinkedHashMap<>();
            if (parts.length > 4 && !parts[4].isBlank()) {
                for (String ev : parts[4].split(",")) {
                    String[] kv = ev.split(":");
                    events.put(Integer.parseInt(kv[0].strip()), AnimationEvent.valueOf(kv[1].strip()));
                }
            }
            int frames = Integer.parseInt(parts[1].strip());
            for (int f : events.keySet()) {
                if (f < 0 || f >= frames) {
                    throw new IllegalArgumentException(name + ": evento fora do clipe " + clipName);
                }
            }
            clips.put(clipName.strip(), new AnimationClip(clipName.strip(), Integer.parseInt(parts[0].strip()), frames,
                    Double.parseDouble(parts[2].strip()), "loop".equals(parts[3].strip()), events));
        }
        return new AnimationSet(name, cell[0], cell[1], anchor[0], anchor[1], source[0], source[1], clips);
    }

    private static int[] pair(Properties p, String key, String sep) {
        String v = p.getProperty(key);
        if (v == null) {
            throw new IllegalArgumentException("Campo ausente: " + key);
        }
        String[] s = v.split(sep.equals("x") ? "x" : ",");
        return new int[]{Integer.parseInt(s[0].strip()), Integer.parseInt(s[1].strip())};
    }

    public String getName() {
        return name;
    }

    public int getCellWidth() {
        return cellWidth;
    }

    public int getCellHeight() {
        return cellHeight;
    }

    /** Âncora dos pés na célula, com a arte virada para a direita. */
    public int getAnchorX() {
        return anchorX;
    }

    public int getAnchorY() {
        return anchorY;
    }

    /** Âncora horizontal na célula espelhada (virada para a esquerda). */
    public int getMirroredAnchorX() {
        return cellWidth - anchorX;
    }

    public int getSourceWidth() {
        return sourceWidth;
    }

    public int getSourceHeight() {
        return sourceHeight;
    }

    public boolean has(String clip) {
        return clips.containsKey(clip);
    }

    /** @throws IllegalArgumentException se o clipe não existir */
    public AnimationClip clip(String clip) {
        AnimationClip c = clips.get(clip);
        if (c == null) {
            throw new IllegalArgumentException(name + ": clipe desconhecido: " + clip);
        }
        return c;
    }

    public Map<String, AnimationClip> getClips() {
        return clips;
    }

    /** Maior número de quadros entre os clipes (colunas da folha). */
    public int columns() {
        return clips.values().stream().mapToInt(AnimationClip::frames).max().orElse(0);
    }
}
