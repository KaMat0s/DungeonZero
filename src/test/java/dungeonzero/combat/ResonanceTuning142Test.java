package dungeonzero.combat;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import dungeonzero.entities.Difficulty;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static dungeonzero.combat.CombatTestSupport.face;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 1.4.2 §8 — valores das ressonâncias depois da investigação (docs/BALANCEAMENTO.md, seção 1.4.2): as habilidades
 * eram 3,4–5,1% do dano total e dominar as ressonâncias não trazia benefício medido. Ruptura 150% → 300% e Colapso
 * 130% → 260%; alcance, área, duração, frequências e janelas não mudaram.
 */
class ResonanceTuning142Test {

    @Test
    @DisplayName("RS01 — Multiplicadores em vigor: Ruptura 300% e Colapso 260%; o resto da configuração igual à 1.4.1")
    void defaults() {
        ResonanceConfig d = ResonanceConfig.DEFAULT;
        assertEquals(3.0, d.ruptureDamageMultiplier(), 1e-9);
        assertEquals(2.6, d.collapseDamageMultiplier(), 1e-9);
        ResonanceConfig ref = CombatTestSupport.REFERENCE;
        assertEquals(ref.ruptureRange(), d.ruptureRange(), 1e-9);
        assertEquals(ref.collapseRadius(), d.collapseRadius(), 1e-9);
        assertEquals(ref.frequencyDuration(), d.frequencyDuration(), 1e-9);
        assertEquals(ref.abilityDuration(), d.abilityDuration(), 1e-9);
        assertEquals(ref.perfectDodgeWindow(), d.perfectDodgeWindow(), 1e-9);
        assertEquals(ref.redHitsRequired(), d.redHitsRequired());
        assertEquals(ref.grayBlocksRequired(), d.grayBlocksRequired());
    }

    @Test
    @DisplayName("RS02 — Com a configuração em vigor a Ruptura causa 300% do ataque nos alvos alinhados (o dobro da 1.4.1)")
    void ruptureDamageWithDefaults() {
        ResonanceAbilities abilities = new ResonanceAbilities(ResonanceConfig.DEFAULT,
                CombatTestSupport.combat(ResonanceConfig.DEFAULT));
        Room room = CombatTestSupport.arena();
        Player player = new Player(64 + 6, 5 * 32 + 9);
        face(player, 1, 0);
        Skeleton a = new Skeleton(player.getX() + 30, player.getY(), Difficulty.NORMAL);
        room.addEnemy(a);
        ResonanceAbilities.Result r = abilities.castCrimsonRupture(player, room);
        assertEquals(1, r.hits().size());
        assertEquals(50 - 30, a.getHp(), "ataque 10 x 3,0");
        ResonanceAbilities old = new ResonanceAbilities(CombatTestSupport.REFERENCE,
                CombatTestSupport.combat(CombatTestSupport.REFERENCE));
        Skeleton b = new Skeleton(player.getX() + 30, player.getY(), Difficulty.NORMAL);
        Room room2 = CombatTestSupport.arena();
        room2.addEnemy(b);
        old.castCrimsonRupture(player, room2);
        assertEquals(50 - 15, b.getHp(), "referência da 1.4.1: 150%");
    }

    @Test
    @DisplayName("RS03 — O aumento fica limitado ao dobro da referência da 1.4.1 (Ruptura e Colapso)")
    void cardinalLimitsStillApply() {
        assertTrue(ResonanceConfig.DEFAULT.ruptureDamageMultiplier() <= 2 * CombatTestSupport.REFERENCE.ruptureDamageMultiplier());
        assertTrue(ResonanceConfig.DEFAULT.collapseDamageMultiplier() <= 2 * CombatTestSupport.REFERENCE.collapseDamageMultiplier());
    }
}
