package dungeonzero.ui;

import dungeonzero.animation.AnimationLibrary;
import dungeonzero.animation.AnimationSet;
import dungeonzero.dungeon.Biome;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomLayouts;
import dungeonzero.dungeon.Tile;
import dungeonzero.entities.DungeonKeeper;
import dungeonzero.entities.caverns.DesecratedKnight;
import dungeonzero.systems.MessageSystem;
import dungeonzero.utils.HeroAtlas;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.Area;
import java.awt.image.BufferedImage;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 1.4.2 — barra do chefe sem sobreposição, faixa central fora do combate, arenas, escala do Keeper e leitura. */
class Visual142Test {

    @Test
    @DisplayName("VS01 — Barra do chefe: nome e fase no título; tática/estado na linha de baixo (nada sobreposto)")
    void bossBarSplitsTitleAndState() {
        String[] knight = HUD.bossTitle(new DesecratedKnight(100, 100));
        assertEquals("Cavaleiro Profanado", knight[0]);
        assertTrue(knight[1] != null && !knight[1].contains("Postura"), "fase sem a tática: " + knight[1]);
        assertTrue(knight[2] != null && knight[2].startsWith("Postura"), "tática na linha de estado: " + knight[2]);
        String[] keeper = HUD.bossTitle(new DungeonKeeper(100, 100));
        assertEquals("O Guardião", keeper[1]);
        assertTrue(keeper[2].startsWith("Carapaça") || keeper[2].equals("BRECHA!"), keeper[2]);
        assertNull(HUD.vulnerability(new DungeonKeeper(100, 100)), "sem janela de vulnerabilidade no início");
        BufferedImage img = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        FontMetrics fm = g.getFontMetrics();
        String fitted = HUD.ellipsize("Golpe retardado: espere a lâmina descer e mais um texto longo", fm, 120);
        assertTrue(fm.stringWidth(fitted) <= 120 && fitted.endsWith("…"), fitted);
        assertEquals("curto", HUD.ellipsize("curto", fm, 120));
        g.dispose();
    }

    @Test
    @DisplayName("VS02 — Faixa central (nome do andar, ajuste da Fundição) some ao começar o combate")
    void bannerDismissedWhenCombatStarts() {
        MessageSystem m = new MessageSystem();
        m.showBanner("A FUNDIÇÃO SE AJUSTA", "teste", MessageSystem.Tone.AI, 4.5);
        m.update(0.1);
        assertTrue(m.getBanner() != null);
        m.dismissBanner();
        m.update(0.25);
        assertTrue(m.getBanner() != null, "desvanece (não corta de uma vez)");
        m.update(0.25);
        assertNull(m.getBanner(), "some em menos de meio segundo depois de as portas fecharem");
        m.dismissBanner(); // sem faixa: nada acontece
        assertNull(m.getBanner());
    }

    @Test
    @DisplayName("VS03 — Arena gravada: só na sala do chefe, só nos ladrilhos de chão; salas comuns intactas")
    void arenaEngravingOnlyOnBossFloorTiles() {
        Room boss = RoomLayouts.createBossRoom();
        BufferedImage before = flat(boss);
        BufferedImage after = flat(boss);
        Graphics2D g = after.createGraphics();
        ArenaRenderer.paintFloor(g, boss, Biome.CAVERNS, 10);
        g.dispose();
        int changed = 0;
        for (int y = 0; y < before.getHeight(); y++) {
            for (int x = 0; x < before.getWidth(); x++) {
                if (before.getRGB(x, y) != after.getRGB(x, y)) {
                    changed++;
                    assertEquals(Tile.FLOOR, boss.getTile(x / 32, y / 32), "gravura fora do chão em " + x + "," + y);
                }
            }
        }
        assertTrue(changed > 2000, "círculo visível (" + changed + " px)");
        Room combat = RoomLayouts.createCombatRoom(new Random(3));
        BufferedImage c0 = flat(combat);
        BufferedImage c1 = flat(combat);
        Graphics2D gc = c1.createGraphics();
        ArenaRenderer.paintFloor(gc, combat, Biome.CAVERNS, 10);
        ArenaRenderer.paintVignette(gc, combat, 10);
        gc.dispose();
        for (int y = 0; y < c0.getHeight(); y += 7) {
            for (int x = 0; x < c0.getWidth(); x += 7) {
                assertEquals(c0.getRGB(x, y), c1.getRGB(x, y), "sala comum alterada");
            }
        }
        Area floor = ArenaRenderer.floorArea(boss);
        assertFalse(floor.contains(16, 16), "parede fora do recorte");
    }

