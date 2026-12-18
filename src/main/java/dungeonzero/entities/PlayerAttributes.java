package dungeonzero.entities;

import dungeonzero.items.Attribute;
import dungeonzero.items.Inventory;
import dungeonzero.utils.Balance;

import java.util.EnumMap;
import java.util.Map;

/**
 * Cálculo central dos atributos do jogador. Para cada atributo:
 * <pre>
 *   valor = limite( (base + evolução fixa + equipamentos) × efeitos temporários × (1 + evolução percentual) )
 * </pre>
 * Base e limites vêm de balance.properties. As fontes somam dentro do seu grupo e só os grupos se multiplicam, sem
 * modificadores duplicados nem crescimento exponencial; o limite final impede combinações invencíveis.
 * Os encantamentos de Ressonância atuam sobre a eficiência de ressonância no próprio sistema de Ressonância.
 */
public final class PlayerAttributes {

    private final Inventory inventory;
    private final PlayerBuffs buffs;
    private PlayerCorruption corruption;
    private final Map<Attribute, Balance.AttributeRow> rows = new EnumMap<>(Attribute.class);
    private final Map<Attribute, Double> levelFlat = new EnumMap<>(Attribute.class);
    private final Map<Attribute, Double> levelPercent = new EnumMap<>(Attribute.class);

    public PlayerAttributes(Inventory inventory, PlayerBuffs buffs) {
        this.inventory = inventory;
        this.buffs = buffs;
        Balance balance = Balance.get();
        for (Attribute a : Attribute.values()) {
            rows.put(a, balance.attribute(a.getKey()));
        }
    }

    /** Liga a corrupção do jogador (reduz a defesa enquanto o efeito dura). */
    public void setCorruption(PlayerCorruption corruption) {
        this.corruption = corruption;
    }

    /** Valor final do atributo (já limitado). */
    public double value(Attribute a) {
        Balance.AttributeRow row = rows.get(a);
        double raw = (row.base() + levelFlat.getOrDefault(a, 0.0) + equipmentFlat(a)) * temporaryMultiplier(a)
                * (1 + levelPercent.getOrDefault(a, 0.0));
        return row.clamp(raw);
    }

    public int maxHp() {
        return (int) Math.round(value(Attribute.MAX_HP));
    }

    public int attack() {
        return (int) Math.round(value(Attribute.ATTACK));
    }

    public int defense() {
        return (int) Math.round(value(Attribute.DEFENSE));
    }

    /** Ataque sem efeitos temporários (base + evolução + equipamentos). */
    public int equipmentAttack() {
        Balance.AttributeRow row = rows.get(Attribute.ATTACK);
        double raw = (row.base() + levelFlat.getOrDefault(Attribute.ATTACK, 0.0) + equipmentFlat(Attribute.ATTACK))
                * (1 + levelPercent.getOrDefault(Attribute.ATTACK, 0.0));
        return (int) Math.round(row.clamp(raw));
    }

    /** Valor base (balance.properties) sem nenhuma fonte. */
    public double base(Attribute a) {
        return rows.get(a).base();
    }

    public Balance.AttributeRow limits(Attribute a) {
        return rows.get(a);
    }

    /** Evolução permanente da partida (níveis). Valores somam com os já recebidos. */
    public void addLevelBonus(Attribute a, double flat, double percent) {
        levelFlat.merge(a, flat, Double::sum);
        levelPercent.merge(a, percent, Double::sum);
    }

    public double levelFlat(Attribute a) {
        return levelFlat.getOrDefault(a, 0.0);
    }

    public double levelPercent(Attribute a) {
        return levelPercent.getOrDefault(a, 0.0);
    }

    /** Nova partida: a evolução volta a zero (natureza roguelike). */
    public void resetProgress() {
        levelFlat.clear();
        levelPercent.clear();
    }

    private double equipmentFlat(Attribute a) {
        return switch (a) {
            case MAX_HP -> inventory.getMaxHpBonus();
            case ATTACK -> inventory.getAttackBonus();
            case DEFENSE -> inventory.getDefenseBonus();
            default -> inventory.getAttributeBonus(a);
        };
    }

    private double temporaryMultiplier(Attribute a) {
        return switch (a) {
            case ATTACK -> buffs.attackMultiplier();
            case DEFENSE -> buffs.defenseMultiplier() * (corruption == null ? 1.0 : corruption.defenseMultiplier());
            case MOVE_SPEED -> buffs.speedMultiplier();
            case DODGE_RECOVERY -> buffs.dodgeCooldownMultiplier();
            default -> 1.0;
        };
    }
}
