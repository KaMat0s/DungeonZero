package dungeonzero.core;

import java.nio.file.Path;
import java.util.Properties;

/**
 * Checkpoints da campanha: marcos que permitem retomar depois de uma derrota (o salvamento normal só permite
 * fechar o jogo e continuar).
 * <p>
 * O checkpoint é registrado na chegada aos andares {@link #FLOORS} — na sala de entrada, depois das recompensas do
 * chefe anterior e antes de qualquer combate, compra ou coleta do novo trecho. Ele guarda a partida inteira no mesmo
 * formato do salvamento (vida, atributos, nível, XP, inventário, ouro, equipamentos e aprimoramentos, consumíveis,
 * Tecelagem, mercadores, seed e estado do gerador, memória da IA), com o identificador da expedição. A gravação é
 * atômica, com soma de verificação e cópia de reserva ({@link RunSave#write}).
 * <p>
 * Contra abusos: o checkpoint de outra expedição nunca é usado; retomar restaura exatamente o que foi gravado (o
 * progresso feito depois dele se perde); lojas e loot vêm da mesma seed (retomar não sorteia estoque novo).
 */
public final class CheckpointManager {

    /** Andares de checkpoint: início e a entrada depois de cada chefe (Keeper, Cavaleiro, Mantenedor, Malakar, Varkos). */
    public static final int[] FLOORS = {1, 6, 11, 16, 21, 26};

    private final Path file;

    /** @param file arquivo do checkpoint (null = sem disco, nada é gravado) */
    public CheckpointManager(Path file) {
        this.file = file;
    }

    public static boolean isCheckpointFloor(int floor) {
        for (int f : FLOORS) {
            if (f == floor) {
                return true;
            }
        }
        return false;
    }

    /** Último andar de checkpoint até o andar dado (1 no mínimo). */
    public static int lastCheckpointUpTo(int floor) {
        int best = FLOORS[0];
        for (int f : FLOORS) {
            if (f <= floor) {
                best = f;
            }
        }
        return best;
    }

    public Path getFile() {
        return file;
    }

    /** Grava o checkpoint da expedição (substitui o anterior). @return falso se não foi possível gravar */
    public boolean record(Properties snapshot, String expeditionId, int floor) {
        if (file == null) {
            return false;
        }
        Properties p = new Properties();
        p.putAll(snapshot);
        p.setProperty("expedition.id", expeditionId);
        p.setProperty("checkpoint.floor", String.valueOf(floor));
        boolean ok = RunSave.write(file, p);
        RunSave.log(file, (ok ? "checkpoint gravado: andar " : "FALHA ao gravar o checkpoint: andar ") + floor);
        return ok;
    }

    /**
     * Checkpoint da expedição, ou null se não existe, está danificado (vai para a reserva ou fica de lado, nunca
     * apagado em silêncio) ou pertence a outra expedição.
     */
    public Properties read(String expeditionId) {
        if (file == null || expeditionId == null || !RunSave.exists(file)) {
            return null;
        }
        Properties p = RunSave.read(file);
        if (p == null || !expeditionId.equals(p.getProperty("expedition.id"))) {
            return null;
        }
        return p;
    }

    /** Resumo do que será restaurado (andar, nível, ouro, itens), ou null sem checkpoint válido. */
    public Summary summary(String expeditionId) {
        Properties p = read(expeditionId);
        if (p == null) {
            return null;
        }
        try {
            int floor = Integer.parseInt(p.getProperty("checkpoint.floor", p.getProperty("floor")));
            int level = Integer.parseInt(p.getProperty("player.level", "1"));
            String[] wallet = p.getProperty("wallet", "0;0").split(";");
            int items = 0;
            for (String key : p.stringPropertyNames()) {
                if (key.matches("inv\\.\\d+")) {
                    items++;
                }
            }
            return new Summary(floor, level, Integer.parseInt(wallet[0]), items);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Remove o checkpoint (nova expedição ou expedição encerrada); vai para a cópia de reserva. */
    public void clear(String reason) {
        if (file != null && RunSave.exists(file)) {
            RunSave.delete(file, reason);
        }
    }

    /** O que um checkpoint restaura. */
    public record Summary(int floor, int level, int gold, int itemEntries) {
    }
}
