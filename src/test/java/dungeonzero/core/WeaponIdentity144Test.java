package dungeonzero.core;

import dungeonzero.combat.Attack;
import dungeonzero.entities.Direction;
import dungeonzero.entities.Player;
import dungeonzero.items.ComboSystem;
import dungeonzero.items.HitboxShape;
import dungeonzero.items.WeaponCategory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * WI01–WI02 (1.4.4, §5) — Auditoria das 14 categorias. O par mais parecido era Espada × Sabre (0,46 da distância
 * mediana, vizinhos mais próximos um do outro): o golpe final do Sabre era uma cópia estreita do da Espada. Agora é
 * um talho em arco de 150°; dano, postura e avanço continuam os mesmos.
 */
class WeaponIdentity144Test {

    private static ComboSystem.ComboStep finisher(WeaponCategory c) {
        List<ComboSystem.ComboStep> m = ComboSystem.moveset(c);
        return m.get(m.size() - 1);
    }

    @Test
    @DisplayName("WI01 — Golpe final: Sabre varre três inimigos à frente e dos lados (arco de 150°); a Espada estoca só o da frente; os números do Talho não mudaram")
    void saberFinisherSweeps() {
        ComboSystem.ComboStep talho = finisher(WeaponCategory.SABER);
        assertEquals(1.25, talho.damage(), 1e-9);
        assertEquals(1.3, talho.posture(), 1e-9);
        assertEquals(8, talho.lunge(), 1e-9);
        Player player = new Player(300, 300);
        double reach = 50 * talho.reach();
        Attack saber = new Attack(Direction.RIGHT, WeaponCategory.SABER, reach, false, talho);
        Attack sword = new Attack(Direction.RIGHT, WeaponCategory.SWORD, 50 * finisher(WeaponCategory.SWORD).reach(),
                false, finisher(WeaponCategory.SWORD));
        assertEquals(HitboxShape.ARC, saber.getShape());
        assertTrue(saber.getLateral() >= 120, "abertura " + saber.getLateral());
        assertTrue(saber.getMaxTargets() >= 3);
        assertEquals(HitboxShape.LINE, sword.getShape());
        double cx = player.getCenterX();
        double cy = player.getCenterY() - 10;
        int saberHits = 0;
        for (double deg : new double[]{-60, 0, 60}) {
            double r = reach * 0.85;
            double ex = cx + Math.cos(Math.toRadians(deg)) * r;
            double ey = cy + Math.sin(Math.toRadians(deg)) * r;
            Rectangle2D.Double enemy = new Rectangle2D.Double(ex - 6, ey - 5, 12, 10);
            saberHits += saber.touches(player, enemy) ? 1 : 0;
            if (deg != 0) {
                assertFalse(sword.touches(player, enemy), "a Espada não alcança o lado (" + deg + "°)");
            } else {
                assertTrue(sword.touches(player, enemy));
            }
        }
        assertEquals(3, saberHits, "o talho do Sabre pega os três");
    }

    @Test
    @DisplayName("WI02 — Auditoria (21 traços padronizados, sequência inteira): o par mais parecido não volta para perto da cópia (era 0,46 da distância mediana; limite 0,48)")
    void noRedundantPair() {
        Map<WeaponCategory, double[]> z = WeaponAudit.standardized(WeaponAudit.profiles());
        List<Object[]> pairs = WeaponAudit.pairs(z);
        double median = (double) pairs.get(pairs.size() / 2)[2];
        Object[] closest = pairs.get(0);
        double ratio = (double) closest[2] / median;
        assertTrue(ratio >= 0.48, closest[0] + " × " + closest[1] + ": " + ratio);
    }
}
