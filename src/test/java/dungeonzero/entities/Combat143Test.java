package dungeonzero.entities;

import dungeonzero.animation.AnimationLibrary;
import dungeonzero.animation.AnimationSet;
import dungeonzero.entities.caverns.CorruptedGolem;
import dungeonzero.entities.caverns.DesecratedKnight;
import dungeonzero.entities.caverns.FungalKeeper;
import dungeonzero.entities.caverns.Malakar;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Shape;
import java.awt.geom.Rectangle2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * CB01–CB05 (1.4.3, §2/§4) — Golpe frontal, área atingível do corpo desenhado e folhas de animação dos inimigos e
 * chefes revistos.
 */
class Combat143Test {

    @Test
    @DisplayName("CB01 — Golpe corpo a corpo cobre a frente travada: atinge à frente e nos lados, não atinge quem está atrás")
    void strikeCoversFrontOnly() {
        Skeleton s = new Skeleton(200, 200, Difficulty.NORMAL);
        double reach = s.getStrikeReach();
        double cy = s.getCenterY();
        s.faceToward(s.getCenterX() + 100, cy);
        Shape area = s.getStrikeArea();
        assertTrue(area.contains(s.getX() + s.getWidth() + reach * 0.8, cy), "à frente");
        assertTrue(area.contains(s.getX() + s.getWidth() + reach * 0.5, cy + s.getHeight() / 2.0 + reach * 0.6),
                "lado (diagonal da frente)");
        assertFalse(area.contains(s.getX() - Enemy.STRIKE_BACK - 4, cy), "atrás não é atingido");
        s.faceToward(s.getCenterX() - 100, cy);
        Shape left = s.getStrikeArea();
        assertTrue(left.contains(s.getX() - reach * 0.8, cy), "virado para a esquerda: atinge a esquerda");
        assertFalse(left.contains(s.getX() + s.getWidth() + Enemy.STRIKE_BACK + 4, cy), "e não a direita");
        s.faceToward(s.getCenterX(), cy + 100);
        Shape down = s.getStrikeArea();
        assertTrue(down.contains(s.getCenterX(), s.getY() + s.getHeight() + reach * 0.8), "para baixo");
        assertFalse(down.contains(s.getCenterX(), s.getY() - Enemy.STRIKE_BACK - 4), "não atinge em cima");
    }

    @Test
    @DisplayName("CB02 — Golpe circular (SLAM) continua cobrindo a volta toda")
    void slamStillCircular() {
        CorruptedGolem g = new CorruptedGolem(300, 300, Difficulty.NORMAL);
        g.setSlamRadius(60);
        assertTrue(g.beginWindup(Enemy.StrikeKind.SLAM, 0.8));
        g.faceToward(g.getCenterX() + 100, g.getCenterY());
        Shape area = g.getStrikeArea();
        assertTrue(area.contains(g.getCenterX() - 50, g.getCenterY()), "atrás também (golpe no chão)");
        assertTrue(area.contains(g.getCenterX() + 50, g.getCenterY()));
    }

    @Test
    @DisplayName("CB03 — Área atingível inclui o corpo desenhado (Keeper alto): o tronco recebe golpe, os pés continuam a colisão")
    void hurtBoundsCoverDrawnBody() {
        DungeonKeeper k = new DungeonKeeper(400, 400);
        Rectangle2D.Double feet = new Rectangle2D.Double(k.getX(), k.getY(), k.getWidth(), k.getHeight());
        Rectangle2D.Double hurt = k.getHurtBounds();
        assertTrue(k.getVisualHeight() >= 80, "Keeper desenhado com ~88 px: " + k.getVisualHeight());
        assertEquals(feet.getMaxY(), hurt.getMaxY(), 1e-9, "base nos pés");
        assertEquals(feet.getWidth(), hurt.getWidth(), 1e-9, "mesma largura (não infla para os lados)");
        assertTrue(hurt.getHeight() >= k.getVisualHeight() * 0.85 - 1e-9, "sobe 85% do desenho");
        Rectangle2D.Double torsoSwing = new Rectangle2D.Double(k.getCenterX() - 6,
                k.getY() + k.getHeight() - k.getVisualHeight() * 0.6, 12, 10);
        assertFalse(torsoSwing.intersects(feet), "o golpe no tronco não toca a caixa dos pés");
        assertTrue(torsoSwing.intersects(hurt), "mas atinge o corpo desenhado");
        Skeleton s = new Skeleton(100, 100, Difficulty.NORMAL);
        assertTrue(s.getHurtBounds().contains(s.getX() + 1, s.getY() + 1), "inimigo pequeno mantém os pés dentro");
    }

    @Test
    @DisplayName("CB04 — Os 18 inimigos das Cavernas e da Fundição têm os 8 estados (parado, locomoção, preparação, ataque, recuperação, dano, atordoado, morte)")
    void enemySheetsHaveAllStates() {
        List<String> sets = new java.util.ArrayList<>(AnimationLibrary.CAVERN_SETS);
        sets.addAll(AnimationLibrary.FOUNDRY_SETS);
        sets.removeIf(n -> n.equals("fdy_varkos") || n.equals("fdy_axioma"));
        assertEquals(18, sets.size(), "inimigos comuns e minichefes: " + sets);
        for (String name : sets) {
            AnimationSet set = AnimationLibrary.get(name);
            assertNotNull(set, name);
            for (String clip : new String[]{"idle", "walk", "windup", "attack", "recovery", "hurt", "stagger", "death"}) {
                assertTrue(set.has(clip), name + " sem " + clip);
            }
            assertTrue(set.clip("death").frames() >= 6, name + ": morte com quadros próprios");
            assertTrue(set.clip("windup").frames() >= 3, name + ": preparação legível");
        }
    }

    @Test
    @DisplayName("CB05 — Os seis chefes têm entrada, troca de fase e morte próprias; o Cavaleiro, o Jardineiro e Malakar usam folha articulada")
    void bossSheets() {
        String[] bosses = {"crypt_keeper", "boss_dknight", "boss_fungal", "boss_malakar", "fdy_varkos", "fdy_axioma"};
        for (String name : bosses) {
            AnimationSet set = AnimationLibrary.get(name);
            assertNotNull(set, name);
            for (String clip : new String[]{"idle", "windup", "attack", "recovery", "death", "entry", "phase"}) {
                assertTrue(set.has(clip), name + " sem " + clip);
            }
            assertTrue(set.clip("death").frames() >= 16, name + ": derrota longa e própria");
        }
        assertTrue(AnimationLibrary.get("boss_malakar").has("exposed"), "núcleo exposto de Malakar");
        assertTrue(new DesecratedKnight(300, 300).getVisualHeight() >= 80);
        assertTrue(new FungalKeeper(300, 300).getVisualHeight() >= 100);
        assertTrue(new Malakar(300, 300).getVisualHeight() >= 110);
    }
}
