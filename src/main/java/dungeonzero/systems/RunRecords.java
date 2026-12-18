package dungeonzero.systems;

/**
 * Estatísticas acumuladas de todas as partidas (tela "Estatísticas" do menu inicial).
 * Uma partida termina em vitória, derrota ou abandono (novo jogo por cima ou fechar o jogo no meio).
 */
public final class RunRecords {

    /** Como a partida terminou. */
    public enum Outcome {
        VICTORY,
        DEATH,
        ABANDONED
    }

    private int runs;
    private int victories;
    private int deaths;
    private int abandoned;
    private int deepestFloor;
    private long enemiesDefeated;
    private long goldCollected;
    private double playSeconds;
    /** Tempo da vitória mais rápida, ou 0 se nunca venceu. */
    private double fastestVictorySeconds;

    /** Registra uma partida encerrada. */
    public void record(Outcome outcome, int floor, int enemies, int gold, double seconds) {
        runs++;
        switch (outcome) {
            case VICTORY -> {
                victories++;
                if (fastestVictorySeconds <= 0 || seconds < fastestVictorySeconds) {
                    fastestVictorySeconds = seconds;
                }
            }
            case DEATH -> deaths++;
            case ABANDONED -> abandoned++;
        }
        deepestFloor = Math.max(deepestFloor, floor);
        enemiesDefeated += Math.max(0, enemies);
        goldCollected += Math.max(0, gold);
        playSeconds += Math.max(0, seconds);
    }

    public int getRuns() {
        return runs;
    }

    public int getVictories() {
        return victories;
    }

    public int getDeaths() {
        return deaths;
    }

    public int getAbandoned() {
        return abandoned;
    }

    public int getDeepestFloor() {
        return deepestFloor;
    }

    public long getEnemiesDefeated() {
        return enemiesDefeated;
    }

    public long getGoldCollected() {
        return goldCollected;
    }

    public double getPlaySeconds() {
        return playSeconds;
    }

    public double getFastestVictorySeconds() {
        return fastestVictorySeconds;
    }

    /** Restaura valores lidos do arquivo (negativos viram 0; o andar fica entre 0 e 5). */
    void restore(int runs, int victories, int deaths, int abandoned, int deepestFloor, long enemies, long gold,
                 double playSeconds, double fastestVictory) {
        this.runs = Math.max(0, runs);
        this.victories = Math.max(0, victories);
        this.deaths = Math.max(0, deaths);
        this.abandoned = Math.max(0, abandoned);
        this.deepestFloor = Math.max(0, Math.min(5, deepestFloor));
        this.enemiesDefeated = Math.max(0, enemies);
        this.goldCollected = Math.max(0, gold);
        this.playSeconds = Math.max(0, playSeconds);
        this.fastestVictorySeconds = Math.max(0, fastestVictory);
    }

    /** "1h 05min", "12min 30s" ou "45s". */
    public static String formatDuration(double seconds) {
        long s = Math.round(Math.max(0, seconds));
        long h = s / 3600;
        long m = (s % 3600) / 60;
        long r = s % 60;
        if (h > 0) {
            return h + "h " + String.format("%02dmin", m);
        }
        if (m > 0) {
            return m + "min " + String.format("%02ds", r);
        }
        return r + "s";
    }
}
