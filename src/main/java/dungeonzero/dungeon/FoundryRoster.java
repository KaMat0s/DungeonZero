package dungeonzero.dungeon;

import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.foundry.BronzeWarden;
import dungeonzero.entities.foundry.ChainWeaver;
import dungeonzero.entities.foundry.CopperHarpooner;
import dungeonzero.entities.foundry.CrackedBell;
import dungeonzero.entities.foundry.IronPresser;
import dungeonzero.entities.foundry.MercuryMirror;
import dungeonzero.entities.foundry.RivetCrawler;
import dungeonzero.entities.foundry.SlagBellows;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Elenco e cenário da Fundição das Frequências (andares 21–30).
 * <ul>
 *   <li>21–24: introdução — Vigia, Rastejantes, Arpoador e Fole primeiro; Sino, Prensador e Tecelão entram aos poucos;
 *       circuitos com prensas espaçadas.</li>
 *   <li>26–29: composições combinadas por função (protetor + suporte, deslocamento + controle de área, flanqueadores
 *       + pesado), Espelho de Mercúrio, prensas sincronizadas (mesma cadência, fases alternadas).</li>
 * </ul>
 */
public final class FoundryRoster implements BiomeRoster {

    public static final FoundryRoster INSTANCE = new FoundryRoster();
    private static final int T = 32;

    /** Espécies da Fundição, na ordem em que aparecem. */
    public enum Species { WARDEN, RIVETER, HARPOONER, BELLOWS, BELL, PRESSER, WEAVER, MIRROR }

    private FoundryRoster() {
    }

    /** Pesos de sorteio por espécie no andar (0 = ainda não aparece). */
    public static int[] weights(int floor) {
        int f = Math.max(21, Math.min(30, floor));
        if (f <= 21) {
            return new int[]{4, 4, 2, 2, 0, 0, 0, 0};
        }
        if (f <= 22) {
            return new int[]{4, 4, 3, 3, 1, 0, 0, 0};
        }
        if (f <= 23) {
            return new int[]{3, 3, 3, 3, 2, 2, 1, 0};
        }
        if (f <= 25) {
            return new int[]{3, 3, 3, 3, 2, 2, 2, 0};
        }
        if (f <= 27) {
            return new int[]{3, 3, 3, 2, 2, 3, 2, 1};
        }
        return new int[]{3, 3, 3, 2, 3, 3, 3, 2};
    }

    public static Species roll(int floor, Random random) {
        int[] w = weights(floor);
        int total = 0;
        for (int v : w) {
            total += v;
        }
        int r = random.nextInt(total);
        for (int i = 0; i < w.length; i++) {
            r -= w[i];
            if (r < 0) {
                return Species.values()[i];
            }
        }
        return Species.WARDEN;
    }

    /** Sorteio com os multiplicadores do diretor de encontros (espécie com peso 0 continua fora). */
    public static Species roll(int floor, Random random, double[] multipliers) {
        if (multipliers == null) {
            return roll(floor, random);
        }
        int[] w = weights(floor);
        double total = 0;
        for (int i = 0; i < w.length; i++) {
            total += w[i] * multipliers[i];
        }
        double r = random.nextDouble() * total;
        for (int i = 0; i < w.length; i++) {
            r -= w[i] * multipliers[i];
            if (r < 0 && w[i] > 0) {
                return Species.values()[i];
            }
        }
        return Species.WARDEN;
    }

    public static Enemy create(Species species, double x, double y, Difficulty difficulty) {
        return switch (species) {
            case WARDEN -> new BronzeWarden(x, y, difficulty);
            case RIVETER -> new RivetCrawler(x, y, difficulty);
            case HARPOONER -> new CopperHarpooner(x, y, difficulty);
            case BELLOWS -> new SlagBellows(x, y, difficulty);
            case BELL -> new CrackedBell(x, y, difficulty);
            case PRESSER -> new IronPresser(x, y, difficulty);
            case WEAVER -> new ChainWeaver(x, y, difficulty);
            case MIRROR -> new MercuryMirror(x, y, difficulty);
        };
    }

