package dungeonzero.utils;

import dungeonzero.dungeon.Biome;
import dungeonzero.dungeon.BossSchedule;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Player;
import dungeonzero.entities.PlayerAttributes;
import dungeonzero.items.Attribute;
import dungeonzero.items.BuffType;
import dungeonzero.items.ItemCatalog;
import dungeonzero.systems.DifficultyScaler;
import dungeonzero.systems.LevelSystem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F01–F10 — Fundação da expansão: balanceamento central, biomas, chefes e atributos. */
class FoundationTest {

    private static final double[] DOC_POWER = {1.00, 1.20, 1.45, 1.75, 1.75, 2.10, 2.45, 2.85, 3.30};

    @Test
    @DisplayName("F01 — balance.properties carrega 30 andares e a campanha vai até o andar 30")
    void loads() {
        Balance b = Balance.get();
        assertEquals(30, b.getMaxFloors());
        assertEquals(30, b.getFloors().size());
        assertEquals(30, b.getCampaignFloors());
        assertEquals(b.getCampaignFloors(), GameConfig.FINAL_FLOOR);
        assertEquals(30, GameConfig.FLOOR_NAMES.length);
    }

    @Test
    @DisplayName("F02 — Curva de poder segue o documento (1,00 → 3,30 até o andar 9) e nunca diminui")
    void powerCurve() {
        DifficultyScaler scaler = new DifficultyScaler();
        for (int f = 1; f <= DOC_POWER.length; f++) {
            assertEquals(DOC_POWER[f - 1], scaler.expectedPower(f), 1e-9, "andar " + f);
        }
        for (int f = 2; f <= 30; f++) {
            assertTrue(scaler.expectedPower(f) >= scaler.expectedPower(f - 1), "poder caiu no andar " + f);
            Difficulty prev = scaler.difficultyFor(f - 1);
            Difficulty cur = scaler.difficultyFor(f);
            assertTrue(cur.hpMultiplier() >= prev.hpMultiplier());
            assertTrue(cur.damageMultiplier() >= prev.damageMultiplier());
            assertTrue(cur.tier() >= prev.tier());
            // Dificuldade agregada, não multiplicador direto: vida e dano crescem bem menos que o poder.
            assertTrue(cur.damageMultiplier() < scaler.expectedPower(f));
        }
    }

    @Test
    @DisplayName("F03 — Andares 1 a 5 mantêm os valores anteriores (vida, dano e quantidade de inimigos)")
    void cryptsPreserved() {
        double[] hp = {1.0, 1.2, 1.5, 1.8, 1.8};
        double[] dmg = {1.0, 1.1, 1.3, 1.5, 1.5};
        LevelSystem levels = new LevelSystem();
        for (int f = 1; f <= 5; f++) {
            Difficulty d = levels.difficultyFor(f);
            assertEquals(hp[f - 1], d.hpMultiplier(), 1e-9);
            assertEquals(dmg[f - 1], d.damageMultiplier(), 1e-9);
            assertEquals(0, d.defenseBonus());
            Balance.FloorRow row = Balance.get().floor(f);
            assertEquals(2 + (f - 1) / 2, row.enemiesMin(), "mesma fórmula de antes");
            assertEquals(row.enemiesMin() + 1, row.enemiesMax());
            assertEquals(0, row.eliteChance(), 1e-9);
        }
        assertThrows(IllegalArgumentException.class, () -> levels.difficultyFor(31)); // além do último andar previsto
    }

    @Test
    @DisplayName("F04 — Biomas: 1–5 Criptas, 6–20 Cavernas, 21–30 Fundição das Frequências")
    void biomes() {
        for (int f = 1; f <= 5; f++) {
            assertEquals(Biome.CRYPTS, Biome.of(f));
        }
        for (int f = 6; f <= 20; f++) {
            assertEquals(Biome.CAVERNS, Biome.of(f));
        }
        assertThrows(IllegalArgumentException.class, () -> Biome.of(0));
        for (int f = 21; f <= 30; f++) {
            assertEquals(Biome.FOUNDRY, Biome.of(f));
        }
        assertThrows(IllegalArgumentException.class, () -> Biome.of(31));
        assertEquals("Cavernas da Corrupção", Biome.CAVERNS.getDisplayName());
    }

