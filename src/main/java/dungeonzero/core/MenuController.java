package dungeonzero.core;

import dungeonzero.systems.GameAction;
import dungeonzero.systems.GameOptions;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.OptionsStore;
import dungeonzero.systems.RunRecords;
import dungeonzero.ui.MenuLayout;
import dungeonzero.ui.MenuView;
import dungeonzero.ui.TitleLayout;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;

/**
 * Menu inicial (Novo Jogo, Continuar, Opções, Estatísticas, Créditos, Sair), menu de pausa, opções, "Como jogar",
 * estatísticas, créditos e confirmação de novo jogo. Teclado (setas/WASD, ENTER/ESPAÇO, ESC) e mouse (passar por
 * cima seleciona, clique confirma; setas ◄ ► nas opções).
 * <p>
 * Não conhece a partida: devolve um {@link Result} e o {@link GameManager} decide o que fazer.
 */
public final class MenuController implements MenuView {

    /** O que o menu pediu neste quadro. */
    public enum Result {
        NONE,
        NEW_GAME,
        /** "Continuar" no menu inicial: volta à partida deixada pelo menu de pausa. */
        CONTINUE,
        /** "Continuar" (ou ESC) no menu de pausa. */
        RESUME,
        /** "Menu principal" na pausa: vai ao menu inicial mantendo a partida. */
        TO_MENU,
        QUIT
    }

    static final int NEW_GAME = 0;
    static final int CONTINUE = 1;
    static final int OPTIONS = 2;
    static final int STATISTICS = 3;
    static final int CREDITS = 4;
    static final int QUIT = 5;

    static final List<String> MAIN_ITEMS = List.of("Novo Jogo", "Continuar", "Opções", "Estatísticas", "Créditos",
            "Sair");
    static final List<String> PAUSE_ITEMS = List.of("Continuar", "Opções", "Como jogar", "Menu principal");
    static final List<String> OPTION_ITEMS = List.of("Música", "Efeitos", "Dicas do tutorial", "Escala da interface",
            "Reduzir tremor", "Tela cheia", "Reduzir clarões", "Volume geral", "Brilho", "Partículas",
            "Tamanho da janela", "Teclas…", "Zona morta do controle", "Como jogar", "Voltar");
    static final List<String> CONFIRM_ITEMS = List.of("Não, voltar", "Sim, começar de novo");
    static final List<String> MODE_ITEMS = List.of("Expedição", "Expedição Clássica", "Voltar");

    static final int OPTION_MUSIC = 0;
    static final int OPTION_EFFECTS = 1;
    static final int OPTION_TUTORIAL = 2;
    static final int OPTION_UI_SCALE = 3;
    static final int OPTION_SHAKE = 4;
    static final int OPTION_FULLSCREEN = 5;
    static final int OPTION_FLASHES = 6;
    static final int OPTION_MASTER = 7;
    static final int OPTION_BRIGHTNESS = 8;
    static final int OPTION_PARTICLES = 9;
    static final int OPTION_WINDOW = 10;
    static final int OPTION_KEYS = 11;
    static final int OPTION_DEADZONE = 12;
    static final int OPTION_HOW_TO = 13;
    static final int OPTION_BACK = 14;

    /** Tela de teclas: ações remapeáveis, depois "Restaurar padrão" e "Voltar". */
    static final List<String> KEY_ITEMS;

    static {
        java.util.List<String> items = new java.util.ArrayList<>();
        for (GameAction a : dungeonzero.systems.KeyBindings.REMAPPABLE) {
            items.add(dungeonzero.systems.KeyBindings.label(a));
        }
        items.add("Restaurar padrão");
        items.add("Voltar");
        KEY_ITEMS = List.copyOf(items);
    }

    private static final String SAVE_FAILED = "Não foi possível salvar as opções; elas valem até fechar o jogo.";
    private static final String NO_RUN = "Nenhuma partida em andamento.";

