package dungeonzero.systems;

/**
 * Ações lógicas do jogo, desacopladas das teclas físicas.
 * Novas ações são adicionadas junto com a funcionalidade que as utiliza.
 */
public enum GameAction {
    MOVE_UP,
    MOVE_DOWN,
    MOVE_LEFT,
    MOVE_RIGHT,
    ATTACK,
    DODGE,
    BLOCK,
    INTERACT,
    CONFIRM,
    PAUSE,
    TOGGLE_DEBUG,
    /** F4: visualizações da IA (campo de visão, rotas, última posição conhecida) com o diagnóstico aberto. */
    TOGGLE_AI_OVERLAY,
    /** F11: alterna tela cheia e janela. */
    TOGGLE_FULLSCREEN,
    /** I: abrir ou fechar o inventário. */
    INVENTORY,
    /** R: beber a poção mais adequada (uso rápido). */
    USE_POTION,
    /** X: descartar o item selecionado no inventário. */
    DISCARD,
    /** H: HUD compacta (recolhe minimapa e efeitos temporários). */
    TOGGLE_HUD,
    /** N: nova expedição (tela de derrota). */
    NEW_RUN,
    /** F: habilidade da arma equipada (1.3). */
    WEAPON_SKILL
}
