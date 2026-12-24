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
    /** 1.4: dados de uma gravação que falhou, guardados para tentar de novo (nunca descartados em silêncio). */
    private final AtomicReference<Properties> failed = new AtomicReference<>();
    private volatile int failures;
    private ExecutorService executor;

    SaveWriter(Path file) {
        this.file = file;
    }

    /** Agenda a gravação (não bloqueia). */
    void submit(Properties data) {
        failed.set(null); // o pedido novo é mais recente que o que falhou
        if (pending.getAndSet(data) == null) {
            executor().submit(this::writePending);
        }
    }

    /** Tenta de novo a última gravação que falhou (chamado periodicamente pelo jogo). @return se havia algo */
    boolean retryFailed() {
        Properties data = failed.getAndSet(null);
        if (data == null) {
            return false;
        }
        if (pending.compareAndSet(null, data)) {
            executor().submit(this::writePending);
        }
        return true;
    }

    /** Há uma gravação que falhou esperando nova tentativa. */
    boolean hasFailedWrite() {
        return failed.get() != null;
    }

    /** Gravações que falharam desde a abertura. */
    int getFailures() {
        return failures;
    }

    /** Grava agora, na thread atual, depois de esperar a gravação em andamento (ao fechar o jogo). */
    boolean writeNow(Properties data) {
        flush();
        pending.set(null);
        failed.set(null);
        lastWriteOk = RunSave.write(file, data);
        if (!lastWriteOk) {
            failures++;
            failed.set(data);
        }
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
        failed.set(null);
        flush();
    }

    private void writePending() {
        Properties data = pending.getAndSet(null);
        if (data != null) {
            lastWriteOk = RunSave.write(file, data);
            if (!lastWriteOk) {
                failures++;
                failed.compareAndSet(null, data); // guarda para tentar de novo, a menos que já haja um pedido novo
                if (pending.get() != null) {
                    failed.set(null);
                }
            }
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
