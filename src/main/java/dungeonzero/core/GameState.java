package dungeonzero.core;

/**
 * Estados globais do jogo. Somente PLAYING executa a simulação (movimento, IA e combate).
 */
public enum GameState {
    MENU,
    PLAYING,
    PAUSED,
    INVENTORY,
    /** Loja de um mercador aberta: mundo congelado (só as animações ambientais continuam). */
    SHOP,
    /** Conversa com um mercador (aberta a partir da loja). */
    DIALOGUE,
    /** Subiu de nível: escolha de melhoria com o mundo congelado. */
    LEVEL_UP,
    GAME_OVER,
    VICTORY;

    public boolean simulatesWorld() {
        return this == PLAYING;
    }
}
