package dungeonzero.items;

/**
 * Proteção contra azar nos equipamentos sorteados (baús e inimigos) de uma partida.
 * Conta os equipamentos seguidos abaixo da raridade "boa" do andar (Rara até o 8º andar, Épica a partir do 9º);
 * ao chegar a {@link #THRESHOLD}, o próximo sai pelo menos com essa raridade e a contagem recomeça.
 */
public final class LootLuck {

    /** Equipamentos ruins seguidos até a garantia. */
    public static final int THRESHOLD = 5;

    private int streak;
    private int protectedRolls;

    /** Raridade mínima considerada boa no andar. */
    public static Rarity goodRarity(int floor) {
        return floor >= 9 ? Rarity.EPIC : Rarity.RARE;
    }

    /** Aplica a proteção ao sorteio e atualiza a contagem. */
    public Rarity adjust(Rarity rolled, int floor) {
        Rarity good = goodRarity(floor);
        if (rolled.getTier() >= good.getTier()) {
            streak = 0;
            return rolled;
        }
        if (streak + 1 >= THRESHOLD) {
            streak = 0;
            protectedRolls++;
            return good;
        }
        streak++;
        return rolled;
    }

    /** Equipamentos ruins seguidos neste momento. */
    /** Restaura a proteção contra azar gravada no ponto de salvamento. */
    public void restore(int savedStreak, int savedProtectedRolls) {
        streak = Math.max(0, savedStreak);
        protectedRolls = Math.max(0, savedProtectedRolls);
    }

    public int getStreak() {
        return streak;
    }

    /** Quantas vezes a proteção agiu na partida. */
    public int getProtectedRolls() {
        return protectedRolls;
    }
}
