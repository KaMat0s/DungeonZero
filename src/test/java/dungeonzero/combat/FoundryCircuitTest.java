package dungeonzero.combat;

import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.ResonanceCircuit;
import dungeonzero.dungeon.ResonanceRelay;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import dungeonzero.entities.foundry.BronzeWarden;
import dungeonzero.items.ItemCatalog;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Point;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** CI01–CI06: circuito de ressonância da Fundição — relés, sobrecarga, placa de pressão e Amuleto do Relé. */
class FoundryCircuitTest {

    private static final double DT = 1 / 60.0;

    /** Sala com um relé no ladrilho (8, 5) e o jogador encostado nele. */
    private static final class Setup {
        final Room room = CombatTestSupport.arena();
        final ResonanceCircuit circuit = new ResonanceCircuit();
        final ResonanceRelay relay;
        final Player player = Player.atTile(7, 5);
        final ResonanceState state = new ResonanceState();
        final FoundrySystem system = new FoundrySystem(23);

        Setup(ResonanceRelay.Frequency f) {
            relay = new ResonanceRelay(f, 8, 5);
            circuit.getRelays().add(relay);
            room.setCircuit(circuit);
        }

        FoundrySystem.Events press() {
            return system.update(DT, room, player, state, true);
        }

        FoundrySystem.Events idle(double seconds) {
            FoundrySystem.Events last = null;
            for (double t = 0; t < seconds; t += DT) {
                last = system.update(DT, room, player, state, false);
            }
            return last;
        }

        <T extends Enemy> T place(T e, double dx, double dy) {
            e.setPosition(relay.getCenterX() + dx - e.getWidth() / 2.0, relay.getCenterY() + dy - e.getHeight() / 2.0);
            room.addEnemy(e);
            return e;
        }
    }

    @Test
    @DisplayName("CI01 — Relé ofensivo: pede a frequência certa; gasta Fúria, onda de impacto e metal cede mais que o resto")
    void offensive() {
        Setup s = new Setup(ResonanceRelay.Frequency.OFFENSIVE);
        assertTrue(FoundrySystem.nearestRelay(s.circuit, s.player) == s.relay, "jogador ao alcance do relé");
        BronzeWarden near = s.place(new BronzeWarden(0, 0, Difficulty.NORMAL), 60, 0);
        Skeleton bone = s.place(new Skeleton(0, 0, Difficulty.NORMAL), 0, 80);
        BronzeWarden far = s.place(new BronzeWarden(0, 0, Difficulty.NORMAL), FoundrySystem.WAVE_RADIUS + 60, 0);

        s.state.activate(ResonanceType.BLUE, 5); // frequência errada
        FoundrySystem.Events wrong = s.press();
        assertFalse(wrong.relayUsed());
        assertTrue(wrong.messages().get(0).contains("pede a frequência"), wrong.messages().toString());
        assertTrue(s.state.isActive(ResonanceType.BLUE), "nada é gasto quando o relé recusa");

        s.state.activate(ResonanceType.RED, 5);
        int nearHp = near.getHp();
        int farHp = far.getHp();
        FoundrySystem.Events ok = s.press();
        assertTrue(ok.relayUsed());
        assertFalse(ok.overload());
        assertFalse(s.state.isActive(ResonanceType.RED), "a Fúria foi gasta");
        assertTrue(s.state.isActive(ResonanceType.BLUE), "a outra frequência fica");
        assertTrue(near.getHp() < nearHp, "onda atinge quem está no raio");
        assertEquals(farHp, far.getHp(), "fora do raio, nada");
        assertEquals(1, ok.waves().size());
        assertEquals(FoundrySystem.OFFENSIVE_SECONDS, s.circuit.getOffensiveTimer(), 1e-9);
        assertEquals(FoundrySystem.METAL_WEAKNESS, FoundrySystem.weaknessFor(s.room, near), 1e-9);
        assertEquals(FoundrySystem.OTHER_WEAKNESS, FoundrySystem.weaknessFor(s.room, bone), 1e-9);
        assertEquals(ResonanceRelay.COOLDOWN, s.relay.getCooldown(), 1e-9);
        assertEquals(1, s.circuit.getActivations());

        // em recarga, recusa sem gastar
        s.state.activate(ResonanceType.RED, 5);
        FoundrySystem.Events cooling = s.press();
        assertFalse(cooling.relayUsed());
        assertTrue(s.state.isActive(ResonanceType.RED));
        s.idle(FoundrySystem.OFFENSIVE_SECONDS + 0.1);
        assertEquals(1.0, FoundrySystem.weaknessFor(s.room, near), 1e-9, "efeito ofensivo acaba");
    }

