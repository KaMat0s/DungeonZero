package dungeonzero.ai;

import dungeonzero.ai.AITestSupport.Arena;
import dungeonzero.ai.enemies.AxiomaAI;
import dungeonzero.ai.enemies.BellAI;
import dungeonzero.ai.enemies.BellowsAI;
import dungeonzero.ai.enemies.CrawlerAI;
import dungeonzero.ai.enemies.GoblinArcherAI;
import dungeonzero.ai.enemies.GolemAI;
import dungeonzero.ai.enemies.KnightAI;
import dungeonzero.ai.enemies.MirrorAI;
import dungeonzero.ai.enemies.VarkosAI;
import dungeonzero.ai.enemies.WeaverAI;
import dungeonzero.combat.CombatEchoSystem;
import dungeonzero.combat.CombatSystem;
import dungeonzero.dungeon.FoundryRoster;
import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.ResonanceCircuit;
import dungeonzero.dungeon.ResonanceRelay;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomLayouts;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import dungeonzero.entities.foundry.Axioma;
import dungeonzero.entities.foundry.BronzeWarden;
import dungeonzero.entities.foundry.ChainWeaver;
import dungeonzero.entities.foundry.CopperHarpooner;
import dungeonzero.entities.foundry.CrackedBell;
import dungeonzero.entities.foundry.IronPresser;
import dungeonzero.entities.foundry.MercuryMirror;
import dungeonzero.entities.foundry.SlagBellows;
import dungeonzero.entities.foundry.Varkos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static dungeonzero.ai.AITestSupport.OPEN;
import static dungeonzero.ai.AITestSupport.WALLED;
import static dungeonzero.ai.AITestSupport.px;
import static dungeonzero.ai.AITestSupport.py;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** FE01–FE14: inimigos, chefes e mecanismos da Fundição das Frequências (1.2). */
class FoundryEnemyTest {

    private static final Difficulty D = new Difficulty(2.0, 2.0);

    @Test
    @DisplayName("FE01 — Elenco progressivo: 21 só com o básico; Espelho só depois do 25; cada espécie com seu comportamento")
    void rosterProgression() {
        int[] w21 = FoundryRoster.weights(21);
        assertTrue(w21[0] > 0 && w21[1] > 0 && w21[2] > 0 && w21[3] > 0);
        for (int i = 4; i < 8; i++) {
            assertEquals(0, w21[i], "espécie " + FoundryRoster.Species.values()[i] + " ainda não aparece no 21");
        }
        assertEquals(0, FoundryRoster.weights(25)[FoundryRoster.Species.MIRROR.ordinal()]);
        assertTrue(FoundryRoster.weights(26)[FoundryRoster.Species.MIRROR.ordinal()] > 0);
        for (int f = 21; f <= 30; f++) {
            for (int v : FoundryRoster.weights(f)) {
                assertTrue(v >= 0);
            }
        }
        Class<?>[] expected = {KnightAI.class, CrawlerAI.class, GoblinArcherAI.class, BellowsAI.class, BellAI.class,
                GolemAI.class, WeaverAI.class, MirrorAI.class};
        for (FoundryRoster.Species s : FoundryRoster.Species.values()) {
            Enemy e = FoundryRoster.create(s, 100, 100, D);
            assertTrue(e.isMetallic(), s + " é metálico (relé ofensivo)");
            assertTrue(e.getMaxPosture() > 0, s + " tem postura");
            assertTrue(expected[s.ordinal()].isInstance(AISystem.behaviorFor(e)), s.name());
            assertTrue(e.getAnimation() != null, s + " tem folha de animação");
        }
        assertTrue(AISystem.behaviorFor(new Varkos(100, 100)) instanceof VarkosAI);
        assertTrue(AISystem.behaviorFor(new Axioma(100, 100)) instanceof AxiomaAI);
    }

