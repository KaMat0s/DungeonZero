package dungeonzero;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MainTest {

    @Test
    @DisplayName("Argumento --smoke-test é interpretado; sem ele o jogo abre normalmente")
    void smokeArgument() {
        assertEquals(0, Main.parseSmokeSeconds(new String[]{}), 1e-12);
        assertEquals(Main.DEFAULT_SMOKE_SECONDS, Main.parseSmokeSeconds(new String[]{"--smoke-test"}), 1e-12);
        assertEquals(2.5, Main.parseSmokeSeconds(new String[]{"--smoke-test=2.5"}), 1e-12);
        assertEquals(Main.DEFAULT_SMOKE_SECONDS, Main.parseSmokeSeconds(new String[]{"--smoke-test=abc"}), 1e-12);
    }
}
