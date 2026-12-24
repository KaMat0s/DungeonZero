package dungeonzero.combat;

import dungeonzero.entities.Enemy;

/**
 * Recebe os eventos de combate (Ressonância, efeitos visuais, mensagens e estatísticas).
 */
public interface CombatListener {

    /** Golpe comum que causou dano pela primeira vez (uma vez por golpe, mesmo atingindo vários inimigos). */
    void onValidPlayerAttack();

    void onEnemyDamaged(Enemy enemy, int damage);

    /** A postura do inimigo quebrou (atordoado e vulnerável). */
    /** Bloqueio perfeito (1.3): guarda erguida na hora certa; sem dano. */
    default void onPerfectBlock(long attackId, double x, double y) {
    }

    /** Esquiva perfeita feita na metade inicial da janela (chamado antes de {@code onPerfectDodge}). */
    default void onPrecisePerfectDodge() {
    }

    /** Golpe que aproveitou uma janela de contra-ataque (1.3). */
    default void onCounterAttack(Enemy enemy) {
    }

    /** Golpe final de uma sequência que acertou (1.3). */
    default void onComboFinisher() {
    }

    default void onPostureBreak(Enemy enemy) {
    }

    /** O golpe interrompeu a preparação do inimigo. */
    default void onEnemyInterrupted(Enemy enemy) {
    }

    /** Golpe que bateu numa defesa do inimigo (frente blindada, carapaça...): fator de dano recebido (1.4). */
    default void onStrikeResisted(Enemy enemy, double factor) {
    }

    /** Golpe de adaga pelo flanco ou pelas costas (1.4). */
    default void onFlankStrike(Enemy enemy, int damage) {
    }

    /** Golpe crítico do jogador (chamado depois de onEnemyDamaged). */
    default void onCriticalHit(Enemy enemy, int damage) {
    }

    void onEnemyKilled(Enemy enemy);

    /** Dano sofrido sem bloqueio. */
    void onPlayerDamaged(int damage, double x, double y);

    /** Ataque bloqueado; {@code damage} é o dano residual após a redução. */
    void onAttackBlocked(long attackId, int damage, double x, double y);

    /** Esquiva perfeita (uma por esquiva); {@code special} indica a esquiva que disparou uma habilidade. */
    void onPerfectDodge(boolean special, double x, double y);

    /** Resultado de um ataque inimigo (golpe, investida ou projétil com dono). Um evento por ataque. */
    void onEnemyAttackResolved(Enemy enemy, AttackOutcome outcome);

    /** Golpe do jogador reduzido pela guarda frontal de um inimigo. */
    void onEnemyGuarded(Enemy enemy, int damage);
}
