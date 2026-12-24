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
    /** Aprimoramentos da forja da Chloe (0 a {@link #MAX_UPGRADE}). */
    private int upgradeLevel;

    /** Nível máximo de aprimoramento. */
    public static final int MAX_UPGRADE = 5;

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

    // ---------- Aprimoramento (forja da Chloe) ----------

    public int getUpgradeLevel() {
        return upgradeLevel;
    }

    /**
     * Ataque ganho por nível da forja. 1.2: 15% do bônus base, no mínimo 3. 1.4: depende da raridade — a forja é o
     * caminho de quem só achou armas simples (comum: no mínimo 5 por nível; incomum: 4) e não multiplica a vantagem de
     * quem achou as melhores (épica: 12%; lendária: 10% por nível). Uma comum +5 chega perto de uma épica +0; uma
     * lendária +5 não passa tanto à frente.
     */
    public int getUpgradeStep() {
        int base = super.getAttackBonus();
        return switch (getRarity()) {
            case COMMON -> Math.max(5, (int) Math.round(base * 0.15));
            case UNCOMMON -> Math.max(4, (int) Math.round(base * 0.15));
            case RARE -> Math.max(3, (int) Math.round(base * 0.14));
            case EPIC -> Math.max(3, (int) Math.round(base * 0.12));
            case LEGENDARY -> Math.max(3, (int) Math.round(base * 0.10));
        };
    }

    /** Bônus de ataque com os aprimoramentos. */
    @Override
    public int getAttackBonus() {
        return super.getAttackBonus() + upgradeLevel * getUpgradeStep();
    }

    /** Bônus de ataque original, sem aprimoramentos. */
    public int getBaseAttackBonus() {
        return super.getAttackBonus();
    }

    /** Sobe um nível de aprimoramento. */
    /** Restaura o nível da forja gravado no ponto de salvamento (0 a {@link #MAX_UPGRADE}). */
    public void restoreUpgradeLevel(int level) {
        upgradeLevel = Math.max(0, Math.min(MAX_UPGRADE, level));
    }

    public void upgrade() {
        if (upgradeLevel >= MAX_UPGRADE) {
            throw new IllegalStateException("Arma já no nível máximo");
        }
        upgradeLevel++;
    }

    /** Nome com o nível ("Espada enferrujada +2"). */
    @Override
    public String getName() {
        return upgradeLevel == 0 ? super.getName() : super.getName() + " +" + upgradeLevel;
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

    /** Traços da categoria em uma linha: pressão de postura, preparação, interrupção e perfuração. */
    static String traits(WeaponCategory c) {
        double p = c.getPostureDamage();
        StringBuilder sb = new StringBuilder("Postura ")
                .append(p >= 20 ? "alta" : p >= 9 ? "média" : "baixa");
        if (c.getWindupSeconds() > 0) {
            sb.append(" · prepara ").append(String.format(Locale.ROOT, "%.2f", c.getWindupSeconds()).replace('.', ','))
                    .append(" s");
        }
        if (c.getInterruptPower() >= 2) {
            sb.append(" · interrompe");
        }
        if (c.getArmorPierce() > 0) {
            sb.append(" · perfura ").append(Math.round(c.getArmorPierce() * 100)).append('%');
        }
        return sb.toString();
    }

    @Override
    public List<String> getEffectLines() {
        List<String> lines = new ArrayList<>();
        lines.add("+" + getAttackBonus() + " de ataque");
        lines.add(category.getDisplayName() + " · " + String.format(Locale.ROOT, "%.2f", cooldown).replace('.', ',')
                + " s · " + reach + " px");
        lines.add(traits(category));
        if (effect != WeaponEffect.NONE) {
            lines.add(effect.getDescription());
        }
        return lines;
    }
}
