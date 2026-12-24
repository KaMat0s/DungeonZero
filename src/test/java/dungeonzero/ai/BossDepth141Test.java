package dungeonzero.ai;

import dungeonzero.ai.core.AIState;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.enemies.AxiomaAI;
import dungeonzero.ai.enemies.DesecratedKnightAI;
import dungeonzero.ai.enemies.DungeonKeeperAI;
import dungeonzero.ai.enemies.FungalKeeperAI;
import dungeonzero.ai.enemies.MalakarAI;
import dungeonzero.ai.enemies.VarkosAI;
import dungeonzero.dungeon.FoundryRoster;
import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.RoomLayouts;
import dungeonzero.entities.DungeonKeeper;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.caverns.CorruptionCrystal;
import dungeonzero.entities.caverns.DesecratedKnight;
import dungeonzero.entities.caverns.FungalKeeper;
import dungeonzero.entities.caverns.Malakar;
import dungeonzero.entities.caverns.SporePod;
import dungeonzero.entities.foundry.Axioma;
import dungeonzero.entities.foundry.Varkos;
import dungeonzero.ui.BossIntro;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static dungeonzero.ai.AITestSupport.Arena;
import static dungeonzero.ai.AITestSupport.px;
import static dungeonzero.ai.AITestSupport.py;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BD01–BD10 — Revisão dos seis chefes (1.4.1): primeiro teste justo (Keeper), duelista (Cavaleiro), território
 * (Mantenedor), corrupção e ressonâncias (Malakar), pressão industrial (Varkos), Recalibração e Síntese (Axioma),
 * apresentação e avisos.
 */
class BossDepth141Test {

    /** Perigos vistos durante uma simulação (para conferir os avisos). */
    private static final class HazardLog {
        final Set<Hazard> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        final List<Hazard> fresh = new ArrayList<>();

        void scan(Arena a) {
            for (Hazard h : a.room.getHazards()) {
                if (seen.add(h)) {
                    fresh.add(h);
                }
            }
        }

        /** Todo perigo de golpe único ou área nascido na luta tem aviso perceptível (≥ mínimo de reação). */
        void assertTelegraphed() {
            for (Hazard h : fresh) {
                switch (h.getKind()) {
                    case SPIKE, BLAST, PRESS, ECHO, HEAT, VOID_ZONE -> assertTrue(h.getTotalWarning() >= Enemy.MIN_WINDUP_SECONDS,
                            h.getKind() + " com aviso de " + h.getTotalWarning() + " s");
                    default -> {
                    }
                }
            }
        }
    }

    private static void run(Arena a, double seconds, HazardLog log) {
        for (int f = 0; f < (int) (seconds * 60); f++) {
            a.step();
            a.player.heal(100000);
            if (log != null) {
                log.scan(a);
            }
        }
    }

    @Test
    @DisplayName("BD01 — Dungeon Keeper: primeiro teste justo — réplica mais lenta na fase 1, brecha no fim da sequência, avisos ≥ 0,4 s")
    void keeperFirstTest() {
        assertTrue(DungeonKeeperAI.riposteWindup(1) >= 0.5);
        assertTrue(DungeonKeeperAI.riposteWindup(2) >= Enemy.MIN_WINDUP_SECONDS);
        assertTrue(DungeonKeeperAI.riposteWindup(1) > DungeonKeeperAI.riposteWindup(2));
        Player p = new Player(px(15), py(13));
        Arena a = new Arena(141, RoomLayouts.BOSS_ARENA, p).floor(5);
        DungeonKeeper k = a.add(new DungeonKeeper(px(15), py(10)));
        a.alert(k);
        DungeonKeeperAI ai = (DungeonKeeperAI) a.ctl(k).getBehavior();
        for (Strategy s : new Strategy[]{Strategy.ATTACK, Strategy.HEAVY_ATTACK, Strategy.SLAM, Strategy.CHARGE,
                Strategy.BOLTS}) {
            assertTrue(ai.windupSeconds(s, a.ctl(k)) >= 0.4, s + " na fase 1");
        }
        boolean exposedAfterLesson = false;
        int before = 0;
        for (int f = 0; f < 60 * 60 && !exposedAfterLesson; f++) {
            a.step();
            p.heal(100000);
            if (ai.getLessonWindows() > before) {
                before = ai.getLessonWindows();
                exposedAfterLesson = k.isPostureExposed() && k.getPhase() == 1;
            }
        }
        assertTrue(exposedAfterLesson, "a sequência da fase 1 terminou numa brecha");
    }

