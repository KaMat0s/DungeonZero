package dungeonzero.ai.core;

/**
 * Estados de execução da máquina de estados dos inimigos. Nem todo inimigo usa todos.
 * Transições (resumo; detalhes em AI_DESIGN.md):
 * IDLE/PATROL → ALERT (viu o jogador) → decisão após o tempo de reação;
 * CHASE → WINDUP (no alcance, com permissão de ataque) → RECOVERY (após o golpe) → decisão;
 * qualquer → STUNNED (atordoado) → decisão; qualquer → DEAD (vida zero).
 */
public enum AIState {
    IDLE, PATROL, ALERT, INVESTIGATE, CHASE, ATTACK, WINDUP, RECOVERY,
    RETREAT, FLANK, DEFEND, REPOSITION, STUNNED, DEAD
}