    /**
     * Combinações de elite coerentes: o Sino (suporte) não comanda nem ressoa; Rastejantes (trio) não comandam; o
     * Espelho não fica Frenético (os ecos já têm ritmo próprio). Fora da Fundição tudo é permitido.
     */
    public static boolean allowsElite(Enemy enemy, dungeonzero.entities.EliteModifier m) {
        if (enemy instanceof CrackedBell) {
            return m != dungeonzero.entities.EliteModifier.COMMANDER && m != dungeonzero.entities.EliteModifier.RESONANT;
        }
        if (enemy instanceof RivetCrawler) {
            return m != dungeonzero.entities.EliteModifier.COMMANDER;
        }
        if (enemy instanceof MercuryMirror) {
            return m != dungeonzero.entities.EliteModifier.FRENZIED;
        }
        return true;
    }

    @Override
    public Enemy create(int floor, Random random, Difficulty difficulty, double x, double y) {
        return create(roll(floor, random), x, y, difficulty);
    }

    /**
     * Companheiros por função: Rastejantes vêm em trio; a partir do 26, um Sino ganha um Vigia que o protege e um
     * Prensador ganha dois Rastejantes flanqueando.
     */
    @Override
    public void companions(Room room, Enemy first, int floor, Difficulty difficulty, Random random) {
        if (first instanceof RivetCrawler) {
            for (int b = 1; b < RivetCrawler.GROUP_SIZE; b++) {
                add(room, new RivetCrawler(first.getX() + (b == 1 ? -16 : 16), first.getY() + (b == 1 ? 10 : -8),
                        difficulty), difficulty);
            }
        } else if (floor >= 26 && first instanceof CrackedBell && random.nextDouble() < 0.6) {
            add(room, new BronzeWarden(first.getX() + 26, first.getY() + 4, difficulty), difficulty);
        } else if (floor >= 26 && first instanceof IronPresser && random.nextDouble() < 0.5) {
            add(room, new RivetCrawler(first.getX() - 30, first.getY() + 6, difficulty), difficulty);
            add(room, new RivetCrawler(first.getX() + 40, first.getY() + 6, difficulty), difficulty);
        } else if (floor >= 26 && first instanceof CopperHarpooner && random.nextDouble() < 0.4) {
            add(room, new SlagBellows(first.getX() + 34, first.getY() - 20, difficulty), difficulty);
        }
    }

    private static void add(Room room, Enemy enemy, Difficulty difficulty) {
        if (!room.isSolid((int) Math.floor(enemy.getCenterX() / T), (int) Math.floor(enemy.getCenterY() / T))) {
            enemy.scalePosture(difficulty.postureMultiplier());
            room.addEnemy(enemy);
        }
    }

    /**
     * Mecanismos (pelos marcadores do layout) e cenário de qualquer sala da Fundição. Prensas: de 21 a 24 com cadências
     * diferentes; de 26 em diante sincronizadas (mesma cadência, metade em fase oposta). O Santuário não recebe nada.
     */
    @Override
    public void dress(Room room, int floor, Random random) {
        if (room.isSafeZone()) {
            return;
        }
        ResonanceCircuit circuit = new ResonanceCircuit();
        addRelays(room, circuit, '1', ResonanceRelay.Frequency.OFFENSIVE);
        addRelays(room, circuit, '2', ResonanceRelay.Frequency.DODGE);
        addRelays(room, circuit, '3', ResonanceRelay.Frequency.DEFENSIVE);
        boolean synced = floor >= 26;
        List<Point> presses = room.getMarkers('p');
        for (int i = 0; i < presses.size(); i++) {
            Point p = presses.get(i);
            double period = synced ? 4.2 : 4.4 + random.nextDouble() * 1.4;
            double phase = synced ? (i % 2 == 0 ? 0 : period / 2) : random.nextDouble() * period;
            circuit.getPresses().add(new ResonanceCircuit.Press(p.x, p.y, period, phase));
            room.addDecoration(Decoration.still("foundry_stripes", p.x * T, p.y * T, Decoration.Layer.FLOOR, 0));
        }
        for (Point v : room.getMarkers('v')) {
            circuit.getVents().add(v);
            room.addDecoration(Decoration.still("foundry_grate", v.x * T, v.y * T, Decoration.Layer.FLOOR, 0));
        }
        for (Point k : room.getMarkers('k')) {
            circuit.getPlates().add(k);
            room.addDecoration(Decoration.still("foundry_plate", k.x * T, k.y * T, Decoration.Layer.FLOOR, 0));
        }
        if (!circuit.isEmpty()) {
            room.setCircuit(circuit);
        }
        decorate(room, random);
    }

