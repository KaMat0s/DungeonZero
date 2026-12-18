package dungeonzero.systems;

import dungeonzero.dungeon.BossSchedule;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.PlayerProgress;
import dungeonzero.utils.Balance;

/**
 * Regras de experiência (balance.properties, {@code xp.*}): quanto cada fonte vale e a curva de níveis.
 * Fontes: inimigos (elites valem mais), salas de combate concluídas, chefes e o desafio opcional "sala sem dano".
 * O valor cresce com o andar, mas o custo de cada nível cresce mais rápido (expoente da curva), então a evolução
 * por níveis complementa os equipamentos sem substituí-los.
 */
public final class ExperienceSystem {

    private final Balance balance;
    private final double curveBase;
    private final double curveExponent;
    private final int maxLevel;
    private final double floorGrowth;

    public ExperienceSystem() {
        this(Balance.get());
    }

    ExperienceSystem(Balance balance) {
        this.balance = balance;
        String[] curve = balance.fields("xp.curve", 3);
        this.curveBase = Double.parseDouble(curve[0]);
        this.curveExponent = Double.parseDouble(curve[1]);
        this.maxLevel = Integer.parseInt(curve[2]);
        this.floorGrowth = balance.number("xp.floorGrowth");
    }

    public int getMaxLevel() {
        return maxLevel;
    }

    /** XP para passar do nível {@code level} ao seguinte. */
    public int xpToNext(int level) {
        return (int) Math.round(curveBase * Math.pow(level, curveExponent));
    }

    /** Soma a XP; retorna quantos níveis foram ganhos. */
    public int grant(PlayerProgress progress, int amount) {
        return progress.gain(amount, this::xpToNext, maxLevel);
    }

    public int forEnemy(Enemy enemy, int floor, boolean elite) {
        String key = "xp.enemy." + enemy.getClass().getSimpleName();
        double base = balance.numberOr(key, balance.number("xp.enemy.default"));
        double value = base * floorFactor(floor) * (elite ? balance.number("xp.eliteMultiplier") : 1.0);
        return (int) Math.round(value);
    }

    public int forRoomClear(int floor) {
        return linear("xp.roomClear", floor);
    }

    public int forNoDamageChallenge(int floor) {
        return linear("xp.challenge.noDamage", floor);
    }

    public int forBoss(BossSchedule.Rank rank, int floor) {
        String key = rank == BossSchedule.Rank.MAIN ? "xp.boss.main" : "xp.boss.miniboss";
        return (int) Math.round(balance.number(key) * floorFactor(floor));
    }

    private double floorFactor(int floor) {
        return 1 + floorGrowth * (Math.max(1, floor) - 1);
    }

    private int linear(String key, int floor) {
        String[] v = balance.fields(key, 2);
        return (int) Math.round(Double.parseDouble(v[0]) + Double.parseDouble(v[1]) * floor);
    }
}
