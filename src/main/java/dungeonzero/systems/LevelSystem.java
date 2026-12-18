package dungeonzero.systems;

import dungeonzero.dungeon.Floor;
import dungeonzero.entities.Difficulty;
import dungeonzero.utils.Balance;
import dungeonzero.utils.GameConfig;

/**
 * Regras de progressão entre andares: dificuldade (via {@link DifficultyScaler}) e condição de descida.
 */
public class LevelSystem {

    private final DifficultyScaler scaler = new DifficultyScaler();

    /** Parâmetros dos inimigos comuns do andar (andares liberados nesta versão). */
    public Difficulty difficultyFor(int floorNumber) {
        if (floorNumber < 1 || floorNumber > Balance.get().getMaxFloors()) {
            throw new IllegalArgumentException("Andar inválido: " + floorNumber);
        }
        return scaler.difficultyFor(floorNumber);
    }

    public DifficultyScaler getScaler() {
        return scaler;
    }

    /** A saída só abre quando todas as salas de combate do andar foram limpas. */
    public boolean canDescend(Floor floor) {
        return floor.hasExit() && floor.isCleared() && floor.getNumber() < GameConfig.FINAL_FLOOR;
    }
}
