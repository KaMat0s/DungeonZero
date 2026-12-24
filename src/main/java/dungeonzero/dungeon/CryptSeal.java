package dungeonzero.dungeon;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Selo antigo das Criptas (1.3): um mecanismo gravado no chão das salas de combate dos andares 1–5. Ele reage às
 * habilidades de ressonância — a Ruptura solta lanças de osso, o Colapso ecoa uma segunda onda e o Véu prende os
 * inimigos por perto — e se gasta no primeiro uso. Não bloqueia passagem e nunca é necessário para avançar.
 * <p>
 * A posição sai de um sorteio próprio (andar e posição da sala), sem consumir o sorteador da masmorra: os andares
 * continuam iguais aos das versões anteriores para a mesma seed.
 */
public final class CryptSeal {

    private final int col;
    private final int row;
    private boolean used;

    public CryptSeal(int col, int row) {
        this.col = col;
        this.row = row;
    }

    public int getCol() {
        return col;
    }

    public int getRow() {
        return row;
    }

    public double centerX() {
        return col * 32 + 16;
    }

    public double centerY() {
        return row * 32 + 16;
    }

    public boolean isUsed() {
        return used;
    }

    public void use() {
        used = true;
    }

    /** Restaura (salvamento). */
    public void restoreUsed(boolean value) {
        used = value;
    }

    /** Coloca um selo num piso livre da sala, longe das portas e do centro de entrada. */
    public static void place(Room room, int floor, int gridX, int gridY) {
        Random r = new Random(floor * 0x9E3779B97F4A7C15L ^ (gridX * 1009L + gridY * 7919L) ^ 0x5EA1L);
        List<int[]> options = new ArrayList<>();
        for (int row = 3; row < room.getRows() - 3; row++) {
            for (int col = 3; col < room.getCols() - 3; col++) {
                if (room.isSolid(col, row) || room.getTile(col, row) != Tile.FLOOR) {
                    continue;
                }
                boolean open = true;
                for (int dy = -1; dy <= 1 && open; dy++) {
                    for (int dx = -1; dx <= 1 && open; dx++) {
                        open = !room.isSolid(col + dx, row + dy);
                    }
                }
                if (open) {
                    options.add(new int[]{col, row});
                }
            }
        }
        if (!options.isEmpty()) {
            int[] pick = options.get(r.nextInt(options.size()));
            room.getSeals().add(new CryptSeal(pick[0], pick[1]));
        }
    }
}