    @Test
    @DisplayName("FE02 — Arpão puxa o jogador em direção ao Arpoador sem atravessar paredes nem posições inválidas")
    void harpoonPull() {
        Player p = Player.atTile(5, 8);
        Arena open = new Arena(1, OPEN, p);
        CopperHarpooner h = open.add(new CopperHarpooner(px(14), py(8), D));
        double before = h.getCenterX() - p.getCenterX();
        double moved = open.combat.pullToward(p, h, open.room);
        assertEquals(CombatSystem.HARPOON_PULL, moved, 1.0);
        assertEquals(before - moved, h.getCenterX() - p.getCenterX(), 1.0);
        // Muro na coluna 9: o puxão para nele
        Player q = Player.atTile(7, 8);
        Arena walled = new Arena(2, WALLED, q);
        CopperHarpooner h2 = walled.add(new CopperHarpooner(px(14), py(8), D));
        double moved2 = walled.combat.pullToward(q, h2, walled.room);
        assertTrue(moved2 < CombatSystem.HARPOON_PULL, "parou no muro");
        assertFalse(walled.collision.overlapsSolid(q.getX(), q.getY(), q.getWidth(), q.getHeight(), walled.room));
        assertTrue(q.getX() + q.getWidth() <= 9 * 32 + 0.01, "não atravessou a parede");
        // Perto demais: não puxa para dentro do Arpoador
        Player r = Player.atTile(13, 8);
        Arena near = new Arena(3, OPEN, r);
        CopperHarpooner h3 = near.add(new CopperHarpooner(px(14), py(8), D));
        assertEquals(0, near.combat.pullToward(r, h3, near.room), 0.01);
        // Jogador já encostado/encaixado num obstáculo: o puxão termina (sem laço infinito; achado pelo bot)
        Player stuck = new Player(9 * 32 - 4, 8 * 32);
        Arena wall = new Arena(4, WALLED, stuck);
        CopperHarpooner h4 = wall.add(new CopperHarpooner(px(14), py(8), D));
        double m = wall.combat.pullToward(stuck, h4, wall.room);
        assertTrue(m < CombatSystem.HARPOON_PULL);
    }

    @Test
    @DisplayName("FE03 — Arpoador: errar expõe a postura e atrasa o próximo disparo; acertar recolhe a corrente")
    void harpoonMiss() {
        CopperHarpooner h = new CopperHarpooner(100, 100, D);
        h.onProjectileResolved(false);
        assertTrue(h.isPostureExposed());
        assertTrue(h.isReeling());
        assertFalse(h.beginAim(1), "recolhendo a corrente não mira");
        assertEquals(1, h.getMisses());
        CopperHarpooner k = new CopperHarpooner(100, 100, D);
        k.onProjectileResolved(true);
        assertFalse(k.isPostureExposed());
        assertTrue(k.isReeling());
    }

    @Test
    @DisplayName("FE04 — Correntes: só lentidão (nunca imobiliza) e o jogador se solta sozinho, com imunidade")
    void snareNeverRoots() {
        Player p = Player.atTile(5, 5);
        double base = p.getCurrentSpeed();
        double held = 0;
        boolean released = false;
        for (int i = 0; i < 600; i++) {
            released |= p.updateSnare(1 / 60.0, true);
            assertTrue(p.getCurrentSpeed() >= base * (1 - Player.SNARE_SLOW) - 1e-9, "nunca abaixo da lentidão máxima");
            assertTrue(p.getCurrentSpeed() > 0);
            if (p.isSnared()) {
                held += 1 / 60.0;
            } else if (held > 0 && !released) {
                break;
            }
            if (released) {
                break;
            }
        }
        assertTrue(released, "solta depois do limite");
        assertTrue(held <= Player.SNARE_MAX_HOLD + 0.05);
        assertTrue(p.isSnareImmune());
        p.updateSnare(1 / 60.0, true);
        assertFalse(p.isSnared(), "imune logo depois de se soltar");
        assertEquals(base, p.getCurrentSpeed(), 1e-9);
    }

