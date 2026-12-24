package dungeonzero.dungeon;

/**
 * Biomas da descida (definição de bioma). Cada um cobre um intervalo de andares e diz o que muda nele: texturas,
 * escuridão do ambiente e qual elenco de inimigos e decoração o gerador usa ({@link BiomeRoster}).
 * <p>
 * A partir do andar 21 cada bioma tem dez andares (21–30, 31–40, 41–50…). Um bioma novo entra como mais uma
 * constante com o seu elenco; geração, salvamento, checkpoints, música e HUD leem tudo daqui.
 */
public enum Biome {
    CRYPTS("Criptas do Esquecimento", 1, 5, "", 0),
    CAVERNS("Cavernas da Corrupção", 6, 20, "cave_", 1),
    FOUNDRY("Fundição das Frequências", 21, 30, "foundry_", 2);

    private final String displayName;
    private final int firstFloor;
    private final int lastFloor;
    private final String tilePrefix;
    private final int index;

    Biome(String displayName, int firstFloor, int lastFloor, String tilePrefix, int index) {
        this.displayName = displayName;
        this.firstFloor = firstFloor;
        this.lastFloor = lastFloor;
        this.tilePrefix = tilePrefix;
        this.index = index;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getFirstFloor() {
        return firstFloor;
    }

    public int getLastFloor() {
        return lastFloor;
    }

    /** Prefixo das texturas de piso e parede ("" nas Criptas, "cave_" nas Cavernas, "foundry_" na Fundição). */
    public String getTilePrefix() {
        return tilePrefix;
    }

    /** Ordem do bioma na descida (0 = Criptas). */
    public int getIndex() {
        return index;
    }

    public boolean contains(int floor) {
        return floor >= firstFloor && floor <= lastFloor;
    }

    private static final Biome[] ALL = values();

    /** Primeiro andar do bioma é o primeiro da faixa (entrada da região). */
    public boolean isEntrance(int floor) {
        return floor == firstFloor;
    }

    /** Bioma do andar. */
    public static Biome of(int floor) {
        for (Biome biome : ALL) { // array guardado: values() copia o array a cada chamada (chamado por quadro)
            if (biome.contains(floor)) {
                return biome;
            }
        }
        throw new IllegalArgumentException("Nenhum bioma para o andar " + floor);
    }
}
