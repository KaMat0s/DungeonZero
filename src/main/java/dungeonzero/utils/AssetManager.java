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
    /**
     * Quadros das folhas de animação recortados no conteúdo (1.4.1): a folha inteira não fica na memória — só cada
     * quadro, sem as bordas vazias da célula, com o deslocamento até o canto da célula (as âncoras não mudam).
     */
    private final Map<FrameKey, AnimFrame> croppedFrames = new HashMap<>();
    private final java.util.Set<String> loadedSets = new java.util.HashSet<>();
    /** Quadros recortados das folhas, criados na primeira vez que aparecem (espelhado e clarão também). */
    private final Map<FrameKey, BufferedImage> animationFrames = new HashMap<>();

    /** Quadro recortado: imagem e posição dela dentro da célula (canto superior esquerdo). */
    public record AnimFrame(BufferedImage image, int offX, int offY) {
    }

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
                // 1.4.4: a folha decodificada é usada direto (sem a cópia ARGB do tamanho da folha inteira): a do
                // Axioma tem 5328 x 3312 e a cópia dobrava o pico de memória (~70 MB a mais) e o tempo de abertura
                BufferedImage sheet = readSheet(dungeonzero.animation.AnimationLibrary.sheetPath(name));
                int rows = set.getClips().values().stream().mapToInt(c -> c.row() + 1).max().orElse(0);
                if (sheet.getWidth() < set.columns() * set.getCellWidth() || sheet.getHeight() < rows * set.getCellHeight()) {
                    throw new IllegalStateException("Folha de animação menor que os clipes: " + name);
                }
                cropFrames(set, sheet); // a folha inteira é descartada depois do recorte
            } catch (IOException e) {
                throw new UncheckedIOException("Falha ao ler a folha de animação " + name, e);
            }
        }
    }

    /**
     * Lê uma folha de animação como o PNG vem (RGBA de 4 bytes): só converte para ARGB se o arquivo não tiver o canal
     * alfa como banda (PNG com paleta), para o recorte continuar lendo o alfa direto da imagem.
     */
    static BufferedImage readSheet(String path) throws IOException {
        try (InputStream in = AssetManager.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Asset ausente: " + path);
            }
            BufferedImage read = ImageIO.read(in);
            if (read == null) {
                throw new IllegalStateException("Arquivo não é uma imagem: " + path);
            }
            if (alphaBand(read) >= 0) {
                return read;
            }
            BufferedImage argb = new BufferedImage(read.getWidth(), read.getHeight(), BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics g = argb.getGraphics();
            g.drawImage(read, 0, 0, null);
            g.dispose();
            return argb;
        }
    }

    /** Banda do alfa no raster (RGBA de 4 bytes ou ARGB inteiro), ou -1 se o alfa não for uma banda. */
    static int alphaBand(BufferedImage img) {
        java.awt.image.ColorModel cm = img.getColorModel();
        if (!cm.hasAlpha() || cm instanceof java.awt.image.IndexColorModel
                || img.getRaster().getNumBands() != cm.getNumComponents()) {
            return -1;
        }
        return cm.getNumComponents() - 1;
    }

    /** Recorta cada quadro declarado da folha no conteúdo (pixels com alfa) e guarda com o deslocamento. */
    private void cropFrames(dungeonzero.animation.AnimationSet set, BufferedImage sheet) {
        java.awt.image.Raster raster = sheet.getRaster();
        int band = alphaBand(sheet);
        int[] alpha = new int[set.getCellWidth()];
        for (dungeonzero.animation.AnimationClip clip : set.getClips().values()) {
            for (int col = 0; col < clip.frames(); col++) {
                int x0 = col * set.getCellWidth();
                int y0 = clip.row() * set.getCellHeight();
                int minX = Integer.MAX_VALUE;
                int minY = Integer.MAX_VALUE;
                int maxX = -1;
                int maxY = -1;
                for (int y = 0; y < set.getCellHeight(); y++) {
                    // 1.4.4: alfa lido por linha direto do raster (antes um getRGB por pixel, ~3x mais lento)
                    if (band >= 0) {
                        raster.getSamples(x0, y0 + y, set.getCellWidth(), 1, band, alpha);
                    } else {
                        for (int x = 0; x < set.getCellWidth(); x++) {
                            alpha[x] = sheet.getRGB(x0 + x, y0 + y) >>> 24;
                        }
                    }
                    for (int x = 0; x < set.getCellWidth(); x++) {
                        if (alpha[x] != 0) {
                            minX = Math.min(minX, x);
                            maxX = Math.max(maxX, x);
                            minY = Math.min(minY, y);
                            maxY = Math.max(maxY, y);
                        }
                    }
                }
                AnimFrame frame;
                if (maxX < 0) {
                    frame = new AnimFrame(new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB), 0, 0);
                } else {
                    int w = maxX - minX + 1;
                    int h = maxY - minY + 1;
                    BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                    int[] buf = sheet.getRGB(x0 + minX, y0 + minY, w, h, null, 0, w); // cópia exata (sem compor)
                    img.setRGB(0, 0, w, h, buf, 0, w);
                    frame = new AnimFrame(img, minX, minY);
                }
                croppedFrames.put(new FrameKey(set.getName(), clip.row(), col, false, false), frame);
            }
        }
        loadedSets.add(set.getName());
    }

    /**
     * Quadro recortado de uma animação (1.4.1), na posição dentro da célula. A arte olha para a direita;
     * {@code left} espelha (a âncora vira {@link dungeonzero.animation.AnimationSet#getMirroredAnchorX()}) e
     * {@code flash} usa a silhueta branca de dano. Espelhados e clarões são gerados uma vez e guardados (pequenos).
     */
    public AnimFrame animationSprite(dungeonzero.animation.AnimationSet set, int row, int col, boolean left,
                                     boolean flash) {
        FrameKey key = new FrameKey(set.getName(), row, col, left, flash);
        AnimFrame cached = croppedFrames.get(key);
        if (cached != null) {
            return cached;
        }
        if (!left && !flash) {
            throw new IllegalArgumentException(loadedSets.contains(set.getName())
                    ? "Quadro fora dos clipes: " + set.getName() + " " + row + "," + col
                    : "Folha de animação não carregada: " + set.getName());
        }
        AnimFrame base = animationSprite(set, row, col, false, false);
        BufferedImage img = base.image();
        int offX = base.offX();
        if (left) {
            img = PixelArt.flipHorizontal(img);
            offX = set.getCellWidth() - base.offX() - img.getWidth();
        }
        if (flash) {
            img = PixelArt.whiteSilhouette(img);
        }
        AnimFrame frame = new AnimFrame(img, offX, base.offY());
        croppedFrames.put(key, frame);
        return frame;
    }

    /**
     * Quadro com o tamanho da célula (compatibilidade: ferramentas e testes). O jogo desenha com
     * {@link #animationSprite}; este monta a célula a partir do recorte e guarda o resultado.
     */
    public BufferedImage animationFrame(dungeonzero.animation.AnimationSet set, int row, int col, boolean left,
                                        boolean flash) {
        FrameKey key = new FrameKey(set.getName(), row, col, left, flash);
        BufferedImage cached = fullCells.get(key);
        if (cached != null) {
            return cached;
        }
        AnimFrame f = animationSprite(set, row, col, left, flash);
        BufferedImage cell = new BufferedImage(set.getCellWidth(), set.getCellHeight(), BufferedImage.TYPE_INT_ARGB);
        int w = f.image().getWidth();
        int h = f.image().getHeight();
        cell.setRGB(f.offX(), f.offY(), w, h, f.image().getRGB(0, 0, w, h, null, 0, w), 0, w);
        fullCells.put(key, cell);
        return cell;
    }

    private final Map<FrameKey, BufferedImage> fullCells = new HashMap<>();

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

    /** Quadro de caminhada do herói (direção "down", "up", "left", "right"; quadro 0 a 3), pés na última linha. */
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

    /** Herói "Modelo D" (1.4.1): quadros da referência aprovada, clipes e armas na mão. */
    private HeroAtlas heroAtlas;

    public HeroAtlas heroAtlas() {
        return heroAtlas;
    }

    private void loadHero() {
        heroAtlas = new HeroAtlas();
        // quadros de caminhada (compatibilidade: hero_<dir>_<quadro>) e imagens residuais azuladas da esquiva
        for (String dir : new String[]{"down", "up", "left", "right"}) {
            HeroAtlas.Frame[] walk = heroAtlas.clip("walk.one." + dir);
            for (int f = 0; f < walk.length; f++) {
                sprites.put("hero_" + dir + "_" + f, footAligned(heroAtlas.body(walk[f].body())));
            }
            HeroAtlas.Frame idle = heroAtlas.clip("idle.one." + dir)[0];
            sprites.put("hero_ghost_" + dir, PixelArt.tintedSilhouette(footAligned(heroAtlas.body(idle.body())),
                    Palette.RES_BLUE, 255));
        }
    }

    /** Corpo com os pés no centro da última linha (para quem posiciona o sprite pela hitbox). */
    static BufferedImage footAligned(HeroAtlas.Body body) {
        int left = -body.offX();
        int right = body.image().getWidth() + body.offX();
        int half = Math.max(left, right);
        int h = -body.offY() + 1;
        BufferedImage out = new BufferedImage(half * 2, Math.max(1, h), BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = out.createGraphics();
        g.drawImage(body.image(), half + body.offX(), h - 1 + body.offY(), null);
        g.dispose();
        return out;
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
