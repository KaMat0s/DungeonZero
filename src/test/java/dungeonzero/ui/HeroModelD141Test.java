package dungeonzero.ui;

import dungeonzero.entities.Direction;
import dungeonzero.entities.Player;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.Weapon;
import dungeonzero.items.WeaponCategory;
import dungeonzero.utils.HeroAtlas;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 1.4.1 — herói "Modelo D": quadros da referência, clipes por categoria, arma na mão e escolha do quadro. */
class HeroModelD141Test {

    private static final HeroAtlas atlas = new HeroAtlas();
    private static final String[] VIEWS = {"down", "up", "right", "left"};
    private static final String[] GROUPS = {"one", "dual", "heavy", "fist", "bow"};

    @Test
    @DisplayName("HM01 — Todos os clipes existem: 14 categorias x 4 vistas (preparo, pesado, golpes A/B, recuperação, especial) e os estados gerais")
    void allClipsPresent() {
        for (WeaponCategory c : WeaponCategory.values()) {
            for (String v : VIEWS) {
                for (String part : new String[]{"windup", "heavy", "strikeA", "strikeB", "recovery"}) {
                    assertClip("atk." + c.name() + "." + v + "." + part);
                }
                assertClip("spc." + c.name() + "." + v);
            }
        }
        for (String g : GROUPS) {
            for (String v : VIEWS) {
                for (String k : new String[]{"idle", "walk", "run", "block", "parry", "counter", "hurt"}) {
                    assertClip(k + "." + g + "." + v);
                }
            }
        }
        for (String v : VIEWS) {
            for (String k : new String[]{"dodge", "death", "potion", "cast", "reload"}) {
                assertClip(k + "." + v);
            }
        }
    }

    private static void assertClip(String name) {
        HeroAtlas.Frame[] clip = atlas.clip(name);
        assertNotNull(clip, "clipe ausente: " + name);
        assertTrue(clip.length > 0, name);
        for (HeroAtlas.Frame f : clip) {
            assertNotNull(atlas.body(f.body()), name);
        }
    }

    @Test
    @DisplayName("HM02 — Toda arma do catálogo tem desenho na mão, nos 32 ângulos, com o cabo no ponto da mão")
    void everyWeaponHasHeldSprite() {
        int weapons = 0;
        for (String id : ItemCatalog.ids()) {
            Object item;
            try {
                item = ItemCatalog.equipment(id);
            } catch (IllegalArgumentException e) {
                continue;
            }
            if (!(item instanceof Weapon)) {
                continue;
            }
            weapons++;
            assertTrue(HeroAtlas.hasWeaponSprite(id), "sem arma na mão: " + id);
            for (int k = 0; k < HeroAtlas.WEAPON_ANGLES; k++) {
                HeroAtlas.Body b = atlas.weapon(id, k * 360.0 / HeroAtlas.WEAPON_ANGLES);
                assertNotNull(b, id + " ângulo " + k);
                // o ponto da mão (0,0) fica dentro (ou na borda) do desenho: a arma não flutua longe da mão
                int px = -b.offX();
                int py = -b.offY();
                boolean near = false;
                for (int y = Math.max(0, py - 3); y <= Math.min(b.image().getHeight() - 1, py + 3); y++) {
                    for (int x = Math.max(0, px - 3); x <= Math.min(b.image().getWidth() - 1, px + 3); x++) {
                        near |= (b.image().getRGB(x, y) >>> 24) != 0;
                    }
                }
                assertTrue(near, id + " ângulo " + k + ": cabo longe da mão");
            }
        }
        assertTrue(weapons >= 45, "armas no catálogo: " + weapons);
    }

    @Test
    @DisplayName("HM03 — Hitbox igual (20x14 nos pés) e o desenho apoiado na âncora dos pés")
    void hitboxUnchangedAndFeetAnchored() {
        assertEquals(20, Player.HITBOX_WIDTH);
        assertEquals(14, Player.HITBOX_HEIGHT);
        for (String v : VIEWS) {
            for (HeroAtlas.Frame f : atlas.clip("walk.one." + v)) {
                HeroAtlas.Body b = atlas.body(f.body());
                int bottom = b.offY() + b.image().getHeight() - 1;
                assertTrue(bottom >= -1 && bottom <= 0, v + " " + f.body() + " base em " + bottom);
                int height = b.image().getHeight();
                assertTrue(height >= 56 && height <= 72, v + " altura " + height);
            }
        }
    }

    @Test
    @DisplayName("HM04 — A escolha do quadro sempre aponta para um clipe existente, em todas as categorias e situações")
    void pickAlwaysValid() {
        for (WeaponCategory c : WeaponCategory.values()) {
            Player p = playerWith(c);
            for (Direction d : Direction.values()) {
                face(p, d);
                check(p, 0);                       // parado
                p.setMoveInput(d.getDx(), d.getDy());
                p.update(0.3);
                check(p, 0.3);                     // andando
                p.setMoveInput(0, 0);
                p.update(0.05);
                assertTrue(p.beginAttack(false));
                for (int i = 0; i < 40; i++) {     // preparo, golpe e recuperação
                    check(p, i / 60.0);
                    p.update(1 / 60.0);
                }
                p.setBlocking(true);
                p.update(0.1);
                check(p, 0);
                p.setBlocking(false);
                p.update(0.6);
            }
        }
    }

