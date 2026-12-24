package dungeonzero.dungeon;

import dungeonzero.entities.Direction;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.GoldCoin;
import dungeonzero.entities.npc.Merchant;
import dungeonzero.entities.pets.KomodoDragon;
import dungeonzero.shop.MerchantId;
import dungeonzero.entities.ItemDrop;
import dungeonzero.entities.Projectile;
import dungeonzero.items.Chest;
import dungeonzero.utils.GameConfig;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Sala da masmorra: layout de tiles, tipo, portas, entidades e estado (visitada / limpa).
 */
public class Room {

    private final RoomType type;
    private final Tile[][] tiles; // [linha][coluna]
    private final int cols;
    private final int rows;
    private final Point spawnTile;
    private final List<Point> torchTiles;
    private final List<Point> enemySpawnTiles;
    private final Map<Direction, Door> doors = new EnumMap<>(Direction.class);

    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Projectile> projectiles = new ArrayList<>();
    private final List<Hazard> hazards = new ArrayList<>();
    /** Selos antigos das Criptas (1.3). */
    private final List<CryptSeal> seals = new ArrayList<>();
    private final List<Enemy> pendingSpawns = new ArrayList<>();
    private final List<GoldCoin> coins = new ArrayList<>();
    private final List<ItemDrop> items = new ArrayList<>();
    private final List<Chest> chests = new ArrayList<>();
    private final Fountain fountain;
    private final List<Decoration> decorations = new ArrayList<>();
    private final List<Merchant> merchants = new ArrayList<>();
    private KomodoDragon pet;

    private int gridX;
    private int gridY;
    private boolean visited;
    private boolean cleared;

