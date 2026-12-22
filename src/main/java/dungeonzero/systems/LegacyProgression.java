package dungeonzero.systems;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Properties;
import java.util.Set;

/**
 * Legado do Zero — progressão permanente controlada e só mecânica. Conquistas liberam <b>variedade</b> para as
 * expedições seguintes (equipamentos que passam a existir nas recompensas e nas lojas), nunca atributos acumulados.
 * <ul>
 *   <li>Cada desbloqueio é um sim/não: repetir a conquista (inclusive depois de retomar um checkpoint) não dá nada.</li>
 *   <li>Vale a partir da próxima expedição: a expedição em andamento mantém o conjunto com que começou (o andar
 *       regenerado ao carregar fica igual).</li>
 *   <li>Arquivo próprio ({@code legacy.properties}), gravado de forma atômica; sem arquivo, nada desbloqueado.</li>
 * </ul>
 */
public final class LegacyProgression {

    /** Conquistas e o que cada uma libera. */
    public enum Unlock {
        PRESS_FORGE("Forja de Varkos", "derrotar Varkos", "press_maul", "Malho de Prensa"),
        RELAY_COIL("Bobina de Axioma", "derrotar Axioma", "relay_amulet", "Amuleto do Relé"),
        CIRCUIT_MASTER("Mestre dos Circuitos", "usar 15 relés numa expedição", "relay_blades", "Lâminas de Relé");

        private final String title;
        private final String condition;
        private final String itemId;
        private final String itemName;

        Unlock(String title, String condition, String itemId, String itemName) {
            this.title = title;
            this.condition = condition;
            this.itemId = itemId;
            this.itemName = itemName;
        }

        public String getTitle() {
            return title;
        }

        public String getCondition() {
            return condition;
        }

        public String getItemId() {
            return itemId;
        }

        public String getItemName() {
            return itemName;
        }
    }

    /** Relés numa única expedição para o Mestre dos Circuitos. */
    public static final int CIRCUIT_GOAL = 15;

    private final Path file;
    private final Set<Unlock> unlocked = EnumSet.noneOf(Unlock.class);

    public LegacyProgression(Path file) {
        this.file = file;
        load();
    }

    private void load() {
        if (file == null || !Files.isRegularFile(file)) {
            return;
        }
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            p.load(in);
        } catch (IOException | IllegalArgumentException e) {
            return; // ilegível: nada desbloqueado (o arquivo fica para inspeção)
        }
        for (String id : p.getProperty("unlocked", "").split(",")) {
            try {
                if (!id.isBlank()) {
                    unlocked.add(Unlock.valueOf(id.strip()));
                }
            } catch (IllegalArgumentException ignored) {
                // conquista de outra versão: ignorada
            }
        }
    }

    /**
     * Registra a conquista.
     *
     * @return verdadeiro só na primeira vez (as repetições não fazem nada)
     */
    public boolean unlock(Unlock u) {
        if (!unlocked.add(u)) {
            return false;
        }
        save();
        return true;
    }

    public boolean isUnlocked(Unlock u) {
        return unlocked.contains(u);
    }

    public Set<Unlock> getUnlocked() {
        return EnumSet.copyOf(unlocked.isEmpty() ? EnumSet.noneOf(Unlock.class) : unlocked);
    }

    /** Itens ainda bloqueados (fora das recompensas e das lojas) — com arquivo nulo, nenhum. */
    public Set<String> lockedItems() {
        Set<String> out = new LinkedHashSet<>();
        if (file == null) {
            return out;
        }
        for (Unlock u : Unlock.values()) {
            if (!unlocked.contains(u)) {
                out.add(u.getItemId());
            }
        }
        return out;
    }

    private void save() {
        if (file == null) {
            return;
        }
        StringBuilder ids = new StringBuilder();
        for (Unlock u : unlocked) {
            ids.append(ids.length() == 0 ? "" : ",").append(u.name());
        }
        Properties p = new Properties();
        p.setProperty("unlocked", ids.toString());
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            try (OutputStream out = Files.newOutputStream(tmp)) {
                p.store(out, "Dungeon Zero - Legado do Zero");
            }
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            // sem disco: o desbloqueio vale nesta sessão e será gravado na próxima conquista
        }
    }
}
