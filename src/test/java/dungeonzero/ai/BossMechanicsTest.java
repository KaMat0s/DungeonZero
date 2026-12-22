package dungeonzero.ai;

import dungeonzero.ai.behavior.BehaviorEvent;
import dungeonzero.ai.behavior.PlayerBehaviorTracker;
import dungeonzero.ai.behavior.PlayerSample;
import dungeonzero.ai.core.CombatRole;
import dungeonzero.ai.enemies.DesecratedKnightAI;
import dungeonzero.ai.enemies.FungalKeeperAI;
import dungeonzero.ai.enemies.StalkerAI;
import dungeonzero.dungeon.RoomLayouts;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.caverns.CorruptedKnight;
import dungeonzero.entities.caverns.CorruptedStalker;
import dungeonzero.entities.caverns.CorruptionCrystal;
import dungeonzero.entities.caverns.DesecratedKnight;
import dungeonzero.entities.caverns.FungalKeeper;
import dungeonzero.entities.caverns.Malakar;
import dungeonzero.entities.caverns.SporePod;
import dungeonzero.entities.caverns.VoidCaster;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static dungeonzero.ai.AITestSupport.Arena;
import static dungeonzero.ai.AITestSupport.px;
import static dungeonzero.ai.AITestSupport.py;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** BM01–BM08 — Posturas do Cavaleiro, território do Mantenedor, cristais de Malakar e respostas adaptativas. */
class BossMechanicsTest {

    private static Arena boss(long seed, Player p, int floor) {
        Arena a = new Arena(seed, RoomLayouts.BOSS_ARENA, p);
        a.floor(floor);
        return a;
    }

    private static void run(Arena a, Player p, double seconds) {
        for (int f = 0; f < (int) (seconds * 60); f++) {
            a.step();
            p.heal(1000);
        }
    }

    @Test
    @DisplayName("BM01 — Cavaleiro: Baluarte apara golpes de frente (35%), não de lado/costas; troca de postura avisa e abre a guarda")
    void knightBulwark() {
        DesecratedKnight k = new DesecratedKnight(px(15), py(9));
        k.faceToward(k.getCenterX() + 100, k.getCenterY());
        assertEquals(DesecratedKnight.Stance.VANGUARD, k.getStance());
        assertEquals(1.0, k.incomingDamageFactor(k.getCenterX() + 40, k.getCenterY()), 1e-9);
        assertTrue(k.beginStanceShift(DesecratedKnight.Stance.BULWARK));
        assertTrue(k.isShiftingStance());
        assertTrue(k.isPostureExposed(), "a troca abre a guarda");
        assertFalse(k.shieldCovers(k.getCenterX() + 40, k.getCenterY()), "escudo ainda não está erguido");
        for (int i = 0; i < 60; i++) {
            k.update(1 / 60.0);
        }
        assertEquals(DesecratedKnight.Stance.BULWARK, k.getStance());
        assertEquals(DesecratedKnight.BULWARK_FRONT_FACTOR, k.incomingDamageFactor(k.getCenterX() + 40, k.getCenterY()),
                1e-9);
        assertEquals(1.0, k.incomingDamageFactor(k.getCenterX() - 40, k.getCenterY()), 1e-9, "costas abertas");
        assertEquals(1.0, k.incomingDamageFactor(k.getCenterX(), k.getCenterY() + 40), 1e-9, "lado aberto");
        assertEquals(1, k.consumeFrontalBlocks());
        assertTrue(k.getStatusLabel().contains("Baluarte"));
    }