    private Room(RoomType type, Tile[][] tiles, Point spawnTile, List<Point> enemySpawnTiles, List<Point> chestTiles,
                 Point fountainTile) {
        this.type = type;
        this.tiles = tiles;
        this.rows = tiles.length;
        this.cols = tiles[0].length;
        this.spawnTile = spawnTile;
        this.enemySpawnTiles = Collections.unmodifiableList(enemySpawnTiles);
        List<Point> torches = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (tiles[r][c] == Tile.WALL_TORCH) {
                    torches.add(new Point(c, r));
                }
            }
        }
        this.torchTiles = Collections.unmodifiableList(torches);
        this.cleared = !type.isHostile();
        for (Point p : chestTiles) {
            chests.add(new Chest(p.x, p.y));
        }
        this.fountain = fountainTile == null ? null : new Fountain(fountainTile.x, fountainTile.y);
    }

    /**
     * Constrói uma sala a partir de um layout textual.
     * Símbolos: '#' parede, 'T' parede com tocha, 'O' pilar, '.' piso, 'S' escada de saída,
     * 'P' piso com posição inicial (opcional, no máximo um), 'e' piso com ponto de surgimento de inimigo,
     * 'C' baú (sólido) e 'F' fonte de cura (sólida, no máximo uma).
     *
     * @throws IllegalArgumentException se o layout estiver vazio, irregular, com mais de um 'P'
     *                                  ou com símbolos desconhecidos
     */
    public static Room fromLayout(RoomType type, String[] layout) {
        if (type == null) {
            throw new IllegalArgumentException("Tipo de sala obrigatório");
        }
        if (layout == null || layout.length == 0 || layout[0].isEmpty()) {
            throw new IllegalArgumentException("Layout vazio");
        }
        int width = layout[0].length();
        Tile[][] grid = new Tile[layout.length][width];
        Point spawn = null;
        List<Point> enemySpawns = new ArrayList<>();
        List<Point> chestTiles = new ArrayList<>();
        Point fountainTile = null;
        java.util.Map<Character, List<Point>> markers = new java.util.TreeMap<>();
        for (int r = 0; r < layout.length; r++) {
            if (layout[r].length() != width) {
                throw new IllegalArgumentException(
                        "Linha " + r + " do layout tem " + layout[r].length() + " colunas, esperado " + width);
            }
            for (int c = 0; c < width; c++) {
                char symbol = layout[r].charAt(c);
                if (symbol == 'P') {
                    if (spawn != null) {
                        throw new IllegalArgumentException("Layout com mais de uma posição inicial 'P'");
                    }
                    spawn = new Point(c, r);
                } else if (symbol == 'e') {
                    enemySpawns.add(new Point(c, r));
                } else if (symbol == 'C') {
                    chestTiles.add(new Point(c, r));
                } else if (symbol == 'F') {
                    if (fountainTile != null) {
                        throw new IllegalArgumentException("Layout com mais de uma fonte 'F'");
                    }
                    fountainTile = new Point(c, r);
                }
                if (Tile.isMarker(symbol)) {
                    markers.computeIfAbsent(symbol, k -> new ArrayList<>()).add(new Point(c, r));
                }
                grid[r][c] = Tile.fromSymbol(symbol);
            }
        }
        if (spawn == null) {
            // Sem 'P': o piso mais perto do centro (1.4.1: layouts com obstáculo no meio, como o rochedo)
            spawn = new Point(width / 2, layout.length / 2);
            int best = Integer.MAX_VALUE;
            for (int r = 0; r < layout.length; r++) {
                for (int c = 0; c < width; c++) {
                    int d = (c - width / 2) * (c - width / 2) + (r - layout.length / 2) * (r - layout.length / 2);
                    if (!grid[r][c].isSolid() && grid[r][c] != Tile.DOOR && d < best) {
                        best = d;
                        spawn = new Point(c, r);
                    }
                }
            }
        }
        Room room = new Room(type, grid, spawn, enemySpawns, chestTiles, fountainTile);
        room.markers = markers;
        return room;
    }

    private java.util.Map<Character, List<Point>> markers = java.util.Map.of();
    private ResonanceCircuit circuit;
    private String layoutName = "";

    /** Tiles marcados no layout com o símbolo (mecanismos da Fundição); lista vazia se não houver. */
    public List<Point> getMarkers(char symbol) {
        return markers.getOrDefault(symbol, List.of());
    }

    /** Circuito de ressonância da sala (Fundição), ou null. */
    private DecisionEvent event;

    /** Evento de decisão da sala (Fundição), ou null. */
    public DecisionEvent getEvent() {
        return event;
    }

    public void setEvent(DecisionEvent event) {
        this.event = event;
    }

    public ResonanceCircuit getCircuit() {
        return circuit;
    }

    public void setCircuit(ResonanceCircuit circuit) {
        this.circuit = circuit;
    }

    /** Nome do layout (para relatórios e testes da geração). */
    public String getLayoutName() {
        return layoutName;
    }

    public void setLayoutName(String name) {
        this.layoutName = name == null ? "" : name;
    }

    /**
     * Abre uma porta no lado indicado, ligando esta sala à sala de destino.
     *
     * @throws IllegalStateException se já houver porta nesse lado
     */
    public void addDoor(Direction side, Room target) {
        if (doors.containsKey(side)) {
            throw new IllegalStateException("Já existe porta no lado " + side);
        }
        for (Point p : Door.tilesFor(side)) {
            tiles[p.y][p.x] = Tile.DOOR;
        }
        doors.put(side, new Door(side, target));
    }

    /** Liga duas salas por portas em lados opostos. */
    public static void connect(Room a, Direction sideOfA, Room b) {
        a.addDoor(sideOfA, b);
        b.addDoor(sideOfA.opposite(), a);
    }

    /** Tile na posição; fora dos limites é tratado como parede. */
    public Tile getTile(int col, int row) {
        if (col < 0 || row < 0 || col >= cols || row >= rows) {
            return Tile.WALL;
        }
        return tiles[row][col];
    }

    /** Sólido para movimento e linha de visão. Portas são sólidas enquanto a sala estiver trancada. */
    public boolean isSolid(int col, int row) {
        Tile tile = getTile(col, row);
        if (tile == Tile.DOOR) {
            return isLocked();
        }
        if (tile.isSolid()) {
            return true;
        }
        return hasObjectAt(col, row);
    }

    /** Baú ou fonte no tile (objetos sólidos da sala). */
    public boolean hasObjectAt(int col, int row) {
        for (Chest chest : chests) {
            if (chest.getCol() == col && chest.getRow() == row) {
                return true;
            }
        }
        if (circuit != null && circuit.hasRelayAt(col, row)) {
            return true;
        }
        if (event != null && event.optionAt(col, row) >= 0) {
            return true; // pedestal do evento de decisão
        }
        return fountain != null && fountain.getCol() == col && fountain.getRow() == row;
    }

    /** Salas de combate e a arena do chefe ficam trancadas enquanto houver inimigos vivos. */
    public boolean isLocked() {
        return type.isHostile() && !cleared;
    }

    /** Marca a sala como limpa se for de combate e não houver inimigos vivos. Retorna true se mudou agora. */
    public boolean updateClearedState() {
        if (cleared) {
            return false;
        }
        for (Enemy enemy : enemies) {
            if (enemy.isAlive()) {
                return false;
            }
        }
        cleared = true;
        return true;
    }

    /**
     * Adiciona um inimigo.
     *
     * @throws IllegalStateException em salas seguras (inimigos nunca entram no Santuário)
     */
    public void addEnemy(Enemy enemy) {
        if (type.isSafe()) {
            throw new IllegalStateException("Inimigos não entram em salas seguras");
        }
        enemies.add(enemy);
    }

    public List<Enemy> getEnemies() {
        return enemies;
    }

    /** Inimigo que entra na sala no fim do quadro (criado durante a atualização da IA). */
    public void queueSpawn(Enemy enemy) {
        pendingSpawns.add(enemy);
    }

    /** Coloca na sala os inimigos pendentes. */
    public void flushSpawns() {
        for (Enemy e : pendingSpawns) {
            addEnemy(e);
        }
        pendingSpawns.clear();
    }

    /** Perigos no chão (corrupção e áreas do vazio). */
    public List<CryptSeal> getSeals() {
        return seals;
    }

    public List<Hazard> getHazards() {
        return hazards;
    }

    public List<Projectile> getProjectiles() {
        return projectiles;
    }

    public List<GoldCoin> getCoins() {
        return coins;
    }

    /** Itens caídos no chão. */
    public List<ItemDrop> getItems() {
        return items;
    }

    public List<Chest> getChests() {
        return Collections.unmodifiableList(chests);
    }

    /** Fonte de cura da sala, ou null. */
    public Fountain getFountain() {
        return fountain;
    }

    // ---------- Santuário: cenário, mercadores e animal ----------

    public boolean isSafeZone() {
        return type.isSafe();
    }

    public void addDecoration(Decoration decoration) {
        decorations.add(decoration);
    }

    public List<Decoration> getDecorations() {
        return Collections.unmodifiableList(decorations);
    }

    /**
     * Adiciona um mercador (apenas em salas seguras).
     *
     * @throws IllegalStateException fora de uma sala segura
     */
    public void addMerchant(Merchant merchant) {
        if (!type.isSafe()) {
            throw new IllegalStateException("Mercadores só ficam em salas seguras");
        }
        merchants.add(merchant);
    }

    public List<Merchant> getMerchants() {
        return Collections.unmodifiableList(merchants);
    }

    /** Mercador pelo identificador, ou null. */
    public Merchant getMerchant(MerchantId id) {
        for (Merchant merchant : merchants) {
            if (merchant.getId() == id) {
                return merchant;
            }
        }
        return null;
    }

    /**
     * Define o animal de estimação da sala (apenas em salas seguras).
     *
     * @throws IllegalStateException fora de uma sala segura
     */
    public void setPet(KomodoDragon pet) {
        if (!type.isSafe()) {
            throw new IllegalStateException("O dragão-de-komodo só fica no Santuário");
        }
        this.pet = pet;
    }

    /** Dragão-de-komodo da Chrys, ou null. */
    public KomodoDragon getPet() {
        return pet;
    }

    public Door getDoor(Direction side) {
        return doors.get(side);
    }

    public Map<Direction, Door> getDoors() {
        return Collections.unmodifiableMap(doors);
    }

    public RoomType getType() {
        return type;
    }

    public boolean isCleared() {
        return cleared;
    }

    public boolean isVisited() {
        return visited;
    }

    public void markVisited() {
        visited = true;
    }

    public void setGridPosition(int x, int y) {
        this.gridX = x;
        this.gridY = y;
    }

    public int getGridX() {
        return gridX;
    }

    public int getGridY() {
        return gridY;
    }

    public int getCols() {
        return cols;
    }

    public int getRows() {
        return rows;
    }

    public int getWidthPx() {
        return cols * GameConfig.TILE_SIZE;
    }

    public int getHeightPx() {
        return rows * GameConfig.TILE_SIZE;
    }

    public Point getSpawnTile() {
        return new Point(spawnTile);
    }

    public List<Point> getTorchTiles() {
        return torchTiles;
    }

    public List<Point> getEnemySpawnTiles() {
        return enemySpawnTiles;
    }
}