    @Test
    @DisplayName("FE05 — Sino Rachado: reforça aliados sem acumular, interfere no relé e pode ser interrompido")
    void bellSupport() {
        Player p = Player.atTile(15, 15);
        Arena a = new Arena(5, OPEN, p).floor(23);
        a.combatEnabled = false;
        CrackedBell bell = a.add(new CrackedBell(px(10), py(6), D));
        Skeleton ally = a.add(new Skeleton(px(12), py(6), D));
        ResonanceCircuit circuit = new ResonanceCircuit();
        ResonanceRelay relay = new ResonanceRelay(ResonanceRelay.Frequency.OFFENSIVE, 9, 7);
        circuit.getRelays().add(relay);
        a.room.setCircuit(circuit);
        a.alert(bell);
        a.alert(ally);
        BellAI ai = (BellAI) a.ctl(bell).getBehavior();
        for (int i = 0; i < 60 * 25 && ai.getRings() < 2; i++) {
            a.step();
            p.heal(1000);
            assertTrue(ally.getEmpowerTimer() <= Enemy.EMPOWER_MAX_SECONDS + 1e-9, "reforço nunca passa do limite");
        }
        assertTrue(ai.getRings() >= 2, "badalou");
        assertTrue(ai.getJams() >= 1, "interferiu no relé próximo");
        int dmg = ally.getAttack();
        ally.empower(4);
        ally.empower(4);
        ally.empower(4);
        assertTrue(ally.getEmpowerTimer() <= Enemy.EMPOWER_MAX_SECONDS);
        assertEquals(Math.round(dmg * Enemy.EMPOWER_DAMAGE), ally.getRangedAttack(), 1, "fator fixo: não acumula");
        // Interrupção
        CrackedBell b2 = new CrackedBell(0, 0, D);
        b2.setChanneling(true);
        assertTrue(b2.interrupt(0.5));
        assertTrue(b2.consumeChannelInterrupt());
        assertFalse(b2.consumeChannelInterrupt());
        b2.setChanneling(true);
        double normal = new CrackedBell(0, 0, D).incomingDamageFactor(0, 0);
        assertEquals(normal * CrackedBell.CHANNEL_DAMAGE, b2.incomingDamageFactor(0, 0), 1e-9, "vulnerável na emissão");
    }

    @Test
    @DisplayName("FE06 — Fole de Escória: cone anunciado durante toda a preparação; o calor some no tempo definido")
    void bellowsCone() {
        Player p = Player.atTile(12, 8);
        Arena a = new Arena(6, OPEN, p).floor(24);
        a.combatEnabled = false;
        SlagBellows b = a.add(new SlagBellows(px(9), py(8), D));
        a.alert(b);
        BellowsAI ai = (BellowsAI) a.ctl(b).getBehavior();
        for (int i = 0; i < 60 * 10 && ai.getCones() == 0; i++) {
            a.step();
        }
        assertTrue(ai.getCones() >= 1);
        double minWarning = Double.MAX_VALUE;
        int heat = 0;
        for (Hazard h : a.room.getHazards()) {
            if (h.getKind() == Hazard.Kind.BLAST) {
                minWarning = Math.min(minWarning, h.getTotalWarning());
                assertTrue(h.isSlag(), "cone desenhado como escória, não como cogumelo das Cavernas");
            }
            if (h.getKind() == Hazard.Kind.HEAT) {
                heat++;
            }
        }
        assertTrue(minWarning >= SlagBellows.CONE_WINDUP - 1e-9, "aviso cobre a preparação inteira");
        assertTrue(heat >= 1);
        for (int i = 0; i < 60 * 8; i++) {
            for (Hazard h : a.room.getHazards()) {
                h.update(1 / 60.0);
            }
            a.room.getHazards().removeIf(Hazard::isExpired);
        }
        assertTrue(a.room.getHazards().stream().noneMatch(h -> h.getKind() == Hazard.Kind.HEAT), "calor expirou");
        // Lados vulneráveis
        b.faceToward(b.getCenterX() + 50, b.getCenterY());
        double front = b.incomingDamageFactor(b.getCenterX() + 40, b.getCenterY());
        double side = b.incomingDamageFactor(b.getCenterX(), b.getCenterY() + 40);
        assertTrue(side > front);
    }

