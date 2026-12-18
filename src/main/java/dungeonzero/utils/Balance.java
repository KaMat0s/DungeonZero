package dungeonzero.utils;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

/**
 * Parâmetros centrais de balanceamento, lidos de {@code /balance.properties} (dentro do JAR). Concentra a curva de
 * dificuldade por andar e os limites dos atributos do jogador para não espalhar números pelo código.
 * O arquivo é validado na carga: valor ausente ou inválido interrompe o jogo com uma mensagem clara, em vez de
 * produzir um balanceamento silenciosamente errado.
 */
public final class Balance {

    public static final String RESOURCE = "/balance.properties";

    /** Uma linha da tabela de andares. */
    public record FloorRow(int floor, double power, double hp, double damage, int defenseBonus, double posture,
                           int tier, double eliteChance, int enemiesMin, int enemiesMax) {
    }

    /** Valor base de um atributo e seus limites. */
    public record AttributeRow(double base, double min, double max) {
        public double clamp(double value) {
            return Math.max(min, Math.min(max, value));
        }
    }

    private static final Balance INSTANCE = load();

    private final Properties props;
    private final List<FloorRow> floors;
    private final int campaignFloors;
    private final int maxFloors;

    Balance(Properties props) {
        this.props = props;
        this.campaignFloors = integer("campaign.floors");
        this.maxFloors = integer("campaign.maxFloors");
        if (campaignFloors < 1 || campaignFloors > maxFloors) {
            throw new IllegalStateException("campaign.floors fora de 1.." + maxFloors);
        }
        List<FloorRow> rows = new ArrayList<>();
        for (int f = 1; f <= maxFloors; f++) {
            rows.add(parseFloor(f));
        }
        this.floors = Collections.unmodifiableList(rows);
    }

    public static Balance get() {
        return INSTANCE;
    }

    static Balance load() {
        Properties props = new Properties();
        try (InputStream in = Balance.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Arquivo de balanceamento ausente: " + RESOURCE);
            }
            props.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível ler " + RESOURCE, e);
        }
        return new Balance(props);
    }

    /** Andares jogáveis nesta versão (a vitória acontece no último). */
    public int getCampaignFloors() {
        return campaignFloors;
    }

    /** Andares descritos na tabela (inclui os que ainda não estão liberados). */
    public int getMaxFloors() {
        return maxFloors;
    }

    public FloorRow floor(int floorNumber) {
        if (floorNumber < 1 || floorNumber > maxFloors) {
            throw new IllegalArgumentException("Andar inválido: " + floorNumber);
        }
        return floors.get(floorNumber - 1);
    }

    public List<FloorRow> getFloors() {
        return floors;
    }

    public AttributeRow attribute(String name) {
        double[] v = numbers("attr." + name, 3);
        if (v[1] > v[2] || v[0] < v[1] || v[0] > v[2]) {
            throw new IllegalStateException("attr." + name + ": base fora dos limites");
        }
        return new AttributeRow(v[0], v[1], v[2]);
    }

    public int integer(String key) {
        try {
            return Integer.parseInt(required(key).trim());
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Valor inteiro inválido em " + key, e);
        }
    }

    public double number(String key) {
        try {
            return Double.parseDouble(required(key).trim());
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Valor numérico inválido em " + key, e);
        }
    }

    /** Texto da chave (sem espaços nas pontas). */
    public String text(String key) {
        return required(key).trim();
    }

    /** Valor da chave, ou {@code fallback} se ela não existir. */
    public double numberOr(String key, double fallback) {
        return props.getProperty(key) == null ? fallback : number(key);
    }

    /** Chaves que começam com o prefixo, em ordem alfabética (ordem estável para sorteios determinísticos). */
    public List<String> keys(String prefix) {
        List<String> out = new ArrayList<>();
        for (String key : props.stringPropertyNames()) {
            if (key.startsWith(prefix)) {
                out.add(key);
            }
        }
        Collections.sort(out);
        return out;
    }

    /** Valores separados por ';' (mantém o texto de cada campo). */
    public String[] fields(String key, int count) {
        String[] parts = required(key).split(";", -1);
        if (parts.length != count) {
            throw new IllegalStateException(key + ": esperados " + count + " campos, há " + parts.length);
        }
        for (int i = 0; i < parts.length; i++) {
            parts[i] = parts[i].trim();
        }
        return parts;
    }

    private FloorRow parseFloor(int f) {
        double[] v = numbers("floor." + f, 9);
        FloorRow row = new FloorRow(f, v[0], v[1], v[2], (int) v[3], v[4], (int) v[5], v[6], (int) v[7], (int) v[8]);
        if (row.hp() <= 0 || row.damage() <= 0 || row.posture() <= 0 || row.tier() < 1
                || row.eliteChance() < 0 || row.eliteChance() > 1 || row.enemiesMin() < 1
                || row.enemiesMax() < row.enemiesMin()) {
            throw new IllegalStateException("floor." + f + " inválido");
        }
        return row;
    }

    private double[] numbers(String key, int count) {
        String[] parts = required(key).split(";");
        if (parts.length != count) {
            throw new IllegalStateException(key + ": esperados " + count + " valores, há " + parts.length);
        }
        double[] out = new double[count];
        for (int i = 0; i < count; i++) {
            try {
                out[i] = Double.parseDouble(parts[i].trim());
            } catch (NumberFormatException e) {
                throw new IllegalStateException(key + ": valor inválido '" + parts[i] + "'", e);
            }
        }
        return out;
    }

    private String required(String key) {
        String value = props.getProperty(key);
        if (value == null) {
            throw new IllegalStateException("Chave ausente em " + RESOURCE + ": " + key);
        }
        return value;
    }
}
