package dungeonzero.core;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Image;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WindowIconsTest {

    @Test
    @DisplayName("D04 (parcial) — Ícones são carregados do classpath (o mesmo mecanismo vale dentro do JAR)")
    void iconsLoadFromClasspath() {
        List<Image> icons = WindowIcons.load();
        assertEquals(WindowIcons.RESOURCES.length, icons.size());
        int[] sizes = {16, 32, 64, 256};
        for (int i = 0; i < sizes.length; i++) {
            assertEquals(sizes[i], icons.get(i).getWidth(null));
        }
    }
}
