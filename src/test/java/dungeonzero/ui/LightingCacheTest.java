package dungeonzero.ui;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * LC01: o cache de luz tem teto de memória (regressão: falta de memória nas lutas da Fundição, 1.2.0).
 * LC02: a camada de luz escrita direto nos pixels é igual à antiga composição DstOut do Java2D.
 */
class LightingCacheTest {

    @Test
    @DisplayName("LC01 — Ondas que crescem a cada quadro não enchem a memória: cache limitado por bytes")
    void boundedCache() {
        LightingRenderer lighting = new LightingRenderer();
        BufferedImage frame = new BufferedImage(960, 640, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = frame.createGraphics();
        try {
            for (int i = 0; i < 3000; i++) {
                double radius = 40 + (i % 600) * 1.5;           // onda de choque de 40 a ~940 px
                double intensity = 0.3 + (i % 37) / 60.0;        // brilho variando
                lighting.render(g, List.of(new LightSource(480, 320, radius, intensity),
                        new LightSource(200, 200, 150 + Math.sin(i) * 6, 1.0)), 960, 640);
                assertTrue(lighting.cachedBytes() <= LightingRenderer.MAX_CACHED_BYTES + 4L * 2000 * 2000,
                        "cache passou do teto: " + lighting.cachedBytes());
            }
        } finally {
            g.dispose();
        }
        assertTrue(lighting.cachedBytes() <= LightingRenderer.MAX_CACHED_BYTES + 4L * 2000 * 2000);
        assertEquals(40, LightingRenderer.quantize(40.6));
        assertEquals(64, LightingRenderer.quantize(63.2));
        assertEquals(304, LightingRenderer.quantize(301));
    }

    @Test
    @DisplayName("LC02 — Luz escrita nos pixels = composição DstOut anterior (≥ 95% dos pixels a ±1/255 do alfa; máximo 8/255)")
    void sameAsReference() {
        LightingRenderer lighting = new LightingRenderer();
        BufferedImage frame = new BufferedImage(960, 640, BufferedImage.TYPE_INT_ARGB);
        java.util.Random rnd = new java.util.Random(5);
        java.awt.Color[] darkness = {dungeonzero.utils.Palette.AMBIENT_DARKNESS, dungeonzero.utils.Palette.CAVERN_DARKNESS,
                dungeonzero.utils.Palette.FOUNDRY_DARKNESS, dungeonzero.utils.Palette.SANCTUARY_DARKNESS};
        for (int round = 0; round < 12; round++) {
            java.util.List<LightSource> lights = new java.util.ArrayList<>();
            int n = 1 + rnd.nextInt(14);
            for (int i = 0; i < n; i++) {
                // inclui luzes cortadas pelas bordas e sobrepostas
                lights.add(new LightSource(-80 + rnd.nextDouble() * 1120, -80 + rnd.nextDouble() * 800,
                        8 + rnd.nextDouble() * 300, 0.2 + rnd.nextDouble() * 0.8));
            }
            java.awt.Color dark = darkness[round % darkness.length];
            Graphics2D g = frame.createGraphics();
            lighting.render(g, lights, 960, 640, dark);
            g.dispose();
            BufferedImage ref = lighting.renderReference(lights, 960, 640, dark);
            BufferedImage now = lighting.lastLightMap();
            int maxDiff = 0;
            long sum = 0;
            long over1 = 0;
            for (int y = 0; y < 640; y++) {
                for (int x = 0; x < 960; x++) {
                    int a = now.getRGB(x, y);
                    int b = ref.getRGB(x, y);
                    int d = Math.abs((a >>> 24) - (b >>> 24));
                    maxDiff = Math.max(maxDiff, d);
                    sum += d;
                    if (d > 1) {
                        over1++;
                    }
                }
            }
            // a referência usa a tabela de 256 cores do RadialGradientPaint: diferenças de arredondamento raras
            assertTrue(maxDiff <= 8, "diferença máxima de alfa " + maxDiff + " (rodada " + round + ")");
            assertTrue(over1 <= 960 * 640 / 20, "mais de 5% dos pixels com diferença > 1: " + over1);
            assertTrue(sum / (960.0 * 640) < 0.3, "diferença média de alfa " + sum / (960.0 * 640));
        }
    }
}