    @Test
    @DisplayName("BM02 — Cavaleiro: jogador agressivo (histórico) leva ao Baluarte; golpe aparado gera contra-ataque anunciado")
    void knightAdaptsAndCounters() {
        Player p = new Player(px(15), py(12));
        Arena a = boss(90, p, 10);
        DesecratedKnight k = a.add(new DesecratedKnight(px(15), py(8)));
        a.alert(k);
        DesecratedKnightAI ai = (DesecratedKnightAI) a.ctl(k).getBehavior();
        run(a, p, 1.0);
        assertEquals(DesecratedKnight.Stance.VANGUARD, k.getStance(), "uma ação isolada não muda a postura");
        AITestSupport.simulate(a.ctl(k).getWitness(), AITestSupport.Style.AGGRESSIVE, a.ai.getTime(), 10,
                new AITestSupport.Ids());
        boolean bulwark = false;
        for (int i = 0; i < 60 * 8 && !bulwark; i++) {
            a.step();
            p.heal(1000);
            bulwark = k.getStance() == DesecratedKnight.Stance.BULWARK;
        }
        assertTrue(bulwark, "agressividade observada leva ao Baluarte");
        // Golpe de frente aparado: contra-ataque com preparação visível (>= mínimo de reação).
        k.setAttackCooldown(0);
        k.faceToward(p.getCenterX(), p.getCenterY());
        k.incomingDamageFactor(p.getCenterX(), p.getCenterY());
        boolean counter = false;
        for (int i = 0; i < 60 * 3 && !counter; i++) {
            a.step();
            p.heal(1000);
            counter = ai.getCounters() > 0;
        }
        assertTrue(counter);
        assertTrue(k.getWindupProgress() < 1 && DesecratedKnightAI.COUNTER_WINDUP >= Enemy.MIN_WINDUP_SECONDS);
    }

    @Test
    @DisplayName("BM03 — Cavaleiro: fase 3 assume a Ruína (fixa)")
    void knightRuin() {
        Player p = new Player(px(15), py(14));
        Arena a = boss(91, p, 10);
        DesecratedKnight k = a.add(new DesecratedKnight(px(15), py(6)));
        a.alert(k);
        k.takeDamage((int) (k.getMaxHp() * 0.7));
        run(a, p, 3);
        assertEquals(3, k.getPhase());
        assertEquals(DesecratedKnight.Stance.RUIN, k.getStance());
    }

    @Test
    @DisplayName("BM04 — Mantenedor: esporângios no território, regeneração só sem dano recente; quebrar um atordoa")
    void fungalTerritory() {
        Player p = new Player(px(15), py(15));
        Arena a = boss(92, p, 15);
        FungalKeeper f = a.add(new FungalKeeper(px(15), py(8)));
        a.alert(f);
        FungalKeeperAI ai = (FungalKeeperAI) a.ctl(f).getBehavior();
        run(a, p, 7);
        long pods = a.room.getEnemies().stream().filter(e -> e instanceof SporePod && e.isAlive()).count();
        assertTrue(pods >= 1, "esporângios brotam");
        f.takeDamage(300);
        int hurt = f.getHp();
        run(a, p, 1.0);
        assertTrue(f.getHp() <= hurt, "sem regeneração logo depois do dano");
        run(a, p, 5.0);
        assertTrue(f.getHp() > hurt || !f.isAlive(), "regenera com o elo ativo");
        assertTrue(ai.getRegenerated() > 0);
        assertTrue(f.getStatusLabel() != null);
        // Quebrar um esporângio: atordoa o chefe e conta.
        Enemy pod = a.room.getEnemies().stream().filter(e -> e instanceof SporePod && e.isAlive()).findFirst().get();
        pod.takeDamage(pod.getMaxHp());
        a.room.getEnemies().removeIf(e -> !e.isAlive());
        a.step();
        assertTrue(f.isStunned());
        assertTrue(ai.getPodsBroken() >= 1);
        // Sem esporângios não há regeneração.
        a.room.getEnemies().removeIf(e -> e instanceof SporePod);
        int before = f.getHp();
        for (int i = 0; i < 60 * 4; i++) {
            a.step();
            p.heal(1000);
            a.room.getEnemies().removeIf(e -> e instanceof SporePod);
        }
        assertTrue(f.getHp() <= before);
    }

    @Test
    @DisplayName("BM05 — Malakar: cristais resistem à arma e cedem às ressonâncias; núcleo exposto amplifica ressonâncias")
    void malakarResonance() {
        CorruptionCrystal c = new CorruptionCrystal(100, 100);
        assertEquals(CorruptionCrystal.WEAPON_FACTOR, c.incomingDamageFactor(0, 0), 1e-9);
        assertEquals(CorruptionCrystal.RESONANCE_FACTOR, c.abilityDamageFactor(), 1e-9);
        Malakar m = new Malakar(200, 200);
        double plain = m.abilityDamageFactor();
        m.exposeCore(2);
        assertTrue(m.abilityDamageFactor() > plain * Malakar.EXPOSED_CORE_DAMAGE);
        assertNull(m.getStatusLabel(), "a barra do Malakar já mostra núcleo e cristais (sem repetir)");
    }

