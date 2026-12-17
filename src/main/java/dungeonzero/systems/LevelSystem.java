package dungeonzero.systems;

import dungeonzero.dungeon.Floor;
import dungeonzero.entities.Difficulty;
import dungeonzero.utils.GameConfig;

/**
 * Regras de progressão entre andares: multiplicadores de dificuldade e condição de descida.
 */
public class LevelSystem {

    /** Multiplicadores de HP e dano dos inimigos comuns por andar (tabela 3.5 da especificação). */
    private static final Difficulty[] DIFFICULTY_BY_FLOOR = {
            new Difficulty(1.0, 1.0),
            new Difficulty(1.2, 1.1),
            new Difficulty(1.5, 1.3),
            new Difficulty(1.8, 1.5),
            // Andar 5: a especificação define "chefe especial"; os inimigos comuns repetem o andar 4.
            new Difficulty(1.8, 1.5)
    };

    public Difficulty difficultyFor(int floorNumber) {
        if (floorNumber < 1 || floorNumber > GameConfig.FINAL_FLOOR) {
            throw new IllegalArgumentException("Andar inválido: " + floorNumber);
        }
        return DIFFICULTY_BY_FLOOR[floorNumber - 1];
    }

    /** A saída só abre quando todas as salas de combate do andar foram limpas. */
    public boolean canDescend(Floor floor) {
        return floor.hasExit() && floor.isCleared() && floor.getNumber() < GameConfig.FINAL_FLOOR;
    }
}
