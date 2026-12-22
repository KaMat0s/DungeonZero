package dungeonzero.core;

import dungeonzero.combat.CombatStatistics;
import dungeonzero.combat.ResonanceConfig;
import dungeonzero.dungeon.DecisionEvent;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomLayouts;
import dungeonzero.dungeon.RoomType;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import dungeonzero.items.ItemCatalog;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.OptionsStore;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** DE01–DE07: eventos de decisão da Fundição (condições claras, uma escolha por sala, efeitos e salvamento). */
class DecisionEventTest {

    private static Room eventRoom(DecisionEvent.Type type, long seed) {
        for (long s = seed; s < seed + 500; s++) {
            Room room = RoomLayouts.createFoundryEventRoom();
            DecisionEvent e = DecisionEvent.create(24, new Random(s * 0x9E3779B97F4A7C15L), room.getMarkers('x'), null);
            if (e.getType() == type) {
                room.setEvent(e);
                return room;
            }
        }
        throw new IllegalStateException("tipo não sorteado: " + type);
    }

    private static Player at(Room room, int option) {
        Point p = room.getEvent().getOptions().get(option).pedestal();
        return Player.atTile(p.x, p.y + 1);
    }

    @Test
    @DisplayName("DE01 — Todos os tipos: três opções com condições por extenso; mesma seed, mesmo evento; viés limitado")
    void allTypes() {
        for (DecisionEvent.Type t : DecisionEvent.Type.values()) {
            Room room = eventRoom(t, 1);
            assertEquals(3, room.getEvent().getOptions().size());
            for (DecisionEvent.Option o : room.getEvent().getOptions()) {
                assertTrue(o.terms().length() > 20, "condição clara: " + o.terms());
                assertNotNull(o.pedestal());
            }
        }
        Room r = RoomLayouts.createFoundryEventRoom();
        DecisionEvent a = DecisionEvent.create(26, new Random(9), r.getMarkers('x'), null);
        DecisionEvent b = DecisionEvent.create(26, new Random(9), r.getMarkers('x'), null);
        assertEquals(a.getType(), b.getType());
        for (int i = 0; i < 3; i++) {
            assertEquals(a.getOptions().get(i).terms(), b.getOptions().get(i).terms());
        }
        // Viés extremo continua só um viés: todos os tipos ainda aparecem
        java.util.Set<DecisionEvent.Type> seen = java.util.EnumSet.noneOf(DecisionEvent.Type.class);
        for (int s = 0; s < 400; s++) {
            seen.add(DecisionEvent.create(26, new Random(s * 0x9E3779B97F4A7C15L), r.getMarkers('x'),
                    new double[]{100, 0, 0, 0}).getType());
        }
        assertEquals(4, seen.size(), "viés nunca garante nem proíbe um tipo");
    }

    @Test
    @DisplayName("DE02 — Câmara de troca: sem ouro não consome; com ouro cobra o preço anunciado e entrega o item")
    void exchange() {
        Room room = eventRoom(DecisionEvent.Type.EXCHANGE, 3);
        DecisionEvent.Option o = room.getEvent().getOptions().get(0);
        assertEquals(DecisionEvent.Effect.GOLD_FOR_ITEM, o.effect());
        DecisionEventSystem sys = new DecisionEventSystem();
        Player p = at(room, 0);
        DecisionEventSystem.Outcome no = sys.choose(room, p, new CombatStatistics());
        assertFalse(no.consumed());
        assertFalse(room.getEvent().isChosen(), "falta de ouro não gasta o evento");
        p.addGold(o.amount() + 50);
        DecisionEventSystem.Outcome yes = sys.choose(room, p, new CombatStatistics());
        assertTrue(yes.consumed());
        assertEquals(50, p.getGold());
        assertEquals(o.itemId(), room.getItems().get(0).getItem().getId());
        assertTrue(room.getEvent().isChosen());
        Player q = at(room, 1);
        assertFalse(sys.choose(room, q, new CombatStatistics()).consumed(), "uma escolha por sala");
        assertTrue(room.isSolid(o.pedestal().x, o.pedestal().y), "pedestal é sólido");
    }