    @Test
    @DisplayName("FE07 — Prensador de Ferro: proteção temporária limitada, janela após esmagar e golpe que fura a guarda")
    void presser() {
        IronPresser pr = new IronPresser(100, 100, D);
        pr.setAggro(true);
        for (int i = 0; i < 3; i++) {
            pr.takeDamage(5);
        }
        assertTrue(pr.isBracing());
        double braced = pr.incomingDamageFactor(0, 0);
        for (int i = 0; i < 120; i++) {
            pr.update(1 / 60.0);
        }
        assertFalse(pr.isBracing());
        for (int i = 0; i < 3; i++) {
            pr.takeDamage(5);
        }
        assertFalse(pr.isBracing(), "recarga longa: não trava de novo logo em seguida");
        assertEquals(1, pr.getBraces());
        assertTrue(braced < pr.incomingDamageFactor(0, 0));
        assertEquals(IronPresser.GUARD_BREAK, pr.guardBreak(), 1e-9);
        assertTrue(pr.beginWindup(Enemy.StrikeKind.SLAM, 0.5));
        for (int i = 0; i < 40; i++) {
            pr.update(1 / 60.0);
        }
        assertTrue(pr.consumeStrike());
        assertTrue(pr.isPostureExposed(), "janela de vulnerabilidade depois do esmagamento");
    }

    @Test
    @DisplayName("FE08 — Ecos: só ações concluídas há pelo menos 0,8 s, com aviso, limite de frequência e dano próprio")
    void echoRules() {
        CombatEchoSystem echoes = new CombatEchoSystem();
        Player p = Player.atTile(10, 8);
        Room room = AITestSupport.room(OPEN);
        double t = 0;
        assertTrue(p.beginAttack());
        echoes.observe(p, t);
        assertEquals(1, echoes.recordedCount());
        assertFalse(echoes.canEcho(t + 0.5), "ação recente demais não vira eco");
        assertEquals(0, echoes.replay(room, t + 0.5, 7, 0.1));
        int made = echoes.replay(room, t + 1.0, 7, 0.1);
        assertEquals(1, made);
        Hazard h = room.getHazards().get(0);
        assertEquals(Hazard.Kind.ECHO, h.getKind());
        assertTrue(h.getTotalWarning() >= CombatEchoSystem.MIN_WARNING - 1e-9);
        assertEquals(7, h.getDamage(), "dano de quem reproduz, não do jogador");
        assertEquals(0, echoes.replay(room, t + 1.5, 7, 1), "limite de frequência");
        assertTrue(echoes.replay(room, t + 1.0 + CombatEchoSystem.MIN_INTERVAL, 7, 1) > 0);
        echoes.reset();
        assertEquals(0, echoes.recordedCount());
    }

    @Test
    @DisplayName("FE09 — Espelho de Mercúrio: observa, reproduz ecos das ações passadas e depois fica exposto")
    void mirrorCycle() {
        Player p = Player.atTile(12, 8);
        Arena a = new Arena(9, OPEN, p).floor(27);
        a.combatEnabled = false;
        MercuryMirror m = a.add(new MercuryMirror(px(16), py(8), D));
        a.alert(m);
        MirrorAI ai = (MirrorAI) a.ctl(m).getBehavior();
        boolean sawEcho = false;
        boolean sawRecovery = false;
        for (int i = 0; i < 60 * 30 && !(sawEcho && sawRecovery); i++) {
            if (i % 50 == 0) {
                p.beginAttack();
            }
            a.step();
            sawEcho |= a.room.getHazards().stream().anyMatch(h -> h.getKind() == Hazard.Kind.ECHO);
            sawRecovery |= m.getPhase() == MercuryMirror.Phase.RECOVERING && m.isPostureExposed();
        }
        assertTrue(ai.getReplays() >= 1);
        assertTrue(sawEcho);
        assertTrue(sawRecovery);
    }

