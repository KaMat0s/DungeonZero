package dungeonzero.entities.caverns;

import dungeonzero.entities.Enemy;

import java.util.Random;

/**
 * Esporângio do Mantenedor Fúngico (alvo secundário): estrutura parada, sem ataque. Enquanto houver esporângios
 * vivos, o chefe regenera dentro do seu território se ficar alguns segundos sem levar dano. Quebrar um esporângio
 * rompe o elo e atordoa o chefe por um instante.
 */
public class SporePod extends Enemy {

    public static final int BASE_HP = 70;

    public SporePod(double x, double y) {
        super(x, y, 16, 12, BASE_HP, 1, 0, 0, 999, 0.3, 0);
    }

    @Override
    public boolean isStructure() {
        return true;
    }

    @Override
    public boolean isKnockbackImmune() {
        return true;
    }

    @Override
    public double getMaxSlow() {
        return 0;
    }

    @Override
    public String getName() {
        return "Esporângio";
    }

    @Override
    public String getSpriteKey() {
        return "spore_pod_" + ((int) (getAnimationTime() / 0.45) % 2);
    }

    @Override
    public int rollGold(Random random) {
        return 0;
    }
}
