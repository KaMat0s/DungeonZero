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
        KEYS
    }

    Screen getScreen();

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
