package dungeonzero.utils;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Cria e guarda em cache todos os sprites do jogo, já ampliados para a escala da tela.
 * Duas origens, ambas pixel art original:
 * <ul>
 *   <li>grades de caracteres no código ({@link SpriteData}, {@link ItemSpriteData});</li>
 *   <li>PNGs empacotados em {@code /assets} (listados em {@code /assets/index.txt}), lidos do classpath — funcionam
 *       dentro do JAR. Podem ser substituídos por artes novas com o mesmo nome, sem mudar o código.</li>
 * </ul>
 * Cada imagem é carregada uma única vez e reutilizada.
 */
public final class AssetManager {

    private static final String[] DIRECTIONS = {"down", "up", "right"};
    private static final int WALK_FRAMES = 3;
    private static final String FLASH_SUFFIX = "_flash";
    private static final String LEFT_SUFFIX = "_left";

    /** Índice dos PNGs empacotados (chave=caminho relativo a /assets/). */
    public static final String INDEX = "/assets/index.txt";
    /** PNGs nesta pasta já estão na resolução da tela (960x640) e não são ampliados. */
    public static final String SCREEN_RESOLUTION_FOLDER = "ui/screen/";
    /** Inimigos recortados da arte oficial: já na resolução da tela, com variantes espelhada e de dano. */
    public static final String NATIVE_ENEMY_FOLDER = "enemies/";
    /** Cenário da Fundição: tiles de 32 px e objetos já na resolução da tela (recortados da referência). */
    public static final String NATIVE_ENVIRONMENT_FOLDER = "environment/foundry/";

    private final Map<String, BufferedImage> sprites = new HashMap<>();
    private final Map<String, BufferedImage> unscaled = new HashMap<>();
    /** Folhas de animação dos inimigos (uma por espécie, na resolução da tela). */
    private final Map<String, BufferedImage> animationSheets = new HashMap<>();
    /** Quadros recortados das folhas, criados na primeira vez que aparecem (espelhado e clarão também). */
    private final Map<FrameKey, BufferedImage> animationFrames = new HashMap<>();

    private record FrameKey(String set, int row, int col, boolean left, boolean flash) {
    }

    public AssetManager() {
        loadHero();
        loadEnemies();
        registerGrid("pillar", SpriteData.PILLAR);
        registerGrid("torch_0", SpriteData.TORCH_0);
        registerGrid("torch_1", SpriteData.TORCH_1);
        registerGrid("icon_heart", SpriteData.ICON_HEART);
        registerGrid("icon_sword", SpriteData.ICON_SWORD);
        registerGrid("icon_shield", SpriteData.ICON_SHIELD);
        registerGrid("coin_0", SpriteData.COIN_0);
        registerGrid("coin_1", SpriteData.COIN_1);
        registerGrid("arrow", SpriteData.ARROW);
        registerGrid("stairs", SpriteData.STAIRS);
        registerGrid("seal", SpriteData.SEAL);
        registerGrid("gate", SpriteData.GATE);
        sprites.put("gate_side", PixelArt.rotateClockwise(get("gate")));
        loadSlash();
        registerGrid("symbol_red", SpriteData.SYMBOL_RED);
        registerGrid("symbol_blue", SpriteData.SYMBOL_BLUE);
        registerGrid("symbol_gray", SpriteData.SYMBOL_GRAY);
        registerGrid("exclaim", SpriteData.EXCLAIM);
        registerGrid("frost", SpriteData.FROST);
        registerGrid("rune", SpriteData.RUNE);
        registerGrid("icon_question", SpriteData.ICON_QUESTION);
        registerGrid("icon_eye", SpriteData.ICON_EYE);
        registerGrid("icon_guard", SpriteData.ICON_GUARD);
        ItemSpriteData.all().forEach(this::registerGrid);
        for (int v = 0; v < TileTextures.FLOOR_VARIANTS; v++) {
            register("floor_" + v, TileTextures.floor(v));
        }
        register("wall_face", TileTextures.wallFace());
        register("wall_top", TileTextures.wallTop());
        for (int v = 0; v < TileTextures.FLOOR_VARIANTS; v++) {
            register("cave_floor_" + v, TileTextures.cavernFloor(v));
        }
        register("cave_wall_face", TileTextures.cavernWallFace());
        register("cave_wall_top", TileTextures.cavernWallTop());
        loadPackagedAssets();
        loadAnimationSheets();
    }