    @Test
    @DisplayName("BD02 — Cavaleiro: ritmo fixo e aprendível — a cada três golpes rápidos da Vanguarda, um retardado")
    void knightRhythm() {
        Player p = new Player(px(15), py(11));
        Arena a = new Arena(142, RoomLayouts.BOSS_ARENA, p).floor(10);
        DesecratedKnight k = a.add(new DesecratedKnight(px(15), py(9)));
        a.alert(k);
        DesecratedKnightAI ai = (DesecratedKnightAI) a.ctl(k).getBehavior();
        double first = ai.windupSeconds(Strategy.ATTACK, a.ctl(k));
        assertEquals(0.4, first, 1e-9);
        assertTrue(DesecratedKnightAI.DELAYED_WINDUP >= first + 0.3, "ritmos claramente diferentes");
        double maxWindup = 0;
        for (int f = 0; f < 60 * 40 && ai.getDelayedStrikes() < 2; f++) {
            a.step();
            p.heal(100000);
            if (k.isWindingUp() && k.getWindupKind() == Enemy.StrikeKind.NORMAL
                    && k.getStance() == DesecratedKnight.Stance.VANGUARD) {
                maxWindup = Math.max(maxWindup, k.getWindupProgress());
            }
        }
        assertTrue(ai.getDelayedStrikes() >= 1, "golpe retardado aconteceu");
        assertTrue(ai.getNormalStrikes() >= DesecratedKnightAI.DELAYED_EVERY * ai.getDelayedStrikes(),
                "um retardado a cada " + DesecratedKnightAI.DELAYED_EVERY + ": " + ai.getDelayedStrikes() + " de "
                        + ai.getNormalStrikes());
    }

    @Test
    @DisplayName("BD03 — Cavaleiro: pune golpe no vazio já executado (estocada anunciada); sem golpe do jogador, nada")
    void knightPunishesWhiff() {
        // Controle: jogador parado perto não provoca punição.
        Player idle = new Player(px(15), py(12));
        Arena c = new Arena(143, RoomLayouts.BOSS_ARENA, idle).floor(10);
        DesecratedKnight kc = c.add(new DesecratedKnight(px(15), py(9)));
        c.alert(kc);
        run(c, 6, null);
        assertEquals(0, ((DesecratedKnightAI) c.ctl(kc).getBehavior()).getPunishes());
        // Golpe para longe do cavaleiro, a ~100 px: no vazio.
        Player p = new Player(px(15), py(12));
        Arena a = new Arena(143, RoomLayouts.BOSS_ARENA, p).floor(10);
        a.combatEnabled = false;
        DesecratedKnight k = a.add(new DesecratedKnight(px(15), py(9)));
        a.alert(k);
        DesecratedKnightAI ai = (DesecratedKnightAI) a.ctl(k).getBehavior();
        boolean telegraphed = false;
        for (int attempt = 0; attempt < 12 && ai.getPunishes() == 0; attempt++) {
            for (int f = 0; f < 60 * 3 && (k.isWindingUp() || ai.isCasting() || ai.isCharging()
                    || ai.isTelegraphingCharge() || a.ctl(k).getState() == AIState.WINDUP); f++) {
                a.step();
                p.heal(100000);
            }
            AITestSupport.face(p, 0, 1);
            p.beginAttack();
            for (int f = 0; f < 60 && ai.getPunishes() == 0; f++) {
                a.step();
                p.heal(100000);
            }
            telegraphed |= ai.getPunishes() > 0 && ai.isTelegraphingCharge();
        }
        assertTrue(ai.getPunishes() >= 1, "golpe no vazio punido");
        assertTrue(telegraphed, "a punição começa com o aviso da investida");
        assertTrue(DesecratedKnightAI.PUNISH_WINDUP >= Enemy.MIN_WINDUP_SECONDS);
    }

    @Test
    @DisplayName("BD04 — Cavaleiro (fase 2): três golpes sofridos de perto na Vanguarda → recua e emenda investida anunciada")
    void knightDisengages() {
        Player p = new Player(px(15), py(11));
        Arena a = new Arena(144, RoomLayouts.BOSS_ARENA, p).floor(10);
        a.combatEnabled = false;
        DesecratedKnight k = a.add(new DesecratedKnight(px(15), py(9)));
        a.alert(k);
        k.takeDamage((int) (k.getMaxHp() * 0.4));
        DesecratedKnightAI ai = (DesecratedKnightAI) a.ctl(k).getBehavior();
        run(a, 0.5, null);
        assertEquals(2, k.getPhase());
        boolean lunged = false;
        for (int attempt = 0; attempt < 20 && ai.getDisengages() == 0; attempt++) {
            if (k.getStance() != DesecratedKnight.Stance.VANGUARD) {
                run(a, 1.0, null);
                continue;
            }
            for (int i = 0; i < 3; i++) {
                k.takeDamage(5);
                run(a, 0.2, null);
            }
            run(a, 0.5, null);
        }
        assertTrue(ai.getDisengages() >= 1, "recuou depois da pressão");
        for (int f = 0; f < 60 * 2 && !lunged; f++) {
            a.step();
            p.heal(100000);
            lunged = ai.isTelegraphingCharge() || ai.isCharging();
        }
        assertTrue(lunged, "a investida vem em seguida, com aviso");
    }

