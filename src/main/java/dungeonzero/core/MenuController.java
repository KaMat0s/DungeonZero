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
            "Tamanho da janela", "Teclas…", "Controle… (zona morta)", "Ambiente", "Tamanho do texto",
            "Legendas de sons", "Como jogar", "Voltar");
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
    // 1.4: volume do ambiente, tamanho do texto e legendas dos sons importantes
    static final int OPTION_AMBIENCE = 13;
    static final int OPTION_TEXT_SIZE = 14;
    static final int OPTION_CAPTIONS = 15;
    static final int OPTION_HOW_TO = 16;
    static final int OPTION_BACK = 17;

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

    /** Tela do controle (1.4.1): zona morta, sensibilidade, ações trocáveis, "Restaurar padrão" e "Voltar". */
    static final List<String> PAD_ITEMS;
    static final int PAD_DEADZONE = 0;
    static final int PAD_SENSITIVITY = 1;
    static final int PAD_FIRST_ACTION = 2;

    static {
        java.util.List<String> items = new java.util.ArrayList<>();
        items.add("Zona morta");
        items.add("Sensibilidade do analógico");
        for (GameAction a : dungeonzero.systems.gamepad.PadBindings.REMAPPABLE) {
            items.add(dungeonzero.systems.KeyBindings.label(a));
        }
        items.add("Restaurar padrão");
        items.add("Voltar");
        PAD_ITEMS = List.copyOf(items);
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
            case PAD -> updatePad();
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
            case OPTION_TUTORIAL, OPTION_SHAKE, OPTION_FULLSCREEN, OPTION_FLASHES, OPTION_CAPTIONS ->
                    adjust(selected, +1);
            case OPTION_TEXT_SIZE -> adjust(selected, options.getTextSize() >= GameOptions.TEXT_SIZES.length - 1
                    ? -(GameOptions.TEXT_SIZES.length - 1) : +1);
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
            case OPTION_DEADZONE -> { // 1.4.1: ENTER abre a tela do controle (◄ ► continuam ajustando a zona morta)
                screen = Screen.PAD;
                selected = 0;
                feedback = "";
            }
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
            case OPTION_AMBIENCE -> options.setAmbienceVolume(options.getAmbienceVolume()
                    + direction * GameOptions.VOLUME_STEP);
            case OPTION_TEXT_SIZE -> options.setTextSize(options.getTextSize() + direction);
            case OPTION_CAPTIONS -> options.setSoundCaptions(!options.isSoundCaptions());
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

    // ---------- controle (1.4.1) ----------

    private GameAction capturingPadFor;

    private Result updatePad() {
        if (capturingPadFor != null) {
            if (input.wasPressed(GameAction.PAUSE)) { // ESC (o Start do controle é lido como botão recusado)
                capturingPadFor = null;
                feedback = "";
            }
            return Result.NONE;
        }
        hover(PAD_ITEMS.size(), MenuLayout::optionRow);
        if (input.wasPressed(GameAction.MOVE_UP)) {
            selected = Math.floorMod(selected - 1, PAD_ITEMS.size());
        } else if (input.wasPressed(GameAction.MOVE_DOWN)) {
            selected = Math.floorMod(selected + 1, PAD_ITEMS.size());
        } else if (input.wasPressed(GameAction.MOVE_LEFT)) {
            adjustPad(selected, -1);
        } else if (input.wasPressed(GameAction.MOVE_RIGHT)) {
            adjustPad(selected, +1);
        }
        Point click = input.getClick();
        if (click != null) {
            for (int i = 0; i < PAD_ITEMS.size(); i++) {
                if (i <= PAD_SENSITIVITY && MenuLayout.decrease(i).contains(click)) {
                    selected = i;
                    adjustPad(i, -1);
                    return Result.NONE;
                }
                if (i <= PAD_SENSITIVITY && MenuLayout.increase(i).contains(click)) {
                    selected = i;
                    adjustPad(i, +1);
                    return Result.NONE;
                }
                if (MenuLayout.optionRow(i).contains(click)) {
                    selected = i;
                    activatePad();
                    return Result.NONE;
                }
            }
        }
        if (input.wasPressed(GameAction.PAUSE)) {
            screen = Screen.OPTIONS;
            selected = OPTION_DEADZONE;
        } else if (input.wasPressed(GameAction.CONFIRM)) {
            activatePad();
        }
        return Result.NONE;
    }

    private void adjustPad(int row, int direction) {
        if (row == PAD_DEADZONE) {
            options.setDeadzone(options.getDeadzone() + direction);
        } else if (row == PAD_SENSITIVITY) {
            options.setPadSensitivity(options.getPadSensitivity() + direction);
        } else {
            return;
        }
        onOptionsChanged.accept(options);
    }

    private void activatePad() {
        int actions = dungeonzero.systems.gamepad.PadBindings.REMAPPABLE.size();
        if (selected <= PAD_SENSITIVITY) {
            adjustPad(selected, +1);
        } else if (selected < PAD_FIRST_ACTION + actions) {
            capturingPadFor = dungeonzero.systems.gamepad.PadBindings.REMAPPABLE.get(selected - PAD_FIRST_ACTION);
            feedback = "Aperte o botão para " + dungeonzero.systems.KeyBindings.label(capturingPadFor)
                    + " · ESC cancela";
        } else if (selected == PAD_FIRST_ACTION + actions) {
            options.setPadOverrides(java.util.Map.of());
            onOptionsChanged.accept(options);
            feedback = "Botões padrão restaurados.";
        } else {
            screen = Screen.OPTIONS;
            selected = OPTION_DEADZONE;
        }
    }

    /** Botão apertado no controle enquanto a tela espera um (chamado pelo GameManager). */
    public void onPadButton(dungeonzero.systems.gamepad.PadState.Button button) {
        if (capturingPadFor == null) {
            return;
        }
        if (!dungeonzero.systems.gamepad.PadBindings.ASSIGNABLE.contains(button)) {
            feedback = button == dungeonzero.systems.gamepad.PadState.Button.START
                    ? "Start é fixo (pausa) — troca cancelada." : "O direcional é fixo (andar e menus).";
            capturingPadFor = null;
            return;
        }
        options.setPadOverrides(dungeonzero.systems.gamepad.PadBindings.toNames(
                dungeonzero.systems.gamepad.PadBindings.assign(
                        dungeonzero.systems.gamepad.PadBindings.fromNames(options.getPadOverrides()), capturingPadFor,
                        button)));
        feedback = dungeonzero.systems.KeyBindings.label(capturingPadFor) + ": "
                + dungeonzero.systems.gamepad.PadBindings.label(button);
        capturingPadFor = null;
        onOptionsChanged.accept(options);
    }

    public void cancelPadCapture() {
        capturingPadFor = null;
    }

    @Override
    public boolean isCapturingPad() {
        return capturingPadFor != null;
    }

    @Override
    public List<dungeonzero.systems.gamepad.PadState.Button> getPadButtons() {
        List<dungeonzero.systems.gamepad.PadState.Button> out = new java.util.ArrayList<>();
        for (GameAction a : dungeonzero.systems.gamepad.PadBindings.REMAPPABLE) {
            out.add(dungeonzero.systems.gamepad.PadBindings.buttonFor(a,
                    dungeonzero.systems.gamepad.PadBindings.fromNames(options.getPadOverrides())));
        }
        return out;
    }

    private Supplier<String> deviceLine = () -> "";

    public void setDeviceLine(Supplier<String> source) {
        deviceLine = source == null ? () -> "" : source;
    }

    @Override
    public String getDeviceLine() {
        return deviceLine.get();
    }

    @Override
    public String getPadSensitivityLabel() {
        return GameOptions.PAD_SENSITIVITY_NAMES[options.getPadSensitivity()];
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

    @Override
    public int getAmbienceVolume() {
        return options.getAmbienceVolume();
    }

    @Override
    public String getTextSizeLabel() {
        return GameOptions.TEXT_SIZE_NAMES[options.getTextSize()];
    }

    @Override
    public boolean isSoundCaptions() {
        return options.isSoundCaptions();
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
            case PAD -> PAD_ITEMS;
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
