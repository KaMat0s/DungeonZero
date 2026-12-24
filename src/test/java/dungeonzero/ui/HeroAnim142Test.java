package dungeonzero.ui;

import dungeonzero.utils.HeroAtlas;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** HR01–HR03 (1.4.2) — Animações do Modelo D: esquerda sem espelho, corrida própria e tronco sempre presente. */
class HeroAnim142Test {

    private static final HeroAtlas ATLAS = new HeroAtlas();

    @Test
    @DisplayName("HR01 — Vista esquerda: golpes, especiais, bloqueio, aparo, contra-ataque, dano e recarga sem quadro espelhado (a armadura assimétrica não inverte)")
    void leftNotMirrored() {
        int checked = 0;
        for (String name : ATLAS.clipNames()) {
            boolean left = name.endsWith(".left") || name.contains(".left.");
            boolean kind = name.startsWith("atk.") || name.startsWith("spc.") || name.startsWith("block.")
                    || name.startsWith("parry.") || name.startsWith("counter.") || name.startsWith("hurt.")
                    || name.startsWith("reload.");
            if (!left || !kind) {
                continue;
            }
            for (HeroAtlas.Frame f : ATLAS.clip(name)) {
                assertFalse(f.body().startsWith("M:"), name + " usa quadro espelhado: " + f.body());
                assertTrue(f.body().contains("left"), name + " usa corpo de outra vista: " + f.body());
                checked++;
            }
        }
        assertTrue(checked > 250, "clipes da esquerda conferidos: " + checked);
    }

    @Test
    @DisplayName("HR02 — Corrida com quadros próprios: corpo inclinado para a frente nas vistas de lado, pés no mesmo lugar do andar")
    void runFrames() {
        for (String v : new String[]{"right", "left", "down", "up"}) {
            HeroAtlas.Frame[] run = ATLAS.clip("run.one." + v);
            assertNotNull(run);
            for (HeroAtlas.Frame f : run) {
                assertTrue(f.body().startsWith("run_" + v + "_"), "corrida usa quadro próprio: " + f.body());
            }
        }
        for (String v : new String[]{"right", "left"}) {
            HeroAtlas.Body walk = ATLAS.body("walk_" + v + "_1");
            HeroAtlas.Body run = ATLAS.body("run_" + v + "_1");
            double lean = centroidX(run, 0, 30) - centroidX(walk, 0, 30);
            assertTrue(v.equals("right") ? lean >= 1 : lean <= -1, v + ": cabeça e ombros à frente (" + lean + " px)");
            double feet = centroidX(run, -6, 0) - centroidX(walk, -6, 0);
            assertTrue(Math.abs(feet) <= 1.5, "pés no lugar (" + feet + " px)");
        }
    }

    @Test
    @DisplayName("HR03 — Tronco presente em todos os quadros: nenhum buraco transparente dentro da silhueta (o defeito da 1.4.1 deixava 35–157 px)")
    void noTorsoHoles() throws Exception {
        Properties props = new Properties();
        try (InputStream in = HeroAtlas.class.getResourceAsStream(HeroAtlas.FOLDER + "hero_frames.properties")) {
            props.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
        }
        BufferedImage atlas;
        try (InputStream in = HeroAtlas.class.getResourceAsStream(HeroAtlas.FOLDER + "hero_frames.png")) {
            atlas = ImageIO.read(in);
        }
        String[] frames = props.getProperty("frames").split(",");
        int cols = Integer.parseInt(props.getProperty("columns"));
        String[] cell = props.getProperty("cell").split("x");
        int cw = Integer.parseInt(cell[0]);
        int ch = Integer.parseInt(cell[1]);
        for (int i = 0; i < frames.length; i++) {
            BufferedImage c = atlas.getSubimage((i % cols) * cw, (i / cols) * ch, cw, ch);
            int holes = enclosedTransparent(c);
            assertTrue(holes <= 30, frames[i] + ": " + holes + " px transparentes dentro da silhueta");
        }
    }

    /**
     * Centro horizontal (em coordenadas da âncora) das linhas [a, b) do desenho recortado: a partir do topo se a >= 0,
     * a partir da base se a < 0.
     */
    private static double centroidX(HeroAtlas.Body body, int a, int b) {
        BufferedImage img = body.image();
        int h = img.getHeight();
        int y0 = a >= 0 ? a : h + a;
        int y1 = a >= 0 ? b : h + b;
        long sum = 0;
        int n = 0;
        for (int y = Math.max(0, y0); y < Math.min(h, y1); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if ((img.getRGB(x, y) >>> 24) != 0) {
                    sum += x;
                    n++;
                }
            }
        }
        return (n == 0 ? 0 : sum / (double) n) + body.offX();
    }

    /** Pixels transparentes que não alcançam a borda da célula sem atravessar a figura. */
    static int enclosedTransparent(BufferedImage c) {
        int w = c.getWidth();
        int h = c.getHeight();
        boolean[] outside = new boolean[w * h];
        ArrayDeque<Integer> q = new ArrayDeque<>();
        for (int x = 0; x < w; x++) {
            q.add(x);
            q.add((h - 1) * w + x);
        }
        for (int y = 0; y < h; y++) {
            q.add(y * w);
            q.add(y * w + w - 1);
        }
        while (!q.isEmpty()) {
            int p = q.poll();
            if (outside[p] || (c.getRGB(p % w, p / w) >>> 24) != 0) {
                continue;
            }
            outside[p] = true;
            int x = p % w;
            int y = p / w;
            if (x > 0) q.add(p - 1);
            if (x < w - 1) q.add(p + 1);
            if (y > 0) q.add(p - w);
            if (y < h - 1) q.add(p + w);
        }
        int holes = 0;
        for (int p = 0; p < w * h; p++) {
            if (!outside[p] && (c.getRGB(p % w, p / w) >>> 24) == 0) {
                holes++;
            }
        }
        return holes;
    }
}
