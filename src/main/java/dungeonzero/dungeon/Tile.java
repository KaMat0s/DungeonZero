package dungeonzero.dungeon;

/**
 * Tipos de tile da masmorra. A solidez de portas depende do estado da sala
 * (ver {@link Room#isSolid(int, int)}); os demais tiles têm solidez fixa.
 */
public enum Tile {
    FLOOR('.', false),
    WALL('#', true),
    WALL_TORCH('T', true),
    PILLAR('O', true),
    DOOR('D', false),
    STAIRS('S', false),
    /** Piso ocupado por mobília (balcões, barris, braseiros...): sólido, desenhado como piso sob a decoração. */
    BLOCKED('b', true);

    private final char symbol;
    private final boolean solid;

    Tile(char symbol, boolean solid) {
        this.symbol = symbol;
        this.solid = solid;
    }

    public boolean isSolid() {
        return solid;
    }

    /** Paredes (com ou sem tocha) participam do desenho de face/topo. */
    public boolean isWall() {
        return this == WALL || this == WALL_TORCH;
    }

    public char getSymbol() {
        return symbol;
    }

    /**
     * Converte o símbolo do layout em tile. 'P' (posição inicial) e 'e' (ponto de inimigo) são piso.
     *
     * @throws IllegalArgumentException para símbolos desconhecidos
     */
    public static Tile fromSymbol(char symbol) {
        if (symbol == 'P' || symbol == 'e' || symbol == 'C' || symbol == 'F') {
            return FLOOR;
        }
        for (Tile tile : values()) {
            if (tile.symbol == symbol) {
                return tile;
            }
        }
        throw new IllegalArgumentException("Símbolo de tile desconhecido: '" + symbol + "'");
    }
}