    /**
     * Carrega as folhas de animação e confere se o tamanho bate com os metadados.
     *
     * @throws IllegalStateException se faltar uma folha ou ela for menor que os clipes declarados
     */
    private void loadAnimationSheets() {
        for (String name : dungeonzero.animation.AnimationLibrary.ALL_SETS) {
            dungeonzero.animation.AnimationSet set = dungeonzero.animation.AnimationLibrary.get(name);
            try {
                BufferedImage sheet = readPng(dungeonzero.animation.AnimationLibrary.sheetPath(name));
                int rows = set.getClips().values().stream().mapToInt(c -> c.row() + 1).max().orElse(0);
                if (sheet.getWidth() < set.columns() * set.getCellWidth() || sheet.getHeight() < rows * set.getCellHeight()) {
                    throw new IllegalStateException("Folha de animação menor que os clipes: " + name);
                }
                animationSheets.put(name, sheet);
            } catch (IOException e) {
                throw new UncheckedIOException("Falha ao ler a folha de animação " + name, e);
            }
        }
    }

    /**
     * Quadro de uma folha de animação. A arte olha para a direita; {@code left} espelha (a âncora vira
     * {@link dungeonzero.animation.AnimationSet#getMirroredAnchorX()}) e {@code flash} usa a silhueta branca de dano.
     */
    public BufferedImage animationFrame(dungeonzero.animation.AnimationSet set, int row, int col, boolean left,
                                        boolean flash) {
        FrameKey key = new FrameKey(set.getName(), row, col, left, flash);
        BufferedImage cached = animationFrames.get(key);
        if (cached != null) {
            return cached;
        }
        BufferedImage frame;
        if (left || flash) {
            frame = animationFrame(set, row, col, false, false);
            if (left) {
                frame = PixelArt.flipHorizontal(frame);
            }
            if (flash) {
                frame = PixelArt.whiteSilhouette(frame);
            }
        } else {
            BufferedImage sheet = animationSheets.get(set.getName());
            if (sheet == null) {
                throw new IllegalArgumentException("Folha de animação não carregada: " + set.getName());
            }
            frame = sheet.getSubimage(col * set.getCellWidth(), row * set.getCellHeight(), set.getCellWidth(),
                    set.getCellHeight());
        }
        animationFrames.put(key, frame);
        return frame;
    }

    /** Imagem original (sem ampliação) de um PNG empacotado, para recortes e composições. */
    public BufferedImage original(String key) {
        BufferedImage image = unscaled.get(key);
        if (image == null) {
            throw new IllegalArgumentException("Asset empacotado desconhecido: " + key);
        }
        return image;
    }

    public boolean has(String key) {
        return sprites.containsKey(key);
    }

