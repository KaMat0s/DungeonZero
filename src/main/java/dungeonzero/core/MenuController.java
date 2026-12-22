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
            "Reduzir tremor", "Tela cheia", "Reduzir clarões", "Como jogar", "Voltar");
    static final List<String> CONFIRM_ITEMS = List.of("Não, voltar", "Sim, começar de novo");
    static final List<String> MODE_ITEMS = List.of("Expedição", "Expedição Clássica", "Voltar");

    static final int OPTION_MUSIC = 0;
    static final int OPTION_EFFECTS = 1;
    static final int OPTION_TUTORIAL = 2;
    static final int OPTION_UI_SCALE = 3;
    static final int OPTION_SHAKE = 4;
    static final int OPTION_FULLSCREEN = 5;
    static final int OPTION_FLASHES = 6;
    static final int OPTION_HOW_TO = 7;
    static final int OPTION_BACK = 8;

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
                boolean adjustable = i <= OPTION_FULLSCREEN;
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

    private void activateOption() {
        switch (selected) {
            case OPTION_TUTORIAL, OPTION_SHAKE, OPTION_FULLSCREEN, OPTION_FLASHES -> adjust(selected, +1);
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