    @Test
    @DisplayName("FE10 — Tecelão de Correntes conjura correntes (não zonas do vazio) e o Vigia prefere proteger aliados frágeis")
    void weaverAndWarden() {
        Player p = Player.atTile(15, 8);
        Arena a = new Arena(10, OPEN, p).floor(26);
        a.combatEnabled = false;
        ChainWeaver w = a.add(new ChainWeaver(px(8), py(8), D));
        a.alert(w);
        for (int i = 0; i < 60 * 15; i++) {
            a.step();
        }
        assertTrue(a.room.getHazards().stream().anyMatch(h -> h.getKind() == Hazard.Kind.SNARE));
        assertTrue(a.room.getHazards().stream().noneMatch(h -> h.getKind() == Hazard.Kind.VOID_ZONE));
        assertTrue(w.isFragileSupport());
        BronzeWarden v = new BronzeWarden(0, 0, D);
        assertTrue(v.isGuardian());
        v.faceToward(100, 0);
        assertTrue(v.incomingDamageFactor(60, 8) < v.incomingDamageFactor(-60, 8), "escudo só protege a frente");
    }

    @Test
    @DisplayName("FE11 — Varkos: padrões de prensas nunca cobrem todas (sempre há caminho) e o relé defensivo os trava")
    void varkosPresses() {
        Room arena = RoomLayouts.createFoundryBossRoom(25, true);
        int total = arena.getMarkers('p').size();
        assertTrue(total >= 6);
        for (int pattern = 0; pattern < 4; pattern++) {
            Room r = RoomLayouts.createFoundryBossRoom(25, true);
            int made = VarkosAI.pressPattern(r, pattern, 10);
            assertTrue(made > 0 && made < total, "padrão " + pattern + ": " + made + " de " + total);
        }
        Varkos v = new Varkos(100, 100);
        v.faceToward(200, 100);
        double front = v.incomingDamageFactor(160, 110);
        v.openArmorGap(2);
        assertTrue(v.isArmorOpen());
        assertTrue(v.incomingDamageFactor(160, 110) > front, "falha na armadura abre o dano");
        assertEquals("ARMADURA ABERTA", v.getStatusLabel());
    }

    @Test
    @DisplayName("FE12 — Varkos em combate: fase 2 dispara padrões; com o circuito estabilizado, eles são travados")
    void varkosFight() {
        Player p = Player.atTile(15, 16);
        Arena a = new Arena(12, RoomLayouts.FOUNDRY_PRESS_ARENA, p).floor(25);
        a.combatEnabled = false;
        FoundryRoster.INSTANCE.dress(a.room, 25, new Random(1));
        Varkos v = a.add(new Varkos(px(15), py(9)));
        a.alert(v);
        v.takeDamage((int) (v.getMaxHp() * 0.55));
        VarkosAI ai = (VarkosAI) a.ctl(v).getBehavior();
        for (int i = 0; i < 60 * 20 && ai.getPatterns() == 0; i++) {
            a.step();
            p.heal(10000);
        }
        assertEquals(2, v.getPhase());
        assertTrue(ai.getPatterns() >= 1, "padrões de prensas na Sobrecarga");
        a.room.getCircuit().setStabilizedTimer(60);
        int before = ai.getBlockedPatterns();
        for (int i = 0; i < 60 * 20 && ai.getBlockedPatterns() == before; i++) {
            a.step();
            p.heal(10000);
        }
        assertTrue(ai.getBlockedPatterns() > before, "o relé defensivo travou as prensas");
    }