    @Test
    @DisplayName("F05 — Chefes: minibosses em 5/15/25, principais nas dezenas; designação dos andares 5–30")
    void bosses() {
        assertEquals(BossSchedule.Rank.MINIBOSS, BossSchedule.rankOf(5).orElseThrow());
        assertEquals(BossSchedule.Rank.MAIN, BossSchedule.rankOf(10).orElseThrow());
        assertEquals(BossSchedule.Rank.MINIBOSS, BossSchedule.rankOf(15).orElseThrow());
        assertEquals(BossSchedule.Rank.MAIN, BossSchedule.rankOf(20).orElseThrow());
        assertEquals(BossSchedule.Rank.MINIBOSS, BossSchedule.rankOf(25).orElseThrow());
        assertEquals(BossSchedule.Rank.MAIN, BossSchedule.rankOf(30).orElseThrow());
        for (int f : new int[]{1, 4, 6, 9, 11, 19}) {
            assertFalse(BossSchedule.isBossFloor(f));
        }
        assertEquals(BossSchedule.Boss.DUNGEON_KEEPER, BossSchedule.bossFor(5).orElseThrow());
        assertEquals(BossSchedule.Boss.DESECRATED_KNIGHT, BossSchedule.bossFor(10).orElseThrow());
        assertEquals(BossSchedule.Boss.FUNGAL_KEEPER, BossSchedule.bossFor(15).orElseThrow());
        assertEquals(BossSchedule.Boss.MALAKAR, BossSchedule.bossFor(20).orElseThrow());
        assertTrue(BossSchedule.Boss.DUNGEON_KEEPER.isImplemented());
        assertTrue(BossSchedule.Boss.MALAKAR.isImplemented());
        assertFalse(BossSchedule.Boss.RUNE_DEVOURER.isImplemented(), "chefes de biomas futuros não aparecem prontos");
        // 1.2: Varkos (25, miniboss) e Axioma (30, principal) fecham a Fundição.
        assertEquals(BossSchedule.Boss.VARKOS, BossSchedule.bossFor(25).orElseThrow());
        assertEquals(BossSchedule.Rank.MINIBOSS, BossSchedule.Boss.VARKOS.getRank());
        assertTrue(BossSchedule.Boss.VARKOS.isImplemented());
        assertEquals(BossSchedule.Rank.MAIN, BossSchedule.Boss.MALAKAR.getRank());
        assertEquals(BossSchedule.Rank.MINIBOSS, BossSchedule.Boss.FUNGAL_KEEPER.getRank());
        assertEquals(BossSchedule.Boss.AXIOMA, BossSchedule.bossFor(30).orElseThrow());
        assertEquals(BossSchedule.Rank.MAIN, BossSchedule.Boss.AXIOMA.getRank());
        assertEquals(0, BossSchedule.Boss.CORRUPTION_WEAVER.getFloor(), "Tecelão e Devorador seguem reservados, sem andar");
    }

    @Test
    @DisplayName("F06 — Atributos: base igual à versão anterior; equipamentos somam; poções multiplicam")
    void attributes() {
        Player p = new Player(0, 0);
        assertEquals(100, p.getMaxHp());
        assertEquals(10, p.getAttack());
        assertEquals(2, p.getDefense());
        assertEquals(180, p.getSpeed(), 1e-9);
        assertEquals(1.2, p.getAttributes().value(Attribute.DODGE_RECOVERY), 1e-9);
        p.getInventory().forceEquip((dungeonzero.items.Equipment) ItemCatalog.create(ItemCatalog.IRON_SWORD));
        assertEquals(17, p.getAttack(), "10 + 7 da Espada de Ferro");
        p.getBuffs().apply(BuffType.FURY, 10);
        assertEquals((int) Math.round(17 * (1 + BuffType.FURY.getAttackBonus())), p.getAttack());
        assertEquals(17, p.getEquipmentAttack(), "sem poções");
    }

