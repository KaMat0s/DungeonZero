package dungeonzero.dungeon;

import java.util.Random;

/**
 * Estado da masmorra de uma partida: seed, gerador aleatório e andar atual.
 * A mesma seed sempre produz a mesma sequência de andares.
 */
public class Dungeon {

    private final long seed;
    private final Random random;
    private Floor currentFloor;

    public Dungeon(long seed) {
        this(seed, new Random(seed));
    }

    /** Masmorra com o sorteador num estado gravado (continuar a partida do ponto de salvamento). */
    public Dungeon(long seed, Random random) {
        this.seed = seed;
        this.random = random;
    }

    public long getSeed() {
        return seed;
    }

    public Random getRandom() {
        return random;
    }

    public Floor getCurrentFloor() {
        return currentFloor;
    }

    public void setCurrentFloor(Floor floor) {
        this.currentFloor = floor;
    }

    public int getFloorNumber() {
        return currentFloor == null ? 0 : currentFloor.getNumber();
    }
}
