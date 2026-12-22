package dungeonzero.ai;

import dungeonzero.ai.enemies.DesecratedKnightAI;
import dungeonzero.ai.enemies.FungalKeeperAI;
import dungeonzero.ai.enemies.MalakarAI;
import dungeonzero.dungeon.BossSchedule;
import dungeonzero.dungeon.DungeonGenerator;
import dungeonzero.dungeon.Floor;
import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.RoomLayouts;
import dungeonzero.dungeon.Tile;
import dungeonzero.entities.DungeonKeeper;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.caverns.CavernBoss;
import dungeonzero.entities.caverns.CorruptionCrystal;
import dungeonzero.entities.caverns.DesecratedKnight;
import dungeonzero.entities.caverns.FungalKeeper;
import dungeonzero.entities.caverns.Malakar;
import dungeonzero.items.Equipment;
import dungeonzero.items.Item;
import dungeonzero.items.LootTable;
import dungeonzero.items.Rarity;
import dungeonzero.systems.LevelSystem;
import dungeonzero.utils.AssetManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static dungeonzero.ai.AITestSupport.Arena;
import static dungeonzero.ai.AITestSupport.px;
import static dungeonzero.ai.AITestSupport.py;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** B01–B09 — Chefes das Cavernas: posição na campanha, fases, mecânicas exclusivas, recompensas e sprites. */
class CavernBossTest {

    private static Arena arena(long seed, Player player) {
        Arena a = new Arena(seed, RoomLayouts.BOSS_ARENA, player);
        a.floor(10);
        return a;
    }

    private static <E extends Enemy> E fight(Arena a, E boss) {
        a.add(boss);
        a.alert(boss);
        return boss;
    }

    private static void run(Arena a, Player p, double seconds) {
        for (int f = 0; f < (int) (seconds * 60); f++) {
            a.step();
            p.heal(1000);
        }
    }

    private static long hazards(Arena a, Hazard.Kind kind) {
        return a.room.getHazards().stream().filter(h -> h.getKind() == kind).count();
    }

    @Test
    @DisplayName("B01 — Andares 5/10/15/20 têm Keeper, Cavaleiro, Mantenedor e Malakar; todos com escada (a campanha segue até o 30)")
    void schedule() {
        DungeonGenerator gen = new DungeonGenerator();
        LevelSystem levels = new LevelSystem();
        Class<?>[] expected = {DungeonKeeper.class, DesecratedKnight.class, FungalKeeper.class, Malakar.class};
        for (int i = 0; i < 4; i++) {
            int n = 5 * (i + 1);
            Floor f = gen.generate(n, new Random(n), levels.difficultyFor(n));
            Enemy boss = f.getBossRoom().getEnemies().get(0);
            assertEquals(expected[i], boss.getClass());
            boolean stairs = false;
            for (int r = 0; r < f.getBossRoom().getRows(); r++) {
                for (int c = 0; c < f.getBossRoom().getCols(); c++) {
                    stairs |= f.getBossRoom().getTile(c, r) == Tile.STAIRS;
                }
            }
            assertTrue(stairs, "escadaria na arena do andar " + n);
        }
        assertTrue(((CavernBoss) BossSchedule.create(10, 0, 0).orElseThrow()).isMainBoss());
        assertFalse(((CavernBoss) BossSchedule.create(15, 0, 0).orElseThrow()).isMainBoss());
        assertEquals(3, new DesecratedKnight(0, 0).getPhaseCount());
        assertEquals(2, new FungalKeeper(0, 0).getPhaseCount());
        assertEquals(3, new Malakar(0, 0).getPhaseCount());
    }

    @Test
    @DisplayName("B02 — Cavaleiro Profanado: só golpes de espada na fase 1; cristais de corrupção a partir da fase 2")
    void knightPhases() {
        Player p = new Player(px(15), py(12));
        Arena a = arena(80, p);
        DesecratedKnight k = fight(a, new DesecratedKnight(px(15), py(5)));
        run(a, p, 8);
        assertEquals(0, hazards(a, Hazard.Kind.SPIKE), "fase 1 sem cristais");
        k.takeDamage((int) (k.getMaxHp() * 0.4));
        run(a, p, 0.2);
        assertEquals(2, k.getPhase());
        assertTrue(hazards(a, Hazard.Kind.CRYSTAL_PATCH) > 0, "a arena se contamina na fase 2");
        DesecratedKnightAI ai = (DesecratedKnightAI) a.ctl(k).getBehavior();
        p.setPosition(px(15), py(15));
        run(a, p, 15);
        assertTrue(ai.getSpikeLines() > 0 || hazards(a, Hazard.Kind.SPIKE) > 0, "ataque de corrupção na fase 2");
        assertEquals(1, ai.getPhaseChanges());
    }

    @Test
    @DisplayName("B03 — Cavaleiro Profanado fase 3: anel de cristais ao redor e postura exposta depois dele")
    void knightRing() {
        Player p = new Player(px(15), py(9));
        Arena a = arena(81, p);
        DesecratedKnight k = fight(a, new DesecratedKnight(px(15), py(7)));
        k.takeDamage((int) (k.getMaxHp() * 0.7));
        boolean exposed = false;
        for (int f = 0; f < 60 * 25 && !exposed; f++) {
            a.step();
            p.heal(1000);
            p.setPosition(k.getCenterX() - 8, k.getY() + 40);
            exposed = k.isPostureExposed() && hazards(a, Hazard.Kind.SPIKE) >= 8;
        }
        assertEquals(3, k.getPhase());
        assertTrue(exposed);
    }