    @Test
    @DisplayName("FE13 — Axioma: anéis fechados reduzem o dano; relé, placa, quebra de postura e ecos expõem o núcleo")
    void axiomaVulnerabilities() {
        Player p = Player.atTile(15, 16);
        Arena a = new Arena(13, RoomLayouts.FOUNDRY_CORE_ARENA, p).floor(30);
        a.combatEnabled = false;
        FoundryRoster.INSTANCE.dress(a.room, 30, new Random(2));
        Axioma x = a.add(new Axioma(px(13), py(9)));
        a.alert(x);
        boolean sawClosed = false;
        boolean sawOpen = false;
        for (int i = 0; i < 60 * 12; i++) {
            a.step();
            p.heal(10000);
            sawClosed |= x.areRingsClosed();
            sawOpen |= !x.areRingsClosed() && !x.isCoreExposed();
        }
        assertTrue(sawClosed && sawOpen, "anéis alternam");
        x.setRingsClosed(true);
        double closed = x.incomingDamageFactor(0, 0);
        x.setRingsClosed(false);
        assertTrue(closed < x.incomingDamageFactor(0, 0));
        // Relé usado (qualquer frequência aceita) expõe o núcleo
        ResonanceRelay relay = a.room.getCircuit().getRelays().get(0);
        relay.trigger(ResonanceRelay.COOLDOWN);
        int exposures = x.getExposures();
        a.step();
        assertTrue(x.isCoreExposed());
        assertTrue(x.getExposures() > exposures);
        assertTrue(x.incomingDamageFactor(0, 0) > 1.0);
        // Exposição final
        Axioma y = new Axioma(0, 0);
        y.takeDamage((int) (y.getMaxHp() * 0.95));
        assertTrue(y.isCoreExposed(), "abaixo de 12% o núcleo fica exposto de vez");
    }

    @Test
    @DisplayName("FE14 — Axioma fase 2: reproduz ecos (sistema compartilhado) e troca a frequência dos relés")
    void axiomaPhase2() {
        Player p = Player.atTile(15, 16);
        Arena a = new Arena(14, RoomLayouts.FOUNDRY_CORE_ARENA, p).floor(30);
        a.combatEnabled = false;
        FoundryRoster.INSTANCE.dress(a.room, 30, new Random(3));
        Axioma x = a.add(new Axioma(px(13), py(9)));
        a.alert(x);
        x.takeDamage((int) (x.getMaxHp() * 0.4));
        AxiomaAI ai = (AxiomaAI) a.ctl(x).getBehavior();
        ResonanceRelay.Frequency first = a.room.getCircuit().getRelays().get(0).getFrequency();
        for (int i = 0; i < 60 * 25 && (ai.getEchoes() == 0 || ai.getRetunes() == 0); i++) {
            if (i % 45 == 0) {
                p.beginAttack();
            }
            a.step();
            p.heal(10000);
        }
        assertEquals(2, x.getPhase());
        assertTrue(ai.getEchoes() >= 1, "reproduziu ecos");
        assertTrue(ai.getRetunes() >= 1);
        assertTrue(a.room.getCircuit().getRelays().get(0).getFrequency() != first || ai.getRetunes() % 3 == 0);
    }

    @Test
    @DisplayName("FE15 — Elites da Fundição: Temperado deixa calor ao cair; combinações incoerentes são recusadas")
    void foundryElites() {
        assertFalse(FoundryRoster.allowsElite(new CrackedBell(0, 0, D), dungeonzero.entities.EliteModifier.COMMANDER));
        assertFalse(FoundryRoster.allowsElite(new CrackedBell(0, 0, D), dungeonzero.entities.EliteModifier.RESONANT));
        assertTrue(FoundryRoster.allowsElite(new CrackedBell(0, 0, D), dungeonzero.entities.EliteModifier.GUARDIAN));
        assertFalse(FoundryRoster.allowsElite(new MercuryMirror(0, 0, D), dungeonzero.entities.EliteModifier.FRENZIED));
        assertTrue(FoundryRoster.allowsElite(new BronzeWarden(0, 0, D), dungeonzero.entities.EliteModifier.TEMPERED));
        Room room = AITestSupport.room(OPEN);
        IronPresser p = new IronPresser(200, 200, D);
        p.makeElite(dungeonzero.entities.EliteModifier.TEMPERED);
        new dungeonzero.combat.EliteSystem().onDeath(p, room);
        Hazard heat = room.getHazards().get(0);
        assertEquals(Hazard.Kind.HEAT, heat.getKind());
        assertTrue(heat.getTotalWarning() > 0, "calor anunciado");
    }
}
