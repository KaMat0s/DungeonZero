package dungeonzero.core;

/**
 * 1.4.3: a tela de derrota só aparece (e só aceita teclas) depois da queda do herói
 * ({@link GameManager#DEATH_REVEAL_SECONDS}). Os testes que escolhem uma opção da tela de derrota esperam a queda
 * terminar, como o jogador faria.
 */
final class DefeatReveal {

    private DefeatReveal() {
    }

    static void await(GameManager game) {
        for (int i = 0; i < 240 && game.getState() == GameState.GAME_OVER && !game.isDefeatScreenVisible(); i++) {
            game.update(1 / 60.0);
        }
    }
}
