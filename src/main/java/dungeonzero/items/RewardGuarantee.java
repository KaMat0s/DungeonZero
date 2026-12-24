package dungeonzero.items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Proteção contra recompensas inúteis (1.3). Uma arma que não serve para a build atual — categoria diferente, sem a
 * mesma afinidade de frequência e mais fraca que a arma em uso — conta como inútil. Depois de {@link #LIMIT} seguidas,
 * a próxima arma que sairia inútil vira uma arma da categoria em uso, da mesma raridade (ou a mais próxima abaixo),
 * liberada no andar. Nunca cria lendárias do nada nem muda poções, armaduras ou acessórios.
 */
public final class RewardGuarantee {

    /** Armas inúteis seguidas até a garantia agir. */
    public static final int LIMIT = 2;

    private int uselessStreak;
    private int attuned;

    /** A arma ajuda quem usa a arma equipada? */
    public static boolean isUseful(Weapon candidate, Weapon equipped) {
        if (equipped == null) {
            return true;
        }
        WeaponCategory a = candidate.getWeaponCategory();
        WeaponCategory b = equipped.getWeaponCategory();
        return a == b || candidate.getAttackBonus() > equipped.getAttackBonus()
                || (affinity(a) != null && affinity(a) == affinity(b));
    }

    /** Frequência favorecida (mesma tabela do combate, repetida aqui para não depender do pacote de combate). */
    static String affinity(WeaponCategory c) {
        return switch (c) {
            case DAGGER, DUAL_BLADES, SABER, RAPIER, CROSSBOW -> "BLUE";
            case AXE, SCYTHE, GREATSWORD, GAUNTLETS -> "RED";
            case HAMMER, SPEAR, HALBERD, FLAIL -> "GRAY";
            case SWORD -> null;
        };
    }

    /**
     * Passa a recompensa pela garantia.
     *
     * @return o próprio item ou a arma da categoria em uso que o substitui
     */
    public Item attune(Item item, Weapon equipped, int floor) {
        if (!(item instanceof Weapon weapon) || equipped == null) {
            return item;
        }
        if (isUseful(weapon, equipped)) {
            uselessStreak = 0;
            return item;
        }
        if (uselessStreak + 1 < LIMIT) {
            uselessStreak++;
            return item;
        }
        Weapon replacement = bestOf(equipped.getWeaponCategory(), weapon.getRarity(), floor);
        uselessStreak = 0;
        if (replacement == null) {
            return item;
        }
        attuned++;
        return replacement;
    }

    /** Arma da categoria, liberada no andar, da raridade dada ou da mais próxima abaixo (a de maior ataque). */
    static Weapon bestOf(WeaponCategory category, Rarity rarity, int floor) {
        for (int ord = rarity.ordinal(); ord >= 0; ord--) {
            List<Weapon> options = new ArrayList<>();
            for (String id : ItemCatalog.equipmentIds(Rarity.values()[ord], floor)) {
                Item it = ItemCatalog.create(id);
                if (it instanceof Weapon w && w.getWeaponCategory() == category) {
                    options.add(w);
                }
            }
            if (!options.isEmpty()) {
                options.sort(Comparator.comparingInt(Weapon::getAttackBonus).reversed()
                        .thenComparing(Weapon::getId));
                return options.get(0);
            }
        }
        return null;
    }

    public int getUselessStreak() {
        return uselessStreak;
    }

    public int getAttuned() {
        return attuned;
    }

    public void restore(int streak, int attunedCount) {
        uselessStreak = Math.max(0, streak);
        attuned = Math.max(0, attunedCount);
    }

    public void reset() {
        uselessStreak = 0;
        attuned = 0;
    }
}
