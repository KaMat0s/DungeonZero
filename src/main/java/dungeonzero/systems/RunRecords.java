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
    /** Vitórias sem nenhuma derrota × vitórias depois de retomar checkpoints (não se confundem). */
    private int cleanVictories;
    private int checkpointVictories;
    private int checkpointResumes;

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

    /**
     * Derrota na Expedição (com checkpoint por andar): a expedição continua, então não conta como partida encerrada.
     * Soma a derrota e o que aconteceu na tentativa perdida (inimigos, ouro e tempo desde o começo do andar).
     */
    public void recordExpeditionDeath(int floor, int attemptEnemies, int attemptGold, double attemptSeconds) {
        deaths++;
        deepestFloor = Math.max(deepestFloor, floor);
        enemiesDefeated += Math.max(0, attemptEnemies);
        goldCollected += Math.max(0, attemptGold);
        playSeconds += Math.max(0, attemptSeconds);
    }

    /** Classifica a vitória: sem derrotas na expedição ou depois de retomar checkpoint. */
    public void recordVictoryKind(boolean withoutDeaths) {
        if (withoutDeaths) {
            cleanVictories++;
        } else {
            checkpointVictories++;
        }
    }

    public void recordCheckpointResume() {
        checkpointResumes++;
    }

    public int getCleanVictories() {
        return cleanVictories;
    }

    public int getCheckpointVictories() {
        return checkpointVictories;
    }

    public int getCheckpointResumes() {
        return checkpointResumes;
    }

    void restoreCheckpointStats(int clean, int afterCheckpoint, int resumes) {
        cleanVictories = Math.max(0, clean);
        checkpointVictories = Math.max(0, afterCheckpoint);
        checkpointResumes = Math.max(0, resumes);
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
        this.deepestFloor = Math.max(0, Math.min(dungeonzero.utils.GameConfig.FINAL_FLOOR, deepestFloor));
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