    private final InputHandler input;
    private final GameOptions options;
    private final OptionsStore store;
    private final Consumer<GameOptions> onOptionsChanged;
    private final BooleanSupplier runInProgress;
    private final Supplier<RunRecords> records;

    private Screen screen = Screen.MAIN;
    private ExpeditionMode chosenMode = ExpeditionMode.EXPEDITION;
    private Supplier<RunRecords> classicRecords = RunRecords::new;
    /** Tela a que OPTIONS volta (MAIN ou PAUSE). */
    private Screen optionsOrigin = Screen.MAIN;
    /** Tela a que HOW_TO_PLAY volta (PAUSE ou OPTIONS). */
    private Screen howToOrigin = Screen.PAUSE;
    private int selected;
    private String feedback = "";
    private double menuTime;

    public MenuController(InputHandler input, GameOptions options, OptionsStore store,
                          Consumer<GameOptions> onOptionsChanged, BooleanSupplier runInProgress,
                          Supplier<RunRecords> records) {
        this.input = input;
        this.options = options;
        this.store = store;
        this.onOptionsChanged = onOptionsChanged;
        this.runInProgress = runInProgress;
        this.records = records;
        // Ao abrir o jogo com uma partida salva, "Continuar" já vem selecionado (Enter continua, não recomeça).
        openMain();
    }

    private Supplier<String> savedRunInfo = () -> "";
    private String savedRunInfoCache = "";

    /** De onde vem a descrição da partida salva mostrada no menu (lida ao abrir o menu, não a cada quadro). */
    public void setSavedRunInfo(Supplier<String> source) {
        savedRunInfo = source == null ? () -> "" : source;
        savedRunInfoCache = savedRunInfo.get();
        if (screen == Screen.MAIN) {
            selected = runInProgress.getAsBoolean() ? CONTINUE : NEW_GAME;
        }
    }

    @Override
    public String getSavedRunInfo() {
        return savedRunInfoCache;
    }

    /** Vai ao menu inicial; com partida em andamento, "Continuar" fica selecionado. */
    public void openMain() {
        screen = Screen.MAIN;
        selected = runInProgress.getAsBoolean() ? CONTINUE : NEW_GAME;
        if (savedRunInfo != null) {
            savedRunInfoCache = savedRunInfo.get();
        }
    }

    /** Abre o menu de pausa (com "Continuar" selecionado). */
    public void openPause() {
        screen = Screen.PAUSE;
        selected = 0;
    }

    /** Processa a entrada do quadro. */
    public Result update(double deltaSeconds) {
        menuTime += deltaSeconds;
        return switch (screen) {
            case MAIN -> updateMain();
            case PAUSE, CONFIRM_NEW_GAME, SELECT_MODE -> updateList();
            case OPTIONS -> updateOptions();
            case KEYS -> updateKeys();
            case HOW_TO_PLAY -> {
                if (closePressed()) {
                    screen = howToOrigin;
                    selected = howToOrigin == Screen.OPTIONS ? OPTION_HOW_TO : 2;
                }
                yield Result.NONE;
            }
            case STATISTICS, CREDITS -> {
                if (closePressed()) {
                    int back = screen == Screen.STATISTICS ? STATISTICS : CREDITS;
                    screen = Screen.MAIN;
                    selected = back;
                }
                yield Result.NONE;
            }
        };
    }

    // ---------- menu inicial ----------

    private Result updateMain() {
        hover(MAIN_ITEMS.size(), TitleLayout::row);
        if (input.wasPressed(GameAction.MOVE_UP)) {
            step(-1);
        } else if (input.wasPressed(GameAction.MOVE_DOWN)) {
            step(+1);
        }
        Point click = input.getClick();
        if (click != null) {
            for (int i = 0; i < MAIN_ITEMS.size(); i++) {
                if (TitleLayout.row(i).contains(click)) {
                    selected = i;
                    return activateMain();
                }
            }
        }
        return confirmPressed() ? activateMain() : Result.NONE;
    }

