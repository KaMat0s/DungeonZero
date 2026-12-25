package dungeonzero.animation;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Catálogo das folhas de animação empacotadas. Os metadados são lidos uma única vez e compartilhados por todos os
 * inimigos da mesma espécie (cada inimigo só guarda o próprio {@link AnimationController}).
 */
public final class AnimationLibrary {

    /** Pasta das folhas no classpath. */
    public static final String FOLDER = "/assets/enemies/caverns/anim/";
    /** Espécies das Cavernas (andares 6 a 20) com folha de animação. */
    public static final List<String> CAVERN_SETS = List.of("slime", "bug", "skeleton", "goblin", "golem",
            "crawler", "knight", "caster", "stalker", "sentinel");
    /** Pasta das folhas da Fundição (andares 21 a 30). */
    public static final String FOUNDRY_FOLDER = "/assets/enemies/foundry/anim/";
    /** Espécies da Fundição com folha de animação (prefixo {@code fdy_}). */
    public static final List<String> FOUNDRY_SETS = List.of("fdy_warden", "fdy_riveter", "fdy_harpooner",
            "fdy_bellows", "fdy_bell", "fdy_presser", "fdy_weaver", "fdy_mirror", "fdy_varkos", "fdy_axioma");
    /** Pasta das folhas das Criptas (1.4; prefixo {@code crypt_}). */
    public static final String CRYPT_FOLDER = "/assets/enemies/crypts/anim/";
    /** Espécies das Criptas (andares 1 a 5) com folha de animação, incluindo o Dungeon Keeper. */
    public static final List<String> CRYPT_SETS = List.of("crypt_slime", "crypt_skeleton", "crypt_goblin",
            "crypt_keeper");
    /** Pasta das folhas dos chefes das Cavernas (1.4.3; prefixo {@code boss_}). */
    public static final String BOSS_FOLDER = "/assets/enemies/bosses/anim/";
    /**
     * Chefes das Cavernas com folha articulada (1.4.3): Cavaleiro Profanado, Mantenedor Fúngico e Malakar. O Keeper,
     * Varkos e Axioma continuam nas pastas do seu bioma.
     */
    public static final List<String> BOSS_SETS = List.of("boss_dknight", "boss_fungal", "boss_malakar");
    /** Todas as folhas empacotadas. */
    public static final List<String> ALL_SETS = java.util.stream.Stream.of(CRYPT_SETS, CAVERN_SETS, FOUNDRY_SETS,
            BOSS_SETS).flatMap(List::stream).toList();

    private static final Map<String, AnimationSet> CACHE = new HashMap<>();

    private AnimationLibrary() {
    }

    /** Caminho da imagem da folha no classpath. */
    public static String sheetPath(String name) {
        return folderOf(name) + name + ".png";
    }

    private static String folderOf(String name) {
        if (name.startsWith("boss_")) {
            return BOSS_FOLDER;
        }
        return name.startsWith("fdy_") ? FOUNDRY_FOLDER : name.startsWith("crypt_") ? CRYPT_FOLDER : FOLDER;
    }

    /**
     * Metadados da folha (carregados na primeira chamada).
     *
     * @throws IllegalStateException se a folha não existir ou estiver malformada
     */
    public static synchronized AnimationSet get(String name) {
        AnimationSet set = CACHE.get(name);
        if (set == null) {
            set = load(name);
            CACHE.put(name, set);
        }
        return set;
    }

    private static AnimationSet load(String name) {
        String path = folderOf(name) + name + ".properties";
        try (InputStream in = AnimationLibrary.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Folha de animação ausente: " + path);
            }
            Properties p = new Properties();
            p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            return AnimationSet.parse(name, p);
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao ler " + path, e);
        } catch (RuntimeException e) {
            throw new IllegalStateException("Folha de animação inválida: " + path + " (" + e.getMessage() + ")", e);
        }
    }
}
