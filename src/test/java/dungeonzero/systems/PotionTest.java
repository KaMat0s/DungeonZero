package dungeonzero.systems;

import dungeonzero.combat.ResonanceConfig;
import dungeonzero.combat.ResonanceEvents;
import dungeonzero.combat.ResonanceSystem;
import dungeonzero.combat.ResonanceType;
import dungeonzero.entities.Player;
import dungeonzero.items.ArmorClass;
import dungeonzero.items.Attribute;
import dungeonzero.items.BuffPotion;
import dungeonzero.items.BuffType;
import dungeonzero.items.Consumable;
import dungeonzero.items.Inventory;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.Potion;
import dungeonzero.utils.GameConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** P01–P10: poções do Luke (cura, efeitos temporários, limites e empilhamento). */
class PotionTest {

    private final ItemSystem items = new ItemSystem();

    private static Player hurt(int damage) {
        Player p = new Player(100, 100);
        p.takeDamage(damage);
        return p;
    }

    private int slotWith(Player p, String id) {
        return p.getInventory().add(ItemCatalog.create(id));
    }

    @Test
    @DisplayName("P01 — Curas do catálogo: 25, 60 e 50% da vida máxima")
    void healing() {
        Object[][] table = {{ItemCatalog.POTION_SMALL, 25, 25}, {ItemCatalog.POTION_GREATER, 60, 55},
                {ItemCatalog.ELIXIR_VITAL, 50, 85}};
        for (Object[] row : table) {
            Player p = hurt(80);
            int before = p.getHp();
            ItemSystem.PotionUse use = items.usePotion(p, slotWith(p, (String) row[0]));
            assertEquals(ItemSystem.PotionResult.HEALED, use.result());
            assertEquals((int) row[1], p.getHp() - before, (String) row[0]);
            assertEquals((int) row[2], ItemCatalog.create((String) row[0]).getBasePrice());
            items.update(1);
        }
        assertEquals(60, ((Potion) ItemCatalog.create(ItemCatalog.ELIXIR_VITAL)).healFor(120));
    }

    @Test
    @DisplayName("P02 — A cura nunca passa da vida máxima")
    void respectsMax() {
        Player p = hurt(10);
        ItemSystem.PotionUse use = items.usePotion(p, slotWith(p, ItemCatalog.POTION_GREATER));
        assertEquals(10, use.healed());
        assertEquals(p.getMaxHp(), p.getHp());
    }

    @Test
    @DisplayName("P03 — Com a vida cheia a poção de cura não é consumida")
    void notConsumedAtFullHp() {
        Player p = new Player(100, 100);
        int slot = slotWith(p, ItemCatalog.ELIXIR_VITAL);
        assertEquals(ItemSystem.PotionResult.FULL_HP, items.usePotion(p, slot).result());
        assertEquals(1, p.getInventory().count(ItemCatalog.ELIXIR_VITAL));
    }

