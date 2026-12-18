package dungeonzero.dungeon;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Direction;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.caverns.CorruptedGoblin;
import dungeonzero.entities.caverns.CorruptedGolem;
import dungeonzero.entities.caverns.CorruptedKnight;
import dungeonzero.entities.caverns.CorruptedSkeleton;
import dungeonzero.entities.caverns.CorruptedSlime;
import dungeonzero.entities.caverns.CorruptedStalker;
import dungeonzero.entities.caverns.CrystalBug;
import dungeonzero.entities.caverns.CrystalCrawler;
import dungeonzero.entities.caverns.CrystalSentinel;
import dungeonzero.entities.caverns.VoidCaster;
import dungeonzero.utils.Balance;
import dungeonzero.utils.GameConfig;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * População e cenário das salas de combate das Cavernas da Corrupção (andares 6 a 20).
 * <ul>
 *   <li>Inimigos comuns (Corrupted Slime/Skeleton/Goblin, Crystal Bug, Corrupted Golem) desde o 6º andar;</li>
 *   <li>inimigos importantes entram aos poucos: Crawler (6), Knight e Void Caster (7), Stalker (8),
 *       Sentinel (9), e ganham peso com o andar;</li>
 *   <li>regiões contaminadas (corrupção) no chão: 1 a 3 por sala, crescendo com o andar;</li>
 *   <li>cristais e cogumelos luminosos como cenário (não bloqueiam a passagem).</li>
 * </ul>
 * As Criptas (andares 1 a 5) não passam por aqui.
 */
public final class CavernRoster {

    private static final int T = GameConfig.TILE_SIZE;

    /** Espécie, andar de entrada, peso inicial e ganho de peso por andar. */
    private record Entry(String id, int minFloor, double weight, double growth) {
    }

    private static final List<Entry> ROSTER = List.of(
            new Entry("slime", 6, 1.0, -0.03),
            new Entry("skeleton", 6, 1.1, 0.0),
            new Entry("goblin", 6, 0.9, 0.0),
            new Entry("bug", 6, 0.55, 0.0),
            new Entry("golem", 6, 0.45, 0.03),
            new Entry("crawler", 6, 0.35, 0.03),
            new Entry("knight", 7, 0.3, 0.04),
            new Entry("caster", 7, 0.3, 0.035),
            new Entry("stalker", 8, 0.3, 0.035),
            new Entry("sentinel", 9, 0.22, 0.03));

    private CavernRoster() {
    }

    /** Peso da espécie no andar (0 se ainda não liberada). */
    static double weight(String id, int floor) {
        for (Entry e : ROSTER) {
            if (e.id().equals(id)) {
                return floor < e.minFloor() ? 0 : Math.max(0.1, e.weight() + e.growth() * (floor - e.minFloor()));
            }
        }
        throw new IllegalArgumentException("Espécie desconhecida: " + id);
    }

    /** Sorteia e cria um inimigo das Cavernas para o andar. */
    public static Enemy create(int floor, Random random, Difficulty difficulty, double x, double y) {
        double total = 0;
        for (Entry e : ROSTER) {
            total += weight(e.id(), floor);
        }
        double roll = random.nextDouble() * total;
        String chosen = ROSTER.get(0).id();
        for (Entry e : ROSTER) {
            roll -= weight(e.id(), floor);
            if (roll < 0) {
                chosen = e.id();
                break;
            }
        }
        return switch (chosen) {
            case "slime" -> new CorruptedSlime(x, y, difficulty);
            case "skeleton" -> new CorruptedSkeleton(x, y, difficulty);
            case "goblin" -> new CorruptedGoblin(x, y, difficulty);
            case "bug" -> new CrystalBug(x, y, difficulty);
            case "golem" -> new CorruptedGolem(x, y, difficulty);
            case "crawler" -> new CrystalCrawler(x, y, difficulty);
            case "knight" -> new CorruptedKnight(x, y, difficulty);
            case "caster" -> new VoidCaster(x, y, difficulty);
            case "stalker" -> new CorruptedStalker(x, y, difficulty);
            case "sentinel" -> new CrystalSentinel(x, y, difficulty);
            default -> throw new IllegalStateException(chosen);
        };
    }

    /** Regiões contaminadas e cenário da sala de combate. */
    public static void decorate(Room room, int floor, Random random) {
        int[] range = patchRange();
        int patches = Math.min(range[1], range[0] + (floor - 6) / 5);
        List<Point> free = freeFloor(room);
        for (int i = 0; i < patches && !free.isEmpty(); i++) {
            Point p = free.remove(random.nextInt(free.size()));
            double radius = 30 + random.nextInt(18);
            room.getHazards().add(Hazard.patch(p.x * T + T / 2.0, p.y * T + T / 2.0, radius));
            free.removeIf(q -> Math.abs(q.x - p.x) <= 3 && Math.abs(q.y - p.y) <= 3);
        }
        // Cristais na face da parede de cima e cogumelos nos cantos: só cenário.
        int crystals = 2 + random.nextInt(3);
        for (int i = 0; i < crystals; i++) {
            int col = 2 + random.nextInt(room.getCols() - 4);
            if (room.getTile(col, 1) == Tile.WALL && room.getTile(col, 2) == Tile.FLOOR
                    && Math.abs(col - room.getCols() / 2) > 2) {
                room.addDecoration(new Decoration("cave_wall_crystal", 1, 0, col * T, T, Decoration.Layer.WALL,
                        0, new Decoration.Light(16, 18, 54, 0.55, 0xB45CFF)));
            }
        }
        int mushrooms = 1 + random.nextInt(2);
        for (int i = 0; i < mushrooms && !free.isEmpty(); i++) {
            Point p = free.get(random.nextInt(free.size()));
            if (isCorner(room, p)) {
                room.addDecoration(new Decoration("cave_mushroom", 1, 0, p.x * T, p.y * T,
                        Decoration.Layer.FLOOR, 0, new Decoration.Light(16, 14, 44, 0.45, 0x5CB8FF)));
                free.remove(p);
            }
        }
    }

    private static int[] patchRange() {
        String[] f = Balance.get().fields("corruption.patches", 2);
        return new int[]{Integer.parseInt(f[0].trim()), Integer.parseInt(f[1].trim())};
    }

    /** Piso livre longe das portas e das bordas (onde perigos e cenário podem ficar). */
    private static List<Point> freeFloor(Room room) {
        List<Point> out = new ArrayList<>();
        for (int row = 3; row < room.getRows() - 3; row++) {
            for (int col = 3; col < room.getCols() - 3; col++) {
                if (room.getTile(col, row) != Tile.FLOOR) {
                    continue;
                }
                boolean nearDoor = false;
                for (Direction side : room.getDoors().keySet()) {
                    for (Point d : Door.tilesFor(side)) {
                        if (Math.abs(d.x - col) <= 4 && Math.abs(d.y - row) <= 4) {
                            nearDoor = true;
                        }
                    }
                }
                if (!nearDoor && !room.getEnemySpawnTiles().contains(new Point(col, row))) {
                    out.add(new Point(col, row));
                }
            }
        }
        return out;
    }

    private static boolean isCorner(Room room, Point p) {
        int walls = 0;
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            if (room.getTile(p.x + d[0], p.y + d[1]).isWall()) {
                walls++;
            }
        }
        return walls >= 1;
    }
}
