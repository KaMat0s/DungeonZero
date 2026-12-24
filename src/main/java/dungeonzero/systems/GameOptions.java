package dungeonzero.systems;

/**
 * Opções do jogador: volume da música, volume dos efeitos, dicas do tutorial, escala da interface, redução do
 * tremor de tela e tela cheia.
 * Volumes vão de 0 a 100 em passos de {@link #VOLUME_STEP}.
 */
public final class GameOptions {

    public static final int VOLUME_STEP = 10;
    public static final int MAX_VOLUME = 100;
    public static final int DEFAULT_MUSIC = 70;
    public static final int DEFAULT_EFFECTS = 80;

    private int musicVolume = DEFAULT_MUSIC;
    private int effectsVolume = DEFAULT_EFFECTS;
    private boolean tutorialEnabled = true;
    /** Escalas da interface disponíveis (%). */
    public static final int[] UI_SCALES = {90, 100, 115, 130};
    private int uiScale = 100;
    private boolean reduceShake;
    private boolean reduceFlashes;
    /** HUD compacta: minimapa e efeitos temporários recolhidos (tecla H). */
    private boolean hudCompact;
    /** Tela cheia sem bordas (padrão); desligada = janela de 960×640. */
    private boolean fullscreen = true;

    // ---------- 1.3 ----------
    public static final int DEFAULT_MASTER = 100;
    /** Brilho de 0 a 100 (passo 10); 60 = mais claro que a 1.2 (que equivale a ~25). */
    public static final int DEFAULT_BRIGHTNESS = 60;
    /** Partículas: 0 baixo, 1 médio, 2 alto (padrão: tudo). */
    public static final String[] PARTICLE_LEVELS = {"Baixas", "Médias", "Altas"};
    public static final double[] PARTICLE_DENSITY = {0.35, 0.65, 1.0};
    /** Tamanhos da janela (modo janela). */
    public static final int[][] WINDOW_SIZES = {{960, 640}, {1280, 720}, {1600, 900}, {1920, 1080}};
    /** Zona morta do controle (fração do curso do analógico). */
    public static final double[] DEADZONES = {0.10, 0.15, 0.20, 0.25, 0.30, 0.35};
    public static final int DEFAULT_DEADZONE = 2;
    /**
     * Sensibilidade do analógico (1.4.1): quanto é preciso inclinar para andar (fração do curso depois da zona
     * morta). Baixa pede mais curso; alta anda com um toque leve.
     */
    public static final double[] PAD_SENSITIVITY_AXIS = {0.60, 0.45, 0.30};
    public static final String[] PAD_SENSITIVITY_NAMES = {"Baixa", "Média", "Alta"};
    public static final int DEFAULT_PAD_SENSITIVITY = 1;

    // ---------- 1.4: acessibilidade e mixagem ----------
    public static final int DEFAULT_AMBIENCE = 70;
    /** Tamanho do texto da interface (×). */
    public static final double[] TEXT_SIZES = {1.0, 1.15, 1.3};
    public static final String[] TEXT_SIZE_NAMES = {"Normal", "Grande", "Maior"};
    private int ambienceVolume = DEFAULT_AMBIENCE;
    private int textSize;
    private boolean soundCaptions;

    public int getAmbienceVolume() {
        return ambienceVolume;
    }

    public void setAmbienceVolume(int value) {
        ambienceVolume = clamp(value);
    }

    public int effectiveAmbience() {
        return Math.round(ambienceVolume * masterVolume / 100f);
    }

    public int getTextSize() {
        return textSize;
    }

    public void setTextSize(int index) {
        textSize = Math.max(0, Math.min(TEXT_SIZES.length - 1, index));
    }

    /** Legendas dos sons importantes (avisos, fases de chefe, quebra de postura) na tela. */
    public boolean isSoundCaptions() {
        return soundCaptions;
    }

    public void setSoundCaptions(boolean on) {
        soundCaptions = on;
    }

    private int masterVolume = DEFAULT_MASTER;
    private int brightness = DEFAULT_BRIGHTNESS;
    private int particles = 2;
    private int windowSize;
    private int deadzone = DEFAULT_DEADZONE;
    /** Teclas trocadas pelo jogador (ação → código da tecla); o resto usa o padrão. */
    private final java.util.EnumMap<GameAction, Integer> keyOverrides = new java.util.EnumMap<>(GameAction.class);

    public int getMasterVolume() {
        return masterVolume;
    }

    public void setMasterVolume(int value) {
        masterVolume = clamp(value);
    }

    /** Volume efetivo (0–100) depois do volume geral. */
    public int effectiveMusic() {
        return Math.round(musicVolume * masterVolume / 100f);
    }

    public int effectiveEffects() {
        return Math.round(effectsVolume * masterVolume / 100f);
    }

    public int getBrightness() {
        return brightness;
    }

    public void setBrightness(int value) {
        brightness = clamp(value);
    }

    public int getParticles() {
        return particles;
    }

