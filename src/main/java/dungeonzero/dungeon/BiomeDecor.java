package dungeonzero.dungeon;

import dungeonzero.entities.Direction;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Cenário dos três biomas (1.4), por cima do que cada elenco já põe (corrupção e cristais das Cavernas, fornalhas e
 * engrenagens da Fundição). Regras:
 * <ul>
 *   <li>só decoração plana no chão (rachaduras, ossadas, musgo, selos, raízes, esporos, placas de circuito, metal
 *       incandescente) e decoração presa à face da parede de cima — nada que pareça sólido sem ser;</li>
 *   <li>nada na frente das portas, nos pontos de surgimento de inimigos nem em cima de áreas perigosas (a leitura do
 *       perigo vem primeiro);</li>
 *   <li>arenas de chefe ganham um anel do bioma em volta do centro; salas de tesouro, decoração mais rica;</li>
 *   <li>não mexe nos tiles: a conectividade e a colisão continuam as do layout. Usa um gerador próprio da sala
 *       (derivado da forma da sala e da posição dela no andar), então não consome o gerador da partida — a
 *       mesma seed gera o mesmo andar e os salvamentos antigos continuam batendo.</li>
 * </ul>
 */
public final class BiomeDecor {

    static final int T = dungeonzero.utils.GameConfig.TILE_SIZE;

    private BiomeDecor() {
    }

    /** Variante de arte do obstáculo ('O') pela posição (determinística). */
    public static int pillarVariant(int col, int row) {
        return Math.floorMod(col * 7 + row * 13 + col * row, 4);
    }

    /** Chave do sprite do obstáculo no bioma. */
    public static String pillarKey(Biome biome, int col, int row) {
        String tag = switch (biome) {
            case CRYPTS -> "crypt";
            case CAVERNS -> "cave";
            case FOUNDRY -> "fdy";
        };
        return "pillar_" + tag + "_" + pillarVariant(col, row);
    }

    static long seedFor(Room room, int floor) {
        return Objects.hash(floor, room.getGridX(), room.getGridY(), room.getCols(), room.getRows(),
                room.getEnemySpawnTiles(), room.getType());
    }

    public static void decorate(Room room, int floor) {
        RoomType type = room.getType();
        if (type == RoomType.SAFE_ZONE) {
            return; // o Santuário (mercadores) tem cenário próprio
        }
        Random random = new Random(seedFor(room, floor));
        Biome biome = Biome.of(floor);
        List<Point> free = freeFloor(room);
        String[] floorKeys = switch (biome) {
            case CRYPTS -> new String[]{"crypt_crack", "crypt_bones", "crypt_moss", "crypt_crack"};
            case CAVERNS -> new String[]{"cave_roots", "cave_shards", "cave_roots"};
            case FOUNDRY -> new String[]{"fdy_scorch", "fdy_circuit", "fdy_scorch"};
        };
        int decals = (type == RoomType.TREASURE ? 6 : 4) + random.nextInt(3);
        for (int i = 0; i < decals && !free.isEmpty(); i++) {
            Point p = free.remove(random.nextInt(free.size()));
            String key = floorKeys[random.nextInt(floorKeys.length)];
            room.addDecoration(Decoration.still(key, p.x * T, p.y * T, Decoration.Layer.FLOOR, 0));
            free.removeIf(q -> Math.abs(q.x - p.x) <= 1 && Math.abs(q.y - p.y) <= 1);
        }
        // animados: esporos dourados (Cavernas) e metal incandescente (Fundição) — 1 ou 2 por sala
        if (biome != Biome.CRYPTS) {
            int animated = 1 + random.nextInt(2);
            for (int i = 0; i < animated && !free.isEmpty(); i++) {
                Point p = free.remove(random.nextInt(free.size()));
                room.addDecoration(biome == Biome.CAVERNS
                        ? new Decoration("cave_spores", 3, 2.5, p.x * T, p.y * T, Decoration.Layer.FLOOR, 0,
                        new Decoration.Light(16, 18, 40, 0.35, 0xFFD25C))
                        : new Decoration("fdy_ingots", 2, 1.5, p.x * T, p.y * T, Decoration.Layer.FLOOR, 0,
                        new Decoration.Light(16, 22, 46, 0.55, 0xFF8A30)));
            }
        }
        // parede de cima: trepadeiras e nichos com estátua; raízes penduradas; correntes
        String[] wallKeys = switch (biome) {
            case CRYPTS -> new String[]{"crypt_vines", "crypt_niche"};
            case CAVERNS -> new String[]{"cave_hanging_roots"};
            case FOUNDRY -> new String[]{"fdy_chains"};
        };
        int lastCol = -10;
        int placed = 0;
        for (int col = 2; col < room.getCols() - 3 && placed < 3; col++) {
            if (!room.getTile(col, 1).isWall() || room.getTile(col, 2) != Tile.FLOOR || col - lastCol < 4
                    || Math.abs(col - room.getCols() / 2) <= 2 || wallTaken(room, col) || random.nextDouble() < 0.6) {
                continue;
            }
            room.addDecoration(Decoration.still(wallKeys[random.nextInt(wallKeys.length)], col * T, T,
                    Decoration.Layer.WALL, 0));
            lastCol = col;
            placed++;
        }
        if (type == RoomType.BOSS) {
            ring(room, biome);
        } else if (biome == Biome.CRYPTS && !free.isEmpty() && random.nextDouble() < 0.5) {
            Point p = free.get(random.nextInt(free.size())); // selo de ressonância apagado no chão
            room.addDecoration(Decoration.still("crypt_seal", p.x * T, p.y * T, Decoration.Layer.FLOOR, 0));
        }
    }

