package dungeonzero.items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Arma: soma dano ao ataque do jogador e define o golpe comum (categoria, recarga, alcance e efeito).
 * A fórmula de dano não muda: o bônus da arma entra no ataque efetivo, que passa pelo {@code DamageCalculator}.
 */
public class Weapon extends Equipment {

    private final WeaponCategory category;
    private final double cooldown;
    private final int reach;
    private final WeaponEffect effect;

    /**
     * @param cooldown intervalo mínimo entre golpes, em segundos
     * @param reach    comprimento da área atingida à frente do corpo (raio, no arco), em pixels
     */
    public Weapon(String id, String name, String description, Rarity rarity, int basePrice, int attackBonus,
                  WeaponCategory category, double cooldown, int reach, WeaponEffect effect) {
        super(id, name, description, rarity, basePrice, attackBonus, 0, 0);
        if (category == null || effect == null) {
            throw new IllegalArgumentException("Categoria e efeito obrigatórios");
        }
        if (reach <= 0 || cooldown < category.getSwingSeconds()) {
            throw new IllegalArgumentException("Alcance ou recarga inválidos: " + id);
        }
        this.category = category;
        this.cooldown = cooldown;
        this.reach = reach;
        this.effect = effect;
    }

    @Override
    public ItemCategory getCategory() {
        return ItemCategory.WEAPON;
    }

    @Override
    public EquipmentSlot getSlot() {
        return EquipmentSlot.WEAPON;
    }

    public WeaponCategory getWeaponCategory() {
        return category;
    }

    /** Intervalo mínimo entre golpes (segundos). */
    public double getCooldown() {
        return cooldown;
    }

    /** Golpes por segundo em sequência contínua. */
    public double getAttacksPerSecond() {
        return 1.0 / cooldown;
    }

    public int getReach() {
        return reach;
    }

    public WeaponEffect getEffect() {
        return effect;
    }

    @Override
    public ResonanceBonus getResonanceBonus() {
        return effect.getResonanceBonus();
    }

    /**
     * Dano por segundo teórico contra um alvo sem defesa, golpeando sem parar: (ataque base + bônus) / recarga.
     * É uma estimativa: ignora defesa, guarda, movimentação e alvos múltiplos.
     */
    public double estimatedDps(int baseAttack) {
        return (baseAttack + getAttackBonus()) / cooldown;
    }

    @Override
    public List<String> getEffectLines() {
        List<String> lines = new ArrayList<>();
        lines.add("+" + getAttackBonus() + " de ataque");
        lines.add(category.getDisplayName() + " · " + String.format(Locale.ROOT, "%.2f", cooldown).replace('.', ',')
                + " s · " + reach + " px");
        if (effect != WeaponEffect.NONE) {
            lines.add(effect.getDescription());
        }
        return lines;
    }
}