    /** Anda na lista do menu inicial pulando "Continuar" quando não há partida. */
    private void step(int direction) {
        do {
            selected = Math.floorMod(selected + direction, MAIN_ITEMS.size());
        } while (selected == CONTINUE && !isContinueAvailable());
    }

    private Result activateMain() {
        feedback = "";
        switch (selected) {
            case NEW_GAME -> {
                screen = runInProgress.getAsBoolean() ? Screen.CONFIRM_NEW_GAME : Screen.SELECT_MODE;
                selected = 0;
            }
            case CONTINUE -> {
                if (isContinueAvailable()) {
                    return Result.CONTINUE;
                }
                feedback = NO_RUN;
            }
            case OPTIONS -> openOptions(Screen.MAIN);
            case STATISTICS -> screen = Screen.STATISTICS;
            case CREDITS -> screen = Screen.CREDITS;
            default -> {
                return Result.QUIT;
            }
        }
        return Result.NONE;
    }

    // ---------- pausa e confirmação ----------

    private Result updateList() {
        List<String> items = getItems();
        hover(items.size(), i -> MenuLayout.listItem(screen, i));
        if (input.wasPressed(GameAction.MOVE_UP)) {
            selected = Math.floorMod(selected - 1, items.size());
        } else if (input.wasPressed(GameAction.MOVE_DOWN)) {
            selected = Math.floorMod(selected + 1, items.size());
        }
        Point click = input.getClick();
        if (click != null) {
            for (int i = 0; i < items.size(); i++) {
                if (MenuLayout.listItem(screen, i).contains(click)) {
                    selected = i;
                    return activateList();
                }
            }
        }
        if (input.wasPressed(GameAction.PAUSE)) {
            if (screen == Screen.PAUSE) {
                return Result.RESUME;
            }
            openMain();
            selected = NEW_GAME;
            return Result.NONE;
        }
        return confirmPressed() ? activateList() : Result.NONE;
    }

    private Result activateList() {
        if (screen == Screen.SELECT_MODE) {
            if (selected <= 1) {
                chosenMode = selected == 0 ? ExpeditionMode.EXPEDITION : ExpeditionMode.CLASSIC;
                return Result.NEW_GAME;
            }
            screen = Screen.MAIN;
            selected = NEW_GAME;
            return Result.NONE;
        }
        if (screen == Screen.CONFIRM_NEW_GAME) {
            if (selected == 1) {
                screen = Screen.SELECT_MODE;
                selected = 0;
                return Result.NONE;
            }
            screen = Screen.MAIN;
            selected = NEW_GAME;
            return Result.NONE;
        }
        switch (selected) {
            case 0 -> {
                return Result.RESUME;
            }
            case 1 -> openOptions(Screen.PAUSE);
            case 2 -> openHowTo(Screen.PAUSE);
            default -> {
                return Result.TO_MENU;
            }
        }
        return Result.NONE;
    }

    // ---------- opções ----------

    private void openOptions(Screen origin) {
        optionsOrigin = origin;
        screen = Screen.OPTIONS;
        selected = 0;
    }

    private void openHowTo(Screen origin) {
        howToOrigin = origin;
        screen = Screen.HOW_TO_PLAY;
        selected = 0;
    }

