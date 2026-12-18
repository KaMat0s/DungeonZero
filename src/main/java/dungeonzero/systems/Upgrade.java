package dungeonzero.systems;

import dungeonzero.items.Attribute;
import dungeonzero.items.Rarity;

/**
 * Melhoria oferecida ao subir de nível (balance.properties, {@code upgrade.<id>}).
 *
 * @param flat       soma fixa ao atributo
 * @param percent    soma percentual (0,08 = +8%)
 * @param weight     peso no sorteio
 * @param maxStacks  quantas vezes pode ser escolhida na partida
 * @param minFloor   andar a partir do qual pode aparecer (ex.: resistência à corrupção só nas Cavernas)
 */
public record Upgrade(String id, String name, Attribute attribute, double flat, double percent, int weight,
                      int maxStacks, Rarity rarity, int minFloor, String description) {

    public Upgrade {
        if (weight <= 0 || maxStacks <= 0 || minFloor < 1) {
            throw new IllegalArgumentException("Melhoria inválida: " + id);
        }
        if (flat == 0 && percent == 0) {
            throw new IllegalArgumentException("Melhoria sem efeito: " + id);
        }
    }
}