    /**
     * Lê o índice e carrega cada PNG do classpath.
     *
     * @throws IllegalStateException se o índice ou algum arquivo listado não existir ou não for uma imagem
     */
    private void loadPackagedAssets() {
        try (InputStream index = AssetManager.class.getResourceAsStream(INDEX)) {
            if (index == null) {
                throw new IllegalStateException("Índice de assets ausente: " + INDEX);
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(index, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.strip();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int eq = line.indexOf('=');
                if (eq <= 0) {
                    throw new IllegalStateException("Linha inválida no índice de assets: " + line);
                }
                String key = line.substring(0, eq);
                String path = line.substring(eq + 1);
                BufferedImage image = readPng("/assets/" + path);
                unscaled.put(key, image);
                if (path.startsWith(SCREEN_RESOLUTION_FOLDER) || path.startsWith(NATIVE_ENVIRONMENT_FOLDER)) {
                    sprites.put(key, image); // arte já na resolução da tela (ex.: menu inicial)
                } else if (path.startsWith(NATIVE_ENEMY_FOLDER)) {
                    registerEnemyImage(key, image);
                } else {
                    register(key, image);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao ler " + INDEX, e);
        }
    }

    private static BufferedImage readPng(String path) throws IOException {
        try (InputStream in = AssetManager.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Asset ausente: " + path);
            }
            BufferedImage read = ImageIO.read(in);
            if (read == null) {
                throw new IllegalStateException("Arquivo não é uma imagem: " + path);
            }
            BufferedImage argb = new BufferedImage(read.getWidth(), read.getHeight(), BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics g = argb.getGraphics();
            g.drawImage(read, 0, 0, null);
            g.dispose();
            return argb;
        }
    }

    /**
     * Retorna o sprite pelo nome.
     *
     * @throws IllegalArgumentException se o sprite não existir
     */
    public BufferedImage get(String key) {
        BufferedImage image = sprites.get(key);
        if (image == null) {
            throw new IllegalArgumentException("Sprite desconhecido: " + key);
        }
        return image;
    }

    /** Sprite do herói para a direção ("down", "up", "left", "right") e quadro de animação (0 a 2). */
    public BufferedImage hero(String direction, int frame) {
        return get("hero_" + direction + "_" + frame);
    }

    /**
     * Sprite de inimigo. Os desenhos olham para a direita; {@code facingLeft} usa a versão espelhada
     * e {@code flash} a silhueta branca de dano.
     */
    public BufferedImage enemy(String baseKey, boolean facingLeft, boolean flash) {
        return get(baseKey + (facingLeft ? LEFT_SUFFIX : "") + (flash ? FLASH_SUFFIX : ""));
    }

    /** Efeito de golpe da espada na direção indicada ("down", "up", "left", "right"). */
    public BufferedImage slash(String direction) {
        return get("slash_" + direction);
    }

    public Set<String> keys() {
        return Collections.unmodifiableSet(sprites.keySet());
    }

    private void loadHero() {
        String[][][] grids = {
                {SpriteData.HERO_DOWN_0, SpriteData.HERO_DOWN_1, SpriteData.HERO_DOWN_2},
                {SpriteData.HERO_UP_0, SpriteData.HERO_UP_1, SpriteData.HERO_UP_2},
                {SpriteData.HERO_RIGHT_0, SpriteData.HERO_RIGHT_1, SpriteData.HERO_RIGHT_2}
        };
        for (int d = 0; d < DIRECTIONS.length; d++) {
            for (int f = 0; f < WALK_FRAMES; f++) {
                registerGrid("hero_" + DIRECTIONS[d] + "_" + f, grids[d][f]);
            }
        }
        for (int f = 0; f < WALK_FRAMES; f++) {
            sprites.put("hero_left_" + f, PixelArt.flipHorizontal(get("hero_right_" + f)));
        }
        // Imagens residuais azuladas da esquiva (uma por direção).
        for (String dir : new String[]{"down", "up", "left", "right"}) {
            sprites.put("hero_ghost_" + dir, PixelArt.tintedSilhouette(get("hero_" + dir + "_0"),
                    Palette.RES_BLUE, 255));
        }
    }

    private void loadEnemies() {
        registerEnemy("slime_0", SpriteData.SLIME_0);
        registerEnemy("slime_1", SpriteData.SLIME_1);
        registerEnemy("skeleton_0", SpriteData.SKELETON_0);
        registerEnemy("skeleton_1", SpriteData.SKELETON_1);
        registerEnemy("goblin_0", SpriteData.GOBLIN_0);
        registerEnemy("goblin_1", SpriteData.GOBLIN_1);
        registerEnemy("goblin_aim", SpriteData.GOBLIN_AIM);
        registerEnemy("keeper_0", SpriteData.KEEPER_0);
        registerEnemy("keeper_1", SpriteData.KEEPER_1);
        registerEnemy("keeper_cast", SpriteData.KEEPER_CAST);
        registerEnemy("spore_pod_0", SpriteData.SPORE_POD_0);
        registerEnemy("spore_pod_1", SpriteData.SPORE_POD_1);
    }

    /** Registra as 4 variantes do inimigo: direita, esquerda e as duas com flash de dano. */
    private void registerEnemy(String key, String[] grid) {
        registerGrid(key, grid);
        registerEnemyImage(key, get(key));
    }

    /** Sprite de inimigo virado para a direita, com as variantes espelhada e de dano (silhueta branca). */
    private void registerEnemyImage(String key, BufferedImage right) {
        sprites.put(key, right);
        BufferedImage left = PixelArt.flipHorizontal(right);
        sprites.put(key + LEFT_SUFFIX, left);
        sprites.put(key + FLASH_SUFFIX, PixelArt.whiteSilhouette(right));
        sprites.put(key + LEFT_SUFFIX + FLASH_SUFFIX, PixelArt.whiteSilhouette(left));
    }

    private void loadSlash() {
        registerGrid("slash_right", SpriteData.SLASH);
        BufferedImage right = get("slash_right");
        BufferedImage down = PixelArt.rotateClockwise(right);
        BufferedImage left = PixelArt.flipHorizontal(right);
        BufferedImage up = PixelArt.rotateClockwise(PixelArt.rotateClockwise(down));
        sprites.put("slash_down", down);
        sprites.put("slash_left", left);
        sprites.put("slash_up", up);
    }

    private void registerGrid(String key, String[] grid) {
        register(key, PixelArt.fromGrid(grid, Palette.SPRITE_COLORS));
    }

    private void register(String key, BufferedImage unscaled) {
        sprites.put(key, PixelArt.scale(unscaled, GameConfig.PIXEL_SCALE));
    }
}