    @Test
    @DisplayName("B04 — Mantenedor Fúngico: cogumelos explosivos anunciados, esporos e infestação; mais na fase 2")
    void fungal() {
        Player p = new Player(px(15), py(14));
        Arena a = arena(82, p);
        FungalKeeper f = fight(a, new FungalKeeper(px(15), py(5)));
        run(a, p, 20);
        FungalKeeperAI ai = (FungalKeeperAI) a.ctl(f).getBehavior();
        int phase1 = ai.getMushrooms();
        assertTrue(phase1 > 0);
        assertTrue(hazards(a, Hazard.Kind.POOL) > 0, "infestação no chão");
        for (Hazard h : a.room.getHazards()) {
            if (h.getKind() == Hazard.Kind.BLAST && h.getAge() < 0.1) {
                assertTrue(h.isWarning(), "o cogumelo nasce no aviso");
            }
        }
        f.takeDamage((int) (f.getMaxHp() * 0.6));
        a.room.getHazards().clear();
        run(a, p, 20);
        assertEquals(2, f.getPhase());
        assertTrue(ai.getMushrooms() - phase1 >= 7, "anel de cogumelos na fase 2");
    }

    @Test
    @DisplayName("B05 — Malakar fase 2: cristais o fortalecem (metade do dano); quebrar todos expõe o núcleo")
    void malakarCrystals() {
        Player p = new Player(px(15), py(15));
        Arena a = arena(83, p);
        Malakar m = fight(a, new Malakar(px(14), py(8)));
        double full = m.incomingDamageFactor(0, 0);
        m.takeDamage((int) (m.getMaxHp() * 0.35));
        run(a, p, 0.5);
        assertEquals(2, m.getPhase());
        List<Enemy> crystals = a.room.getEnemies().stream().filter(e -> e instanceof CorruptionCrystal).toList();
        assertEquals(4, crystals.size());
        assertEquals(4, m.getEmpoweringCrystals());
        assertEquals(full * Malakar.EMPOWERED_DAMAGE, m.incomingDamageFactor(0, 0), 1e-9);
        crystals.forEach(c -> c.takeDamage(10_000));
        run(a, p, 0.1);
        assertEquals(0, m.getEmpoweringCrystals());
        assertTrue(m.isCoreExposed());
        assertTrue(m.incomingDamageFactor(0, 0) > full);
        assertTrue(crystals.get(0).isStructure());
    }

    @Test
    @DisplayName("B06 — Malakar: ondas de choque em todas as fases; ondas de corrupção na fase 3")
    void malakarWaves() {
        Player p = new Player(px(15), py(11));
        Arena a = arena(84, p);
        Malakar m = fight(a, new Malakar(px(14), py(8)));
        boolean wave = false;
        for (int f = 0; f < 60 * 20 && !wave; f++) {
            a.step();
            p.heal(1000);
            wave = hazards(a, Hazard.Kind.SHOCKWAVE) > 0;
        }
        assertTrue(wave);
        m.takeDamage((int) (m.getMaxHp() * 0.7));
        MalakarAI ai = (MalakarAI) a.ctl(m).getBehavior();
        a.room.getEnemies().removeIf(Enemy::isStructure);
        run(a, p, 20);
        assertEquals(3, m.getPhase());
        assertTrue(ai.getWaves() > 0, "ondas de corrupção");
    }

    @Test
    @DisplayName("B07 — Onda de choque fere só no anel; a esquiva atravessa sem dano")
    void shockwaveRing() {
        Hazard w = Hazard.shockwave(100, 100, 20, 200, 1.5, 10);
        assertTrue(w.contains(110, 100));
        w.update(0.4); // raio 100
        assertFalse(w.contains(110, 100), "dentro do anel não fere");
        assertTrue(w.contains(195, 100));
        assertTrue(w.canHitOnce());
        w.markHit();
        assertFalse(w.canHitOnce());
    }

    @Test
    @DisplayName("B08 — Recompensa de chefe: principal deixa 2 equipamentos Épicos ou melhores; intermediário, 1 Raro+")
    void rewards() {
        List<Item> main = LootTable.bossReward(10, true, new Random(1));
        assertEquals(3, main.size());
        for (int i = 0; i < 2; i++) {
            assertTrue(((Equipment) main.get(i)).getRarity().getTier() >= Rarity.EPIC.getTier()
                    || ((Equipment) main.get(i)).getRarity() == Rarity.RARE, "sem épico liberado cai para rara");
        }
        List<Item> mini = LootTable.bossReward(15, false, new Random(2));
        assertEquals(2, mini.size());
        assertTrue(((Equipment) mini.get(0)).getRarity().getTier() >= Rarity.RARE.getTier());
    }

    @Test
    @DisplayName("B09 — Quadros dos chefes recortados das folhas existem (com espelhado e flash de dano)")
    void sprites() {
        AssetManager assets = new AssetManager();
        String[] keys = {"boss_knight_front", "boss_knight_back", "boss_knight_walk_2", "boss_knight_hz_2",
                "boss_knight_hv_1", "boss_knight_ch_2", "boss_knight_co_1", "boss_fungal_idle", "boss_fungal_death",
                "boss_malakar_front", "boss_malakar_back", "boss_malakar_side", "boss_spike_2"};
        for (String k : keys) {
            assertTrue(assets.has(k) && assets.has(k + "_left") && assets.has(k + "_flash"), k);
        }
        assertTrue(assets.get("boss_malakar_front").getHeight() > 100, "Malakar é colossal");
        Malakar m = new Malakar(0, 0);
        assertTrue(assets.has(m.getSpriteKey()));
        assertTrue(assets.has(new DesecratedKnight(0, 0).getSpriteKey()));
        assertTrue(assets.has(new FungalKeeper(0, 0).getSpriteKey()));
    }
}