    private static void addRelays(Room room, ResonanceCircuit circuit, char marker, ResonanceRelay.Frequency f) {
        for (Point p : room.getMarkers(marker)) {
            circuit.getRelays().add(new ResonanceRelay(f, p.x, p.y));
        }
    }

    /** Fornalhas, engrenagens, canos e estandartes na parede; bigorna e carrinho de minério nos cantos. */
    private static void decorate(Room room, Random random) {
        List<Integer> wallCols = new ArrayList<>();
        for (int col = 2; col < room.getCols() - 3; col++) {
            if (room.getTile(col, 1).isWall() && room.getTile(col, 2) == Tile.FLOOR
                    && Math.abs(col - room.getCols() / 2) > 2 && room.getMarkers('1').stream().noneMatch(p -> p.y <= 3)) {
                wallCols.add(col);
            }
        }
        String[] wall = {"foundry_furnace", "foundry_gear", "foundry_banner", "foundry_pipe"};
        int placed = 0;
        int lastCol = -10;
        for (int col : wallCols) {
            if (col - lastCol < 5 || placed >= 4 || random.nextDouble() < 0.35) {
                continue;
            }
            String key = wall[(placed + random.nextInt(2)) % wall.length];
            switch (key) {
                case "foundry_furnace" -> room.addDecoration(new Decoration(key, 2, 3.5, col * T - 4, T - 10,
                        Decoration.Layer.WALL, 0, new Decoration.Light(24, 30, 90, 0.75, 0xFF9030)));
                case "foundry_gear" -> room.addDecoration(new Decoration(key, 4, 2.0, col * T - 2, T - 6,
                        Decoration.Layer.WALL, 0, null));
                default -> room.addDecoration(Decoration.still(key, col * T, T - 4, Decoration.Layer.WALL, 0));
            }
            lastCol = col;
            placed++;
        }
        List<Point> corners = new ArrayList<>();
        for (int[] c : new int[][]{{2, 3}, {room.getCols() - 4, 3}, {2, room.getRows() - 4},
                {room.getCols() - 4, room.getRows() - 4}}) {
            if (room.getTile(c[0], c[1]) == Tile.FLOOR && !room.getEnemySpawnTiles().contains(new Point(c[0], c[1]))) {
                corners.add(new Point(c[0], c[1]));
            }
        }
        if (!corners.isEmpty() && room.getType() != RoomType.BOSS) {
            Point a = corners.remove(random.nextInt(corners.size()));
            room.addDecoration(Decoration.still("foundry_anvil", a.x * T, a.y * T + 6, Decoration.Layer.FLOOR, 0));
            if (!corners.isEmpty() && random.nextBoolean()) {
                Point b = corners.get(random.nextInt(corners.size()));
                room.addDecoration(Decoration.still("foundry_cart", b.x * T + 4, b.y * T + 6, Decoration.Layer.FLOOR, 0));
            }
        }
    }
}
