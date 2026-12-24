package dungeonzero.ui;

import dungeonzero.systems.RunRecords;

import java.util.List;

/** O que as telas de menu precisam saber (implementado por core.MenuController). */
public interface MenuView {

    /** Telas do menu. MAIN é o menu inicial; PAUSE é o menu sobre a partida congelada. */
    enum Screen {
        MAIN,
        PAUSE,
        OPTIONS,
        HOW_TO_PLAY,
        STATISTICS,
        CREDITS,
        /** "Novo Jogo" com uma partida em andamento: confirmar o abandono. */
        CONFIRM_NEW_GAME,
        /** Escolha do modo da nova expedição. */
        SELECT_MODE,
        /** Troca de teclas (1.3). */
        KEYS,
        /** Controle (1.4.1): dispositivo ativo, zona morta, sensibilidade e troca de botões. */
        PAD
    }

    Screen getScreen();

    /** Tela do controle (1.4.1): esperando um botão para a ação selecionada. */
    default boolean isCapturingPad() {
        return false;
    }

    /** Botão de cada ação trocável, na ordem da tela do controle (1.4.1). */
    default List<dungeonzero.systems.gamepad.PadState.Button> getPadButtons() {
        return List.of();
    }

    /** Dispositivo em uso, para a tela do controle (1.4.1). */
    default String getDeviceLine() {
        return "";
    }

    default String getPadSensitivityLabel() {
        return "";
    }

    /** Itens da tela atual (vazio em HOW_TO_PLAY, STATISTICS e CREDITS). */
    List<String> getItems();

    int getSelected();

    /** Falso desabilita "Continuar" (não há partida em andamento). */
    boolean isContinueAvailable();

    /** Descrição da partida salva ao lado de "Continuar" (ex.: "Andar 3 · salvo 18/12 03:41"), ou vazio. */
    default String getSavedRunInfo() {
        return "";
    }

    int getMusicVolume();

    int getEffectsVolume();

    boolean isTutorialEnabled();

    /** Escala da interface (%). */
    int getUiScale();

    /** Tremor de tela reduzido. */
    boolean isReduceShake();

    /** Clarões e piscadas rápidas reduzidos (acessibilidade). */
    default boolean isReduceFlashes() {
        return false;
    }

    /** Tela cheia ligada. */
    boolean isFullscreen();

    // ---------- 1.3 ----------

    default int getMasterVolume() {
        return 100;
    }

    default int getBrightness() {
        return 60;
    }

    default String getParticlesLabel() {
        return "Altas";
    }

    default String getWindowLabel() {
        return "960×640";
    }

    default String getDeadzoneLabel() {
        return "20%";
    }

    default int getAmbienceVolume() {
        return 70;
    }

    default String getTextSizeLabel() {
        return "Normal";
    }

    default boolean isSoundCaptions() {
        return false;
    }

    /** Estado do controle (ex.: "Nenhum controle"). */
    default String getGamepadStatus() {
        return "";
    }

    /** Tecla atual de cada ação na tela de teclas (mesma ordem dos itens). */
    default List<String> getKeyNames() {
        return List.of();
    }

    /** Esperando a nova tecla de uma ação. */
    default boolean isCapturingKey() {
        return false;
    }

    RunRecords getRecords();

    /** Estatísticas da Expedição Clássica (separadas). */
    default RunRecords getClassicRecords() {
        return new RunRecords();
    }

    /** Linha do Legado do Zero (conquistas permanentes), ou vazio. */
    default String getLegacyLine() {
        return "";
    }

    /** Aviso curto (ex.: opções não puderam ser gravadas), ou vazio. */
    String getFeedback();

    /** Relógio das animações do menu (segundos). */
    double getMenuTime();
}
