package dungeonzero.systems;

import dungeonzero.entities.Player;
import dungeonzero.entities.PlayerProgress;
import dungeonzero.items.Attribute;
import dungeonzero.items.Rarity;
import dungeonzero.utils.Balance;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Escolha de melhorias ao subir de nível: sorteia até {@code levelup.choices} melhorias diferentes, ponderadas pelo
 * peso, sem repetir as que já chegaram ao máximo nem as que ainda não valem no andar. Aplicar uma soma o efeito à
 * fonte "evolução" dos atributos e cura uma fração da vida.
 */
public final class LevelUpSystem {

    private final List<Upgrade> catalog;
    private final int choices;
    private final double healFraction;

    public LevelUpSystem() {
        this(Balance.get());
    }

    LevelUpSystem(Balance balance) {
        List<Upgrade> list = new ArrayList<>();
        for (String key : balance.keys("upgrade.")) {
            String[] f = balance.fields(key, 9);
            list.add(new Upgrade(key.substring("upgrade.".length()), f[0], attribute(f[1]),
                    Double.parseDouble(f[2]), Double.parseDouble(f[3]), Integer.parseInt(f[4]),
                    Integer.parseInt(f[5]), Rarity.valueOf(f[6]), Integer.parseInt(f[7]), f[8]));
        }
        if (list.isEmpty()) {
            throw new IllegalStateException("Nenhuma melhoria de nível em balance.properties");
        }
        this.catalog = Collections.unmodifiableList(list);
        this.choices = balance.integer("levelup.choices");
        this.healFraction = balance.number("levelup.heal");
    }

    public List<Upgrade> getCatalog() {
        return catalog;
    }

    /** Melhorias que ainda podem aparecer. */
    public List<Upgrade> available(PlayerProgress progress, int floor) {
        List<Upgrade> out = new ArrayList<>();
        for (Upgrade u : catalog) {
            if (progress.stacks(u.id()) < u.maxStacks() && floor >= u.minFloor()) {
                out.add(u);
            }
        }
        return out;
    }

    /** Sorteia as opções do nível (sem repetição; pode haver menos se quase tudo estiver no máximo). */
    public List<Upgrade> offer(PlayerProgress progress, int floor, Random random) {
        List<Upgrade> pool = available(progress, floor);
        List<Upgrade> picked = new ArrayList<>();
        while (picked.size() < choices && !pool.isEmpty()) {
            int total = 0;
            for (Upgrade u : pool) {
                total += u.weight();
            }
            int roll = random.nextInt(total);
            for (int i = 0; i < pool.size(); i++) {
                roll -= pool.get(i).weight();
                if (roll < 0) {
                    picked.add(pool.remove(i));
                    break;
                }
            }
        }
        return picked;
    }

    /** Aplica a melhoria escolhida a um nível pendente. @return vida recuperada */
    public int apply(Player player, Upgrade upgrade) {
        player.getProgress().consumeLevelUp(upgrade.id());
        player.getAttributes().addLevelBonus(upgrade.attribute(), upgrade.flat(), upgrade.percent());
        player.onEquipmentChanged();
        return player.heal((int) Math.round(player.getMaxHp() * healFraction));
    }

    /** Nível pendente sem nenhuma melhoria disponível: consome o nível só com a cura. */
    public int skip(Player player) {
        player.getProgress().consumeLevelUp("none");
        return player.heal((int) Math.round(player.getMaxHp() * healFraction));
    }

    private static Attribute attribute(String key) {
        for (Attribute a : Attribute.values()) {
            if (a.getKey().equals(key)) {
                return a;
            }
        }
        throw new IllegalStateException("Atributo desconhecido em melhoria: " + key);
    }
}
