package dungeonzero.core;

import javax.imageio.ImageIO;
import java.awt.Image;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Carrega o ícone da janela a partir dos recursos do classpath (funciona também dentro do JAR).
 */
final class WindowIcons {

    static final String[] RESOURCES = {
            "/icons/dungeonzero-16.png",
            "/icons/dungeonzero-32.png",
            "/icons/dungeonzero-64.png",
            "/icons/dungeonzero-256.png"
    };

    private WindowIcons() {
    }

    /** Ícones disponíveis; uma lista vazia mantém o ícone padrão (o jogo não depende dele para rodar). */
    static List<Image> load() {
        List<Image> icons = new ArrayList<>();
        for (String path : RESOURCES) {
            try (InputStream in = WindowIcons.class.getResourceAsStream(path)) {
                if (in != null) {
                    icons.add(ImageIO.read(in));
                }
            } catch (IOException e) {
                System.err.println("Ícone não carregado: " + path + " (" + e.getMessage() + ")");
            }
        }
        return icons;
    }
}
