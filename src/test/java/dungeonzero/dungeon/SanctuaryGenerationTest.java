package dungeonzero.dungeon;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Direction;
import dungeonzero.entities.pets.KomodoDragon;
import dungeonzero.shop.MerchantId;
import dungeonzero.utils.GameConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** S01–S04, S10 e N09/N11: geração do Santuário, acesso, mercadores e área do dragão-de-komodo. */
class SanctuaryGenerationTest {

    private static final int SEEDS = 120;
    private final DungeonGenerator generator = new DungeonGenerator();

    private Floor floor(int n, long seed) {
        return generator.generate(n, new Random(seed), Difficulty.NORMAL);
    }

    /** Salas alcançáveis a partir da inicial sem atravessar a sala proibida (null = nenhuma). */
    private static Set<Room> reachable(Floor floor, Room forbidden) {
        Set<Room> seen = new HashSet<>();
        Deque<Room> queue = new ArrayDeque<>();
        queue.add(floor.getStartRoom());
        seen.add(floor.getStartRoom());
        while (!queue.isEmpty()) {
            Room room = queue.poll();
            if (room == forbidden) {
                continue;
            }
            for (Door door : room.getDoors().values()) {
                if (seen.add(door.getTarget())) {
                    queue.add(door.getTarget());
                }
            }
        }
        return seen;
    }

    @Test
    @DisplayName("S01 — Todo andar tem exatamente um Santuário do Abismo, sem inimigos e já seguro")
    void generated() {
        for (long seed = 0; seed < SEEDS; seed++) {
            for (int n = 1; n <= 5; n++) {
                Floor f = floor(n, seed);
                long count = f.getRooms().stream().filter(r -> r.getType() == RoomType.SAFE_ZONE).count();
                assertEquals(1, count, "andar " + n + " seed " + seed);
                Room sz = f.getSafeZone();
                assertTrue(sz.getEnemies().isEmpty());
                assertTrue(sz.isCleared());
                assertFalse(sz.isLocked());
                assertFalse(sz.getType().isHostile());
                assertEquals("Santuário do Abismo", sz.getType().getDisplayName());
                assertEquals(1, sz.getDoors().size(), "beco sem saída, fora do caminho obrigatório");
                assertFalse(sz.getDoors().containsKey(Direction.UP), "a parede do fundo abriga as lojas");
                assertTrue(sz.getDoors().containsKey(Direction.DOWN), "entrada pela escadaria, como na imagem oficial");
            }
        }
    }

    @Test
    @DisplayName("S02 — Santuário alcançável e a porta leva a uma área livre até os três balcões")
    void accessible() {
        for (long seed = 0; seed < SEEDS; seed++) {
            Floor f = floor(1 + (int) (seed % 5), seed);
            Room sz = f.getSafeZone();
            assertTrue(reachable(f, null).contains(sz));
            Direction side = sz.getDoors().keySet().iterator().next();
            Point entry = Door.tilesFor(side).get(0);
            Set<Point> free = floodFree(sz, inner(entry, side));
            for (MerchantId id : MerchantId.values()) {
                var m = sz.getMerchant(id);
                Point service = new Point((int) (m.getInteractionX() / GameConfig.TILE_SIZE),
                        (int) (m.getInteractionY() / GameConfig.TILE_SIZE));
                assertTrue(free.contains(service), "balcão " + id + " acessível (seed " + seed + ")");
            }
        }
    }

    private static Point inner(Point doorTile, Direction side) {
        return new Point(doorTile.x - side.getDx(), doorTile.y - side.getDy());
    }