    private static void check(Player p, double t) {
        HeroAnimator.Pick pick = HeroAnimator.pick(p, 0, t);
        HeroAtlas.Frame[] clip = atlas.clip(pick.clip());
        assertNotNull(clip, "clipe escolhido inexistente: " + pick.clip());
        assertTrue(pick.index() >= 0 && pick.index() < clip.length, pick.clip() + "#" + pick.index());
    }

    @Test
    @DisplayName("HM05 — Sincronia: quadros de preparo só na preparação, de golpe durante a janela de acerto")
    void impactFramesFollowStrikeWindow() {
        for (WeaponCategory c : WeaponCategory.values()) {
            Player p = playerWith(c);
            face(p, Direction.RIGHT);
            assertTrue(p.beginAttack(false));
            int strikes = 0;
            for (int i = 0; i < 60 && p.isSwinging(); i++) {
                String clip = HeroAnimator.pick(p, 0, 0).clip();
                if (p.isAttackWindingUp()) {
                    assertTrue(clip.endsWith(".windup") || clip.endsWith(".heavy"), c + " preparo: " + clip);
                } else {
                    assertTrue(clip.contains(".strike"), c + " golpe: " + clip);
                    strikes++;
                }
                p.update(1 / 60.0);
            }
            assertTrue(strikes > 0, c + " sem quadros de golpe");
        }
    }

    @Test
    @DisplayName("HM06 — Mão de cada quadro com arma perto do corpo (a arma nunca flutua solta)")
    void handsNearBody() {
        for (String name : atlas.clipNames()) {
            for (HeroAtlas.Frame f : atlas.clip(name)) {
                if (!f.hasWeapon()) {
                    continue;
                }
                assertTrue(Math.abs(f.handX()) <= 40 && f.handY() <= 4 && f.handY() >= -60,
                        name + " mão em " + f.handX() + "," + f.handY());
                HeroAtlas.Body b = atlas.body(f.body());
                boolean inside = f.handX() >= b.offX() - 4 && f.handX() <= b.offX() + b.image().getWidth() + 4
                        && f.handY() >= b.offY() - 4 && f.handY() <= b.offY() + b.image().getHeight() + 4;
                assertTrue(inside, name + ": mão fora do desenho do corpo");
            }
        }
    }

    @Test
    @DisplayName("HM07 — Bloqueio perfeito mostra o desvio e o golpe seguinte usa os quadros do contra-ataque")
    void parryAndCounterFrames() {
        Player p = playerWith(WeaponCategory.SWORD);
        face(p, Direction.RIGHT);
        p.playParryPose(1.2);
        assertTrue(HeroAnimator.pick(p, 0, 0).clip().startsWith("parry.one.right"));
        p.update(0.4);
        assertTrue(p.beginAttack(false));
        while (p.isAttackWindingUp()) {
            p.update(1 / 60.0);
        }
        assertTrue(HeroAnimator.pick(p, 0, 0).clip().startsWith("counter.one.right"),
                HeroAnimator.pick(p, 0, 0).clip());
    }

    @Test
    @DisplayName("HM08 — As 14 categorias têm golpes diferentes (sequência de corpo e ângulo da arma) em cada vista")
    void categoriesDistinct() {
        for (String v : VIEWS) {
            Set<String> seen = new HashSet<>();
            for (WeaponCategory c : WeaponCategory.values()) {
                StringBuilder sig = new StringBuilder();
                for (String part : new String[]{"windup", "strikeA", "strikeB"}) {
                    for (HeroAtlas.Frame f : atlas.clip("atk." + c.name() + "." + v + "." + part)) {
                        sig.append(f.body()).append('@').append(Math.round(f.angle())).append(';');
                    }
                }
                assertTrue(seen.add(sig.toString()), v + ": " + c + " igual a outra categoria");
            }
        }
    }

    /** Vira o herói para a direção (um passo de entrada) e para. */
    private static void face(Player p, Direction d) {
        p.setMoveInput(d.getDx(), d.getDy());
        p.update(1 / 60.0);
        p.setMoveInput(0, 0);
        p.update(1 / 60.0);
    }

    private static Player playerWith(WeaponCategory c) {
        Player p = new Player(200, 200);
        String id = switch (c) {
            case SWORD -> ItemCatalog.IRON_SWORD;
            case GREATSWORD -> ItemCatalog.IRON_GREATSWORD;
            case DAGGER -> ItemCatalog.IRON_DAGGER;
            case DUAL_BLADES -> ItemCatalog.TWIN_FANGS;
            case SABER -> ItemCatalog.CRIMSON_SABER;
            case AXE -> ItemCatalog.WAR_AXE;
            case HAMMER -> ItemCatalog.TITANIC_HAMMER;
            case SPEAR -> ItemCatalog.GUARDIAN_SPEAR;
            case SCYTHE -> ItemCatalog.SPECTRAL_SCYTHE;
            case RAPIER -> ItemCatalog.OATH_RAPIER;
            case HALBERD -> ItemCatalog.DESECRATED_HALBERD;
            case FLAIL -> ItemCatalog.CRYPT_FLAIL;
            case GAUNTLETS -> ItemCatalog.PRESSURE_GAUNTLETS;
            case CROSSBOW -> ItemCatalog.VOID_CROSSBOW;
        };
        p.getInventory().forceEquip(ItemCatalog.equipment(id));
        p.onEquipmentChanged();
        assertEquals(c, p.getWeaponCategory());
        return p;
    }
}