    @Test
    @DisplayName("CI02 — Relé de esquiva: máquinas a meia cadência e calor/correntes apagados")
    void dodge() {
        Setup s = new Setup(ResonanceRelay.Frequency.DODGE);
        s.circuit.getPresses().add(new ResonanceCircuit.Press(10, 7, 3.0, 0));
        Hazard heat = Hazard.heat(200, 200, 30, 0, 5, 6);
        Hazard snare = Hazard.snare(260, 200, 30, 0, 4);
        Hazard press = Hazard.press(300, 200, 30, 0.9, 10);
        s.room.getHazards().add(heat);
        s.room.getHazards().add(snare);
        s.room.getHazards().add(press);
        assertEquals(1.0, s.circuit.cadence(), 1e-9);
        s.state.activate(ResonanceType.BLUE, 5);
        assertTrue(s.press().relayUsed());
        assertEquals(0.5, s.circuit.cadence(), 1e-9);
        assertFalse(heat.isActive() && !heat.isExpired(), "calor desviado");
        assertFalse(snare.isActive() && !snare.isExpired(), "correntes soltas");
        assertFalse(press.isExpired(), "a prensa não é apagada pelo relé de esquiva");
        s.idle(FoundrySystem.CADENCE_SECONDS + 0.1);
        assertEquals(1.0, s.circuit.cadence(), 1e-9, "cadência volta ao normal");
    }

    @Test
    @DisplayName("CI03 — Relé defensivo: prensas paradas e guarda aberta só dos inimigos próximos")
    void defensive() {
        Setup s = new Setup(ResonanceRelay.Frequency.DEFENSIVE);
        s.circuit.getPresses().add(new ResonanceCircuit.Press(10, 7, 3.0, 0));
        BronzeWarden near = s.place(new BronzeWarden(0, 0, Difficulty.NORMAL), 70, 0);
        BronzeWarden far = s.place(new BronzeWarden(0, 0, Difficulty.NORMAL), FoundrySystem.EXPOSE_RADIUS + 80, 0);
        s.state.activate(ResonanceType.GRAY, 5);
        assertTrue(s.press().relayUsed());
        assertEquals(0.0, s.circuit.cadence(), 1e-9, "prensas paradas");
        assertTrue(near.isPostureExposed());
        assertFalse(far.isPostureExposed());
        // nenhuma prensa avisa nem bate enquanto o circuito está estabilizado
        s.idle(FoundrySystem.STABILIZE_SECONDS - 0.2);
        assertTrue(s.room.getHazards().stream().noneMatch(h -> h.getKind() == Hazard.Kind.PRESS));
        s.idle(4.0);
        assertTrue(s.room.getHazards().stream().anyMatch(h -> h.getKind() == Hazard.Kind.PRESS),
                "depois, as prensas voltam com aviso");
    }

