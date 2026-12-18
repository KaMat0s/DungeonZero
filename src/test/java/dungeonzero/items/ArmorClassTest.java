package dungeonzero.items;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** C11–C13 — Classes de armadura, linhas de efeito e o Espadão no catálogo. */
class ArmorClassTest {

    private static Armor armor(String id) {
        return (Armor) ItemCatalog.equipment(id);
    }

    @Test
    @DisplayName("C11 — Couro é leve, ferro é pesado, abismo é médio; cada classe muda atributos diferentes")
    void classes() {
        assertEquals(ArmorClass.LIGHT, armor(ItemCatalog.ADVENTURER_CLOTHES).getArmorClass());
        assertEquals(ArmorClass.LIGHT, armor(ItemCatalog.LEATHER_ARMOR).getArmorClass());
        assertEquals(ArmorClass.HEAVY, armor(ItemCatalog.IRON_ARMOR).getArmorClass());
        assertEquals(ArmorClass.MEDIUM, armor(ItemCatalog.ABYSS_ARMOR).getArmorClass());

        Armor iron = armor(ItemCatalog.IRON_ARMOR);
        assertTrue(iron.getAttributeBonus(Attribute.BLOCK_EFFICIENCY) > 0);
        assertTrue(iron.getAttributeBonus(Attribute.MOVE_SPEED) < 0, "pesada é mais lenta");
        assertTrue(iron.getAttributeBonus(Attribute.DODGE_RECOVERY) > 0, "pesada recarrega a esquiva mais devagar");
        Armor leather = armor(ItemCatalog.LEATHER_ARMOR);
        assertTrue(leather.getAttributeBonus(Attribute.MOVE_SPEED) > 0);
        assertTrue(leather.getAttributeBonus(Attribute.DODGE_RECOVERY) < 0);
    }

    @Test
    @DisplayName("C12 — Linhas de efeito listam os bônus de atributo com sinal e unidade")
    void effectLines() {
        assertEquals(java.util.List.of("+7 de defesa", "-12 de velocidade de movimento",
                        "+8% de eficiência de bloqueio", "+0,15 s de recarga da esquiva"),
                armor(ItemCatalog.IRON_ARMOR).getEffectLines());
        assertTrue(armor(ItemCatalog.LEATHER_ARMOR).getEffectLines().contains("-0,12 s de recarga da esquiva"));
        assertTrue(Equipment.isDrawbackLine("-12 de velocidade de movimento"));
        assertTrue(Equipment.isDrawbackLine("+0,15 s de recarga da esquiva"));
        assertTrue(!Equipment.isDrawbackLine("-0,12 s de recarga da esquiva"));
        assertTrue(!Equipment.isDrawbackLine("+8% de eficiência de bloqueio"));
    }

    @Test
    @DisplayName("C13 — Espadão de ferro: categoria própria, incomum, com preparação")
    void greatsword() {
        Weapon w = (Weapon) ItemCatalog.equipment(ItemCatalog.IRON_GREATSWORD);
        assertEquals(WeaponCategory.GREATSWORD, w.getWeaponCategory());
        assertEquals(Rarity.UNCOMMON, w.getRarity());
        assertTrue(w.getWeaponCategory().getWindupSeconds() > 0);
        assertEquals(HitboxShape.ARC, w.getWeaponCategory().getShape());
        assertEquals("Postura alta · prepara 0,16 s · interrompe · perfura 20%", w.getEffectLines().get(2));
    }
}
