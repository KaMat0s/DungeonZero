package dungeonzero.ui;

import dungeonzero.items.Item;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.Rarity;
import dungeonzero.items.Weapon;
import dungeonzero.items.WeaponCategory;
import dungeonzero.utils.AssetManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** HP01–HP05: pose do herói por categoria de arma e arma na mão (1.3). */
class HeroPoseTest {

    private static HeroPose.Input in(WeaponCategory c, boolean windup, double wp, boolean strike, double sp) {
        return new HeroPose.Input(c, 0, windup, wp, strike, sp, 0, false, false, 1.0, false, false, 0, false, true,
                false, false, 0);
    }

    @Test
    @DisplayName("HP01 — Cada categoria tem um golpe próprio: as 14 trajetórias da arma são diferentes")
    void distinctTrajectories() {
        Set<String> paths = new HashSet<>();
        for (WeaponCategory c : WeaponCategory.values()) {
            StringBuilder sb = new StringBuilder();
            for (double p = 0; p <= 1.0001; p += 0.25) {
                HeroPose w = HeroPose.of(in(c, true, p, false, 0));
                HeroPose s = HeroPose.of(in(c, false, 1, true, p));
                for (double v : new double[]{w.weaponAngle(), w.weaponDist(), s.weaponAngle(), s.weaponDist(),
                        s.bodyDx(), s.scaleY()}) {
                    assertFalse(Double.isNaN(v) || Double.isInfinite(v), c.name());
                    sb.append(Math.round(v * 10)).append(',');
                }
            }
            paths.add(sb.toString());
        }
        assertEquals(WeaponCategory.values().length, paths.size());
    }

    @Test
    @DisplayName("HP02 — Peso: martelo ergue mais e amassa o corpo no impacto; adaga quase não prepara")
    void weight() {
        HeroPose hammer = HeroPose.of(in(WeaponCategory.HAMMER, true, 1, false, 0));
        HeroPose dagger = HeroPose.of(in(WeaponCategory.DAGGER, true, 1, false, 0));
        assertTrue(Math.abs(hammer.weaponAngle()) > Math.abs(dagger.weaponAngle()) + 60);
        HeroPose impact = HeroPose.of(in(WeaponCategory.HAMMER, false, 1, true, 0.3));
        assertTrue(impact.scaleY() < 0.93 && impact.scaleX() > 1.05, "amassa no impacto");
        assertTrue(HeroPose.weaponScale(WeaponCategory.HAMMER) > HeroPose.weaponScale(WeaponCategory.DAGGER));
    }

    @Test
    @DisplayName("HP03 — Estocadas avançam e voltam; o mangual gira mais de uma volta")
    void thrustsAndSpin() {
        double out = HeroPose.of(in(WeaponCategory.SPEAR, false, 1, true, 0.35)).weaponDist();
        double end = HeroPose.of(in(WeaponCategory.SPEAR, false, 1, true, 1)).weaponDist();
        double start = HeroPose.of(in(WeaponCategory.SPEAR, false, 1, true, 0)).weaponDist();
        assertTrue(out > start + 15 && end < out, start + " → " + out + " → " + end);
        double a0 = HeroPose.of(in(WeaponCategory.FLAIL, false, 1, true, 0)).weaponAngle();
        double a1 = HeroPose.of(in(WeaponCategory.FLAIL, false, 1, true, 1)).weaponAngle();
        assertTrue(a1 - a0 >= 360);
    }

    @Test
    @DisplayName("HP04 — Esquiva esconde a arma e amassa; derrota deixa a arma no chão; apanhar recua")
    void states() {
        HeroPose dodge = HeroPose.of(new HeroPose.Input(WeaponCategory.SWORD, 0, false, 1, false, 0, 0, false,
                true, 0, false, true, 0.5, false, true, false, false, 0));
        assertFalse(dodge.weaponVisible());
        assertTrue(dodge.scaleY() < 0.85);
        HeroPose dead = HeroPose.of(new HeroPose.Input(WeaponCategory.SWORD, 0, false, 1, false, 0, 0, false,
                false, 0, false, false, 0, false, false, false, false, 0));
        assertTrue(dead.scaleY() < 0.7);
        HeroPose hurt = HeroPose.of(new HeroPose.Input(WeaponCategory.SWORD, 0, false, 1, false, 0, 0, false,
                false, 0, false, false, 0, true, true, false, false, 0));
        assertTrue(hurt.bodyDx() < 0, "recua contra a direção em que olha");
    }

    @Test
    @DisplayName("HP05 — Todas as armas têm ícone na mão: ponta para cima e cabo na metade de baixo")
    void grips() {
        AssetManager assets = new AssetManager();
        int checked = 0;
        for (Rarity r : Rarity.values()) {
            for (String id : ItemCatalog.equipmentIds(r, 30)) {
                Item item = ItemCatalog.create(id);
                if (!(item instanceof Weapon w)) {
                    continue;
                }
                WeaponSprites.Grip g = WeaponSprites.analyze(assets.get(w.getSpriteKey()));
                assertNotNull(g, id);
                assertTrue(g.angle() <= 0 && g.angle() >= -180, id + " aponta para cima: " + g.angle());
                boolean pair = w.getWeaponCategory() == WeaponCategory.DUAL_BLADES
                        || w.getWeaponCategory() == WeaponCategory.GAUNTLETS; // par em X / punho: sem eixo único
                assertTrue(pair || g.pivotY() >= g.image().getHeight() * 0.45, id + " cabo embaixo");
                checked++;
            }
        }
        assertTrue(checked >= 40, "armas verificadas: " + checked);
    }
}
