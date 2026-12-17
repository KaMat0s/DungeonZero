package dungeonzero.dungeon;

import dungeonzero.entities.Direction;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Acrescenta o Santuário do Abismo a um andar já gerado.
 * <ul>
 *   <li>O Santuário ocupa uma célula livre vizinha de uma sala que não seja a saída nem a arena do chefe. Como a
 *       sala mais distante do início nunca separa outra sala do início, o Santuário fica sempre alcançável sem
 *       passar pelo chefe.</li>
 *   <li>O Santuário fica sempre acima da sala vizinha: a única entrada é a escadaria de baixo, como na imagem
 *       oficial (a parede do fundo abriga as lojas e as laterais têm barris, plantas e colunas).</li>
 *   <li>É sempre um beco sem saída com uma porta: não faz parte do caminho obrigatório até a saída.</li>
 * </ul>
 */
public final class SafeZoneGenerator {

    private SafeZoneGenerator() {
    }

    /**
     * Cria o Santuário acima de uma sala sorteada, conecta-o e retorna a sala.
     *
     * @param cells    células ocupadas do andar
     * @param rooms    salas por célula
     * @param exitCell célula da saída (ou da arena do chefe)
     * @return o Santuário, ou null se nenhuma sala além da saída tiver o espaço de cima livre (o chamador sorteia
     * o andar de novo)
     */
    public static Room attach(List<Point> cells, Map<Point, Room> rooms, Point exitCell, Random random) {
        Direction direction = Direction.UP;
        List<Point> parents = new ArrayList<>();
        for (Point cell : cells) {
            if (cell.equals(exitCell)) {
                continue;
            }
            Point free = new Point(cell.x + direction.getDx(), cell.y + direction.getDy());
            if (!rooms.containsKey(free)) {
                parents.add(cell);
            }
        }
        if (parents.isEmpty()) {
            return null;
        }
        Point parent = parents.get(random.nextInt(parents.size()));
        Point position = new Point(parent.x + direction.getDx(), parent.y + direction.getDy());
        Room sanctuary = SanctuaryLayout.create(random);
        sanctuary.setGridPosition(position.x, position.y);
        Room.connect(rooms.get(parent), direction, sanctuary);
        rooms.put(position, sanctuary);
        return sanctuary;
    }
}
