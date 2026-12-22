package dungeonzero.dungeon;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;

import java.util.Random;

/** Elenco de um bioma: que inimigo surge num ponto e que decoração e mecanismos a sala recebe. */
public interface BiomeRoster {

    /** Inimigo comum para o andar, com o canto superior esquerdo em (x, y). */
    Enemy create(int floor, Random random, Difficulty difficulty, double x, double y);

    /** Decoração e mecanismos depois dos inimigos (sem efeito por padrão). */
    default void decorate(Room room, int floor, Random random) {
    }

    /** Cenário e mecanismos de qualquer sala do bioma, logo depois de criada (antes das portas e dos inimigos). */
    default void dress(Room room, int floor, Random random) {
    }

    /** Inimigos que chegam em bando com o primeiro (sem efeito por padrão). */
    default void companions(Room room, Enemy first, int floor, Difficulty difficulty, Random random) {
    }
}