    @Test
    @DisplayName("BD05 — Mantenedor: micélio cresce dos esporângios; quebrar o esporângio seca o rastro; esgotado após a Infestação")
    void fungalMycelium() {
        Player p = new Player(px(15), py(15));
        Arena a = new Arena(145, RoomLayouts.BOSS_ARENA, p).floor(15);
        a.combatEnabled = false;
        FungalKeeper f = a.add(new FungalKeeper(px(15), py(8)));
        a.alert(f);
        FungalKeeperAI ai = (FungalKeeperAI) a.ctl(f).getBehavior();
        HazardLog log = new HazardLog();
        for (int i = 0; i < 60 * 40 && (ai.getMyceliumGrown() < 2 || ai.getExhaustions() == 0); i++) {
            a.step();
            p.heal(100000);
            log.scan(a);
        }
        assertTrue(ai.getMyceliumGrown() >= 2, "o micélio cresce");
        assertTrue(a.room.getHazards().stream().anyMatch(Hazard::isMycelium));
        assertTrue(ai.getExhaustions() >= 1, "esgotado depois da infestação");
        log.assertTelegraphed();
        // Quebrar todos os esporângios seca o micélio.
        for (Enemy e : a.room.getEnemies()) {
            if (e instanceof SporePod && e.isAlive()) {
                e.takeDamage(e.getMaxHp());
            }
        }
        run(a, 0.1, null);
        assertTrue(ai.getMyceliumDried() >= 1, "rastro seco");
        assertFalse(a.room.getHazards().stream().anyMatch(h -> h.isMycelium() && !h.isExpired()),
                "nenhum micélio ativo sem esporângio");
    }

    @Test
    @DisplayName("BD06 — Malakar: pulsos dos cristais anunciados; Colapso implode os cristais e racha o núcleo; ressonância prolonga o núcleo exposto uma vez")
    void malakarCorruption() {
        Player p = new Player(px(15), py(15));
        Arena a = new Arena(146, RoomLayouts.BOSS_ARENA, p).floor(20);
        a.combatEnabled = false;
        Malakar m = a.add(new Malakar(px(15), py(8)));
        a.alert(m);
        MalakarAI ai = (MalakarAI) a.ctl(m).getBehavior();
        m.takeDamage((int) (m.getMaxHp() * 0.35));
        HazardLog log = new HazardLog();
        run(a, MalakarAI.PULSE_INTERVAL * 2 + 1, log);
        assertEquals(2, m.getPhase());
        assertTrue(ai.getPulses() >= 1, "os cristais pulsam");
        long crystals = a.room.getEnemies().stream().filter(e -> e instanceof CorruptionCrystal && e.isAlive()).count();
        assertTrue(crystals > 0);
        m.takeDamage((int) (m.getMaxHp() * 0.4));
        run(a, 0.2, log);
        assertEquals(3, m.getPhase());
        assertEquals(crystals, ai.getImplosions(), "os cristais restantes implodem");
        assertEquals(4, ai.getCracks());
        assertTrue(a.room.getEnemies().stream().noneMatch(e -> e instanceof CorruptionCrystal && e.isAlive()));
        log.assertTelegraphed();
        // Ressonância no núcleo exposto: prolonga uma vez por exposição.
        Malakar solo = new Malakar(100, 100);
        solo.takeDamage((int) (solo.getMaxHp() * 0.7));
        solo.update(0.01);
        assertEquals(3, solo.getPhase());
        solo.exposeCore(1.0);
        solo.abilityDamageFactor();
        assertTrue(solo.consumeResonanceDisruption());
        solo.abilityDamageFactor();
        assertFalse(solo.consumeResonanceDisruption(), "uma vez por exposição");
        for (int i = 0; i < 60 * 2; i++) {
            solo.update(1 / 60.0);
        }
        assertTrue(solo.isCoreExposed(), "1,0 s + " + Malakar.RESONANCE_EXTENSION + " s de exposição");
    }

