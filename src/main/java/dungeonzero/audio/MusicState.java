package dungeonzero.audio;

/** Estado musical pedido pelo jogo (a trilha e as camadas seguem o estado, com transições suaves). */
public enum MusicState {
    SILENCE,
    MENU,
    EXPLORATION,
    COMBAT,
    INTENSE,
    SAFE,
    MINIBOSS,
    BOSS,
    BOSS_PHASE,
    VICTORY,
    DEFEAT
}
