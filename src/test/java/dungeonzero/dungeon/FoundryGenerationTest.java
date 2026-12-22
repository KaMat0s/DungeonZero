package dungeonzero.dungeon;

import dungeonzero.entities.Enemy;
import dungeonzero.entities.foundry.Axioma;
import dungeonzero.entities.foundry.MercuryMirror;
import dungeonzero.entities.foundry.Varkos;
import dungeonzero.systems.LevelSystem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** FG01–FG05: geração da Fundição das Frequências (andares 21–30). */
class FoundryGenerationTest {

    private final DungeonGenerator generator = new DungeonGenerator();
    private final LevelSystem levels = new LevelSystem();

    private Floor floor(int n, long seed) {
        return generator.generate(n, new Random(seed), levels.difficultyFor(n));
    }

    private static final Point[] APPROACHES = {new Point(14, 2), new Point(15, 2), new Point(14, 17),
            new Point(15, 17), new Point(1, 9), new Point(1, 10), new Point(28, 9), new Point(28, 10)};

    /** Tiles alcançáveis a pé a partir de (col,row), com relés e metal fundido sólidos. */
    private static Set<Point> reach(Room room, Point from) {
        Set<Point> seen = new HashSet<>();
        Deque<Point> open = new ArrayDeque<>();
        open.add(from);
        seen.add(from);
        while (!open.isEmpty()) {
            Point p = open.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                Point q = new Point(p.x + d[0], p.y + d[1]);
                if (q.x <= 0 || q.y <= 1 || q.x >= room.getCols() - 1 || q.y >= room.getRows() - 1
                        || seen.contains(q) || room.getTile(q.x, q.y).isSolid() || room.hasObjectAt(q.x, q.y)) {
                    continue;
                }
                seen.add(q);
                open.add(q);
            }
        }
        return seen;
    }

    @Test
    @DisplayName("FG01 — Layouts da Fundição: portas ligadas entre si e a todos os mecanismos, com relés sólidos")
    void layoutsConnected() {
        List<String[]> layouts = new ArrayList<>(RoomLayouts.FOUNDRY_COMBAT_LAYOUTS);
        layouts.add(RoomLayouts.FOUNDRY_EVENT);
        layouts.add(RoomLayouts.FOUNDRY_PRESS_ARENA);
        layouts.add(RoomLayouts.FOUNDRY_CORE_ARENA);
        for (String[] layout : layouts) {
            Room room = Room.fromLayout(RoomType.COMBAT, layout);
            FoundryRoster.INSTANCE.dress(room, 27, new Random(4));
            Set<Point> r = reach(room, APPROACHES[0]);
            for (Point a : APPROACHES) {
                assertTrue(r.contains(a), "porta " + a + " alcançável");
            }
            for (char m : "123kxv".toCharArray()) {
                for (Point p : room.getMarkers(m)) {
                    boolean adjacent = r.contains(p) || r.contains(new Point(p.x, p.y + 1))
                            || r.contains(new Point(p.x, p.y - 1)) || r.contains(new Point(p.x + 1, p.y))
                            || r.contains(new Point(p.x - 1, p.y));
                    assertTrue(adjacent, "mecanismo '" + m + "' em " + p + " acessível");
                }
            }
            for (Point e : room.getEnemySpawnTiles()) {
                assertTrue(r.contains(e), "surgimento de inimigo em " + e + " ligado às portas");
            }
        }
    }

    @Test
    @DisplayName("FG02 — Andares 21–30 geram com circuitos, todas as salas alcançáveis e só o elenco da Fundição")
    void floorsGenerate() {
        Set<String> species = new HashSet<>();
        for (int n = 21; n <= 30; n++) {
            for (long seed = 1; seed <= 4; seed++) {
                Floor f = floor(n, seed * 31 + n);
                assertEquals(Biome.FOUNDRY, Biome.of(n));
                int circuits = 0;
                for (Room room : f.getRooms()) {
                    circuits += room.getCircuit() != null ? 1 : 0;
                    for (Enemy e : room.getEnemies()) {
                        if (!e.isBoss()) {
                            String pkg = e.getClass().getPackageName();
                            assertTrue(pkg.endsWith(".foundry"), e.getName() + " no andar " + n);
                            species.add(e.getClass().getSimpleName());
                            if (n <= 25) {
                                assertFalse(e instanceof MercuryMirror, "Espelho só depois do 25");
                            }
                        }
                    }
                }
                assertTrue(circuits >= 1, "andar " + n + " com circuito");
            }
        }
        assertEquals(8, species.size(), "as oito espécies aparecem: " + species);
    }

    @Test
    @DisplayName("FG03 — Varkos no 25 (arena das prensas, com escada) e Axioma no 30 (arena do núcleo, sem escada)")
    void bosses() {
        Floor f25 = floor(25, 7);
        Room a25 = f25.getBossRoom();
        assertNotNull(a25);
        assertTrue(a25.getEnemies().get(0) instanceof Varkos);
        assertTrue(f25.hasExit());
        assertTrue(a25.getMarkers('p').size() >= 6, "arena com prensas integradas");
        Floor f30 = floor(30, 7);
        Room a30 = f30.getBossRoom();
        assertTrue(a30.getEnemies().get(0) instanceof Axioma);
        assertFalse(f30.hasExit(), "o 30 termina em Axioma");
        assertNotNull(a30.getCircuit(), "relés da arena");
        assertEquals(3, a30.getCircuit().getRelays().size());
        assertFalse(a30.getMarkers('k').isEmpty(), "placa de pressão: vulnerabilidade sem ressonância");
    }

    @Test
    @DisplayName("FG04 — Mesma seed gera a mesma Fundição (circuitos, prensas e inimigos)")
    void deterministic() {
        for (int n : new int[]{21, 26, 30}) {
            Floor a = floor(n, 99);
            Floor b = floor(n, 99);
            assertEquals(a.getRooms().size(), b.getRooms().size());
            for (int i = 0; i < a.getRooms().size(); i++) {
                Room ra = a.getRooms().get(i);
                Room rb = b.getRooms().get(i);
                assertEquals(ra.getLayoutName(), rb.getLayoutName());
                assertEquals(ra.getEnemies().size(), rb.getEnemies().size());
                for (int k = 0; k < ra.getEnemies().size(); k++) {
                    assertEquals(ra.getEnemies().get(k).getClass(), rb.getEnemies().get(k).getClass());
                }
                if (ra.getCircuit() != null) {
                    assertEquals(ra.getCircuit().getPresses().size(), rb.getCircuit().getPresses().size());
                    for (int k = 0; k < ra.getCircuit().getPresses().size(); k++) {
                        assertEquals(ra.getCircuit().getPresses().get(k).getTimer(),
                                rb.getCircuit().getPresses().get(k).getTimer(), 1e-12);
                    }
                }
            }
        }
    }

    @Test
    @DisplayName("FG05 — Prensas sincronizadas a partir do 26 (mesma cadência, fases alternadas); Santuário sem mecanismos")
    void pressSync() {
        Room r = Room.fromLayout(RoomType.COMBAT, RoomLayouts.FOUNDRY_PRESSES);
        FoundryRoster.INSTANCE.dress(r, 27, new Random(5));
        List<ResonanceCircuit.Press> presses = r.getCircuit().getPresses();
        assertTrue(presses.size() >= 2);
        for (ResonanceCircuit.Press p : presses) {
            assertEquals(presses.get(0).getPeriod(), p.getPeriod(), 1e-9);
        }
        Room sanctuary = SanctuaryLayout.create(new Random(5));
        FoundryRoster.INSTANCE.dress(sanctuary, 27, new Random(5));
        assertEquals(null, sanctuary.getCircuit());
    }

    @Test
    @DisplayName("FG06 — Diretor de encontros: ajuste limitado e anunciado, com espécie favorável; sem confiança, nada")
    void encounterDirector() {
        assertTrue(EncounterDirector.plan(0.9, 0.1, 0.1, 0.1, 0.2, 10).isNeutral(), "pouca confiança");
        assertTrue(EncounterDirector.plan(0.9, 0.1, 0.1, 0.1, 0.9, 1).isNeutral(), "poucos combates");
        EncounterDirector.Plan p = EncounterDirector.plan(0.1, 0.9, 0.2, 0.1, 0.9, 10);
        assertFalse(p.isNeutral());
        assertNotNull(p.notice());
        int boosted = 0;
        for (double v : p.species()) {
            assertTrue(v >= 1.0 && v <= EncounterDirector.COUNTER);
            boosted += v > 1 ? 1 : 0;
        }
        assertEquals(2, boosted, "uma contrajogada e uma espécie favorável");
        EncounterDirector.Plan back = EncounterDirector.Plan.decode(p.encode());
        assertEquals(p.notice(), back.notice());
        // Espécie fora do andar continua fora (Espelho no 21)
        double[] all = new double[8];
        java.util.Arrays.fill(all, 1.5);
        Random r0 = new Random(1);
        for (int i = 0; i < 2000; i++) {
            assertTrue(FoundryRoster.roll(21, r0, all) != FoundryRoster.Species.MIRROR);
        }
        // Efeito medido: contrajogada aparece mais com o plano (mesmas seeds)
        int with = 0;
        int without = 0;
        Random ra = new Random(2);
        Random rb = new Random(2);
        double[] none = new double[8];
        java.util.Arrays.fill(none, 1.0);
        for (int i = 0; i < 8000; i++) {
            with += FoundryRoster.roll(27, ra, p.species()) == FoundryRoster.Species.PRESSER ? 1 : 0;
            without += FoundryRoster.roll(27, rb, none) == FoundryRoster.Species.PRESSER ? 1 : 0;
        }
        assertTrue(with > without, with + " > " + without);
        assertTrue(with < without * 1.6, "aumento limitado");
    }
}
