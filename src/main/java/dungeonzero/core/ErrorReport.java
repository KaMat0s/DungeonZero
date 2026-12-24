package dungeonzero.core;

import dungeonzero.utils.GameConfig;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * Relatório de erros (1.4, preparação comercial): qualquer exceção não tratada (em qualquer thread) é anotada em
 * {@code erros.log}, na mesma pasta do salvamento, com data, versão do jogo, sistema e Java — o que o jogador manda
 * quando relata um problema. Nada é enviado pela rede. O arquivo é limitado a {@link #MAX_BYTES} (o mais antigo
 * vira {@code erros.log.1}).
 */
public final class ErrorReport {

    public static final long MAX_BYTES = 256 * 1024;
    private static volatile Path file;

    private ErrorReport() {
    }

    /** Instala o registro de erros na pasta dada (a do salvamento). */
    public static void install(Path folder) {
        if (folder == null) {
            return;
        }
        file = folder.resolve("erros.log");
        Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            record(t.getName(), e);
            if (previous != null) {
                previous.uncaughtException(t, e);
            } else {
                e.printStackTrace();
            }
        });
    }

    public static Path getFile() {
        return file;
    }

    /** Anota o erro (sem lançar nada: falhar ao anotar não pode derrubar o jogo). */
    public static synchronized void record(String thread, Throwable e) {
        Path f = file;
        if (f == null || e == null) {
            return;
        }
        try {
            Files.createDirectories(f.getParent());
            if (Files.exists(f) && Files.size(f) > MAX_BYTES) {
                Files.move(f, f.resolveSibling("erros.log.1"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            StringWriter trace = new StringWriter();
            e.printStackTrace(new PrintWriter(trace));
            String entry = "==== " + java.time.LocalDateTime.now().withNano(0) + "  Dungeon Zero v" + GameConfig.VERSION
                    + "  " + System.getProperty("os.name") + " " + System.getProperty("os.version") + "  Java "
                    + System.getProperty("java.version") + "  thread " + thread + System.lineSeparator()
                    + trace + System.lineSeparator();
            Files.writeString(f, entry, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException | RuntimeException ignored) {
            // sem disco: o erro ainda aparece no console
        }
    }
}