    public void setParticles(int level) {
        particles = Math.max(0, Math.min(PARTICLE_LEVELS.length - 1, level));
    }

    public int getWindowSize() {
        return windowSize;
    }

    public void setWindowSize(int index) {
        windowSize = Math.max(0, Math.min(WINDOW_SIZES.length - 1, index));
    }

    public int getDeadzone() {
        return deadzone;
    }

    public void setDeadzone(int index) {
        deadzone = Math.max(0, Math.min(DEADZONES.length - 1, index));
    }

    public double deadzoneValue() {
        return DEADZONES[deadzone];
    }

    private int padSensitivity = DEFAULT_PAD_SENSITIVITY;
    /** Botões escolhidos (nome do botão por ação; a validação fica no pacote do controle, {@code PadBindings}). */
    private java.util.Map<GameAction, String> padOverrides = new java.util.EnumMap<>(GameAction.class);

    public int getPadSensitivity() {
        return padSensitivity;
    }

    public void setPadSensitivity(int index) {
        padSensitivity = Math.max(0, Math.min(PAD_SENSITIVITY_AXIS.length - 1, index));
    }

    /** Inclinação do analógico (após a zona morta) que passa a contar como direção. */
    public double padAxisThreshold() {
        return PAD_SENSITIVITY_AXIS[padSensitivity];
    }

    public java.util.Map<GameAction, String> getPadOverrides() {
        return java.util.Collections.unmodifiableMap(padOverrides);
    }

    public void setPadOverrides(java.util.Map<GameAction, String> overrides) {
        padOverrides = new java.util.EnumMap<>(GameAction.class);
        if (overrides != null) {
            padOverrides.putAll(overrides);
        }
    }

    public java.util.Map<GameAction, Integer> getKeyOverrides() {
        return java.util.Collections.unmodifiableMap(keyOverrides);
    }

    public void setKeyOverrides(java.util.Map<GameAction, Integer> overrides) {
        keyOverrides.clear();
        keyOverrides.putAll(overrides);
    }

    public int getMusicVolume() {
        return musicVolume;
    }

    public void setMusicVolume(int value) {
        musicVolume = clamp(value);
    }

    public int getEffectsVolume() {
        return effectsVolume;
    }

    public void setEffectsVolume(int value) {
        effectsVolume = clamp(value);
    }

    public boolean isTutorialEnabled() {
        return tutorialEnabled;
    }

    public void setTutorialEnabled(boolean enabled) {
        tutorialEnabled = enabled;
    }

    public int getUiScale() {
        return uiScale;
    }

    /** Aceita só as escalas de {@link #UI_SCALES}; outro valor vira 100%. */
    public void setUiScale(int percent) {
        uiScale = 100;
        for (int s : UI_SCALES) {
            if (s == percent) {
                uiScale = s;
            }
        }
    }

    /** Próxima escala na direção dada (sem dar a volta). */
    public void stepUiScale(int direction) {
        int index = 0;
        for (int i = 0; i < UI_SCALES.length; i++) {
            if (UI_SCALES[i] == uiScale) {
                index = i;
            }
        }
        uiScale = UI_SCALES[Math.max(0, Math.min(UI_SCALES.length - 1, index + direction))];
    }

    public boolean isReduceShake() {
        return reduceShake;
    }

    public boolean isReduceFlashes() {
        return reduceFlashes;
    }

    public void setReduceFlashes(boolean reduce) {
        reduceFlashes = reduce;
    }

    public void setReduceShake(boolean reduce) {
        reduceShake = reduce;
    }

    public boolean isFullscreen() {
        return fullscreen;
    }

    public void setFullscreen(boolean fullscreen) {
        this.fullscreen = fullscreen;
    }

    public boolean isHudCompact() {
        return hudCompact;
    }

    public void setHudCompact(boolean compact) {
        this.hudCompact = compact;
    }

    /** Copia os valores de outra instância. */
    public void copyFrom(GameOptions other) {
        musicVolume = other.musicVolume;
        effectsVolume = other.effectsVolume;
        tutorialEnabled = other.tutorialEnabled;
        uiScale = other.uiScale;
        reduceShake = other.reduceShake;
        reduceFlashes = other.reduceFlashes;
        fullscreen = other.fullscreen;
        hudCompact = other.hudCompact;
        masterVolume = other.masterVolume;
        brightness = other.brightness;
        particles = other.particles;
        windowSize = other.windowSize;
        deadzone = other.deadzone;
        ambienceVolume = other.ambienceVolume;
        textSize = other.textSize;
        soundCaptions = other.soundCaptions;
        setKeyOverrides(other.keyOverrides);
        padSensitivity = other.padSensitivity;
        setPadOverrides(other.padOverrides);
    }

    /** Volume arredondado ao passo e limitado a 0–100. */
    public static int clamp(int value) {
        int stepped = Math.round(value / (float) VOLUME_STEP) * VOLUME_STEP;
        return Math.max(0, Math.min(MAX_VOLUME, stepped));
    }
}