    /** Arena: anel de selos/placas/estilhaços em volta do centro (diferencia a arena das salas comuns). */
    private static void ring(Room room, Biome biome) {
        String key = switch (biome) {
            case CRYPTS -> "crypt_seal";
            case CAVERNS -> "cave_shards";
            case FOUNDRY -> "fdy_circuit";
        };
        double cx = room.getCols() / 2.0;
        double cy = room.getRows() / 2.0;
        for (int i = 0; i < 8; i++) {
            double a = i / 8.0 * Math.PI * 2;
            int col = (int) Math.round(cx + Math.cos(a) * room.getCols() * 0.3 - 0.5);
            int row = (int) Math.round(cy + Math.sin(a) * room.getRows() * 0.28 - 0.5);
            if (room.getTile(col, row) == Tile.FLOOR) {
                room.addDecoration(Decoration.still(key, col * T, row * T, Decoration.Layer.FLOOR, 0));
            }
        }
    }

    private static boolean wallTaken(Room room, int col) {
        for (Decoration d : room.getDecorations()) {
            if (d.getLayer() == Decoration.Layer.WALL && Math.abs(d.getX() - col * T) < 3 * T) {
                return true;
            }
        }
        return false;
    }

    /** Piso livre: longe das bordas e das portas, fora dos surgimentos de inimigos e das áreas perigosas. */
    static List<Point> freeFloor(Room room) {
        List<Point> doors = new ArrayList<>();
        for (Direction side : room.getDoors().keySet()) {
            doors.addAll(Door.tilesFor(side));
        }
        List<Point> out = new ArrayList<>();
        for (int row = 3; row < room.getRows() - 2; row++) {
            for (int col = 2; col < room.getCols() - 2; col++) {
                if (room.getTile(col, row) != Tile.FLOOR) {
                    continue;
                }
                Point p = new Point(col, row);
                if (room.getEnemySpawnTiles().contains(p)) {
                    continue;
                }
                boolean nearDoor = false;
                for (Point d : doors) {
                    nearDoor |= Math.abs(d.x - col) <= 2 && Math.abs(d.y - row) <= 2;
                }
                boolean hazard = false;
                for (Hazard h : room.getHazards()) {
                    hazard |= Math.hypot(h.getX() - (col * T + T / 2.0), h.getY() - (row * T + T / 2.0))
                            < h.getRadius() + T;
                }
                if (!nearDoor && !hazard) {
                    out.add(p);
                }
            }
        }
        return out;
    }
}