    private static Set<Point> floodFree(Room room, Point start) {
        Set<Point> seen = new HashSet<>();
        Deque<Point> q = new ArrayDeque<>();
        q.add(start);
        seen.add(start);
        while (!q.isEmpty()) {
            Point p = q.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                Point n = new Point(p.x + d[0], p.y + d[1]);
                if (n.x < 0 || n.y < 0 || n.x >= room.getCols() || n.y >= room.getRows()) {
                    continue;
                }
                if (!room.isSolid(n.x, n.y) && seen.add(n)) {
                    q.add(n);
                }
            }
        }
        return seen;
    }

    @Test
    @DisplayName("S03 — Chloe (esquerda), Luke (centro) e Chrys (direita) com placas no texto exato")
    void merchants() {
        Room sz = floor(2, 7).getSafeZone();
        assertEquals(3, sz.getMerchants().size());
        double chloe = sz.getMerchant(MerchantId.CHLOE).getCenterX();
        double luke = sz.getMerchant(MerchantId.LUKE).getCenterX();
        double chrys = sz.getMerchant(MerchantId.CHRYS).getCenterX();
        assertTrue(chloe < luke && luke < chrys);
        assertEquals("A Forja da Chloe", MerchantId.CHLOE.getShopName());
        assertEquals("O Caldeirão do Luke", MerchantId.LUKE.getShopName());
        assertEquals("O Ateliê da Chrys", MerchantId.CHRYS.getShopName());
        assertEquals(SanctuaryLayout.SIGN_CHLOE, MerchantId.CHLOE.getShopName());
        assertEquals(SanctuaryLayout.SIGN_LUKE, MerchantId.LUKE.getShopName());
        assertEquals(SanctuaryLayout.SIGN_CHRYS, MerchantId.CHRYS.getShopName());
        long signs = sz.getDecorations().stream().filter(d -> d.getSpriteKey().startsWith("sign_")).count();
        assertEquals(3, signs);
        assertNotNull(sz.getPet());
        // Cenário em camadas: vários elementos independentes, nenhum fundo único.
        assertTrue(sz.getDecorations().size() > 30);
        for (Decoration.Layer layer : Decoration.Layer.values()) {
            assertTrue(sz.getDecorations().stream().anyMatch(d -> d.getLayer() == layer));
        }
    }

    @Test
    @DisplayName("S04 — No andar 5 o Santuário é alcançável sem passar pela arena do chefe")
    void beforeBoss() {
        for (long seed = 0; seed < SEEDS; seed++) {
            Floor f = floor(5, seed);
            Room boss = f.getBossRoom();
            assertNotNull(boss);
            assertTrue(reachable(f, boss).contains(f.getSafeZone()), "seed " + seed);
            for (Door door : f.getSafeZone().getDoors().values()) {
                assertTrue(door.getTarget() != boss);
            }
        }
    }

    @Test
    @DisplayName("S05 — Inimigos não podem ser colocados no Santuário")
    void noEnemies() {
        Room sz = floor(1, 3).getSafeZone();
        assertThrows(IllegalStateException.class,
                () -> sz.addEnemy(new dungeonzero.entities.Skeleton(200, 300, Difficulty.NORMAL)));
        assertTrue(sz.getEnemies().isEmpty());
        assertTrue(sz.getProjectiles().isEmpty());
    }

    @Test
    @DisplayName("S10 — Progressão preservada: mesma seed gera o mesmo andar; saída/chefe continuam existindo")
    void progression() {
        for (long seed = 0; seed < 40; seed++) {
            for (int n = 1; n <= 5; n++) {
                Floor a = floor(n, seed);
                Floor b = floor(n, seed);
                assertEquals(a.getRooms().size(), b.getRooms().size());
                assertEquals(a.getSafeZone().getGridX(), b.getSafeZone().getGridX());
                assertEquals(a.getSafeZone().getGridY(), b.getSafeZone().getGridY());
                if (n < 5) {
                    assertNotNull(a.getExitRoom());
                    assertTrue(reachable(a, null).contains(a.getExitRoom()));
                } else {
                    assertNotNull(a.getBossRoom());
                }
                assertTrue(a.getCombatRoomCount() >= 1);
            }
        }
    }

    @Test
    @DisplayName("N09 — Dragão-de-komodo nunca sai da sua área (10 minutos simulados, com e sem jogador)")
    void petStaysInArea() {
        Room sz = floor(1, 11).getSafeZone();
        KomodoDragon pet = sz.getPet();
        var area = pet.getArea();
        Random random = new Random(5);
        double px = area.getCenterX();
        double py = area.getCenterY();
        for (int i = 0; i < 36_000; i++) {
            if (i % 600 == 0) {
                px = 32 + random.nextDouble() * 896;
                py = 224 + random.nextDouble() * 320;
            }
            pet.update(1 / 60.0, px, py);
            if (i % 997 == 0) {
                pet.interact(px);
            }
            assertTrue(pet.getX() >= area.getX() - 1e-9 && pet.getX() + pet.getWidth() <= area.getMaxX() + 1e-9);
            assertTrue(pet.getY() >= area.getY() - 1e-9 && pet.getY() + pet.getHeight() <= area.getMaxY() + 1e-9);
        }
    }

    @Test
    @DisplayName("N11 — O animal não é sólido e não separa a entrada de nenhum balcão")
    void petNeverBlocks() {
        Room sz = floor(3, 2).getSafeZone();
        KomodoDragon pet = sz.getPet();
        assertFalse(pet.isSolid());
        // Mesmo tratando a área inteira do animal como bloqueada, todos os balcões continuam acessíveis.
        var area = pet.getArea();
        Set<Point> blocked = new HashSet<>();
        int t = GameConfig.TILE_SIZE;
        for (int c = (int) (area.getX() / t); c <= (int) (area.getMaxX() / t); c++) {
            for (int r = (int) (area.getY() / t); r <= (int) (area.getMaxY() / t); r++) {
                blocked.add(new Point(c, r));
            }
        }
        Direction side = sz.getDoors().keySet().iterator().next();
        Point start = inner(Door.tilesFor(side).get(0), side);
        Set<Point> seen = new HashSet<>();
        Deque<Point> q = new ArrayDeque<>(java.util.List.of(start));
        seen.add(start);
        while (!q.isEmpty()) {
            Point p = q.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                Point n = new Point(p.x + d[0], p.y + d[1]);
                if (n.x >= 0 && n.y >= 0 && n.x < sz.getCols() && n.y < sz.getRows() && !sz.isSolid(n.x, n.y)
                        && !blocked.contains(n) && seen.add(n)) {
                    q.add(n);
                }
            }
        }
        for (MerchantId id : new MerchantId[]{MerchantId.CHLOE, MerchantId.LUKE}) {
            var m = sz.getMerchant(id);
            assertTrue(seen.contains(new Point((int) (m.getInteractionX() / t), (int) (m.getInteractionY() / t))));
        }
        // A Chrys é atendida em cima do tapete onde o animal fica: o ponto de atendimento continua livre mesmo com
        // o animal parado no lugar de descanso (a caixa dele não cobre o ponto, e ele não é sólido).
        var chrys = sz.getMerchant(MerchantId.CHRYS);
        Point service = new Point((int) (chrys.getInteractionX() / t), (int) (chrys.getInteractionY() / t));
        assertFalse(sz.isSolid(service.x, service.y));
        assertFalse(new java.awt.geom.Rectangle2D.Double(pet.getHomeX(), pet.getHomeY(), pet.getWidth(),
                pet.getHeight()).contains(chrys.getInteractionX(), chrys.getInteractionY()));
        Set<Point> free = new HashSet<>();
        Deque<Point> q2 = new ArrayDeque<>(java.util.List.of(start));
        free.add(start);
        while (!q2.isEmpty()) {
            Point p = q2.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                Point n = new Point(p.x + d[0], p.y + d[1]);
                if (n.x >= 0 && n.y >= 0 && n.x < sz.getCols() && n.y < sz.getRows() && !sz.isSolid(n.x, n.y)
                        && free.add(n)) {
                    q2.add(n);
                }
            }
        }
        assertTrue(free.contains(service));
    }
}
