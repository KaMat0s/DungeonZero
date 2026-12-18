package dungeonzero.systems;

import dungeonzero.dungeon.BossSchedule;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.GoblinArcher;
import dungeonzero.entities.Player;
import dungeonzero.entities.PlayerProgress;
import dungeonzero.entities.Skeleton;
import dungeonzero.entities.Slime;
import dungeonzero.items.Attribute;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** X01–X07 — Experiência, níveis e melhorias. */
class ProgressionTest {

    private final ExperienceSystem xp = new ExperienceSystem();
    private final LevelUpSystem levels = new LevelUpSystem();

    @Test
    @DisplayName("X01 — Curva: 40 XP para o nível 2, custo crescente, nível máximo 30")
    void curve() {
        assertEquals(40, xp.xpToNext(1));
        for (int l = 2; l < xp.getMaxLevel(); l++) {
            assertTrue(xp.xpToNext(l) > xp.xpToNext(l - 1));
        }
        assertEquals(30, xp.getMaxLevel());
        PlayerProgress p = new PlayerProgress();
        assertEquals(29, xp.grant(p, Integer.MAX_VALUE / 2));
        assertEquals(30, p.getLevel());
        assertEquals(0, p.getXp(), "excedente descartado no máximo");
        assertEquals(0, xp.grant(p, 500));
    }

    @Test
    @DisplayName("X02 — Muita XP de uma vez sobe vários níveis e todos ficam pendentes")
    void multipleLevels() {
        PlayerProgress p = new PlayerProgress();
        int amount = xp.xpToNext(1) + xp.xpToNext(2) + 5;
        assertEquals(2, xp.grant(p, amount));
        assertEquals(3, p.getLevel());
        assertEquals(2, p.getPendingLevelUps());
        assertEquals(5, p.getXp());
        assertEquals(amount, p.getTotalXp());
        assertEquals(0, xp.grant(p, 0));
        assertEquals(0, xp.grant(p, -10));
    }

    @Test
    @DisplayName("X03 — XP por inimigo cresce com o andar; elites valem 2,5×")
    void enemyXp() {
        Slime slime = new Slime(0, 0, Difficulty.NORMAL);
        assertEquals(8, xp.forEnemy(slime, 1, false));
        assertEquals(14, xp.forEnemy(new Skeleton(0, 0, Difficulty.NORMAL), 1, false));
        assertEquals(12, xp.forEnemy(new GoblinArcher(0, 0, Difficulty.NORMAL), 1, false));
        assertEquals(13, xp.forEnemy(slime, 5, false), "8 × 1,6");
        assertEquals(20, xp.forEnemy(slime, 1, true));
    }

    @Test
    @DisplayName("X04 — Sala concluída, desafio sem dano e chefes")
    void otherSources() {
        assertEquals(14, xp.forRoomClear(1));
        assertEquals(26, xp.forNoDamageChallenge(1));
        assertEquals(240, xp.forBoss(BossSchedule.Rank.MINIBOSS, 5));
        assertTrue(xp.forBoss(BossSchedule.Rank.MAIN, 10) > xp.forBoss(BossSchedule.Rank.MINIBOSS, 10));
    }

    @Test
    @DisplayName("X05 — Opções: 3 diferentes, sem as que estão no máximo nem as que não valem no andar")
    void offers() {
        PlayerProgress p = new PlayerProgress();
        Random random = new Random(3);
        for (int i = 0; i < 200; i++) {
            List<Upgrade> offer = levels.offer(p, 1, random);
            assertEquals(3, offer.size());
            Set<String> ids = new HashSet<>();
            for (Upgrade u : offer) {
                assertTrue(ids.add(u.id()), "sem repetição");
                assertFalse(u.id().equals("purity"), "resistência à corrupção só nas Cavernas");
            }
        }
        assertTrue(levels.available(p, 6).stream().anyMatch(u -> u.id().equals("purity")));
        // Melhoria no máximo some das opções.
        Player player = new Player(0, 0);
        PlayerProgress full = player.getProgress();
        xp.grant(full, Integer.MAX_VALUE / 2);
        Upgrade vitality = levels.getCatalog().stream().filter(u -> u.id().equals("vitality")).findFirst()
                .orElseThrow();
        for (int k = 0; k < vitality.maxStacks(); k++) {
            levels.apply(player, vitality);
        }
        assertFalse(levels.available(full, 1).contains(vitality));
        for (int i = 0; i < 100; i++) {
            assertFalse(levels.offer(full, 1, random).contains(vitality));
        }
        assertEquals(levels.getCatalog().size() - 2, levels.available(full, 1).size(), "sem Vitalidade e Pureza");
    }

    @Test
    @DisplayName("X06 — Pesos: comuns aparecem mais que raras")
    void weights() {
        PlayerProgress p = new PlayerProgress();
        Random random = new Random(11);
        int common = 0;
        int rare = 0;
        for (int i = 0; i < 3000; i++) {
            for (Upgrade u : levels.offer(p, 1, random)) {
                if (u.id().equals("vitality")) {
                    common++;
                } else if (u.id().equals("titan")) {
                    rare++;
                }
            }
        }
        assertTrue(common > rare * 3, common + " vs " + rare);
    }

    @Test
    @DisplayName("X07 — Escolher aplica o atributo, conta a vez, cura 25% e consome o nível")
    void apply() {
        Player player = new Player(0, 0);
        player.takeDamage(60);
        xp.grant(player.getProgress(), 40);
        Upgrade vitality = levels.getCatalog().stream().filter(u -> u.id().equals("vitality")).findFirst()
                .orElseThrow();
        int healed = levels.apply(player, vitality);
        assertEquals(115, player.getMaxHp());
        assertEquals(29, healed, "25% de 115 = 28,75 → 29");
        assertEquals(1, player.getProgress().stacks("vitality"));
        assertEquals(0, player.getProgress().getPendingLevelUps());
        assertEquals(15, player.getAttributes().levelFlat(Attribute.MAX_HP), 1e-9);
        assertThrows(IllegalStateException.class, () -> levels.apply(player, vitality));
    }
}