    @Test
    @DisplayName("CI04 — Sobrecarga: habilidade preparada dobra o efeito e a consequência é anunciada e chega depois")
    void overload() {
        Setup s = new Setup(ResonanceRelay.Frequency.OFFENSIVE);
        s.state.prepare(ResonanceCombination.CRIMSON_RUPTURE, 6);
        FoundrySystem.Events ev = s.press();
        assertTrue(ev.relayUsed() && ev.overload());
        assertNull(s.state.getPrepared(), "a habilidade alimentou a sobrecarga");
        assertEquals(FoundrySystem.OFFENSIVE_SECONDS * 2, s.circuit.getOffensiveTimer(), 1e-9, "efeito em dobro");
        assertTrue(ev.messages().get(0).contains("SOBRECARGA") && ev.messages().get(0).contains("5 s"),
                "consequência anunciada: " + ev.messages());
        assertEquals(ResonanceCircuit.Overload.HEAT_BURST, s.circuit.getPendingOverload());
        long heatBefore = s.room.getHazards().stream().filter(h -> h.getKind() == Hazard.Kind.HEAT).count();
        s.idle(FoundrySystem.OVERLOAD_DELAY - 0.3);
        assertEquals(heatBefore, s.room.getHazards().stream().filter(h -> h.getKind() == Hazard.Kind.HEAT).count(),
                "nada antes do prazo anunciado");
        s.idle(0.5);
        assertTrue(s.room.getHazards().stream().filter(h -> h.getKind() == Hazard.Kind.HEAT).count() >= heatBefore + 6,
                "onda de calor em volta do relé");
        assertEquals(ResonanceCircuit.Overload.NONE, s.circuit.getPendingOverload());
        assertEquals(1, s.circuit.getOverloads());

        // defensiva: circuito instável depois (12 s; 6 s com a Armadura de Escória)
        for (boolean armor : new boolean[]{false, true}) {
            Setup d = new Setup(ResonanceRelay.Frequency.DEFENSIVE);
            if (armor) {
                d.player.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.SLAG_ARMOR));
            }
            d.state.prepare(ResonanceCombination.TITANIC_COLLAPSE, 6);
            assertTrue(d.press().overload());
            d.idle(FoundrySystem.STABILIZE_SECONDS * 2 + 0.1);
            assertTrue(d.circuit.isLocked());
            assertEquals(armor ? 6 : 12, d.circuit.getLockTimer(), 0.2);
            d.relay.trigger(0);
            d.state.activate(ResonanceType.GRAY, 5);
            FoundrySystem.Events locked = d.press();
            assertFalse(locked.relayUsed(), "circuito instável não responde");
            assertTrue(d.state.isActive(ResonanceType.GRAY), "e não gasta a frequência");
        }
    }

    @Test
    @DisplayName("CI05 — Placa de pressão: 1,5 s em cima para as prensas sem frequência; depois recarrega")
    void plate() {
        Setup s = new Setup(ResonanceRelay.Frequency.DEFENSIVE);
        Player p = s.player;
        int col = (int) Math.floor(p.getCenterX() / 32);
        int row = (int) Math.floor((p.getY() + p.getHeight() - 2) / 32);
        s.circuit.getPlates().add(new Point(col, row));
        s.idle(FoundrySystem.PLATE_HOLD - 0.2);
        assertEquals(0.0, s.circuit.getStabilizedTimer(), 1e-9, "ainda não");
        FoundrySystem.Events ev = s.idle(0.3);
        assertTrue(s.circuit.getStabilizedTimer() > 0, "prensas paradas pela placa");
        assertTrue(s.circuit.getStabilizedTimer() <= FoundrySystem.STABILIZE_SECONDS / 2 + 1e-9, "metade do relé");
        assertTrue(s.circuit.getPlateCooldown() > 0);
        assertEquals(0, s.circuit.getActivations(), "placa não conta como relé usado");
        assertTrue(ev != null);
    }

    @Test
    @DisplayName("CI06 — Amuleto do Relé: aceita qualquer frequência ativa e recarrega 30% mais rápido; Sino abafa o relé")
    void amulet() {
        Setup s = new Setup(ResonanceRelay.Frequency.DEFENSIVE);
        s.state.activate(ResonanceType.RED, 5);
        assertFalse(s.press().relayUsed(), "sem amuleto, Fúria não serve no relé defensivo");
        s.player.getInventory().forceEquip(ItemCatalog.equipment(ItemCatalog.RELAY_AMULET));
        assertTrue(s.player.wears(ItemCatalog.RELAY_AMULET));
        assertTrue(s.press().relayUsed());
        assertFalse(s.state.isActive(ResonanceType.RED), "gastou a frequência que havia");
        assertTrue(s.circuit.getStabilizedTimer() > 0, "efeito do relé (defensivo), não da frequência");
        assertEquals(ResonanceRelay.COOLDOWN * 0.7, s.relay.getCooldown(), 1e-9);

        Setup j = new Setup(ResonanceRelay.Frequency.OFFENSIVE);
        j.relay.jam(2);
        j.state.activate(ResonanceType.RED, 5);
        assertFalse(j.press().relayUsed(), "abafado pelo Sino");
        j.idle(2.1);
        assertTrue(j.press().relayUsed(), "a interferência passa sozinha");
    }
}
