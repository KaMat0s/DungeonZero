package dungeonzero.ui;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HUDTest {

    @Test
    @DisplayName("Tempo formatado como mm:ss")
    void formatTime() {
        assertEquals("00:00", HUD.formatTime(0));
        assertEquals("00:00", HUD.formatTime(-3));
        assertEquals("01:15", HUD.formatTime(75.9));
        assertEquals("59:59", HUD.formatTime(3599));
    }
}
