package dungeonzero.ai;

import dungeonzero.ai.control.AIController;
import dungeonzero.ai.enemies.CrawlerAI;
import dungeonzero.ai.enemies.GolemAI;
import dungeonzero.ai.enemies.KnightAI;
import dungeonzero.ai.enemies.SentinelAI;
import dungeonzero.ai.enemies.SkeletonAI;
import dungeonzero.ai.enemies.SlimeAI;
import dungeonzero.ai.enemies.StalkerAI;
import dungeonzero.ai.enemies.VoidCasterAI;
import dungeonzero.ai.enemies.GoblinArcherAI;
import dungeonzero.dungeon.Hazard;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.caverns.CorruptedGoblin;
import dungeonzero.entities.caverns.CorruptedGolem;
import dungeonzero.entities.caverns.CorruptedKnight;
import dungeonzero.entities.caverns.CorruptedSkeleton;
import dungeonzero.entities.caverns.CorruptedSlime;
import dungeonzero.entities.caverns.CorruptedStalker;
import dungeonzero.entities.caverns.CrystalBug;
import dungeonzero.entities.caverns.CrystalCrawler;
import dungeonzero.entities.caverns.CrystalSentinel;
import dungeonzero.entities.caverns.VoidCaster;
import dungeonzero.utils.AssetManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static dungeonzero.ai.AITestSupport.Arena;
import static dungeonzero.ai.AITestSupport.px;
import static dungeonzero.ai.AITestSupport.py;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** V01–V12 — Inimigos das Cavernas: sprites, comportamento próprio e mecânicas de cada espécie. */
class CavernEnemiesTest {

    private static final Difficulty D = Difficulty.NORMAL;

    @Test
    @DisplayName("V01 — Cada espécie tem comportamento próprio (variantes herdam o da espécie original)")
    void behaviors() {
        assertInstanceOf(SlimeAI.class, AISystem.behaviorFor(new CorruptedSlime(0, 0, D)));
        assertInstanceOf(SlimeAI.class, AISystem.behaviorFor(new CrystalBug(0, 0, D)));
        assertInstanceOf(SkeletonAI.class, AISystem.behaviorFor(new CorruptedSkeleton(0, 0, D)));
        assertInstanceOf(GoblinArcherAI.class, AISystem.behaviorFor(new CorruptedGoblin(0, 0, D)));
        assertInstanceOf(KnightAI.class, AISystem.behaviorFor(new CorruptedKnight(0, 0, D)));
        assertInstanceOf(VoidCasterAI.class, AISystem.behaviorFor(new VoidCaster(0, 0, D)));
        assertInstanceOf(CrawlerAI.class, AISystem.behaviorFor(new CrystalCrawler(0, 0, D)));
        assertInstanceOf(SentinelAI.class, AISystem.behaviorFor(new CrystalSentinel(0, 0, D)));
        assertInstanceOf(StalkerAI.class, AISystem.behaviorFor(new CorruptedStalker(0, 0, D)));
        assertInstanceOf(GolemAI.class, AISystem.behaviorFor(new CorruptedGolem(0, 0, D)));
    }

    @Test
    @DisplayName("V02 — Sprites recortados da arte oficial existem nos dois quadros, espelhados e com flash de dano")
    void sprites() {
        AssetManager assets = new AssetManager();
        Enemy[] all = {new CorruptedSlime(0, 0, D), new CrystalBug(0, 0, D), new CorruptedSkeleton(0, 0, D),
                new CorruptedGoblin(0, 0, D), new CorruptedKnight(0, 0, D), new VoidCaster(0, 0, D),
                new CrystalCrawler(0, 0, D), new CrystalSentinel(0, 0, D), new CorruptedStalker(0, 0, D),
                new CorruptedGolem(0, 0, D)};
        for (Enemy e : all) {
            String key = e.getSpriteKey();
            String base = key.substring(0, key.length() - 1);
            for (String k : new String[]{base + "0", base + "1"}) {
                assertTrue(assets.has(k), k);
                assertTrue(assets.has(k + "_left"), k);
                assertTrue(assets.has(k + "_flash"), k);
            }
        }
        // Na resolução da tela (sem ampliar 2x): o cavaleiro tem perto de 58 px de altura.
        assertTrue(assets.get("cav_knight_0").getHeight() < 70);
        assertTrue(assets.get("cav_knight_0").getHeight() > 50);
    }

