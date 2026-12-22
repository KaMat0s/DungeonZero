package dungeonzero.dungeon;

import dungeonzero.items.ItemCatalog;
import dungeonzero.items.Rarity;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Evento de decisão da Fundição (sala de evento, um pedestal por opção; só uma opção por sala). Cada opção diz antes
 * o que custa, o que dá e qual é o risco; nada depende só de sorte: as recompensas são conhecidas na hora da escolha.
 * <ul>
 *   <li>Relé instável: escolhe uma frequência que muda a próxima sala.</li>
 *   <li>Câmara de troca: troca ouro, poções ou um equipamento por uma recompensa conhecida.</li>
 *   <li>Prova de domínio: desafio opcional na próxima sala (bloqueios, esquivas, postura ou ressonâncias).</li>
 *   <li>Tesouro de sobrecarga: equipamento de qualidade alta com uma condição temporária de risco.</li>
 * </ul>
 */
public final class DecisionEvent {

    public enum Type {
        UNSTABLE_RELAY("Relé instável", "Escolha uma frequência: ela muda a próxima sala."),
        EXCHANGE("Câmara de troca", "Uma troca por recompensa conhecida. Só uma."),
        TRIAL("Prova de domínio", "Um desafio opcional na próxima sala de combate. Falhar não custa nada."),
        OVERLOAD_TREASURE("Tesouro de sobrecarga", "Equipamento valioso, com risco temporário anunciado.");

        private final String title;
        private final String subtitle;

        Type(String title, String subtitle) {
            this.title = title;
            this.subtitle = subtitle;
        }

        public String getTitle() {
            return title;
        }

        public String getSubtitle() {
            return subtitle;
        }
    }

    /** Efeito de cada opção (o núcleo do jogo aplica; os números ficam aqui). */
    public enum Effect {
        NEXT_EXPOSED, NEXT_SLOW, NEXT_STABLE,
        GOLD_FOR_ITEM, POTIONS_FOR_ELIXIRS, GEAR_FOR_GOLD,
        TRIAL_BLOCKS, TRIAL_DODGES, TRIAL_BREAKS, TRIAL_COMBOS,
        TREASURE_FURY, TREASURE_LOCK, SAFE_GOLD;

        public boolean isTrial() {
            return this == TRIAL_BLOCKS || this == TRIAL_DODGES || this == TRIAL_BREAKS || this == TRIAL_COMBOS;
        }

        public boolean isNextRoom() {
            return this == NEXT_EXPOSED || this == NEXT_SLOW || this == NEXT_STABLE;
        }
    }

    /** Segundos e quantidades dos efeitos. */
    public static final double EXPOSED_SECONDS = 4;
    public static final double SLOW_SECONDS = 25;
    public static final double STABLE_SECONDS = 12;
    public static final int RISK_ROOMS = 2;
    public static final double RISK_DAMAGE = 1.25;
    public static final int POTIONS_COST = 2;
    public static final int TRIAL_GOLD = 80;

    /**
     * @param effect  o que acontece
     * @param title   nome curto (pedestal)
     * @param terms   custo, recompensa e risco, por extenso
     * @param itemId  item da recompensa (ou null)
     * @param amount  ouro cobrado/pago ou meta do desafio
     * @param pedestal tile do pedestal
     */
    public record Option(Effect effect, String title, String terms, String itemId, int amount, Point pedestal) {
    }

    private final Type type;
    private final List<Option> options;
    private int chosen = -1;

    public DecisionEvent(Type type, List<Option> options) {
        this.type = type;
        this.options = List.copyOf(options);
    }

