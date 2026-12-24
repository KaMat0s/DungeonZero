package dungeonzero.core;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** ER01 (1.4): relatório de erros com versão, sistema e pilha, na pasta do salvamento. */
class ErrorReportTest {

    @Test
    @DisplayName("ER01 — Exceção anotada em erros.log com versão, sistema, Java e a pilha")
    void records() throws Exception {
        Path dir = Files.createTempDirectory("dz-erros");
        Thread.UncaughtExceptionHandler before = Thread.getDefaultUncaughtExceptionHandler();
        try {
            ErrorReport.install(dir);
            ErrorReport.record("teste", new IllegalStateException("falha de teste"));
            String log = Files.readString(dir.resolve("erros.log"));
            assertTrue(log.contains("Dungeon Zero v"), log);
            assertTrue(log.contains("Java "), log);
            assertTrue(log.contains("IllegalStateException: falha de teste"), log);
            assertTrue(log.contains("ErrorReportTest"), "pilha");
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(before);
        }
    }
}