    @Test
    @DisplayName("F07 — Evolução soma sem crescimento exponencial e para no limite do atributo")
    void caps() {
        Player p = new Player(0, 0);
        PlayerAttributes a = p.getAttributes();
        a.addLevelBonus(Attribute.ATTACK, 5, 0);
        a.addLevelBonus(Attribute.ATTACK, 0, 0.10);
        assertEquals((int) Math.round(15 * 1.10), p.getAttack());
        a.addLevelBonus(Attribute.ATTACK, 10_000, 5);
        assertEquals((int) a.limits(Attribute.ATTACK).max(), p.getAttack(), "limite superior");
        a.addLevelBonus(Attribute.CRIT_CHANCE, 3, 0);
        assertEquals(a.limits(Attribute.CRIT_CHANCE).max(), a.value(Attribute.CRIT_CHANCE), 1e-9);
        a.resetProgress();
        assertEquals(10, p.getAttack());
    }

    @Test
    @DisplayName("F08 — Velocidade de ataque reduz a recarga do golpe, com limite")
    void attackSpeed() {
        Player p = new Player(0, 0);
        double base = p.getAttackCooldownSeconds();
        p.getAttributes().addLevelBonus(Attribute.ATTACK_SPEED, 0, 0.25);
        assertEquals(base / 1.25, p.getAttackCooldownSeconds(), 1e-9);
        p.getAttributes().addLevelBonus(Attribute.ATTACK_SPEED, 0, 10);
        assertEquals(base / p.getAttributes().limits(Attribute.ATTACK_SPEED).max(), p.getAttackCooldownSeconds(),
                1e-9);
    }

    @Test
    @DisplayName("F09 — Tabela validada na carga: linha incompleta, ausente ou incoerente é recusada")
    void validation() throws IOException {
        Properties ok = new Properties();
        try (InputStream in = Balance.class.getResourceAsStream(Balance.RESOURCE)) {
            ok.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
        }
        new Balance(ok);
        Properties missing = (Properties) ok.clone();
        missing.remove("floor.7");
        assertThrows(IllegalStateException.class, () -> new Balance(missing));
        Properties shortRow = (Properties) ok.clone();
        shortRow.setProperty("floor.3", "1.0;1.0;1.0");
        assertThrows(IllegalStateException.class, () -> new Balance(shortRow));
        Properties badRange = (Properties) ok.clone();
        badRange.setProperty("floor.2", "1.2;1.2;1.1;0;1.0;1;0.0;5;3");
        assertThrows(IllegalStateException.class, () -> new Balance(badRange));
        Properties badCampaign = (Properties) ok.clone();
        badCampaign.setProperty("campaign.floors", "31");
        assertThrows(IllegalStateException.class, () -> new Balance(badCampaign));
        Properties badAttr = (Properties) ok.clone();
        badAttr.setProperty("attr.attack", "200;1;120");
        assertThrows(IllegalStateException.class, () -> new Balance(badAttr).attribute("attack"));
    }

    @Test
    @DisplayName("F10 — Cavernas: comportamento, elites e defesa crescem a partir do andar 6")
    void cavernsRamp() {
        DifficultyScaler scaler = new DifficultyScaler();
        assertTrue(scaler.difficultyFor(6).tier() >= 3);
        assertTrue(scaler.eliteChance(6) > 0);
        assertTrue(scaler.eliteChance(19) > scaler.eliteChance(6));
        assertEquals(Biome.CAVERNS, scaler.biomeOf(12));
        assertTrue(Balance.get().floor(19).enemiesMax() > Balance.get().floor(6).enemiesMax());
    }
}
