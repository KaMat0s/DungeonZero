package dungeonzero.dungeon;

import dungeonzero.entities.DungeonKeeper;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.caverns.DesecratedKnight;
import dungeonzero.entities.caverns.FungalKeeper;
import dungeonzero.entities.caverns.Malakar;

import java.util.Optional;

/**
 * Hierarquia de chefes: minibosses nos andares 5, 15, 25…; chefes principais nas dezenas (10, 20, 30…).
 * Chefes principais são maiores, têm pelo menos três fases, arena própria e recompensa diferenciada.
 */
public final class BossSchedule {

    /** Porte do chefe. */
    public enum Rank {
        MINIBOSS,
        MAIN
    }

    /**
     * Chefes conhecidos. {@code floor} 0 = reservado para um bioma futuro (arte recebida, ainda sem andar).
     * {@code implemented} diz se o chefe já existe no jogo; nada não implementado é apresentado como pronto.
     */
    public enum Boss {
        DUNGEON_KEEPER("Dungeon Keeper", 5, true),
        DESECRATED_KNIGHT("Cavaleiro Profanado", 10, true),
        FUNGAL_KEEPER("Mantenedor Fúngico", 15, true),
        MALAKAR("Malakar, o Coração Corrompido", 20, true),
        VARKOS("Varkos, Mestre das Prensas", 25, true),
        AXIOMA("Axioma, o Motor de Mil Ecos", 30, true),
        CORRUPTION_WEAVER("Tecelão da Corrupção", 0, false),
        RUNE_DEVOURER("Devorador de Runas", 0, false);

        private final String displayName;
        private final int floor;
        private final boolean implemented;

        Boss(String displayName, int floor, boolean implemented) {
            this.displayName = displayName;
            this.floor = floor;
            this.implemented = implemented;
        }

        public String getDisplayName() {
            return displayName;
        }

        public int getFloor() {
            return floor;
        }

        public boolean isImplemented() {
            return implemented;
        }

        public Rank getRank() {
            return rankOf(floor).orElse(Rank.MAIN);
        }
    }

    private BossSchedule() {
    }

    /** Porte do chefe que guarda o andar, se houver: dezenas = principal; 5, 15, 25… = miniboss. */
    public static Optional<Rank> rankOf(int floor) {
        if (floor <= 0 || floor % 5 != 0) {
            return Optional.empty();
        }
        return Optional.of(floor % 10 == 0 ? Rank.MAIN : Rank.MINIBOSS);
    }

    public static boolean isBossFloor(int floor) {
        return rankOf(floor).isPresent();
    }

    /** Cria o chefe implementado do andar na posição dada (canto superior esquerdo). */
    public static Optional<Enemy> create(int floor, double x, double y) {
        return bossFor(floor).filter(Boss::isImplemented).map(b -> switch (b) {
            case DUNGEON_KEEPER -> new DungeonKeeper(x, y);
            case DESECRATED_KNIGHT -> new DesecratedKnight(x, y);
            case FUNGAL_KEEPER -> new FungalKeeper(x, y);
            case MALAKAR -> new Malakar(x, y);
            case VARKOS -> new dungeonzero.entities.foundry.Varkos(x - 4, y - 4);
            case AXIOMA -> new dungeonzero.entities.foundry.Axioma(x - 16, y - 6);
            default -> throw new IllegalStateException("Chefe sem implementação: " + b);
        });
    }

    /** Chefe designado para o andar, se houver um. */
    public static Optional<Boss> bossFor(int floor) {
        for (Boss boss : Boss.values()) {
            if (boss.floor == floor) {
                return Optional.of(boss);
            }
        }
        return Optional.empty();
    }
}