    @Test
    @DisplayName("V03 — Variantes corrompidas são mais fortes que as originais; o esqueleto golpeia mais rápido")
    void variants() {
        assertTrue(new CorruptedSlime(0, 0, D).getMaxHp() > new dungeonzero.entities.Slime(0, 0, D).getMaxHp());
        CorruptedSkeleton cs = new CorruptedSkeleton(0, 0, D);
        dungeonzero.entities.Skeleton s = new dungeonzero.entities.Skeleton(0, 0, D);
        assertTrue(cs.getMaxHp() > s.getMaxHp());
        assertTrue(cs.getAttackInterval() < s.getAttackInterval());
        assertTrue(cs.getDefaultWindup() >= Enemy.MIN_WINDUP_SECONDS);
        assertTrue(new CorruptedGoblin(0, 0, D).repositionsAfterShot());
        assertTrue(new CrystalBug(0, 0, D).getWidth() < 14, "caixa pequena: difícil de acertar");
    }

    @Test
    @DisplayName("V04 — Crystal Sentinel: 35% do dano de frente, dano cheio pelos lados, por trás e na recuperação")
    void sentinelFront() {
        CrystalSentinel s = new CrystalSentinel(100, 100, D);
        s.faceToward(200, s.getCenterY());
        double cx = s.getCenterX();
        double cy = s.getCenterY();
        assertEquals(CrystalSentinel.FRONT_DAMAGE, s.incomingDamageFactor(cx + 40, cy), 1e-9);
        assertEquals(1.0, s.incomingDamageFactor(cx - 40, cy), 1e-9);
        assertEquals(1.0, s.incomingDamageFactor(cx, cy + 40), 1e-9);
        s.startRecovery(1.0);
        assertEquals(1.0, s.incomingDamageFactor(cx + 40, cy), 1e-9);
    }

    @Test
    @DisplayName("V05 — Proteção de cristal: aliado protegido recebe metade do dano por alguns segundos")
    void ward() {
        Enemy ally = new CorruptedSkeleton(0, 0, D);
        ally.ward(1.0);
        assertEquals(Enemy.WARD_DAMAGE, ally.incomingDamageFactor(10, 10), 1e-9);
        ally.update(1.1);
        assertEquals(1.0, ally.incomingDamageFactor(10, 10), 1e-9);
    }

    @Test
    @DisplayName("V06 — Corrupted Stalker: golpe pelas costas causa 50% a mais; de frente, normal")
    void backstab() {
        CorruptedStalker st = new CorruptedStalker(0, 0, D);
        // Jogador em (100,0) olhando para a direita; Stalker à esquerda = costas.
        assertEquals(CorruptedStalker.BACKSTAB, st.strikeMultiplier(100 + st.getCenterX(), st.getCenterY(), 1, 0),
                1e-9);
        assertEquals(1.0, st.strikeMultiplier(100 + st.getCenterX(), st.getCenterY(), -1, 0), 1e-9);
    }

    @Test
    @DisplayName("V07 — Corrupted Golem: cada golem vizinho soma 20% de dano (até dois)")
    void golemPack() {
        Player player = Player.atTile(15, 15);
        Arena arena = new Arena(70, AITestSupport.OPEN, player);
        arena.combatEnabled = false;
        CorruptedGolem a = arena.add(new CorruptedGolem(px(10), py(5), D));
        arena.add(new CorruptedGolem(px(12), py(5), D));
        arena.add(new CorruptedGolem(px(10), py(7), D));
        arena.add(new CorruptedGolem(px(11), py(6), D));
        arena.run(0.2);
        assertEquals(CorruptedGolem.PACK_MAX, a.getPackMates());
        assertEquals(1 + CorruptedGolem.PACK_BONUS * 2, a.strikeMultiplier(0, 0, 1, 0), 1e-9);
    }

