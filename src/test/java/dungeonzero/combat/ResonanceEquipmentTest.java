package dungeonzero.combat;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Player;
import dungeonzero.items.ItemCatalog;
import dungeonzero.systems.AreaEffectSystem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** I27–I30: atributos dos equipamentos integrados às habilidades da Ressonância. */
class ResonanceEquipmentTest {

    private static final class Log implements ResonanceListener {
        final List<String> events = new ArrayList<>();

        @Override
        public void onFrequencyGenerated(ResonanceType type, boolean renewed) {
            events.add("gen:" + type);
        }

        @Override
        public void onFrequencyExpired(ResonanceType type) {
            events.add("expire:" + type);
        }

        @Override
        public void onCombined(ResonanceCombination combination) {
            events.add("combine:" + combination);
        }

        @Override
        public void onAbilityExpired(ResonanceCombination combination) {
            events.add("abilityExpire:" + combination);
        }

        @Override
        public void onAbilityConsumed(ResonanceCombination combination) {
            events.add("consume:" + combination);
        }
    }

    /** Dano total de uma Ruptura disparada para a direita contra um inimigo resistente à frente. */
    private static int ruptureDamage(Player player) {
        Room room = CombatTestSupport.arena();
        CombatTestSupport.face(player, 1, 0);
        room.addEnemy(new CombatTestSupport.ResistantEnemy(player.getX() + 50, player.getY() - 3));
        ResonanceAbilities abilities = new ResonanceAbilities(CombatTestSupport.REFERENCE,
                CombatTestSupport.combat(CombatTestSupport.REFERENCE));
        return abilities.castCrimsonRupture(player, room).damage();
    }

    private static Player playerAt() {
        return new Player(3 * 32 + 6, 6 * 32 + 9);
    }

    @Test
    @DisplayName("I27 — Habilidades usam o ataque efetivo (arma equipada)")
    void abilitiesUseEffectiveAttack() {
        Player plain = playerAt();
        Player armed = playerAt();
        armed.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.CURSED_SWORD));
        int base = ruptureDamage(plain);
        int boosted = ruptureDamage(armed);
        // Ruptura = 150% do ataque, menos a defesa 0 do alvo de teste.
        assertEquals(DamageCalculator.damage((int) Math.round(10 * 1.5), 0), base);
        assertEquals(DamageCalculator.damage((int) Math.round(22 * 1.5), 0), boosted);
        assertEquals(ResonanceAbilities.abilityPower(armed, 1.3), (int) Math.round(22 * 1.3));
    }

    @Test
    @DisplayName("I28 — Amuleto Carmesim: +20% de dano nas habilidades (e +2 de ataque)")
    void crimsonAmulet() {
        Player player = playerAt();
        player.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.CRIMSON_AMULET));
        assertEquals(12, player.getAttack());
        assertEquals((int) Math.round(12 * 1.5 * 1.2), ResonanceAbilities.abilityPower(player, 1.5));
        assertEquals((int) Math.round(12 * 1.5 * 1.2), ruptureDamage(player));
    }

    @Test
    @DisplayName("I29 — Bônus de duração das frequências; janelas de esquiva, bloqueio e sequência inalteradas")
    void frequencyBonus() {
        Log log = new Log();
        ResonanceSystem resonance = new ResonanceSystem(ResonanceConfig.DEFAULT, log);
        resonance.setFrequencyBonus(3.0);
        resonance.onPerfectDodge();
        assertEquals(ResonanceConfig.DEFAULT.frequencyDuration() + 3.0,
                resonance.getState().getRemaining(ResonanceType.BLUE), 1e-9);
        resonance.update(ResonanceConfig.DEFAULT.frequencyDuration() + 1);
        assertTrue(resonance.getState().isActive(ResonanceType.BLUE), "Ainda ativa graças ao bônus");
        resonance.update(2.5);
        assertFalse(resonance.getState().isActive(ResonanceType.BLUE));
        assertThrows(IllegalArgumentException.class, () -> resonance.setFrequencyBonus(-1));

        // As janelas continuam as do documento: 3 golpes com até 2 s entre eles.
        ResonanceSystem other = new ResonanceSystem(ResonanceConfig.DEFAULT, new Log());
        other.setFrequencyBonus(3.0);
        other.onValidAttack();
        other.update(ResonanceConfig.DEFAULT.redMaxInterval() + 0.1);
        other.onValidAttack();
        other.onValidAttack();
        assertFalse(other.getState().isActive(ResonanceType.RED), "Sequência quebrada mesmo com o bônus");
    }

    @Test
    @DisplayName("I30 — Talismã Glacial: Véu Glacial dura +1,5 s")
    void veilBonus() {
        AreaEffectSystem areas = new AreaEffectSystem();
        ResonanceAbilities abilities = new ResonanceAbilities(CombatTestSupport.REFERENCE,
                CombatTestSupport.combat(CombatTestSupport.REFERENCE));
        Player player = playerAt();
        player.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.GLACIAL_TALISMAN));
        AreaEffectSystem.AreaEffect veil = abilities.castGlacialVeil(100, 100, areas,
                player.getInventory().getResonanceBonus().veilSeconds());
        assertEquals(ResonanceConfig.DEFAULT.veilDuration() + 1.5, veil.getRemaining(), 1e-9);
        AreaEffectSystem.AreaEffect plain = abilities.castGlacialVeil(100, 100, areas);
        assertEquals(ResonanceConfig.DEFAULT.veilDuration(), plain.getRemaining(), 1e-9);
        assertEquals(4, player.getDefense());
    }
}
