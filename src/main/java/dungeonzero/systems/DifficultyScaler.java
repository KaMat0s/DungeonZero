package dungeonzero.systems;

import dungeonzero.dungeon.Biome;
import dungeonzero.entities.Difficulty;
import dungeonzero.utils.Balance;

/**
 * Converte a tabela de andares do balance.properties nos parâmetros usados pela geração e pelos inimigos.
 * A dificuldade cresce em várias frentes (vida, dano, defesa, postura, comportamento, elites e quantidade), nunca
 * só multiplicando vida e dano.
 */
public final class DifficultyScaler {

    private final Balance balance;

    public DifficultyScaler() {
        this(Balance.get());
    }

    DifficultyScaler(Balance balance) {
        this.balance = balance;
    }

    public Difficulty difficultyFor(int floor) {
        Balance.FloorRow row = balance.floor(floor);
        return new Difficulty(row.hp(), row.damage(), row.defenseBonus(), row.posture(), row.tier());
    }

    /** Poder efetivo esperado dos encontros (andar 1 = 1,0); referência para relatórios e testes. */
    public double expectedPower(int floor) {
        return balance.floor(floor).power();
    }

    public double eliteChance(int floor) {
        return balance.floor(floor).eliteChance();
    }

    public Biome biomeOf(int floor) {
        return Biome.of(floor);
    }
}