    @Test
    @DisplayName("V08 — Void Caster cria áreas anunciadas sob o jogador (aviso antes do efeito)")
    void casterZones() {
        Player player = Player.atTile(15, 12);
        Arena arena = new Arena(71, AITestSupport.OPEN, player);
        arena.combatEnabled = false;
        VoidCaster caster = arena.add(new VoidCaster(px(15), py(4), D));
        arena.alert(caster);
        VoidCasterAI ai = (VoidCasterAI) arena.ctl(caster).getBehavior();
        Hazard zone = null;
        for (int f = 0; f < 60 * 20 && zone == null; f++) {
            arena.step();
            for (Hazard h : arena.room.getHazards()) {
                zone = h;
            }
        }
        assertTrue(ai.getZones() >= 1);
        assertEquals(Hazard.Kind.VOID_ZONE, zone.getKind());
        assertTrue(zone.isWarning(), "a área nasce no aviso");
        assertTrue(zone.contains(player.getCenterX(), player.getCenterY() + 4)
                || Math.hypot(zone.getX() - player.getCenterX(), zone.getY() - player.getCenterY()) < 80);
    }

    @Test
    @DisplayName("V09 — Crystal Crawler faz investida anunciada com direção travada")
    void crawlerCharge() {
        Player player = Player.atTile(15, 12);
        Arena arena = new Arena(72, AITestSupport.OPEN, player);
        CrystalCrawler crawler = arena.add(new CrystalCrawler(px(15), py(4), D));
        arena.alert(crawler);
        CrawlerAI ai = (CrawlerAI) arena.ctl(crawler).getBehavior();
        boolean saw = false;
        for (int f = 0; f < 60 * 15 && !saw; f++) {
            arena.step();
            player.heal(100);
            if (ai.isTelegraphing()) {
                double dx = ai.getDirX();
                for (int g = 0; g < 10 && ai.isTelegraphing(); g++) {
                    player.setPosition(player.getX() + 4, player.getY());
                    arena.step();
                    assertEquals(dx, ai.getDirX(), 1e-12);
                }
                saw = true;
            }
        }
        assertTrue(saw, "a investida aconteceu");
    }

    @Test
    @DisplayName("V10 — Crystal Sentinel protege aliados próximos e fica com a frente aberta depois do impacto")
    void sentinelBehavior() {
        Player player = Player.atTile(15, 9);
        Arena arena = new Arena(73, AITestSupport.OPEN, player);
        CrystalSentinel s = arena.add(new CrystalSentinel(px(15), py(7), D));
        Enemy ally = arena.add(new CorruptedSkeleton(px(13), py(5), D));
        arena.alert(s);
        arena.alert(ally);
        SentinelAI ai = (SentinelAI) arena.ctl(s).getBehavior();
        boolean recovered = false;
        for (int f = 0; f < 60 * 12; f++) {
            arena.step();
            player.heal(100);
            recovered |= s.isRecovering();
        }
        assertTrue(ai.getWards() >= 1);
        assertTrue(recovered, "golpeou e entrou na recuperação");
    }

    @Test
    @DisplayName("V11 — Corrupted Knight: depois do golpe pesado a postura fica exposta")
    void knightExposure() {
        Player player = Player.atTile(15, 9);
        Arena arena = new Arena(74, AITestSupport.OPEN, player);
        CorruptedKnight k = arena.add(new CorruptedKnight(px(15), py(8), D));
        arena.alert(k);
        AIController c = arena.ctl(k);
        boolean exposed = false;
        boolean heavy = false;
        for (int f = 0; f < 60 * 25 && !exposed; f++) {
            arena.step();
            player.heal(100);
            heavy |= k.isWindingUp() && k.getWindupKind() == Enemy.StrikeKind.HEAVY;
            exposed |= heavy && !k.isWindingUp() && k.isPostureExposed();
        }
        assertTrue(heavy, "usou golpe pesado");
        assertTrue(exposed, "postura exposta depois dele");
        assertTrue(k.getMaxPosture() > 0);
        assertFalse(c.getBehavior() instanceof CrawlerAI);
    }

    @Test
    @DisplayName("V12 — Corrupted Stalker recua logo depois de atacar")
    void stalkerRetreats() {
        Player player = Player.atTile(15, 9);
        Arena arena = new Arena(75, AITestSupport.OPEN, player);
        CorruptedStalker st = arena.add(new CorruptedStalker(px(15), py(7), D));
        arena.alert(st);
        AIController c = arena.ctl(st);
        boolean struck = false;
        boolean retreated = false;
        for (int f = 0; f < 60 * 20 && !retreated; f++) {
            arena.step();
            player.heal(100);
            struck |= st.isWindingUp();
            retreated |= struck && !st.isWindingUp()
                    && c.getStrategy() == dungeonzero.ai.core.Strategy.RETREAT;
        }
        assertTrue(struck);
        assertTrue(retreated);
    }
}
