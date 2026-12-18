package dungeonzero.entities.caverns;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;

import java.util.Random;

/**
 * Cristal de corrupção (fase 2 de Malakar): estrutura parada, sem ataque, que fortalece o chefe enquanto existir.
 * Destruir todos expõe o núcleo de Malakar.
 */
public class CorruptionCrystal extends Enemy {

    public static final int BASE_HP = 120;

    public CorruptionCrystal(double x, double y) {
        super(x, y, 18, 14, BASE_HP, 1, 0, 0, 999, 0.3, 0);
    }

    /** Fica onde nasceu e não age (a inteligência ignora estruturas). */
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
        return "Cristal de Corrupção";
    }

    @Override
    public String getSpriteKey() {
        return "boss_spike_1";
    }

    @Override
    public int rollGold(Random random) {
        return 0;
    }

    /** Dificuldade não se aplica: a vida é fixa (o andar 20 é sempre o mesmo encontro). */
    public static Difficulty difficulty() {
        return Difficulty.NORMAL;
    }
}