    @Test
    @DisplayName("DE03 — Relé instável: o efeito escolhido vale só para a próxima sala de combate")
    void unstableRelay() {
        Room room = eventRoom(DecisionEvent.Type.UNSTABLE_RELAY, 5);
        DecisionEventSystem sys = new DecisionEventSystem();
        CombatStatistics stats = new CombatStatistics();
        assertTrue(sys.choose(room, at(room, 0), stats).consumed()); // ofensiva: guardas abertas
        Room combat = Room.fromLayout(RoomType.COMBAT, RoomLayouts.FOUNDRY_HALL);
        Enemy e = new Skeleton(200, 200, Difficulty.NORMAL);
        combat.addEnemy(e);
        assertFalse(sys.onCombatRoomEntered(combat, stats).isEmpty());
        assertTrue(e.isPostureExposed());
        Room next = Room.fromLayout(RoomType.COMBAT, RoomLayouts.FOUNDRY_HALL);
        Enemy f = new Skeleton(200, 200, Difficulty.NORMAL);
        next.addEnemy(f);
        sys.onCombatRoomEntered(next, stats);
        assertFalse(f.isPostureExposed(), "só a próxima sala");
    }

    @Test
    @DisplayName("DE04 — Prova de domínio: cumprida dá a recompensa anunciada; falhar não custa nada")
    void trial() {
        Room room = eventRoom(DecisionEvent.Type.TRIAL, 7);
        DecisionEventSystem sys = new DecisionEventSystem();
        CombatStatistics stats = new CombatStatistics();
        DecisionEvent.Option o = room.getEvent().getOptions().get(0);
        Player p = at(room, 0);
        assertTrue(sys.choose(room, p, stats).consumed());
        Room combat = Room.fromLayout(RoomType.COMBAT, RoomLayouts.FOUNDRY_HALL);
        sys.onCombatRoomEntered(combat, stats);
        assertNotNull(sys.statusLine(stats));
        for (int i = 0; i < o.amount(); i++) {
            switch (o.effect()) {
                case TRIAL_BLOCKS -> stats.recordBlockedAttack();
                case TRIAL_DODGES -> stats.recordPerfectDodge();
                case TRIAL_BREAKS -> stats.recordPostureBreak();
                default -> stats.recordCombination();
            }
        }
        int gold = p.getGold();
        sys.onCombatRoomCleared(combat, p, stats);
        assertEquals(gold + DecisionEvent.TRIAL_GOLD, p.getGold());
        assertEquals(o.itemId(), combat.getItems().get(0).getItem().getId());
        assertEquals(1, sys.getTrialsWon());
        // falha
        Room r2 = eventRoom(DecisionEvent.Type.TRIAL, 99);
        DecisionEventSystem s2 = new DecisionEventSystem();
        Player q = at(r2, 0);
        s2.choose(r2, q, stats);
        Room c2 = Room.fromLayout(RoomType.COMBAT, RoomLayouts.FOUNDRY_HALL);
        s2.onCombatRoomEntered(c2, stats);
        int hp = q.getHp();
        int g2 = q.getGold();
        s2.onCombatRoomCleared(c2, q, stats);
        assertEquals(hp, q.getHp());
        assertEquals(g2, q.getGold());
        assertTrue(c2.getItems().isEmpty());
        assertNull(s2.statusLine(stats));
    }

    @Test
    @DisplayName("DE05 — Tesouro de sobrecarga: item na hora e risco anunciado por duas salas, depois some")
    void treasureRisk() {
        Room room = eventRoom(DecisionEvent.Type.OVERLOAD_TREASURE, 11);
        DecisionEventSystem sys = new DecisionEventSystem();
        CombatStatistics stats = new CombatStatistics();
        Player p = at(room, 0);
        assertTrue(sys.choose(room, p, stats).consumed());
        assertEquals(1, room.getItems().size(), "o tesouro sai na hora");
        for (int k = 0; k < DecisionEvent.RISK_ROOMS; k++) {
            Room c = Room.fromLayout(RoomType.COMBAT, RoomLayouts.FOUNDRY_HALL);
            Enemy e = new Skeleton(200, 200, Difficulty.NORMAL);
            c.addEnemy(e);
            sys.onCombatRoomEntered(c, stats);
            assertEquals(DecisionEvent.RISK_DAMAGE, e.getOutgoingMultiplier(), 1e-9);
            sys.onCombatRoomCleared(c, p, stats);
        }
        Room c = Room.fromLayout(RoomType.COMBAT, RoomLayouts.FOUNDRY_HALL);
        Enemy e = new Skeleton(200, 200, Difficulty.NORMAL);
        c.addEnemy(e);
        sys.onCombatRoomEntered(c, stats);
        assertEquals(1.0, e.getOutgoingMultiplier(), 1e-9, "o risco passou");
        assertFalse(sys.hasRisk());
    }