    @Test
    @DisplayName("BM06 — Permanência numa região: exige histórico; passagem rápida não conta")
    void campingNeedsHistory() {
        PlayerBehaviorTracker t = new PlayerBehaviorTracker(dungeonzero.ai.core.AIConfig.DEFAULT);
        double time = 0;
        for (int i = 0; i < 8; i++) { // 2 s parado: ainda pouco
            t.update(PlayerBehaviorTracker.SAMPLE_INTERVAL, time += PlayerBehaviorTracker.SAMPLE_INTERVAL);
            t.sample(sample(300, 300));
        }
        assertNull(t.campingSpot());
        for (int i = 0; i < 24; i++) { // mais 6 s na mesma região
            t.update(PlayerBehaviorTracker.SAMPLE_INTERVAL, time += PlayerBehaviorTracker.SAMPLE_INTERVAL);
            t.sample(sample(300 + (i % 3) * 10, 300));
        }
        PlayerBehaviorTracker.CampingSpot spot = t.campingSpot();
        assertNotNull(spot);
        assertTrue(Math.hypot(spot.x() - 300, spot.y() - 300) < PlayerBehaviorTracker.ZONE_SIZE);
        for (int i = 0; i < 60; i++) { // anda pela sala
            t.update(PlayerBehaviorTracker.SAMPLE_INTERVAL, time += PlayerBehaviorTracker.SAMPLE_INTERVAL);
            t.sample(sample(100 + i * 12, 150 + (i % 5) * 60));
        }
        assertNull(t.campingSpot(), "deixa de valer quando o jogador se move pela sala");
    }

    @Test
    @DisplayName("BM07 — Proteção de unidade frágil: jogador perto do conjurador → um corpo a corpo vira protetor e se interpõe")
    void protector() {
        Player p = new Player(px(10), py(10));
        Arena a = new Arena(93, AITestSupport.OPEN, p);
        a.floor(8);
        VoidCaster caster = a.add(new VoidCaster(px(12), py(10), Difficulty.NORMAL));
        Enemy k1 = a.add(new CorruptedKnight(px(4), py(4), Difficulty.NORMAL));
        Enemy k2 = a.add(new CorruptedKnight(px(18), py(4), Difficulty.NORMAL));
        Enemy k3 = a.add(new CorruptedKnight(px(18), py(16), Difficulty.NORMAL));
        for (Enemy e : new Enemy[]{caster, k1, k2, k3}) {
            a.alert(e);
        }
        a.combatEnabled = false;
        boolean assigned = false;
        for (int i = 0; i < 60 * 3 && !assigned; i++) {
            a.step();
            p.setPosition(caster.getX() - 70, caster.getY());
            for (Enemy e : new Enemy[]{k1, k2, k3}) {
                assigned |= a.ctl(e).getRole() == CombatRole.PROTECTOR && a.ctl(e).getWard() == caster;
            }
        }
        StringBuilder roles = new StringBuilder();
        for (Enemy e : new Enemy[]{caster, k1, k2, k3}) {
            roles.append(a.ctl(e).getRole()).append(' ').append(a.ctl(e).isAware()).append(' ')
                    .append((int) e.distanceTo(p)).append("; ");
        }
        assertTrue(assigned, roles.toString());
        assertTrue(a.ai.getCoordinator().getProtections() > 0);
    }

    @Test
    @DisplayName("BM08 — Stalker responde à poção só depois de vê-la e do tempo de reação (nunca antes)")
    void potionResponse() {
        Player p = new Player(px(10), py(10));
        Arena a = new Arena(94, AITestSupport.OPEN, p);
        a.floor(8);
        CorruptedStalker s = a.add(new CorruptedStalker(px(14), py(10), Difficulty.NORMAL));
        a.alert(s);
        a.combatEnabled = false;
        StalkerAI ai = (StalkerAI) a.ctl(s).getBehavior();
        a.run(1);
        assertEquals(0, ai.getPotionPunishes());
        a.ctl(s).getWitness().record(BehaviorEvent.of(BehaviorEvent.Type.POTION_USED, 77, a.ai.getTime()));
        a.step();
        assertEquals(0, ai.getPotionPunishes(), "sem reação instantânea");
        a.run(0.6);
        assertEquals(1, ai.getPotionPunishes());
    }

    private static PlayerSample sample(double x, double y) {
        return new PlayerSample(x, y, 0, 0, 1, false, 150, x + 150, y, 0, 1, false, false);
    }
}
