package dungeonzero.core;

import java.nio.file.Path;
import java.util.Properties;

/**
 * Checkpoints da campanha (1.3: um por andar): permitem retomar do começo do andar depois de uma derrota (o
 * salvamento normal só permite fechar o jogo e continuar de onde parou).
 * <p>
 * O checkpoint é registrado ao entrar em <b>cada um dos 30 andares</b> — na sala de entrada, depois das recompensas
 * do chefe anterior e antes de qualquer combate, compra, coleta ou consumível do andar. Ele guarda a partida inteira
 * no formato do salvamento (vida, atributos, nível, XP, inventário, ouro, equipamentos e aprimoramentos, consumíveis,
 * Tecelagem, mercadores, seed e estado do gerador, memória da IA), com o identificador da expedição. Só o checkpoint
 * do andar atual é guardado: os anteriores já foram concluídos e nunca são refeitos. A gravação é atômica, com soma de
 * verificação e cópia de reserva ({@link RunSave#write}), e acontece numa thread de gravação (sem travar o quadro).
 * <p>
 * O <b>registro da expedição</b> (derrotas, tentativas por andar, causa da última derrota e se há uma retomada
 * pendente) é gravado no mesmo arquivo a cada derrota ({@link #recordDeath}), para que fechar o jogo ou voltar ao
 * menu depois de morrer não apague o progresso nem a contagem de mortes.
 * <p>
 * Contra abusos: o checkpoint de outra expedição nunca é usado; retomar restaura exatamente o que foi gravado (o
 * progresso feito depois dele se perde); lojas e loot vêm da mesma seed (retomar não sorteia estoque novo); as
 * recompensas de um chefe só existem no checkpoint do andar seguinte, depois de entregues.
 */
public final class CheckpointManager {

    /** Primeiro e último andar com checkpoint (todos os andares da campanha). */
    public static final int FIRST_FLOOR = 1;

    private final Path file;
    private final SaveWriter writer;

    /** @param file arquivo do checkpoint (null = sem disco, nada é gravado) */
    public CheckpointManager(Path file) {
        this.file = file;
        this.writer = file == null ? null : new SaveWriter(file);
    }

    /** Todo andar da campanha tem checkpoint (1.3). */
    public static boolean isCheckpointFloor(int floor) {
        return floor >= FIRST_FLOOR && floor <= dungeonzero.utils.GameConfig.FINAL_FLOOR;
    }

    /** Checkpoint válido para quem chegou ao andar dado: o próprio andar (1 no mínimo). */
    public static int lastCheckpointUpTo(int floor) {
        return Math.max(FIRST_FLOOR, Math.min(dungeonzero.utils.GameConfig.FINAL_FLOOR, floor));
    }

    public Path getFile() {
        return file;
    }

    /**
     * Agenda a gravação do checkpoint da expedição (substitui o anterior). Não bloqueia o quadro.
     *
     * @return falso se não há disco ou se a última gravação falhou
     */
    public boolean record(Properties snapshot, String expeditionId, int floor) {
        if (file == null) {
            return false;
        }
        Properties p = new Properties();
        p.putAll(snapshot);
        p.setProperty("expedition.id", expeditionId);
        p.setProperty("checkpoint.floor", String.valueOf(floor));
        p.remove("pending.retry");
        boolean lastOk = writer.isLastWriteOk();
        writer.submit(p);
        RunSave.log(file, "checkpoint agendado: andar " + floor);
        return lastOk;
    }

    /**
     * Grava o checkpoint já, nesta thread (1.4: ao entrar no andar). Assim ele está no disco antes de qualquer
     * salvamento do andar novo: um fechamento no meio da troca de andar nunca deixa o salvo à frente do checkpoint.
     *
     * @return falso se não há disco ou a gravação falhou (fica guardada para tentar de novo)
     */
    public boolean recordNow(Properties snapshot, String expeditionId, int floor) {
        if (file == null) {
            return false;
        }
        Properties p = new Properties();
        p.putAll(snapshot);
        p.setProperty("expedition.id", expeditionId);
        p.setProperty("checkpoint.floor", String.valueOf(floor));
        p.remove("pending.retry");
        boolean ok = writer.writeNow(p);
        RunSave.log(file, (ok ? "checkpoint gravado: andar " : "FALHA ao gravar o checkpoint do andar ") + floor);
        return ok;
    }

    /** Tenta de novo uma gravação de checkpoint que falhou. */
    public boolean retryFailed() {
        return writer != null && writer.retryFailed();
    }

    /** Há um checkpoint que não chegou ao disco. */
    public boolean hasFailedWrite() {
        return writer != null && writer.hasFailedWrite();
    }

    /** Espera as gravações agendadas (antes de ler, retomar ou fechar o jogo). */
    public void flush() {
        if (writer != null) {
            writer.flush();
        }
    }

    /**
     * Grava no checkpoint o registro da derrota: total de derrotas, tentativas por andar, causa e a retomada pendente.
     * O estado do começo do andar não muda.
     *
     * @return falso se não há checkpoint desta expedição ou se a gravação falhou
     */
    public boolean recordDeath(String expeditionId, int deaths, String attempts, String cause) {
        Properties p = read(expeditionId);
        if (p == null) {
            return false;
        }
        p.setProperty("expedition.deaths", String.valueOf(deaths));
        p.setProperty("expedition.attempts", attempts == null ? "" : attempts);
        p.setProperty("death.cause", cause == null ? "" : cause);
        p.setProperty("pending.retry", "true");
        boolean ok = writer.writeNow(p);
        RunSave.log(file, (ok ? "derrota registrada: " : "FALHA ao registrar a derrota: ") + deaths);
        return ok;
    }

    /**
     * Checkpoint da expedição, ou null se não existe, está danificado (vai para a reserva ou fica de lado, nunca
     * apagado em silêncio) ou pertence a outra expedição.
     */
    public Properties read(String expeditionId) {
        if (file == null || expeditionId == null) {
            return null;
        }
        flush();
        if (!RunSave.exists(file)) {
            return null;
        }
        Properties p = RunSave.read(file);
        if (p == null || !expeditionId.equals(p.getProperty("expedition.id"))) {
            return null;
        }
        return p;
    }

    /** Checkpoint com uma retomada pendente (o jogador morreu e saiu sem retentar), de qualquer expedição; ou null. */
    public Properties readPending() {
        if (file == null) {
            return null;
        }
        flush();
        if (!RunSave.exists(file)) {
            return null;
        }
        Properties p = RunSave.read(file);
        return p != null && "true".equals(p.getProperty("pending.retry")) ? p : null;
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
        if (writer != null) {
            writer.cancelPending();
        }
        if (file != null && RunSave.exists(file)) {
            RunSave.delete(file, reason);
        }
    }

    /** O que um checkpoint restaura. */
    public record Summary(int floor, int level, int gold, int itemEntries) {
    }
}
