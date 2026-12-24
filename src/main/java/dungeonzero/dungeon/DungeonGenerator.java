package dungeonzero.dungeon;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Direction;
import dungeonzero.items.Chest;
import dungeonzero.items.LootLuck;
import dungeonzero.items.LootTable;
import dungeonzero.entities.EliteModifier;
import dungeonzero.entities.caverns.CrystalBug;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.GoblinArcher;
import dungeonzero.entities.Skeleton;
import dungeonzero.entities.Slime;
import dungeonzero.utils.Balance;
import dungeonzero.utils.GameConfig;

import java.awt.Point;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Gera um andar como grafo de salas em uma grade lógica:
 * <ol>
 *   <li>cresce uma árvore a partir da sala inicial (toda sala é alcançável por construção);</li>
 *   <li>adiciona até {@value #MAX_EXTRA_EDGES} conexões extras entre salas vizinhas (ciclos);</li>
 *   <li>define como saída a sala mais distante da inicial (busca em largura);</li>
 *   <li>aplica layouts pré-construídos, abre as portas e posiciona os inimigos;</li>
 *   <li>acrescenta o Santuário do Abismo ({@link SafeZoneGenerator}) como sala extra, ligada a uma sala que não é
 *       a saída nem a arena do chefe.</li>
 * </ol>
 * No andar final não há sala de saída: a campanha termina no chefe. O Santuário é sorteado depois de todo o resto,
 * com o mesmo gerador. Ele sempre fica acima da sala vizinha (entrada por baixo, como na imagem oficial); se o
 * andar sorteado não tiver espaço para isso, o andar inteiro é sorteado de novo (sem quebrar o determinismo).
 */
public class DungeonGenerator {

    /** Proteção contra azar da partida (compartilhada com os drops de inimigos); null = sem proteção. */
    private LootLuck luck;

    public void setLuck(LootLuck luck) {
        this.luck = luck;
    }

    private static final int MAX_EXTRA_EDGES = 2;
    private static final int MAX_ATTEMPTS = 64;
    private static final double EXTRA_EDGE_CHANCE = 0.35;
    private static final int T = GameConfig.TILE_SIZE;

    /**
     * @param floorNumber andar (1 ao último andar previsto no balanceamento)
     * @param random      gerador da partida (determina o resultado para uma mesma seed)
     * @param difficulty  multiplicadores aplicados aos inimigos comuns
     */
    private double[] eventBias;
    private double[] speciesBias;

    /** Multiplicadores por espécie da Fundição (diretor de encontros), ou null. */
    public void setSpeciesBias(double[] bias) {
        this.speciesBias = bias == null ? null : bias.clone();
    }

    /** Pesos dos tipos de evento de decisão para os próximos andares (memória da masmorra), ou null. */
    public void setEventBias(double[] bias) {
        this.eventBias = bias == null ? null : bias.clone();
    }

    public double[] getEventBias() {
        return eventBias == null ? null : eventBias.clone();
    }

    public Floor generate(int floorNumber, Random random, Difficulty difficulty) {
        if (floorNumber < 1 || floorNumber > Balance.get().getMaxFloors()) {
            throw new IllegalArgumentException("Andar inválido: " + floorNumber);
        }
        // Raro: nenhuma sala (fora a saída) tem o espaço de cima livre para o Santuário. O andar é sorteado de
        // novo com o mesmo gerador, então o resultado continua determinado pela seed.
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            Floor floor = attempt(floorNumber, random, difficulty);
            if (floor != null) {
                return floor;
            }
        }
        throw new IllegalStateException("Não foi possível posicionar o Santuário no andar " + floorNumber);
    }

    private Floor attempt(int floorNumber, Random random, Difficulty difficulty) {
        // Andar de chefe (5, 10, 15, 20): a sala mais distante é a arena. Só no último andar da campanha ela não
        // tem escadaria (derrotar o chefe encerra a partida).
        boolean finalFloor = BossSchedule.isBossFloor(floorNumber) && BossSchedule.bossFor(floorNumber).isPresent();
        boolean lastFloor = floorNumber >= GameConfig.FINAL_FLOOR;
        boolean foundry = Biome.of(floorNumber) == Biome.FOUNDRY;
        int roomCount = finalFloor ? GameConfig.MIN_ROOMS_PER_FLOOR
                : GameConfig.MIN_ROOMS_PER_FLOOR
                + random.nextInt(GameConfig.MAX_ROOMS_PER_FLOOR - GameConfig.MIN_ROOMS_PER_FLOOR + 1);

        List<Point> cells = new ArrayList<>();
        Map<Point, List<Point>> adjacency = new LinkedHashMap<>();
        growTree(roomCount, random, cells, adjacency);
        addExtraEdges(random, adjacency);

        Point startCell = cells.get(0);
        Map<Point, Integer> distance = bfsDistances(startCell, adjacency);
        Point exitCell = farthest(cells, distance);

        Point treasureCell = null;
        Point specialCell = null;
        List<Point> middle = new ArrayList<>(cells);
        middle.remove(startCell);
        middle.remove(exitCell);
        if (middle.size() >= 3) {
            treasureCell = pickTreasureCell(middle, adjacency, random);
            middle.remove(treasureCell);
            if (middle.size() >= 3 || finalFloor) {
                specialCell = middle.get(random.nextInt(middle.size()));
            }
        }

        Map<Point, Room> rooms = new HashMap<>();
        List<Room> roomList = new ArrayList<>();
        Room exitRoom = null;
        for (Point cell : cells) {
            Room room;
            if (cell.equals(startCell)) {
                room = RoomLayouts.createStartRoom();
            } else if (cell.equals(exitCell) && !finalFloor) {
                room = RoomLayouts.createExitRoom();
                exitRoom = room;
            } else if (cell.equals(exitCell) && foundry) {
                room = RoomLayouts.createFoundryBossRoom(floorNumber, !lastFloor);
                if (!lastFloor) {
                    exitRoom = room;
                }
            } else if (cell.equals(exitCell)) {
                room = lastFloor ? RoomLayouts.createBossRoom() : RoomLayouts.createBossRoomWithStairs();
                if (!lastFloor) {
                    exitRoom = room;
                }
            } else if (cell.equals(treasureCell)) {
                room = RoomLayouts.createTreasureRoom();
                for (Chest chest : room.getChests()) {
                    LootTable.fillChest(chest, floorNumber, random, luck);
                }
            } else if (cell.equals(specialCell)) {
                room = foundry ? RoomLayouts.createFoundryEventRoom() : RoomLayouts.createSpecialRoom();
            } else {
                room = RoomLayouts.createCombatRoom(random, Biome.of(floorNumber));
            }
            room.setGridPosition(cell.x, cell.y);
            if (foundry && !room.getMarkers('x').isEmpty()) {
                room.setEvent(DecisionEvent.create(floorNumber, random, room.getMarkers('x'), eventBias));
            }
            BiomeRoster dresser = rosterFor(Biome.of(floorNumber));
            if (dresser != null) {
                dresser.dress(room, floorNumber, random); // cenário e mecanismos de todas as salas do bioma
            }
            if (Biome.of(floorNumber) == Biome.CRYPTS && room.getType() == RoomType.COMBAT) {
                CryptSeal.place(room, floorNumber, cell.x, cell.y); // sorteio próprio: não muda o resto do andar
            }
            rooms.put(cell, room);
            roomList.add(room);
        }

        for (Map.Entry<Point, List<Point>> entry : adjacency.entrySet()) {
            Point a = entry.getKey();
            for (Point b : entry.getValue()) {
                Direction side = directionBetween(a, b);
                // Cada aresta aparece nos dois sentidos; conecta apenas uma vez.
                if (side == Direction.RIGHT || side == Direction.DOWN) {
                    Room.connect(rooms.get(a), side, rooms.get(b));
                }
            }
        }

        for (Room room : roomList) {
            if (room.getType() == RoomType.COMBAT) {
                populate(room, floorNumber, random, difficulty);
            } else if (room.getType() == RoomType.BOSS) {
                Point tile = room.getEnemySpawnTiles().get(0);
                room.addEnemy(BossSchedule.create(floorNumber, tile.x * T + T / 2.0 - 14, tile.y * T + T / 2.0 - 10)
                        .orElseThrow());
            }
        }
        for (Room room : roomList) {
            BiomeDecor.decorate(room, floorNumber); // 1.4: cenário do bioma (gerador próprio de cada sala)
        }
        Room sanctuary = SafeZoneGenerator.attach(cells, rooms, exitCell, random);
        if (sanctuary == null) {
            return null;
        }
        roomList.add(sanctuary);
        return new Floor(floorNumber, roomList, rooms.get(startCell), exitRoom);
    }

    private void growTree(int roomCount, Random random, List<Point> cells, Map<Point, List<Point>> adjacency) {
        Point origin = new Point(0, 0);
        cells.add(origin);
        adjacency.put(origin, new ArrayList<>());
        Direction[] directions = Direction.values();
        while (cells.size() < roomCount) {
            Point from = cells.get(random.nextInt(cells.size()));
            Direction dir = directions[random.nextInt(directions.length)];
            Point to = new Point(from.x + dir.getDx(), from.y + dir.getDy());
            if (adjacency.containsKey(to)) {
                continue;
            }
            cells.add(to);
            adjacency.put(to, new ArrayList<>());
            adjacency.get(from).add(to);
            adjacency.get(to).add(from);
        }
    }

    private void addExtraEdges(Random random, Map<Point, List<Point>> adjacency) {
        List<Point[]> candidates = new ArrayList<>();
        for (Point a : adjacency.keySet()) {
            Point right = new Point(a.x + 1, a.y);
            Point down = new Point(a.x, a.y + 1);
            for (Point b : new Point[]{right, down}) {
                if (adjacency.containsKey(b) && !adjacency.get(a).contains(b)) {
                    candidates.add(new Point[]{a, b});
                }
            }
        }
        Collections.shuffle(candidates, random);
        int added = 0;
        for (Point[] pair : candidates) {
            if (added >= MAX_EXTRA_EDGES) {
                break;
            }
            if (random.nextDouble() < EXTRA_EDGE_CHANCE) {
                adjacency.get(pair[0]).add(pair[1]);
                adjacency.get(pair[1]).add(pair[0]);
                added++;
            }
        }
    }

    /** Distância (em salas) de cada célula até a origem. */
    static Map<Point, Integer> bfsDistances(Point start, Map<Point, List<Point>> adjacency) {
        Map<Point, Integer> distance = new HashMap<>();
        Deque<Point> queue = new ArrayDeque<>();
        distance.put(start, 0);
        queue.add(start);
        while (!queue.isEmpty()) {
            Point current = queue.poll();
            for (Point next : adjacency.get(current)) {
                if (!distance.containsKey(next)) {
                    distance.put(next, distance.get(current) + 1);
                    queue.add(next);
                }
            }
        }
        return distance;
    }

    private static Point farthest(List<Point> cells, Map<Point, Integer> distance) {
        Point best = cells.get(0);
        for (Point cell : cells) {
            if (distance.get(cell) > distance.get(best)) {
                best = cell;
            }
        }
        return best;
    }

    private static Direction directionBetween(Point a, Point b) {
        int dx = b.x - a.x;
        int dy = b.y - a.y;
        for (Direction d : Direction.values()) {
            if (d.getDx() == dx && d.getDy() == dy) {
                return d;
            }
        }
        throw new IllegalStateException("Células não adjacentes: " + a + " e " + b);
    }

    /** Coloca inimigos em pontos de surgimento sorteados. A quantidade vem da tabela do andar (balance.properties). */
    private void populate(Room room, int floorNumber, Random random, Difficulty difficulty) {
        List<Point> spawns = new ArrayList<>(room.getEnemySpawnTiles());
        Collections.shuffle(spawns, random);
        Balance.FloorRow row = Balance.get().floor(floorNumber);
        int count = Math.min(spawns.size(), row.enemiesMin() + random.nextInt(row.enemiesMax() - row.enemiesMin() + 1));
        int elites = 0;
        boolean commander = false;
        int maxElites = Balance.get().integer("elite.maxPerRoom");
        for (int i = 0; i < count; i++) {
            Point tile = spawns.get(i);
            BiomeRoster roster = rosterFor(Biome.of(floorNumber));
            Enemy enemy = roster == null ? createEnemy(floorNumber, random, difficulty, tile)
                    : roster == FoundryRoster.INSTANCE && speciesBias != null
                    ? FoundryRoster.create(FoundryRoster.roll(floorNumber, random, speciesBias), tile.x * T + 6,
                    tile.y * T + 9, difficulty)
                    : roster.create(floorNumber, random, difficulty, tile.x * T + 6, tile.y * T + 9);
            enemy.scalePosture(difficulty.postureMultiplier());
            // Sem chance de elite (andares 1 a 5) nenhum sorteio extra: as Criptas continuam idênticas.
            if (row.eliteChance() > 0 && elites < maxElites && random.nextDouble() < row.eliteChance()) {
                EliteModifier modifier = rollElite(floorNumber, random, commander);
                if (modifier != null && !FoundryRoster.allowsElite(enemy, modifier)) {
                    modifier = null; // combinação incoerente na Fundição: fica sem elite
                }
                if (modifier != null) {
                    enemy.makeElite(modifier);
                    commander |= modifier == EliteModifier.COMMANDER;
                    elites++;
                }
            }
            room.addEnemy(enemy);
            BiomeRoster roster2 = rosterFor(Biome.of(floorNumber));
            if (roster2 != null) {
                roster2.companions(room, enemy, floorNumber, difficulty, random);
            }
        }
        BiomeRoster roster = rosterFor(Biome.of(floorNumber));
        if (roster != null) {
            roster.decorate(room, floorNumber, random);
        }
    }

    /** Elenco do bioma (as Criptas usam o sorteio original abaixo, sem elenco). */
    static BiomeRoster rosterFor(Biome biome) {
        return switch (biome) {
            case CRYPTS -> null;
            case CAVERNS -> CAVERNS;
            case FOUNDRY -> FoundryRoster.INSTANCE;
        };
    }

    /** Cavernas: elenco de CavernRoster; Crystal Bugs vêm em bando (companheiros colados ao primeiro). */
    private static final BiomeRoster CAVERNS = new BiomeRoster() {
        @Override
        public Enemy create(int floor, Random random, Difficulty difficulty, double x, double y) {
            return CavernRoster.create(floor, random, difficulty, x, y);
        }

        @Override
        public void decorate(Room room, int floor, Random random) {
            CavernRoster.decorate(room, floor, random);
        }

        @Override
        public void companions(Room room, Enemy enemy, int floor, Difficulty difficulty, Random random) {
            if (enemy instanceof CrystalBug) {
                for (int b = 1; b < CrystalBug.GROUP_SIZE; b++) {
                    Enemy mate = new CrystalBug(enemy.getX() + (b == 1 ? -14 : 14), enemy.getY() + (b == 1 ? 8 : -6),
                            difficulty);
                    mate.scalePosture(difficulty.postureMultiplier());
                    room.addEnemy(mate);
                }
            }
        }
    };

    /** Sorteia um modificador liberado no andar (no máximo um Comandante por sala). */
    static EliteModifier rollElite(int floorNumber, Random random, boolean commanderTaken) {
        List<EliteModifier> pool = new ArrayList<>();
        for (EliteModifier m : EliteModifier.values()) {
            if (floorNumber >= Balance.get().integer("elite.minFloor." + m.name())
                    && !(commanderTaken && m == EliteModifier.COMMANDER)) {
                pool.add(m);
            }
        }
        return pool.isEmpty() ? null : pool.get(random.nextInt(pool.size()));
    }

    /** Sorteia o tipo de inimigo; andares mais fundos favorecem Skeletons e Goblin Archers. */
    private Enemy createEnemy(int floorNumber, Random random, Difficulty difficulty, Point tile) {
        double roll = random.nextDouble();
        double slimeChance = Math.max(0.15, 0.5 - 0.1 * (floorNumber - 1));
        double skeletonChance = 0.3 + 0.05 * (floorNumber - 1);
        double x = tile.x * T + 6;
        double y = tile.y * T + 9;
        if (roll < slimeChance) {
            return new Slime(x, y, difficulty);
        }
        if (roll < slimeChance + skeletonChance) {
            return new Skeleton(x, y, difficulty);
        }
        return new GoblinArcher(x, y, difficulty);
    }

    /** Sala de tesouro: de preferência um beco sem saída (recompensa por explorar). */
    private static Point pickTreasureCell(List<Point> middle, Map<Point, List<Point>> adjacency, Random random) {
        List<Point> deadEnds = new ArrayList<>();
        for (Point cell : middle) {
            if (adjacency.get(cell).size() == 1) {
                deadEnds.add(cell);
            }
        }
        List<Point> pool = deadEnds.isEmpty() ? middle : deadEnds;
        return pool.get(random.nextInt(pool.size()));
    }
}
