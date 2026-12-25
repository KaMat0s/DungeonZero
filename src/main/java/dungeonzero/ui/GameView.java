package dungeonzero.ui;

import dungeonzero.ai.AISystem;
import dungeonzero.combat.CombatActionTracker;
import dungeonzero.combat.CombatStatistics;
import dungeonzero.combat.ResonanceConfig;
import dungeonzero.combat.ResonanceState;
import dungeonzero.dungeon.Floor;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.Player;
import dungeonzero.systems.AreaEffectSystem;
import dungeonzero.systems.EffectSystem;
import dungeonzero.systems.MessageSystem;
import dungeonzero.systems.ParticleSystem;
import dungeonzero.systems.TutorialSystem;

import java.awt.geom.Rectangle2D;

/**
 * Visão somente leitura do estado da partida usada pelos renderizadores.
 * Mantém o pacote ui independente do pacote core (sem dependência circular).
 */
public interface GameView {

    Player getPlayer();

    Room getCurrentRoom();

    Floor getFloor();

    int getFloorNumber();

    double getPlayTimeSeconds();

    /**
     * Segundos desde a queda do herói (1.4.3). O relógio da partida para na derrota; a animação da queda usa este,
     * que continua andando até a tela de derrota aparecer. 0 com o herói vivo.
     */
    default double getDeathSeconds() {
        return 0;
    }

    int getEnemiesDefeated();

    boolean isExitUnlocked();

    EffectSystem getEffects();

    MessageSystem getMessages();

    ParticleSystem getParticles();

    AreaEffectSystem getAreaEffects();

    TutorialSystem getTutorial();

    ResonanceState getResonanceState();

    CombatActionTracker getActionTracker();

    ResonanceConfig getResonanceConfig();

    CombatStatistics getStatistics();

    /** Área do golpe em andamento (depuração), ou null. */
    Rectangle2D.Double getActiveAttackHitbox();

    /** Opacidade do escurecimento de transição entre salas (0 a 1). */
    double getTransitionAlpha();

    String getStateName();

    long getSeed();

    /** IA adaptativa (indicadores, diagnóstico F3 e relatório de aprendizado). */
    AISystem getAI();

    /** Espaço selecionado na tela de inventário (0–11 grade; 12–14 arma, armadura, acessório). */
    int getInventorySelection();

    /** Resultado da última ação no inventário (texto vazio se nenhuma). */
    String getInventoryFeedback();

    /** Dica de interação próxima do jogador, ou null. */
    String getInteractionHint();

    /** Sessão de loja (aberta ou não). */
    MerchantSessionView getShopSession();

    /** Relógio das animações ambientais (s). */
    double getAnimationTime();

    /** Santuários visitados na partida. */
    int getSanctuaryVisits();

    /** Modificações e encantamento da Tecelagem de Ressonâncias. */
    dungeonzero.combat.ResonanceLoadout getResonanceLoadout();

    /** Fim de partida: relatório de comércio visível no lugar do relatório da IA. */
    boolean isCommerceReportVisible();

    /** Estatísticas comerciais da partida. */
    dungeonzero.shop.TradeStatistics getTradeStatistics();

    /** Menus (inicial, pausa, opções, como jogar). */
    MenuView getMenu();

    /** XP necessária para o próximo nível do jogador (0 no nível máximo). */
    int getXpToNext();

    /** Segundos restantes do aviso "Jogo salvo" (0 = sem aviso). */
    /** O último dispositivo usado foi o controle (dicas com os botões do controle; 1.4). */
    default boolean isPadActive() {
        return false;
    }

    /** Legendas dos sons importantes (1.4; vazio com a opção desligada). */
    default java.util.List<dungeonzero.systems.SoundCaptions.Caption> getSoundCaptions() {
        return java.util.List.of();
    }

    /** Uma gravação falhou e está sendo tentada de novo (1.4: aviso permanente até gravar). */
    default boolean isSavePending() {
        return false;
    }

    default double getSaveIndicator() {
        return 0;
    }

    /** Checkpoint para retomar depois da derrota: "andar N" e o que é restaurado; null sem checkpoint. */
    default String[] getCheckpointLines() {
        return null;
    }

    /** Nome do modo da expedição. */
    /** Este andar tem checkpoint para retentar (Expedição; 1.3): marcador discreto no painel do andar. */
    default boolean hasFloorCheckpoint() {
        return false;
    }

    default String getExpeditionModeName() {
        return "Expedição";
    }

    /** Derrotas desta expedição (retomadas). */
    default int getExpeditionDeaths() {
        return 0;
    }

    /** Cadência de Combate (0–1); o HUD só mostra quando há algo (1.3). */
    default double getCadenceFraction() {
        return 0;
    }

    /** Virotes da besta em voo (1.3). */
    default java.util.List<dungeonzero.combat.WeaponAbilitySystem.Bolt> getPlayerBolts() {
        return java.util.List.of();
    }

    /** Golpes de habilidade de arma recentes, para desenhar (1.3). */
    default java.util.List<dungeonzero.combat.WeaponAbilitySystem.StrikeFx> getWeaponStrikeFx() {
        return java.util.List.of();
    }

    /** Opções da tela de derrota, na ordem (a primeira é a principal). */
    default java.util.List<String> getGameOverOptionLabels() {
        return java.util.List.of("Nova campanha");
    }

    /** Opção destacada na tela de derrota. */
    default int getGameOverSelection() {
        return 0;
    }

    /** A tela de derrota está pedindo confirmação para começar outra campanha. */
    default boolean isConfirmingNewCampaign() {
        return false;
    }

    /** Tentativa atual no andar (depois de uma derrota, a próxima). */
    default int getFloorAttempt() {
        return 1;
    }

    /** Inimigo ou perigo que causou a derrota, ou null se não identificado. */
    default String getLastDeathCause() {
        return null;
    }

    /** Tela de derrota mostrando as estatísticas detalhadas (em vez do resumo com o checkpoint). */
    default boolean isGameOverDetail() {
        return false;
    }

    /** Efeito de evento de decisão em andamento (prova, risco ou próxima sala), ou null. */
    default String getEventStatus() {
        return null;
    }

    /** Estado do circuito da sala (só em salas com circuito e quando algo está ativo), ou null. */
    default String getCircuitStatus() {
        return null;
    }
}