    @Test
    @DisplayName("P04 — Efeitos alteram atributos (ordem: equipamento → poções); somas com teto")
    void buffsModifyAttributes() {
        Player p = new Player(100, 100);
        p.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.IRON_SWORD));
        p.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.IRON_ARMOR));
        assertEquals(17, p.getAttack());
        assertEquals(9, p.getDefense());
        double speed = p.getCurrentSpeed();
        drink(p, ItemCatalog.POTION_FURY);
        assertEquals((int) Math.round(17 * 1.25), p.getAttack());
        drink(p, ItemCatalog.POTION_FORTITUDE);
        assertEquals((int) Math.round(9 * 1.30), p.getDefense());
        drink(p, ItemCatalog.POTION_AGILITY);
        assertEquals(speed * 1.20, p.getCurrentSpeed(), 1e-9);
        drink(p, ItemCatalog.POTION_REFLEX);
        p.startDodge(1, 0, false);
        // Armadura de ferro é pesada: esquiva mais lenta antes do efeito da poção.
        double heavyDodge = GameConfig.DODGE_COOLDOWN + ArmorClass.HEAVY.bonus(Attribute.DODGE_RECOVERY);
        assertEquals(heavyDodge * 0.75, p.getDodgeCooldown(), 1e-9);
        drink(p, ItemCatalog.ELIXIR_ABYSS);
        // Fúria + Abismo somariam +65%: o teto das poções limita a +50% (sem acúmulo sem fim).
        assertEquals((int) Math.round(17 * (1 + dungeonzero.entities.PlayerBuffs.MAX_ATTACK_BONUS)), p.getAttack());
        assertEquals((int) Math.round(9 * (1 + 0.30 - 0.20)), p.getDefense());
    }

    private void drink(Player p, String id) {
        ItemSystem.BuffUse use = items.useBuffPotion(p, slotWith(p, id));
        assertTrue(use.result() == ItemSystem.BuffResult.APPLIED || use.result() == ItemSystem.BuffResult.RENEWED,
                id + " " + use.result());
        items.update(1); // passa a recarga de 0,5 s entre poções
    }

    @Test
    @DisplayName("P05 — Efeitos expiram na duração do catálogo; Regeneração cura 3 por segundo")
    void buffsExpire() {
        Player p = hurt(60);
        drink(p, ItemCatalog.POTION_REGENERATION);
        int hp = p.getHp();
        int healed = 0;
        for (int i = 0; i < 9 * 60; i++) {
            healed += p.heal(p.getBuffs().update(1 / 60.0));
        }
        assertTrue(p.getBuffs().has(BuffType.REGENERATION));
        for (int i = 0; i < 2 * 60; i++) {
            healed += p.heal(p.getBuffs().update(1 / 60.0));
        }
        assertFalse(p.getBuffs().has(BuffType.REGENERATION));
        assertEquals(30, healed, 1);
        assertEquals(hp + healed, p.getHp());
        BuffPotion fury = (BuffPotion) ItemCatalog.create(ItemCatalog.POTION_FURY);
        assertEquals(20, fury.getDurationSeconds(), 1e-12);
        assertEquals(25, ((BuffPotion) ItemCatalog.create(ItemCatalog.POTION_FORTITUDE)).getDurationSeconds(), 1e-12);
        assertEquals(30, ((BuffPotion) ItemCatalog.create(ItemCatalog.ELIXIR_RESONANCE)).getDurationSeconds(), 1e-12);
    }

    @Test
    @DisplayName("P06 — Efeitos iguais não acumulam: beber de novo só renova a duração")
    void noStacking() {
        Player p = new Player(100, 100);
        drink(p, ItemCatalog.POTION_FURY);
        p.getBuffs().update(15);
        assertEquals(5, p.getBuffs().remaining(BuffType.FURY), 1e-9);
        ItemSystem.BuffUse again = items.useBuffPotion(p, slotWith(p, ItemCatalog.POTION_FURY));
        assertEquals(ItemSystem.BuffResult.RENEWED, again.result());
        assertEquals(20, p.getBuffs().remaining(BuffType.FURY), 1e-9);
        assertEquals((int) Math.round(10 * 1.25), p.getAttack(), "continua +25%, não +50%");
        assertEquals(1, p.getBuffs().getActive().size());
    }

    @Test
    @DisplayName("P07 — Ao expirar, os atributos voltam exatamente aos valores originais")
    void attributesRestored() {
        Player p = new Player(100, 100);
        int atk = p.getAttack();
        int def = p.getDefense();
        double speed = p.getCurrentSpeed();
        for (String id : new String[]{ItemCatalog.POTION_FURY, ItemCatalog.POTION_FORTITUDE,
                ItemCatalog.POTION_AGILITY, ItemCatalog.POTION_REFLEX, ItemCatalog.ELIXIR_ABYSS}) {
            drink(p, id);
        }
        p.getBuffs().update(40);
        assertTrue(p.getBuffs().getActive().isEmpty());
        assertEquals(atk, p.getAttack());
        assertEquals(def, p.getDefense());
        assertEquals(speed, p.getCurrentSpeed(), 1e-12);
        p.startDodge(1, 0, false);
        assertEquals(GameConfig.DODGE_COOLDOWN, p.getDodgeCooldown(), 1e-12);
    }

    @Test
    @DisplayName("P09 — Elixir de Ressonância: frequências geradas duram 50% mais (com teto de 2x)")
    void resonanceElixir() {
        ResonanceSystem resonance = new ResonanceSystem(ResonanceConfig.DEFAULT, new ResonanceEvents());
        Player p = new Player(100, 100);
        drink(p, ItemCatalog.ELIXIR_RESONANCE);
        resonance.setPotionFrequencyBonus(p.getBuffs().frequencyBonus());
        resonance.onPerfectDodge();
        assertEquals(8 * 1.5, resonance.getState().getRemaining(ResonanceType.BLUE), 1e-9);
        resonance.setFrequencyBonus(3.0); // Coração do Abismo: (8 + 3) x 1,5 = 16,5 → teto 16
        resonance.reset();
        resonance.onPerfectDodge();
        assertEquals(16, resonance.getState().getRemaining(ResonanceType.BLUE), 1e-9);
    }

    @Test
    @DisplayName("P10 — Consumíveis empilham até 5 por espaço")
    void stackLimit() {
        Inventory inv = new Inventory();
        for (int i = 0; i < 7; i++) {
            inv.add(ItemCatalog.create(ItemCatalog.POTION_AGILITY));
        }
        assertEquals(Consumable.MAX_STACK, inv.get(0).getCount());
        assertEquals(2, inv.get(1).getCount());
        assertEquals(2, inv.usedSlots());
        for (String id : ItemCatalog.LUKE_POTIONS) {
            assertEquals(5, ItemCatalog.create(id).getMaxStack(), id);
        }
        assertEquals(3 + 5 * 10, inv.capacityFor(ItemCatalog.create(ItemCatalog.POTION_AGILITY)));
    }
}
