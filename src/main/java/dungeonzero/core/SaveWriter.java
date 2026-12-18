package dungeonzero.core;

import java.nio.file.Path;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Grava a partida salva fora da thread do jogo, para que um disco lento (ou um antivírus) não trave a tela no
 * salvamento automático. Os dados são montados na thread do jogo (sem condição de corrida) e só a escrita do arquivo
 * vai para esta thread única. Se chegam dois pedidos antes da escrita, só o mais novo é gravado.
 */
final class SaveWriter {

    private final Path file;
    private final AtomicReference<Properties> pending = new AtomicReference<>();
    private volatile boolean lastWriteOk = true;
    private ExecutorService executor;

    SaveWriter(Path file) {
        this.file = file;
    }

    /** Agenda a gravação (não bloqueia). */
    void submit(Properties data) {
        if (pending.getAndSet(data) == null) {
            executor().submit(this::writePending);
        }
    }

    /** Grava agora, na thread atual, depois de esperar a gravação em andamento (ao fechar o jogo). */
    boolean writeNow(Properties data) {
        flush();
        pending.set(null);
        lastWriteOk = RunSave.write(file, data);
        return lastWriteOk;
    }

    /** Espera as gravações agendadas terminarem (até 3 s). */
    void flush() {
        if (executor == null) {
            return;
        }
        Future<?> done = executor.submit(() -> { });
        try {
            done.get(3, TimeUnit.SECONDS);
        } catch (Exception interruptedOrTimeout) {
            if (interruptedOrTimeout instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /** Resultado da última gravação concluída. */
    boolean isLastWriteOk() {
        return lastWriteOk;
    }

    /** Descarta o que estiver agendado (ex.: a partida acabou e o arquivo vai ser apagado). */
    void cancelPending() {
        pending.set(null);
        flush();
    }

    private void writePending() {
        Properties data = pending.getAndSet(null);
        if (data != null) {
            lastWriteOk = RunSave.write(file, data);
        }
    }

    private synchronized ExecutorService executor() {
        if (executor == null) {
            executor = Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "dungeonzero-save");
                t.setDaemon(true);
                return t;
            });
        }
        return executor;
    }
}