    private Result updateOptions() {
        hover(OPTION_ITEMS.size(), MenuLayout::optionRow);
        if (input.wasPressed(GameAction.MOVE_UP)) {
            selected = Math.floorMod(selected - 1, OPTION_ITEMS.size());
        } else if (input.wasPressed(GameAction.MOVE_DOWN)) {
            selected = Math.floorMod(selected + 1, OPTION_ITEMS.size());
        } else if (input.wasPressed(GameAction.MOVE_LEFT)) {
            adjust(selected, -1);
        } else if (input.wasPressed(GameAction.MOVE_RIGHT)) {
            adjust(selected, +1);
        }
        Point click = input.getClick();
        if (click != null) {
            for (int i = 0; i < OPTION_ITEMS.size(); i++) {
                boolean adjustable = isAdjustable(i);
                if (adjustable && MenuLayout.decrease(i).contains(click)) {
                    selected = i;
                    adjust(i, -1);
                    return Result.NONE;
                }
                if (adjustable && MenuLayout.increase(i).contains(click)) {
                    selected = i;
                    adjust(i, +1);
                    return Result.NONE;
                }
                if (MenuLayout.optionRow(i).contains(click)) {
                    selected = i;
                    activateOption();
                    return Result.NONE;
                }
            }
        }
        if (input.wasPressed(GameAction.PAUSE)) {
            leaveOptions();
        } else if (confirmPressed()) {
            activateOption();
        }
        return Result.NONE;
    }

    /** Linhas com ◄ ► (as outras só abrem ou voltam). */
    static boolean isAdjustable(int option) {
        return option != OPTION_KEYS && option != OPTION_HOW_TO && option != OPTION_BACK;
    }

    private void activateOption() {
        switch (selected) {
            case OPTION_TUTORIAL, OPTION_SHAKE, OPTION_FULLSCREEN, OPTION_FLASHES -> adjust(selected, +1);
            case OPTION_PARTICLES -> adjust(selected, options.getParticles() >= GameOptions.PARTICLE_LEVELS.length - 1
                    ? -(GameOptions.PARTICLE_LEVELS.length - 1) : +1);
            case OPTION_WINDOW -> adjust(selected, options.getWindowSize() >= GameOptions.WINDOW_SIZES.length - 1
                    ? -(GameOptions.WINDOW_SIZES.length - 1) : +1);
            case OPTION_KEYS -> {
                screen = Screen.KEYS;
                selected = 0;
            }
            case OPTION_UI_SCALE -> adjust(selected, options.getUiScale() >= GameOptions.UI_SCALES[
                    GameOptions.UI_SCALES.length - 1] ? -3 : +1);
            case OPTION_HOW_TO -> openHowTo(Screen.OPTIONS);
            case OPTION_BACK -> leaveOptions();
            default -> {
                // Volumes: ajustados com ◄ ►.
            }
        }
    }

    /** Altera uma opção e aplica na hora (o som e as dicas mudam já). */
    void adjust(int option, int direction) {
        switch (option) {
            case OPTION_MUSIC -> options.setMusicVolume(options.getMusicVolume() + direction * GameOptions.VOLUME_STEP);
            case OPTION_EFFECTS ->
                    options.setEffectsVolume(options.getEffectsVolume() + direction * GameOptions.VOLUME_STEP);
            case OPTION_TUTORIAL -> options.setTutorialEnabled(!options.isTutorialEnabled());
            case OPTION_UI_SCALE -> options.stepUiScale(direction);
            case OPTION_SHAKE -> options.setReduceShake(!options.isReduceShake());
            case OPTION_FULLSCREEN -> options.setFullscreen(!options.isFullscreen());
            case OPTION_FLASHES -> options.setReduceFlashes(!options.isReduceFlashes());
            case OPTION_MASTER -> options.setMasterVolume(options.getMasterVolume()
                    + direction * GameOptions.VOLUME_STEP);
            case OPTION_BRIGHTNESS -> options.setBrightness(options.getBrightness()
                    + direction * GameOptions.VOLUME_STEP);
            case OPTION_PARTICLES -> options.setParticles(options.getParticles() + direction);
            case OPTION_WINDOW -> options.setWindowSize(options.getWindowSize() + direction);
            case OPTION_DEADZONE -> options.setDeadzone(options.getDeadzone() + direction);
            default -> {
                return;
            }
        }
        onOptionsChanged.accept(options);
    }