    /**
     * Sorteia o evento da sala. {@code bias} (um peso por tipo, limitado a 0,75–1,5) vem da memória da masmorra: muda
     * só um pouco a chance de cada tipo, nunca garante nem proíbe.
     */
    public static DecisionEvent create(int floor, Random random, List<Point> pedestals, double[] bias) {
        if (pedestals.isEmpty()) {
            return null;
        }
        Type[] types = Type.values();
        double total = 0;
        double[] w = new double[types.length];
        for (int i = 0; i < types.length; i++) {
            w[i] = bias == null || i >= bias.length ? 1.0 : Math.max(0.75, Math.min(1.5, bias[i]));
            total += w[i];
        }
        double r = random.nextDouble() * total;
        Type type = types[types.length - 1];
        for (int i = 0; i < types.length; i++) {
            r -= w[i];
            if (r < 0) {
                type = types[i];
                break;
            }
        }
        List<Point> spots = new ArrayList<>(pedestals);
        spots.sort((a, b) -> a.x != b.x ? Integer.compare(a.x, b.x) : Integer.compare(a.y, b.y));
        List<Option> options = new ArrayList<>();
        switch (type) {
            case UNSTABLE_RELAY -> {
                options.add(new Option(Effect.NEXT_EXPOSED, "Frequência ofensiva (triângulo)",
                        "Próxima sala de combate: inimigos começam com a guarda aberta por 4 s.", null, 0, spot(spots, 0)));
                options.add(new Option(Effect.NEXT_SLOW, "Frequência de esquiva (círculo)",
                        "Próxima sala com máquinas: prensas e dutos a meia velocidade por 25 s.", null, 0,
                        spot(spots, 1)));
                options.add(new Option(Effect.NEXT_STABLE, "Frequência defensiva (quadrado)",
                        "Próxima sala com máquinas: prensas e dutos parados por 12 s.", null, 0, spot(spots, 2)));
            }
            case EXCHANGE -> {
                String item = pick(floor, random, Rarity.EPIC);
                int price = (int) Math.round(ItemCatalog.create(item).getBasePrice() * 0.9);
                options.add(new Option(Effect.GOLD_FOR_ITEM, "Ouro por equipamento",
                        "Pague " + price + " de ouro: receba " + ItemCatalog.create(item).getName() + ".", item, price,
                        spot(spots, 0)));
                options.add(new Option(Effect.POTIONS_FOR_ELIXIRS, "Poções por elixires",
                        "Entregue 2 poções de cura: receba Elixir Vital e Elixir de Ressonância.", null, POTIONS_COST,
                        spot(spots, 1)));
                options.add(new Option(Effect.GEAR_FOR_GOLD, "Equipamento por ouro",
                        "Entregue o equipamento guardado (não usado) de maior valor: receba o dobro da revenda.", null,
                        0, spot(spots, 2)));
            }
            case TRIAL -> {
                List<Effect> trials = new ArrayList<>(List.of(Effect.TRIAL_BLOCKS, Effect.TRIAL_DODGES,
                        Effect.TRIAL_BREAKS, Effect.TRIAL_COMBOS));
                Collections.shuffle(trials, random);
                String item = pick(floor, random, Rarity.EPIC);
                String reward = ItemCatalog.create(item).getName() + " e " + TRIAL_GOLD + " de ouro";
                for (int i = 0; i < 3; i++) {
                    Effect e = trials.get(i);
                    int goal = switch (e) {
                        case TRIAL_BLOCKS -> 6;
                        case TRIAL_DODGES -> 3;
                        case TRIAL_BREAKS -> 3;
                        default -> 2;
                    };
                    String what = switch (e) {
                        case TRIAL_BLOCKS -> "bloqueie " + goal + " golpes";
                        case TRIAL_DODGES -> "faça " + goal + " esquivas perfeitas";
                        case TRIAL_BREAKS -> "quebre a postura " + goal + " vezes";
                        default -> "use " + goal + " combinações de ressonância";
                    };
                    options.add(new Option(e, "Prova: " + what, "Na próxima sala de combate, " + what
                            + ": receba " + reward + ". Falhar não custa nada.", item, goal, spot(spots, i)));
                }
            }
            case OVERLOAD_TREASURE -> {
                String a = pick(floor, random, Rarity.LEGENDARY);
                String b = pick(floor, random, Rarity.EPIC);
                options.add(new Option(Effect.TREASURE_FURY, "Tesouro rubro",
                        "Receba " + ItemCatalog.create(a).getName() + ". Risco: inimigos causam +25% de dano nas "
                                + "próximas 2 salas de combate.", a, RISK_ROOMS, spot(spots, 0)));
                options.add(new Option(Effect.TREASURE_LOCK, "Tesouro de bronze",
                        "Receba " + ItemCatalog.create(b).getName() + ". Risco: relés travados e máquinas aceleradas "
                                + "nas próximas 2 salas de combate.", b, RISK_ROOMS, spot(spots, 1)));
                int gold = 40 + floor * 2;
                options.add(new Option(Effect.SAFE_GOLD, "Sem risco",
                        "Receba " + gold + " de ouro. Nenhum risco.", null, gold, spot(spots, 2)));
            }
        }
        return new DecisionEvent(type, options);
    }

    private static Point spot(List<Point> spots, int i) {
        return spots.get(Math.min(i, spots.size() - 1));
    }

    /** Equipamento da raridade (ou da mais próxima abaixo) liberado no andar. */
    static String pick(int floor, Random random, Rarity rarity) {
        for (int tier = rarity.ordinal(); tier >= 0; tier--) {
            List<String> ids = ItemCatalog.equipmentIds(Rarity.values()[tier], floor);
            if (!ids.isEmpty()) {
                return ids.get(random.nextInt(ids.size()));
            }
        }
        return ItemCatalog.IRON_SWORD;
    }

    public Type getType() {
        return type;
    }

    public List<Option> getOptions() {
        return options;
    }

    public boolean isChosen() {
        return chosen >= 0;
    }

    public int getChosen() {
        return chosen;
    }

    /** Marca a escolha (uma por sala). */
    public void choose(int index) {
        if (chosen < 0 && index >= 0 && index < options.size()) {
            chosen = index;
        }
    }

    /** Opção cujo pedestal está no tile, ou -1. */
    public int optionAt(int col, int row) {
        for (int i = 0; i < options.size(); i++) {
            Point p = options.get(i).pedestal();
            if (p.x == col && p.y == row) {
                return i;
            }
        }
        return -1;
    }
}
