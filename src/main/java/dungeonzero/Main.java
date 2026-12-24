package dungeonzero;

import dungeonzero.core.Game;

/**
 * Ponto de entrada da aplicação.
 * <p>
 * Argumento opcional {@code --smoke-test[=segundos]}: abre o jogo, verifica o funcionamento e fecha sozinho
 * (código de saída 0 = ok, 1 = falha). Usado pelos scripts e pelo workflow de distribuição.
 */
public final class Main {

    static final String SMOKE_FLAG = "--smoke-test";
    static final double DEFAULT_SMOKE_SECONDS = 4.0;

    private Main() {
    }

    public static void main(String[] args) {
        // 1.4: relatório de erros na pasta do salvamento (%APPDATA%\\DungeonZero no Windows)
        dungeonzero.core.ErrorReport.install(dungeonzero.systems.OptionsStore.forCurrentUser().getFile().getParent());
        double smokeSeconds = parseSmokeSeconds(args);
        Game game = new Game();
        for (String arg : args) {
            if (arg.startsWith("--save-check=")) {
                game.startSaveCheck(arg.substring("--save-check=".length()));
                return;
            }
        }
        if (smokeSeconds > 0) {
            game.startSmokeTest(smokeSeconds);
        } else {
            game.start();
        }
    }

    /** Duração do teste de fumaça pedida nos argumentos, ou 0 se não foi pedido. */
    static double parseSmokeSeconds(String[] args) {
        for (String arg : args) {
            if (arg.equals(SMOKE_FLAG)) {
                return DEFAULT_SMOKE_SECONDS;
            }
            if (arg.startsWith(SMOKE_FLAG + "=")) {
                try {
                    double value = Double.parseDouble(arg.substring(SMOKE_FLAG.length() + 1));
                    return value > 0 ? value : DEFAULT_SMOKE_SECONDS;
                } catch (NumberFormatException e) {
                    return DEFAULT_SMOKE_SECONDS;
                }
            }
        }
        return 0;
    }
}
