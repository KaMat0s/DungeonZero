package dungeonzero.ai.control;

import dungeonzero.ai.behavior.BehaviorPattern;

/**
 * Acontecimentos da IA que podem gerar retorno ao jogador (mensagens ocasionais e efeitos).
 */
public interface AIEvents {

    /** A adaptação mudou a escolha de um inimigo. */
    void onAdaptedDecision(AIController controller);

    /** Um padrão do jogador foi reconhecido por um inimigo. */
    void onPatternRecognized(AIController controller, BehaviorPattern pattern);

    /** Um disparo antecipado (previsão de movimento) foi feito. */
    void onLeadShot(AIController controller);

    /** Golpe do jogador defendido pela guarda de um inimigo. */
    void onGuardSuccess(AIController controller);

    /** O chefe mudou de fase. */
    void onKeeperPhase(AIController controller, int phase);

    /** Mudança visível na mecânica de um chefe (postura, regeneração, núcleo): aviso curto na faixa da IA. */
    default void onBossMechanic(AIController controller, String text) {
    }
}