    @Test
    @DisplayName("VS04 — Ênfase dos chefes 10/20/30: círculo maior e mais marcado que nos andares 5, 15 e 25")
    void majorBossesGetMoreEmphasis() {
        assertTrue(ArenaRenderer.isMajor(10) && ArenaRenderer.isMajor(20) && ArenaRenderer.isMajor(30));
        assertFalse(ArenaRenderer.isMajor(5) || ArenaRenderer.isMajor(15) || ArenaRenderer.isMajor(25));
        Room boss = RoomLayouts.createBossRoom();
        assertTrue(engraved(boss, 20) > engraved(boss, 15) * 1.15, "andar 20 mais marcado que o 15");
    }

    @Test
    @DisplayName("VS05 — Escala do Keeper: maior que o herói Modelo D e menor que Malakar; caixa de colisão igual")
    void keeperScaleRelativeToHero() {
        AnimationSet keeper = AnimationLibrary.get("crypt_keeper");
        HeroAtlas atlas = new HeroAtlas();
        HeroAtlas.Body idle = atlas.body(atlas.clip("idle.one.down")[0].body());
        int hero = idle.image().getHeight();
        int keeperH = opaqueHeight(keeper);
        assertTrue(keeperH > hero * 1.15, "Keeper " + keeperH + " px x herói " + hero + " px");
        assertTrue(keeperH < 121, "abaixo de Malakar (121 px): " + keeperH);
        DungeonKeeper k = new DungeonKeeper(0, 0);
        assertEquals(28, k.getWidth());
        assertEquals(20, k.getHeight());
    }

    @Test
    @DisplayName("VS06 — Leitura: contorno dos inimigos translúcido (elite segue único opaco); herói nunca some")
    void readabilityConstants() {
        int rimAlpha = WorldRenderer.RIM_CAVERNS >>> 24;
        assertTrue(rimAlpha > 0x30 && rimAlpha < 0x80, "contorno leve: " + rimAlpha);
        assertEquals(rimAlpha, WorldRenderer.RIM_FOUNDRY >>> 24);
        assertTrue(WorldRenderer.HERO_BLINK_ALPHA >= 0.25f && WorldRenderer.HERO_BLINK_ALPHA <= 0.6f);
    }

    private static int opaqueHeight(AnimationSet set) {
        BufferedImage sheet;
        try (java.io.InputStream in = Visual142Test.class.getResourceAsStream(AnimationLibrary.sheetPath(set.getName()))) {
            sheet = javax.imageio.ImageIO.read(in);
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
        int top = Integer.MAX_VALUE;
        int bottom = -1;
        for (int y = 0; y < set.getCellHeight(); y++) {
            for (int x = 0; x < set.getCellWidth(); x++) {
                if ((sheet.getRGB(x, y) >>> 24) > 40) {
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        return bottom - top + 1;
    }

    private static int engraved(Room room, int floor) {
        BufferedImage a = flat(room);
        BufferedImage b = flat(room);
        Graphics2D g = b.createGraphics();
        ArenaRenderer.paintFloor(g, room, Biome.CAVERNS, floor);
        g.dispose();
        int n = 0;
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                if (a.getRGB(x, y) != b.getRGB(x, y)) {
                    n++;
                }
            }
        }
        return n;
    }

    private static BufferedImage flat(Room room) {
        BufferedImage img = new BufferedImage(room.getWidthPx(), room.getHeightPx(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new java.awt.Color(60, 50, 70));
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        g.dispose();
        return img;
    }
}
