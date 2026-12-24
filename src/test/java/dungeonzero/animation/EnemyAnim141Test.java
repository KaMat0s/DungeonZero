package dungeonzero.animation;

import dungeonzero.entities.Enemy;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.caverns.CorruptedKnight;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 1.4.1 — inimigos das Cavernas e da Fundição: quebra de postura, atordoamento e elementos desenhados por quadro. */
class EnemyAnim141Test {

    private static final double DT = 1.0 / 60;
    private static final List<String> SPECIES = java.util.stream.Stream.of(AnimationLibrary.CAVERN_SETS,
            AnimationLibrary.FOUNDRY_SETS.subList(0, 8)).flatMap(List::stream).toList();

    private static BufferedImage sheet(String name) throws Exception {
        try (InputStream in = AnimationLibrary.class.getResourceAsStream(AnimationLibrary.sheetPath(name))) {
            return ImageIO.read(in);
        }
    }

    private static BufferedImage frame(String name, String clip, int index) throws Exception {
        AnimationSet set = AnimationLibrary.get(name);
        BufferedImage s = sheet(name);
        AnimationClip c = set.clip(clip);
        return s.getSubimage(index * set.getCellWidth(), c.row() * set.getCellHeight(), set.getCellWidth(), set.getCellHeight());
    }

    @Test
    @DisplayName("EA01 — As 18 criaturas (10 das Cavernas, 8 da Fundição) têm quebra de postura (uma vez) e atordoamento (laço)")
    void postureAndStunClips() {
        assertEquals(18, SPECIES.size());
        for (String name : SPECIES) {
            AnimationSet set = AnimationLibrary.get(name);
            assertTrue(set.has("posture"), name + " sem quebra de postura");
            AnimationClip p = set.clip("posture");
            assertFalse(p.loop(), name);
            assertTrue(p.frames() >= 4, name);
            AnimationClip s = set.clip("stagger");
            assertTrue(s.loop(), name);
        }
    }

    @Test
    @DisplayName("EA02 — Postura quebrada toca o tranco e depois o atordoamento; atordoamento comum vai direto ao laço")
    void postureThenStun() {
        Enemy knight = new CorruptedKnight(100, 100, Difficulty.NORMAL);
        knight.update(DT);
        AnimationController anim = knight.getAnimation();
        assertNotNull(anim);
        knight.stun(0.6);
        knight.update(DT);
        assertEquals(AnimationState.STAGGER, anim.getState(), "atordoamento comum");
        for (int i = 0; i < 60; i++) {
            knight.update(DT);
        }
        Enemy k2 = new CorruptedKnight(100, 100, Difficulty.NORMAL);
        k2.update(DT);
        boolean broke = false;
        for (int i = 0; i < 200 && !broke; i++) {
            broke = k2.addPosture(50);
        }
        assertTrue(k2.isPostureBroken(), "postura quebrada no teste");
        k2.update(DT);
        assertEquals(AnimationState.POSTURE, k2.getAnimation().getState(), "tranco da quebra");
        for (int i = 0; i < 30; i++) {
            k2.update(DT);
        }
        assertEquals(AnimationState.STAGGER, k2.getAnimation().getState(), "depois, o atordoamento");
    }

    @Test
    @DisplayName("EA03 — Atordoamento desenha estrelas sobre a cabeça e a quebra de postura, estilhaços dourados")
    void stunStarsAndPostureShards() throws Exception {
        for (String name : SPECIES) {
            int stars = count(frame(name, "stagger", 0), 255, 236, 140) + count(frame(name, "stagger", 0), 180, 160, 100);
            assertTrue(stars >= 4, name + ": estrelas " + stars);
            int shards = count(frame(name, "posture", 0), 255, 214, 92) + count(frame(name, "posture", 1), 255, 214, 92);
            assertTrue(shards >= 3, name + ": estilhaços " + shards);
        }
    }

    @Test
    @DisplayName("EA04 — Engrenagens giram e correntes balançam quadro a quadro (o desenho muda entre quadros do repouso)")
    void mechanicalPartsMove() throws Exception {
        for (String name : List.of("fdy_presser", "fdy_riveter", "fdy_bellows", "fdy_harpooner", "fdy_weaver")) {
            BufferedImage a = frame(name, "idle", 0);
            BufferedImage b = frame(name, "idle", 2);
            int diff = 0;
            for (int y = 0; y < a.getHeight(); y++) {
                for (int x = 0; x < a.getWidth(); x++) {
                    diff += a.getRGB(x, y) != b.getRGB(x, y) ? 1 : 0;
                }
            }
            assertTrue(diff >= 20, name + ": repouso estático (" + diff + " px)");
        }
    }

    private static int count(BufferedImage img, int r, int g, int b) {
        int n = 0;
        int want = (r << 16) | (g << 8) | b;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int c = img.getRGB(x, y);
                if ((c >>> 24) > 0 && (c & 0xFFFFFF) == want) {
                    n++;
                }
            }
        }
        return n;
    }

    @Test
    @DisplayName("EA05 — Quadros recortados (1.4.1, memória): célula remontada igual à da folha em todas as folhas; espelho e clarão no lugar certo")
    void croppedFramesMatchSheets() throws Exception {
        dungeonzero.utils.AssetManager assets = new dungeonzero.utils.AssetManager();
        long sheetBytes = 0;
        long croppedBytes = 0;
        for (String name : AnimationLibrary.ALL_SETS) {
            AnimationSet set = AnimationLibrary.get(name);
            BufferedImage raw = sheet(name);
            // mesma conversão da carga (ARGB composto): só os semitransparentes mudam de arredondamento
            BufferedImage s = new BufferedImage(raw.getWidth(), raw.getHeight(), BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics g = s.getGraphics();
            g.drawImage(raw, 0, 0, null);
            g.dispose();
            sheetBytes += (long) s.getWidth() * s.getHeight() * 4;
            for (AnimationClip c : set.getClips().values()) {
                for (int f = 0; f < c.frames(); f++) {
                    BufferedImage cell = assets.animationFrame(set, c.row(), f, false, false);
                    for (int y = 0; y < set.getCellHeight(); y++) {
                        for (int x = 0; x < set.getCellWidth(); x++) {
                            int a = s.getRGB(f * set.getCellWidth() + x, c.row() * set.getCellHeight() + y);
                            int b = cell.getRGB(x, y);
                            if ((a >>> 24) == 0 && (b >>> 24) == 0) {
                                continue;
                            }
                            assertEquals(a, b, name + "." + c.name() + "[" + f + "] em " + x + "," + y);
                        }
                    }
                    dungeonzero.utils.AssetManager.AnimFrame cr = assets.animationSprite(set, c.row(), f, false, false);
                    croppedBytes += (long) cr.image().getWidth() * cr.image().getHeight() * 4;
                    dungeonzero.utils.AssetManager.AnimFrame left = assets.animationSprite(set, c.row(), f, true, false);
                    assertEquals(set.getCellWidth() - cr.offX() - cr.image().getWidth(), left.offX());
                    assertEquals(cr.offY(), left.offY());
                }
            }
        }
        assertTrue(croppedBytes < sheetBytes * 0.5, "recorte: " + croppedBytes / 1e6 + " MB de " + sheetBytes / 1e6 + " MB");
    }
}
