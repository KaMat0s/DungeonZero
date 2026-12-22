package dungeonzero.systems;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Guarda as opções e as estatísticas acumuladas em arquivos de texto do usuário (não na pasta do jogo, que pode ser somente leitura):
 * Windows {@code %APPDATA%\DungeonZero\options.properties}; outros sistemas
 * {@code ~/.dungeonzero/options.properties}. Arquivo ausente, ilegível ou com valores inválidos volta aos padrões;
 * falha ao gravar não interrompe o jogo.
 */
public final class OptionsStore {

    private static final String MUSIC = "music.volume";
    private static final String EFFECTS = "effects.volume";
    private static final String TUTORIAL = "tutorial.enabled";
    private static final String UI_SCALE = "ui.scale";
    private static final String REDUCE_SHAKE = "shake.reduced";
    private static final String HUD_COMPACT = "hud.compact";
    private static final String FULLSCREEN = "display.fullscreen";

    private static final String[] RECORD_KEYS = {"runs", "victories", "deaths", "abandoned", "deepest.floor",
            "enemies", "gold", "play.seconds", "fastest.victory.seconds"};

    private final Path file;
    private final Path recordsFile;

    /** @param file arquivo das opções; as estatísticas ficam em {@code records.properties} na mesma pasta */
    public OptionsStore(Path file) {
        this.file = file;
        this.recordsFile = file == null ? null : file.resolveSibling("records.properties");
    }

    /** Arquivo padrão do usuário atual. */
    public static OptionsStore forCurrentUser() {
        String appData = System.getenv("APPDATA");
        String os = System.getProperty("os.name", "").toLowerCase();
        Path dir = os.contains("win") && appData != null && !appData.isBlank()
                ? Paths.get(appData, "DungeonZero")
                : Paths.get(System.getProperty("user.home", "."), ".dungeonzero");
        return new OptionsStore(dir.resolve("options.properties"));
    }

    public Path getFile() {
        return file;
    }

    /** Lê as opções; o que faltar ou for inválido fica com o valor padrão. */
    public GameOptions load() {
        GameOptions options = new GameOptions();
        Properties props = read(file);
        if (props == null) {
            return options;
        }
        options.setMusicVolume(readInt(props, MUSIC, GameOptions.DEFAULT_MUSIC));
        options.setEffectsVolume(readInt(props, EFFECTS, GameOptions.DEFAULT_EFFECTS));
        String tutorial = props.getProperty(TUTORIAL);
        if ("true".equalsIgnoreCase(tutorial) || "false".equalsIgnoreCase(tutorial)) {
            options.setTutorialEnabled(Boolean.parseBoolean(tutorial));
        }
        options.setUiScale(readInt(props, UI_SCALE, 100));
        options.setReduceShake(Boolean.parseBoolean(props.getProperty(REDUCE_SHAKE, "false")));
        options.setHudCompact(Boolean.parseBoolean(props.getProperty(HUD_COMPACT, "false")));
        options.setFullscreen(!"false".equalsIgnoreCase(props.getProperty(FULLSCREEN, "true")));
        return options;
    }

    /** Grava as opções. @return falso se não foi possível gravar (o jogo continua com as opções em memória) */
    public boolean save(GameOptions options) {
        Properties props = new Properties();
        props.setProperty(MUSIC, String.valueOf(options.getMusicVolume()));
        props.setProperty(EFFECTS, String.valueOf(options.getEffectsVolume()));
        props.setProperty(TUTORIAL, String.valueOf(options.isTutorialEnabled()));
        props.setProperty(UI_SCALE, String.valueOf(options.getUiScale()));
        props.setProperty(REDUCE_SHAKE, String.valueOf(options.isReduceShake()));
        props.setProperty(HUD_COMPACT, String.valueOf(options.isHudCompact()));
        props.setProperty(FULLSCREEN, String.valueOf(options.isFullscreen()));
        return write(file, props, "Dungeon Zero - opcoes");
    }

    public Path getRecordsFile() {
        return recordsFile;
    }

    /** Lê as estatísticas acumuladas; arquivo ausente ou inválido começa do zero. */
    public RunRecords loadRecords() {
        RunRecords records = new RunRecords();
        Properties props = read(recordsFile);
        if (props == null) {
            return records;
        }
        records.restore(readInt(props, "runs", 0), readInt(props, "victories", 0), readInt(props, "deaths", 0),
                readInt(props, "abandoned", 0), readInt(props, "deepest.floor", 0), readLong(props, "enemies"),
                readLong(props, "gold"), readDouble(props, "play.seconds"),
                readDouble(props, "fastest.victory.seconds"));
        return records;
    }

    /** Grava as estatísticas. @return falso se não foi possível gravar */
    public boolean saveRecords(RunRecords r) {
        Object[] values = {r.getRuns(), r.getVictories(), r.getDeaths(), r.getAbandoned(), r.getDeepestFloor(),
                r.getEnemiesDefeated(), r.getGoldCollected(), r.getPlaySeconds(), r.getFastestVictorySeconds()};
        Properties props = new Properties();
        for (int i = 0; i < RECORD_KEYS.length; i++) {
            props.setProperty(RECORD_KEYS[i], String.valueOf(values[i]));
        }
        return write(recordsFile, props, "Dungeon Zero - estatisticas");
    }

    private static Properties read(Path path) {
        if (path == null || !Files.isRegularFile(path)) {
            return null;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            props.load(in);
            return props;
        } catch (IOException | IllegalArgumentException e) {
            return null;
        }
    }

    private static boolean write(Path path, Properties props, String comment) {
        if (path == null) {
            return false;
        }
        try {
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(path)) {
                props.store(out, comment);
            }
            return true;
        } catch (IOException | SecurityException e) {
            return false;
        }
    }

    private static long readLong(Properties props, String key) {
        try {
            return Long.parseLong(props.getProperty(key, "0").trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static double readDouble(Properties props, String key) {
        try {
            double v = Double.parseDouble(props.getProperty(key, "0").trim());
            return Double.isFinite(v) ? v : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static int readInt(Properties props, String key, int fallback) {
        try {
            return Integer.parseInt(props.getProperty(key, String.valueOf(fallback)).trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
