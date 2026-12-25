package dungeonzero.ui;

import dungeonzero.dungeon.DungeonGenerator;
import dungeonzero.dungeon.Floor;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomType;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.caverns.DesecratedKnight;
import dungeonzero.entities.caverns.Malakar;
import dungeonzero.utils.GameConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AR01–AR04 (1.4.3, §5/§6/§8) — Arenas próprias só nos andares de chefe, sem clarear o bioma e sem ocupar o centro
 * da luta; indicador de vulnerabilidade; limite das luzes de projéteis.
 */
class Arena143Test {

    private static final DungeonGenerator GENERATOR = new DungeonGenerator();

    private static Room bossRoom(int floor) {
        Floor f = GENERATOR.generate(floor, new Random(1001), Difficulty.NORMAL);
        for (Room r : f.getRooms()) {
            if (r.getType() == RoomType.BOSS) {
                return r;
            }
        }
        throw new AssertionError("andar " + floor + " sem sala de chefe");
    }

    @Test
    @DisplayName("AR01 — Composição própria só nas salas de chefe dos andares 5/10/15/20/25/30, uma para cada chefe")
    void themesOnlyOnBossFloors() {
        Set<ArenaRenderer.Theme> seen = EnumSet.noneOf(ArenaRenderer.Theme.class);
        for (int floor = 1; floor <= 30; floor++) {
            Floor f = GENERATOR.generate(floor, new Random(1001), Difficulty.NORMAL);
            for (Room r : f.getRooms()) {
                ArenaRenderer.Theme t = ArenaRenderer.themeOf(r, floor);
                if (r.getType() == RoomType.BOSS && floor % 5 == 0) {
                    assertNotNull(t, "andar " + floor);
                    assertTrue(seen.add(t), "tema repetido: " + t);
                } else {
                    assertNull(t, "andar " + floor + " " + r.getType());
                    assertTrue(ArenaRenderer.lights(r, floor, 0).isEmpty());
                }
            }
        }
        assertEquals(6, seen.size());
    }

    @Test
    @DisplayName("AR02 — A escuridão da arena muda só a cor (mesma opacidade do bioma) e as luzes fixas são poucas")
    void darknessKeepsAlpha() {
        Color base = new Color(10, 10, 10, 150);
        for (int floor = 5; floor <= 30; floor += 5) {
            Room r = bossRoom(floor);
            Color c = ArenaRenderer.darkness(r, floor, base);
            assertEquals(base.getAlpha(), c.getAlpha(), "andar " + floor);
            List<LightSource> lights = ArenaRenderer.lights(r, floor, 1.0);
            assertFalse(lights.isEmpty(), "andar " + floor + " sem luz própria");
            assertTrue(lights.size() <= 12, "andar " + floor + ": " + lights.size() + " luzes");
            for (LightSource l : lights) {
                assertTrue(l.intensity() <= 0.8, "luz forte demais");
            }
        }
    }

    @Test
    @DisplayName("AR03 — Estruturas da arena ficam rentes às paredes: o miolo da sala (onde o chefe luta e os avisos aparecem) fica quase todo livre")
    void architectureLeavesCenterFree() {
        int t = GameConfig.TILE_SIZE;
        for (int floor = 5; floor <= 30; floor += 5) {
            Room r = bossRoom(floor);
            BufferedImage img = new BufferedImage(r.getWidthPx(), r.getHeightPx(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            ArenaRenderer.paintArchitecture(g, r, floor);
            g.dispose();
            int x0 = 4 * t;
            int y0 = 4 * t;
            int x1 = r.getWidthPx() - 4 * t;
            int y1 = r.getHeightPx() - 4 * t;
            long painted = 0;
            long total = 0;
            for (int y = y0; y < y1; y++) {
                for (int x = x0; x < x1; x++) {
                    total++;
                    if ((img.getRGB(x, y) >>> 24) > 40) {
                        painted++;
                    }
                }
            }
            double share = painted / (double) total;
            assertTrue(share <= 0.08, "andar " + floor + ": " + Math.round(share * 1000) / 10.0 + "% do miolo pintado");
        }
    }

    @Test
    @DisplayName("AR04 — Indicador de vulnerabilidade só com a janela aberta; luzes de projéteis limitadas")
    void vulnerabilityAndLights() {
        Malakar m = new Malakar(300, 300);
        assertFalse(HUD.isVulnerable(m), "núcleo fechado");
        DesecratedKnight k = new DesecratedKnight(300, 300);
        assertFalse(HUD.isVulnerable(k));
        assertTrue(WorldRenderer.MAX_PROJECTILE_LIGHTS <= 12);
        assertTrue(WorldRenderer.HAZARD_SEPARATION_COLOR.getAlpha() <= 140, "contorno do perigo discreto");
    }
}
