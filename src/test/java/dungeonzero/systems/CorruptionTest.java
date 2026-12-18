package dungeonzero.systems;

import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomLayouts;
import dungeonzero.entities.Player;
import dungeonzero.entities.PlayerCorruption;
import dungeonzero.items.Attribute;
import dungeonzero.items.ItemCatalog;
import dungeonzero.utils.Balance;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Z01–Z06 — Corrupção cristalina: acúmulo, limite, efeitos, áreas do vazio e purificação. */
class CorruptionTest {

    private static final double DT = 1 / 60.0;

    private static Room room() {
        Room r = RoomLayouts.createStartRoom();
        r.getHazards().clear();
        return r;
    }

    private static Player playerAt(Room room, double x, double y) {
        Player p = new Player(x, y);
        p.setPosition(x - p.getWidth() / 2.0, y - p.getHeight() + 2);
        return p;
    }

    private static void run(CorruptionSystem s, Room room, Player p, double seconds) {
        for (double t = 0; t < seconds; t += DT) {
            s.update(DT, room, p);
        }
    }

    @Test
    @DisplayName("Z01 — No limite: efeito Corrompido por alguns segundos e a barra volta a um valor intermediário")
    void limitAndReset() {
        PlayerCorruption c = new PlayerCorruption();
        Balance b = Balance.get();
        assertFalse(c.gain(b.number("corruption.limit") - 1));
        assertTrue(c.isWarning());
        assertTrue(c.gain(5));
        assertTrue(c.isCorrupted());
        assertEquals(b.number("corruption.resetTo"), c.getValue(), 1e-9);
        c.update(b.number("corruption.effectSeconds") + 0.01);
        assertFalse(c.isCorrupted());
        c.update(1.0);
        assertTrue(c.getValue() < b.number("corruption.resetTo"), "sem ganho, diminui");
    }

    @Test
    @DisplayName("Z02 — Corrompido: defesa e cura reduzidas e Ressonância instável; nada disso fora do efeito")
    void effects() {
        Player p = new Player(0, 0);
        p.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.IRON_ARMOR));
        int defense = p.getDefense();
        p.getCorruption().gain(1000);
        assertTrue(p.getDefense() < defense);
        assertTrue(p.getCorruption().resonanceInstability() > 0);
        p.takeDamage(60);
        int healed = p.heal(40);
        assertEquals(Math.round(40 * Balance.get().number("corruption.healingMultiplier")), healed);
        p.getCorruption().update(100);
        assertEquals(defense, p.getDefense());
    }

    @Test
    @DisplayName("Z03 — Região contaminada acumula com o tempo (resistência reduz); fora dela, a barra baixa")
    void patchAccumulates() {
        Room room = room();
        room.getHazards().add(Hazard.patch(200, 200, 40));
        CorruptionSystem s = new CorruptionSystem();
        Player p = playerAt(room, 200, 200);
        run(s, room, p, 1.0);
        double one = p.getCorruption().getValue();
        assertEquals(Balance.get().number("corruption.gain.patch"), one, 1.0);

        Player resistant = playerAt(room, 200, 200);
        resistant.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.PURITY_RING));
        assertTrue(resistant.getAttributes().value(Attribute.STATUS_RESIST) > 0);
        run(s, room, resistant, 1.0);
        assertTrue(resistant.getCorruption().getValue() < one);

        p.setPosition(500, 400);
        run(s, room, p, 1.0);
        assertTrue(p.getCorruption().getValue() < one);
    }

    @Test
    @DisplayName("Z04 — Área do vazio: nada no aviso; depois fere em pulsos; esquiva evita o dano; poça expira")
    void voidZone() {
        Room room = room();
        room.getHazards().add(Hazard.voidZone(300, 300, 40, 0.9, 3.0, 6));
        room.getHazards().add(Hazard.pool(100, 100, 30, 0.5));
        CorruptionSystem s = new CorruptionSystem();
        Player p = playerAt(room, 300, 300);
        run(s, room, p, 0.8);
        assertEquals(100, p.getHp(), "aviso não fere");
        assertEquals(0, p.getCorruption().getValue(), 1e-9);
        run(s, room, p, 0.2);
        assertTrue(p.getHp() < 100);
        assertEquals(1, room.getHazards().size(), "a poça de 0,5 s expirou");
        int hp = p.getHp();
        p.startDodge(1, 0, false);
        CorruptionSystem.Result r = s.update(DT, room, p);
        assertEquals(0, r.voidDamage());
        assertEquals(hp, p.getHp());
        run(s, room, p, 5);
        assertTrue(room.getHazards().isEmpty(), "a área do vazio também acaba");
    }

    @Test
    @DisplayName("Z05 — Poção de Purificação: zera a corrupção, encerra o efeito e bloqueia novos ganhos")
    void purification() {
        Player p = new Player(0, 0);
        p.getCorruption().gain(1000);
        p.getInventory().add(ItemCatalog.create(ItemCatalog.POTION_PURITY));
        ItemSystem items = new ItemSystem();
        int slot = -1;
        for (int i = 0; i < 12; i++) {
            if (p.getInventory().get(i) != null
                    && p.getInventory().get(i).getItem().getId().equals(ItemCatalog.POTION_PURITY)) {
                slot = i;
            }
        }
        items.useBuffPotion(p, slot);
        assertFalse(p.getCorruption().isCorrupted());
        assertEquals(0, p.getCorruption().getValue(), 1e-9);
        assertTrue(p.getCorruption().isImmune());
        assertFalse(p.getCorruption().gain(50));
        assertEquals(0, p.getCorruption().getValue(), 1e-9);
        assertEquals(6, ItemCatalog.minFloor(ItemCatalog.POTION_PURITY));
    }
}