    @Test
    @DisplayName("BD07 — Varkos: manômetro sobe; cheio → descarga anunciada, jatos em cruz e armadura aberta; relé alivia sem jatos")
    void varkosPressure() {
        Player p = Player.atTile(15, 16);
        Arena a = new Arena(147, RoomLayouts.FOUNDRY_PRESS_ARENA, p).floor(25);
        a.combatEnabled = false;
        FoundryRoster.INSTANCE.dress(a.room, 25, new Random(4));
        Varkos v = a.add(new Varkos(px(15), py(9)));
        a.alert(v);
        VarkosAI ai = (VarkosAI) a.ctl(v).getBehavior();
        run(a, 2, null);
        assertTrue(v.getPressure() > 0, "o manômetro sobe");
        assertTrue(v.getStatusLabel().startsWith("pressão") || v.isArmorOpen());
        v.addPressure(1);
        HazardLog log = new HazardLog();
        boolean castSeen = false;
        for (int i = 0; i < 60 * 10 && ai.getVents() == 0; i++) {
            a.step();
            p.heal(100000);
            log.scan(a);
            castSeen |= ai.isCasting() && v.getPressure() >= 1;
        }
        assertEquals(1, ai.getVents());
        assertTrue(castSeen, "a descarga é anunciada (conjuração)");
        assertTrue(v.isArmorOpen(), "armadura aberta depois da descarga");
        assertTrue(v.getPressure() < 0.1);
        long jets = log.fresh.stream().filter(h -> h.getKind() == Hazard.Kind.HEAT).count();
        assertTrue(jets >= 8, "jatos em quatro direções: " + jets);
        log.assertTelegraphed();
        // Relé defensivo ativo: alívio seguro.
        run(a, VarkosAI.VENT_GAP + 0.5, null);
        a.room.getCircuit().setStabilizedTimer(60);
        v.addPressure(1);
        for (int i = 0; i < 60 * 10 && ai.getSafeVents() == 0; i++) {
            a.step();
            p.heal(100000);
        }
        assertEquals(1, ai.getSafeVents(), "o relé alivia a pressão");
    }