    @Test
    @DisplayName("DE06 — Estado dos eventos atravessa o salvamento (prova pendente, risco e efeito)")
    void stateRoundTrip() {
        Room room = eventRoom(DecisionEvent.Type.OVERLOAD_TREASURE, 13);
        DecisionEventSystem sys = new DecisionEventSystem();
        CombatStatistics stats = new CombatStatistics();
        sys.choose(room, at(room, 1), stats);
        Properties p = new Properties();
        sys.capture(p);
        DecisionEventSystem copy = new DecisionEventSystem();
        copy.restore(p);
        assertEquals(sys.statusLine(stats), copy.statusLine(stats));
        assertTrue(copy.hasRisk());
        copy.restore(new Properties());
        assertFalse(copy.hasRisk(), "salvo antigo: sem estado de evento");
    }

    @Test
    @DisplayName("DE07 — Partida real: o andar da Fundição com sala de evento salva a escolha e a regenera igual")
    void savedChoice() throws Exception {
        Path dir = Files.createTempDirectory("dz-events");
        OptionsStore store = new OptionsStore(dir.resolve("options.properties"));
        GameManager first = new GameManager(new InputHandler(), ResonanceConfig.DEFAULT, store);
        Room event = null;
        int floor = 0;
        for (long seed = 1; seed < 60 && event == null; seed++) {
            first.newGame(seed);
            while (first.getFloorNumber() < 22) {
                first.advanceFloor();
            }
            first.forceState(GameState.PLAYING);
            for (Room r : first.getFloor().getRooms()) {
                if (r.getEvent() != null) {
                    event = r;
                    floor = first.getFloorNumber();
                    break;
                }
            }
        }
        assertNotNull(event, "algum andar da Fundição tem sala de evento");
        List<Room> rooms = first.getFloor().getRooms();
        int index = rooms.indexOf(event);
        DecisionEvent.Type type = event.getEvent().getType();
        Point ped = event.getEvent().getOptions().get(2).pedestal();
        Player probe = Player.atTile(ped.x, ped.y + 1);
        first.getPlayer().addGold(5000);
        first.getPlayer().getInventory().add(ItemCatalog.create(ItemCatalog.POTION_SMALL));
        first.getPlayer().getInventory().add(ItemCatalog.create(ItemCatalog.POTION_SMALL));
        first.getPlayer().getInventory().add(ItemCatalog.create(ItemCatalog.IRON_ARMOR));
        first.placePlayer(event, probe.getX(), probe.getY());
        assertNotNull(first.getInteractionHint());
        assertTrue(first.getInteractionHint().startsWith("[E] "), first.getInteractionHint());
        InputHandler in = new InputHandler();
        java.lang.reflect.Field f = GameManager.class.getDeclaredField("input");
        f.setAccessible(true);
        InputHandler real = (InputHandler) f.get(first);
        real.keyPressed(java.awt.event.KeyEvent.VK_E);
        first.update(1 / 60.0);
        real.keyReleased(java.awt.event.KeyEvent.VK_E);
        assertTrue(event.getEvent().isChosen(), "escolheu no pedestal com [E]");
        first.prepareExit();
        GameManager second = new GameManager(in, ResonanceConfig.DEFAULT, store);
        assertTrue(second.loadSavedRun());
        assertEquals(floor, second.getFloorNumber());
        Room again = second.getFloor().getRooms().get(index);
        assertNotNull(again.getEvent());
        assertEquals(type, again.getEvent().getType(), "regenerado igual (viés gravado)");
        assertEquals(2, again.getEvent().getChosen(), "escolha gravada");
    }
}
