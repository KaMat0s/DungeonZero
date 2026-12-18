package dungeonzero.dungeon;

/** Biomas da descida. Cada um cobre um intervalo de andares e tem inimigos, cenário e mecânicas próprios. */
public enum Biome {
    CRYPTS("Criptas do Esquecimento", 1, 5),
    CAVERNS("Cavernas da Corrupção", 6, 20);

    private final String displayName;
    private final int firstFloor;
    private final int lastFloor;

    Biome(String displayName, int firstFloor, int lastFloor) {
        this.displayName = displayName;
        this.firstFloor = firstFloor;
        this.lastFloor = lastFloor;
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

    public boolean contains(int floor) {
        return floor >= firstFloor && floor <= lastFloor;
    }

    /** Bioma do andar. */
    public static Biome of(int floor) {
        for (Biome biome : values()) {
            if (biome.contains(floor)) {
                return biome;
            }
        }
        throw new IllegalArgumentException("Nenhum bioma para o andar " + floor);
    }
}