    /**
     * F11: alterna a tela cheia de qualquer tela e grava na hora.
     *
     * @return falso se não foi possível gravar (a escolha vale até fechar o jogo)
     */
    public boolean toggleFullscreen() {
        options.setFullscreen(!options.isFullscreen());
        onOptionsChanged.accept(options);
        return store.getFile() == null || store.save(options);
    }

    /** Tecla H: recolhe ou mostra os elementos secundários do HUD (gravado nas opções). */
    public boolean toggleHudCompact() {
        options.setHudCompact(!options.isHudCompact());
        return store.getFile() == null || store.save(options);
    }

    // ---------- teclas (1.3) ----------

    private GameAction capturingFor;

    private Result updateKeys() {
        if (capturingFor != null) {
            int key = input.takeCapturedKey();
            if (key > 0) {
                java.util.Map<GameAction, Integer> next = dungeonzero.systems.KeyBindings.assign(
                        options.getKeyOverrides(), capturingFor, key);
                feedback = next.equals(options.getKeyOverrides())
                        && dungeonzero.systems.KeyBindings.keyFor(capturingFor, next) != key
                        ? "Essa tecla é reservada (setas, ENTER, ESC, F3/F4/F11, X, N)." : "";
                options.setKeyOverrides(next);
                capturingFor = null;
                onOptionsChanged.accept(options);
            } else if (input.wasPressed(GameAction.PAUSE)) {
                input.cancelCapture();
                capturingFor = null;
            }
            return Result.NONE;
        }
        hover(KEY_ITEMS.size(), MenuLayout::optionRow);
        if (input.wasPressed(GameAction.MOVE_UP)) {
            selected = Math.floorMod(selected - 1, KEY_ITEMS.size());
        } else if (input.wasPressed(GameAction.MOVE_DOWN)) {
            selected = Math.floorMod(selected + 1, KEY_ITEMS.size());
        }
        Point click = input.getClick();
        if (click != null) {
            for (int i = 0; i < KEY_ITEMS.size(); i++) {
                if (MenuLayout.optionRow(i).contains(click)) {
                    selected = i;
                    activateKey();
                    return Result.NONE;
                }
            }
        }
        if (input.wasPressed(GameAction.PAUSE)) {
            screen = Screen.OPTIONS;
            selected = OPTION_KEYS;
        } else if (input.wasPressed(GameAction.CONFIRM)) {
            activateKey(); // só ENTER: o Espaço pode estar sendo trocado
        }
        return Result.NONE;
    }

    private void activateKey() {
        int actions = dungeonzero.systems.KeyBindings.REMAPPABLE.size();
        if (selected < actions) {
            capturingFor = dungeonzero.systems.KeyBindings.REMAPPABLE.get(selected);
            input.beginCapture();
            feedback = "";
        } else if (selected == actions) {
            options.setKeyOverrides(java.util.Map.of());
            onOptionsChanged.accept(options);
            feedback = "Teclas padrão restauradas.";
        } else {
            screen = Screen.OPTIONS;
            selected = OPTION_KEYS;
        }
    }

    @Override
    public boolean isCapturingKey() {
        return capturingFor != null;
    }

    @Override
    public List<String> getKeyNames() {
        List<String> names = new java.util.ArrayList<>();
        for (GameAction a : dungeonzero.systems.KeyBindings.REMAPPABLE) {
            names.add(capturingFor == a ? "pressione uma tecla…" : dungeonzero.systems.KeyBindings.name(
                    dungeonzero.systems.KeyBindings.keyFor(a, options.getKeyOverrides())));
        }
        return names;
    }

    @Override
    public int getMasterVolume() {
        return options.getMasterVolume();
    }

    @Override
    public int getBrightness() {
        return options.getBrightness();
    }

    @Override
    public String getParticlesLabel() {
        return GameOptions.PARTICLE_LEVELS[options.getParticles()];
    }

    @Override
    public String getWindowLabel() {
        int[] size = GameOptions.WINDOW_SIZES[options.getWindowSize()];
        return size[0] + "×" + size[1];
    }

