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
    }

    /** Volume arredondado ao passo e limitado a 0–100. */
    public static int clamp(int value) {
        int stepped = Math.round(value / (float) VOLUME_STEP) * VOLUME_STEP;
        return Math.max(0, Math.min(MAX_VOLUME, stepped));
    }
}
