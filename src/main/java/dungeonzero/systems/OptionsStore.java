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
        options.setReduceFlashes(Boolean.parseBoolean(props.getProperty("reduceFlashes", "false")));
        options.setHudCompact(Boolean.parseBoolean(props.getProperty(HUD_COMPACT, "false")));
        options.setFullscreen(!"false".equalsIgnoreCase(props.getProperty(FULLSCREEN, "true")));
        options.setMasterVolume(readInt(props, "master.volume", GameOptions.DEFAULT_MASTER));
        options.setBrightness(readInt(props, "display.brightness", GameOptions.DEFAULT_BRIGHTNESS));
        options.setParticles(readInt(props, "display.particles", 2));
        options.setWindowSize(readInt(props, "display.window", 0));
        options.setDeadzone(readInt(props, "pad.deadzone", GameOptions.DEFAULT_DEADZONE));
        options.setAmbienceVolume(readInt(props, "ambience.volume", GameOptions.DEFAULT_AMBIENCE));
        options.setTextSize(readInt(props, "display.textSize", 0));
        options.setSoundCaptions(Boolean.parseBoolean(props.getProperty("access.soundCaptions", "false")));
        java.util.Map<GameAction, Integer> keys = new java.util.EnumMap<>(GameAction.class);
        for (GameAction action : KeyBindings.REMAPPABLE) {
            int code = readInt(props, "key." + action.name(), -1);
            if (code > 0) {
                keys.put(action, code);
            }
        }
        options.setKeyOverrides(KeyBindings.sanitize(keys));
        options.setPadSensitivity(readInt(props, "pad.sensitivity", GameOptions.DEFAULT_PAD_SENSITIVITY));
        java.util.Map<GameAction, String> pad = new java.util.EnumMap<>(GameAction.class);
        for (GameAction action : GameAction.values()) {
            String b = props.getProperty("pad.button." + action.name());
            if (b != null && !b.isBlank()) {
                pad.put(action, b.trim()); // validado ao aplicar (PadBindings.sanitizeNames)
            }
        }
        options.setPadOverrides(pad);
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
        props.setProperty("reduceFlashes", String.valueOf(options.isReduceFlashes()));
        props.setProperty(HUD_COMPACT, String.valueOf(options.isHudCompact()));
        props.setProperty(FULLSCREEN, String.valueOf(options.isFullscreen()));
        props.setProperty("master.volume", String.valueOf(options.getMasterVolume()));
        props.setProperty("display.brightness", String.valueOf(options.getBrightness()));
        props.setProperty("display.particles", String.valueOf(options.getParticles()));
        props.setProperty("display.window", String.valueOf(options.getWindowSize()));
        props.setProperty("pad.deadzone", String.valueOf(options.getDeadzone()));
        props.setProperty("ambience.volume", String.valueOf(options.getAmbienceVolume()));
        props.setProperty("display.textSize", String.valueOf(options.getTextSize()));
        props.setProperty("access.soundCaptions", String.valueOf(options.isSoundCaptions()));
        for (java.util.Map.Entry<GameAction, Integer> e : options.getKeyOverrides().entrySet()) {
            props.setProperty("key." + e.getKey().name(), String.valueOf(e.getValue()));
        }
        props.setProperty("pad.sensitivity", String.valueOf(options.getPadSensitivity()));
        for (var e : options.getPadOverrides().entrySet()) {
            props.setProperty("pad.button." + e.getKey().name(), e.getValue());
        }
        return write(file, props, "Dungeon Zero - opcoes");
    }

    public Path getRecordsFile() {
        return recordsFile;
    }

    /** Lê as estatísticas acumuladas da Expedição; arquivo ausente ou inválido começa do zero. */
    public RunRecords loadRecords() {
        return loadRecords("");
    }

    /** Lê as estatísticas de um modo ({@code prefix} "" = Expedição, "classic." = Clássica). */
    public RunRecords loadRecords(String prefix) {
        RunRecords records = new RunRecords();
        Properties props = read(recordsFile);
        if (props == null) {
            return records;
        }
        records.restore(readInt(props, prefix + "runs", 0), readInt(props, prefix + "victories", 0),
                readInt(props, prefix + "deaths", 0), readInt(props, prefix + "abandoned", 0),
                readInt(props, prefix + "deepest.floor", 0), readLong(props, prefix + "enemies"),
                readLong(props, prefix + "gold"), readDouble(props, prefix + "play.seconds"),
                readDouble(props, prefix + "fastest.victory.seconds"));
        records.restoreCheckpointStats(readInt(props, prefix + "victories.clean", 0),
                readInt(props, prefix + "victories.checkpoint", 0), readInt(props, prefix + "checkpoint.resumes", 0));
        return records;
    }

    /** Grava as estatísticas da Expedição. @return falso se não foi possível gravar */
    public boolean saveRecords(RunRecords r) {
        return saveRecords(r, "");
    }

    /** Grava as estatísticas de um modo sem apagar as do outro. */
    public boolean saveRecords(RunRecords r, String prefix) {
        Object[] values = {r.getRuns(), r.getVictories(), r.getDeaths(), r.getAbandoned(), r.getDeepestFloor(),
                r.getEnemiesDefeated(), r.getGoldCollected(), r.getPlaySeconds(), r.getFastestVictorySeconds()};
        Properties props = read(recordsFile);
        if (props == null) {
            props = new Properties();
        }
        for (int i = 0; i < RECORD_KEYS.length; i++) {
            props.setProperty(prefix + RECORD_KEYS[i], String.valueOf(values[i]));
        }
        props.setProperty(prefix + "victories.clean", String.valueOf(r.getCleanVictories()));
        props.setProperty(prefix + "victories.checkpoint", String.valueOf(r.getCheckpointVictories()));
        props.setProperty(prefix + "checkpoint.resumes", String.valueOf(r.getCheckpointResumes()));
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
