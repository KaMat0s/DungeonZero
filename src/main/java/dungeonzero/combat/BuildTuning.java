package dungeonzero.combat;

import dungeonzero.entities.Player;
import dungeonzero.items.Armor;
import dungeonzero.items.ArmorClass;
import dungeonzero.items.EquipmentSlot;
import dungeonzero.items.ResonanceBonus;
import dungeonzero.items.Weapon;

/**
 * Ajustes da build vindos do encantamento equipado (técnicas da Chrys) e das sinergias de equipamento (1.3).
 * Um registro só, recalculado quando o equipamento muda; cada sistema lê o seu campo. Nenhum bônus acumula: cada
 * sinergia é ligada ou desligada, sem pilhas.
 *
 * @param strikeDamage      dano dos golpes do jogador (×)
 * @param strikePosture     postura dos golpes do jogador (×)
 * @param blockLeak         dano que atravessa o bloqueio comum (×)
 * @param perfectDodgeBonus janela extra da esquiva perfeita (s)
 * @param dodgeRecovery     recarga da esquiva (×)
 * @param perfectBlockBonus janela extra do bloqueio perfeito (s)
 * @param veilRadius        raio do véu (×)
 * @param veilDuration      duração do véu (×)
 * @param comboDamage       dano das combinações (×)
 * @param environmentDamage dano das reações do cenário (×)
 * @param pulseCooldown     intervalo mínimo entre pulsos da Cadência (s)
 * @param cadenceDecay      queda da Cadência parado (×)
 * @param counterDamage     dano do contra-ataque (×, sobre o bônus normal)
 * @param openingOnBreak    armadura média: quebrar a postura dá 2 s de +15% de dano
 * @param abilityCooldown   recarga da habilidade da arma (×)
 */
public record BuildTuning(double strikeDamage, double strikePosture, double blockLeak, double perfectDodgeBonus,
                          double dodgeRecovery, double perfectBlockBonus, double veilRadius, double veilDuration,
                          double comboDamage, double environmentDamage, double pulseCooldown, double cadenceDecay,
                          double counterDamage, boolean openingOnBreak, double abilityCooldown) {

    public static final BuildTuning NEUTRAL = new BuildTuning(1, 1, 1, 0, 1, 0, 1, 1, 1, 1,
            CadenceSystem.PULSE_COOLDOWN, 1, 1, false, 1);

    /** Arma rápida para a sinergia com armadura leve (intervalo de golpe até este valor). */
    public static final double FAST_WEAPON = 0.35;
    /** Recarga da esquiva com adaga (1.4). */
    public static final double DAGGER_DODGE = 0.85;

    /** Monta os ajustes do encantamento e das sinergias do equipamento atual. */
    public static BuildTuning from(ResonanceEnchantment enchantment, Player player) {
        double strikeDamage = 1;
        double strikePosture = 1;
        double blockLeak = 1;
        double dodgeBonus = 0;
        double dodgeRecovery = 1;
        double blockBonus = 0;
        double veilRadius = 1;
        double veilDuration = 1;
        double comboDamage = 1;
        double environment = 1;
        double pulse = CadenceSystem.PULSE_COOLDOWN;
        double decay = 1;
        if (enchantment != null) {
            switch (enchantment) {
                case CADENCE_ECHO -> {
                    pulse = 9;
                    decay = 2;
                }
                case EXACT_STEP -> {
                    dodgeBonus += 0.05;
                    dodgeRecovery = 1.15;
                }
                case EXACT_GUARD -> {
                    blockBonus = 0.10;
                    blockLeak = 1.15;
                }
                case TERRAIN_DOMINION -> {
                    veilRadius = 1.25;
                    veilDuration = 0.80;
                }
                case POSTURE_BREAKER -> {
                    strikePosture = 1.25;
                    strikeDamage = 0.90;
                }
                case SCENE_ATTUNEMENT -> {
                    environment = 1.5;
                    comboDamage = 0.90;
                }
                default -> {
                }
            }
        }
        double counter = 1;
        boolean opening = false;
        double abilityCd = 1;
        if (player != null) {
            ArmorClass armor = player.getInventory().getEquipped(EquipmentSlot.ARMOR) instanceof Armor a
                    ? a.getArmorClass() : null;
            Weapon w = player.getWeapon();
            if (armor == ArmorClass.HEAVY) {
                counter = 1.2; // equipamento pesado: contra-ataques mais fortes
            } else if (armor == ArmorClass.MEDIUM) {
                opening = true; // armadura média: abertura depois da quebra de postura
            } else if (armor == ArmorClass.LIGHT && w != null && w.getCooldown() <= FAST_WEAPON) {
                dodgeBonus += 0.03; // leve + arma rápida: esquiva precisa mais fácil
            }
            if (player.getInventory().getEquipped(EquipmentSlot.ACCESSORY) instanceof dungeonzero.items.Accessory acc
                    && acc.getResonanceBonus() != null && !acc.getResonanceBonus().equals(ResonanceBonus.NONE)) {
                pulse = Math.max(6, pulse - 3); // acessório de ressonância: mais oportunidades da Cadência
            }
            if (w != null) {
                abilityCd = w.getUpgradeLevel() >= 5 ? 0.75 : w.getUpgradeLevel() >= 3 ? 0.85 : 1;
                if (w.getWeaponCategory() == dungeonzero.items.WeaponCategory.DAGGER) {
                    dodgeRecovery *= DAGGER_DODGE; // 1.4: a adaga chega ao flanco mais vezes
                }
            }
        }
        return new BuildTuning(strikeDamage, strikePosture, blockLeak, dodgeBonus, dodgeRecovery, blockBonus,
                veilRadius, veilDuration, comboDamage, environment, pulse, decay, counter, opening, abilityCd);
    }
}