    @Test
    @DisplayName("BD08 — Axioma: Recalibração (varredura com faixa livre, do lado longe do jogador), Síntese dos cinco chefes e anéis que ressoam")
    void axiomaSequences() {
        Player p = Player.atTile(6, 14);
        Arena a = new Arena(148, RoomLayouts.FOUNDRY_CORE_ARENA, p).floor(30);
        a.combatEnabled = false;
        FoundryRoster.INSTANCE.dress(a.room, 30, new Random(5));
        Axioma x = a.add(new Axioma(px(13), py(9)));
        a.alert(x);
        AxiomaAI ai = (AxiomaAI) a.ctl(x).getBehavior();
        run(a, 0.5, null);
        x.takeDamage((int) (x.getMaxHp() * 0.4));
        HazardLog log = new HazardLog();
        run(a, 0.05, log);
        assertEquals(2, x.getPhase());
        assertEquals(1, ai.getRecalibrations());
        assertTrue(ai.getSweepHazards() >= 100, "varredura cobre a arena: " + ai.getSweepHazards());
        assertTrue(ai.isSequenceRunning());
        // A faixa livre fica livre em todas as colunas, e a varredura parte do lado mais longe do jogador (direita).
        int gap = ai.getLastGap();
        Map<Integer, Double> firstWarning = new java.util.HashMap<>();
        for (Hazard h : log.fresh) {
            if (h.getKind() != Hazard.Kind.ECHO) {
                continue;
            }
            int r = (int) Math.floor(h.getY() / 32);
            int c = (int) Math.floor(h.getX() / 32);
            assertFalse(r >= gap && r < gap + AxiomaAI.RECALIBRATION_GAP, "eco dentro da faixa livre (linha " + r + ")");
            firstWarning.merge(c, h.getTotalWarning(), Math::min);
        }
        int pr = (int) Math.floor(p.getCenterY() / 32);
        assertTrue(Math.abs(gap - pr) <= 6, "faixa ao alcance do jogador");
        // Sem frestas: todo ponto livre fora da faixa (com margem) é coberto; o meio da faixa nunca é.
        List<Hazard> sweep = log.fresh.stream().filter(Hazard::isSweep).toList();
        for (int yy = 2 * 32; yy < 18 * 32; yy += 4) {
            boolean inBand = yy >= gap * 32 - 14 && yy < (gap + AxiomaAI.RECALIBRATION_GAP) * 32 + 14;
            boolean bandCore = yy >= gap * 32 + 16 && yy < (gap + AxiomaAI.RECALIBRATION_GAP) * 32 - 16;
            for (int xx = 2 * 32; xx < 28 * 32; xx += 4) {
                if (a.room.isSolid(xx / 32, yy / 32)) {
                    continue;
                }
                final double fx = xx;
                final double fy = yy;
                boolean covered = sweep.stream().anyMatch(h -> h.contains(fx, fy));
                if (!inBand) {
                    assertTrue(covered, "fresta na varredura em " + xx + "," + yy);
                }
                if (bandCore) {
                    assertFalse(covered, "faixa livre coberta em " + xx + "," + yy);
                }
            }
        }
        int minC = Collections.min(firstWarning.keySet());
        int maxC = Collections.max(firstWarning.keySet());
        assertTrue(firstWarning.get(maxC) < firstWarning.get(minC), "começa do lado longe do jogador");
        // Sem ataques sobrepostos durante a varredura; núcleo exposto ao fim.
        assertFalse(ai.isAvailable(Strategy.SLAM, null));
        boolean exposed = false;
        for (int i = 0; i < 60 * 5 && !exposed; i++) {
            a.step();
            p.heal(100000);
            log.scan(a);
            exposed = !ai.isSequenceRunning() && x.isCoreExposed();
        }
        assertTrue(exposed, "núcleo exposto depois da recalibração");
        // Fase 3: Síntese com os cinco padrões e núcleo superaquecido.
        x.takeDamage((int) (x.getMaxHp() * 0.3));
        run(a, 0.05, log);
        assertEquals(3, x.getPhase());
        assertEquals(2, ai.getRecalibrations());
        int exposures = x.getExposures();
        for (int i = 0; i < 60 * 40 && ai.getSyntheses() == 0 || ai.isSequenceRunning() && i < 60 * 60; i++) {
            a.step();
            p.heal(100000);
            log.scan(a);
        }
        assertEquals(1, ai.getSyntheses());
        assertEquals(AxiomaAI.SYNTH_MEMORIES.length, ai.getSynthSteps());
        assertTrue(x.getExposures() > exposures, "o núcleo superaquece depois da síntese");
        log.assertTelegraphed();
        // Reação às frequências: ressonância nos anéis fechados os abre.
        x.setRingsClosed(true);
        run(a, AxiomaAI.SYNTH_EXPOSE + 0.2, null);
        x.setRingsClosed(true);
        if (!x.isCoreExposed()) {
            x.abilityDamageFactor();
            run(a, 1 / 60.0, null);
            assertEquals(1, ai.getResonanceOpenings());
            assertFalse(x.areRingsClosed(), "os anéis ressoam e abrem");
        }
    }

    @Test
    @DisplayName("BD09 — Apresentação: cartão para os seis chefes; versão ampliada só nos andares 10, 20 e 30; dicas sem comandos")
    void bossIntroCards() {
        Enemy[] bosses = {new DungeonKeeper(0, 0), new DesecratedKnight(0, 0), new FungalKeeper(0, 0),
                new Malakar(0, 0), new Varkos(0, 0), new Axioma(0, 0)};
        boolean[] grand = {false, true, false, true, false, true};
        for (int i = 0; i < bosses.length; i++) {
            BossIntro.Card card = BossIntro.cardFor(bosses[i]);
            assertNotNull(card, bosses[i].getName());
            assertEquals(grand[i], card.grand(), bosses[i].getName());
            assertFalse(card.hint().contains("[") || card.hint().toLowerCase().contains("aperte"),
                    "a dica descreve o que se vê, não um comando");
        }
        BossIntro intro = new BossIntro();
        Enemy axioma = bosses[5];
        assertTrue(intro.update(axioma, 100.0) >= 0);
        assertTrue(intro.update(axioma, 100.0 + BossIntro.GRAND_SECONDS * 0.5) > 0.4);
        assertTrue(intro.update(axioma, 100.0 + BossIntro.GRAND_SECONDS + 0.1) < 0, "some sozinho");
        assertTrue(intro.update(null, 200) < 0);
    }

    @Test
    @DisplayName("BD10 — Sem aumento de vida na 1.4.1: vida base dos seis chefes igual à da 1.4")
    void noNewHp() {
        assertEquals(860, DungeonKeeper.BASE_HP);
        assertEquals(1800, DesecratedKnight.BASE_HP);
        assertEquals(1500, FungalKeeper.BASE_HP);
        assertEquals(3400, Malakar.BASE_HP);
        assertEquals(3300, Varkos.BASE_HP);
        assertEquals(5400, Axioma.BASE_HP);
    }
}