    @Override
    public String getDeadzoneLabel() {
        return Math.round(options.deadzoneValue() * 100) + "%";
    }

    private Supplier<String> gamepadStatus = () -> "";

    public void setGamepadStatus(Supplier<String> status) {
        gamepadStatus = status == null ? () -> "" : status;
    }

    @Override
    public String getGamepadStatus() {
        return gamepadStatus.get();
    }

    private void leaveOptions() {
        boolean persistent = store.getFile() != null;
        feedback = persistent && !store.save(options) ? SAVE_FAILED : "";
        screen = optionsOrigin;
        selected = optionsOrigin == Screen.MAIN ? OPTIONS : 1;
    }

    /** Mostra um aviso curto no menu (ex.: partida salva que não pôde ser carregada). */
    public void showFeedback(String text) {
        feedback = text == null ? "" : text;
    }

    // ---------- utilidades ----------

    private boolean confirmPressed() {
        return input.wasPressed(GameAction.CONFIRM) || input.wasPressed(GameAction.ATTACK);
    }

    private boolean closePressed() {
        return input.wasPressed(GameAction.PAUSE) || confirmPressed() || input.getClick() != null;
    }

    private void hover(int count, IntFunction<Rectangle> bounds) {
        if (!input.wasMouseMoved()) {
            return;
        }
        Point mouse = new Point(input.getMouseX(), input.getMouseY());
        for (int i = 0; i < count; i++) {
            if (bounds.apply(i).contains(mouse)) {
                if (screen != Screen.MAIN || i != CONTINUE || isContinueAvailable()) {
                    selected = i;
                }
                return;
            }
        }
    }

    // ---------- MenuView ----------

    @Override
    public Screen getScreen() {
        return screen;
    }

    @Override
    public List<String> getItems() {
        return switch (screen) {
            case MAIN -> MAIN_ITEMS;
            case PAUSE -> PAUSE_ITEMS;
            case OPTIONS -> OPTION_ITEMS;
            case KEYS -> KEY_ITEMS;
            case CONFIRM_NEW_GAME -> CONFIRM_ITEMS;
            case SELECT_MODE -> MODE_ITEMS;
            case HOW_TO_PLAY, STATISTICS, CREDITS -> List.of();
        };
    }

    @Override
    public int getSelected() {
        return selected;
    }

    @Override
    public boolean isContinueAvailable() {
        return runInProgress.getAsBoolean();
    }

    @Override
    public int getMusicVolume() {
        return options.getMusicVolume();
    }

    @Override
    public int getEffectsVolume() {
        return options.getEffectsVolume();
    }

    @Override
    public boolean isTutorialEnabled() {
        return options.isTutorialEnabled();
    }

    @Override
    public RunRecords getRecords() {
        return records.get();
    }

    @Override
    public String getFeedback() {
        return feedback;
    }

    @Override
    public double getMenuTime() {
        return menuTime;
    }

    @Override
    public int getUiScale() {
        return options.getUiScale();
    }

    @Override
    public boolean isReduceFlashes() {
        return options.isReduceFlashes();
    }

    @Override
    public boolean isReduceShake() {
        return options.isReduceShake();
    }

    @Override
    public boolean isFullscreen() {
        return options.isFullscreen();
    }

    /** Modo escolhido na tela de seleção (vale para o próximo "Novo Jogo"). */
    public ExpeditionMode getChosenMode() {
        return chosenMode;
    }

    public void setClassicRecords(Supplier<RunRecords> source) {
        this.classicRecords = source;
    }

    private Supplier<String> legacyLine = () -> "";

    public void setLegacyLine(Supplier<String> source) {
        this.legacyLine = source;
    }

    @Override
    public String getLegacyLine() {
        return legacyLine.get();
    }

    @Override
    public RunRecords getClassicRecords() {
        return classicRecords.get();
    }

    public GameOptions getOptions() {
        return options;
    }
}
