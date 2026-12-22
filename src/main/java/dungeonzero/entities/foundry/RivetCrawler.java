package dungeonzero.entities.foundry;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.caverns.CrystalCrawler;

import java.util.Random;

/**
 * Rastejante de Rebites — perseguidor rápido rente ao chão. Investidas curtas anunciadas, troca de ângulo e recuo
 * depois de cada investida (comportamento do Crystal Crawler). Chega em trios; a reserva de ataques limita quantos
 * golpeiam ao mesmo tempo, e os papéis de flanco espalham o grupo.
 */
public class RivetCrawler extends CrystalCrawler {

    public static final int BASE_HP = 30;
    public static final int BASE_ATTACK = 9;
    public static final int GROUP_SIZE = 3;

    public RivetCrawler(double x, double y, Difficulty difficulty) {
        super(x, y, difficulty, 22, 12, BASE_HP, BASE_ATTACK, 135);
        useAnimation("fdy_riveter");
    }

    @Override
    public boolean isMetallic() {
        return true;
    }

    @Override
    public String getName() {
        return "Rastejante de Rebites";
    }

    @Override
    public String getSpriteKey() {
        return FoundrySprites.key("riveter");
    }

    @Override
    public int rollGold(Random random) {
        return 5 + random.nextInt(4);
    }
}
