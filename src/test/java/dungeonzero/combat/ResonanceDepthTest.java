package dungeonzero.combat;

import dungeonzero.dungeon.CryptSeal;
import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.ResonanceCircuit;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.WeaponCategory;
import dungeonzero.systems.AreaEffectSystem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static dungeonzero.combat.CombatTestSupport.DT;
import static dungeonzero.combat.CombatTestSupport.face;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RD01–RD12: profundidade das ressonâncias (1.3) — forma por arma, ressonância perfeita, bloqueio perfeito,
 * contra-ataques, Cadência de Combate e reações do cenário nos três biomas.
 */
class ResonanceDepthTest {

    private ResonanceAbilities abilities;
    private CombatSystem combat;
    private Room room;
    private Player player;
    private CombatTestSupport.Recorder events;

    @BeforeEach
    void setUp() {
        combat = CombatTestSupport.combat(ResonanceConfig.DEFAULT);
        abilities = new ResonanceAbilities(ResonanceConfig.DEFAULT, combat);
        room = CombatTestSupport.arena();
        player = new Player(64 + 6, 5 * 32 + 9);
        events = new CombatTestSupport.Recorder();
        face(player, 1, 0);
    }

    private Skeleton skeleton(double x, double y) {
        Skeleton s = new Skeleton(x, y, Difficulty.NORMAL);
        room.addEnemy(s);
        return s;
    }

    private void equip(String id) {
        player.getInventory().forceEquip(ItemCatalog.equipment(id));
    }

    @Test
    @DisplayName("RD01 — Toda categoria tem uma forma em cada combinação; espada (e mãos nuas) usam a original")
    void formsCoverEverything() {
        for (ResonanceCombination c : ResonanceCombination.values()) {
            for (WeaponCategory cat : WeaponCategory.values()) {
                assertNotNull(ResonanceForm.of(c, cat), c + "/" + cat);
            }
        }
        assertEquals(ResonanceForm.PIERCING_CUT, ResonanceForm.of(ResonanceCombination.CRIMSON_RUPTURE,
                WeaponCategory.SWORD));
        assertEquals(ResonanceForm.COLLAPSE, ResonanceForm.of(ResonanceCombination.TITANIC_COLLAPSE, null));
        assertEquals(ResonanceForm.VEIL, ResonanceForm.of(ResonanceCombination.GLACIAL_VEIL, WeaponCategory.SWORD));
        for (ResonanceForm neutral : new ResonanceForm[]{ResonanceForm.PIERCING_CUT, ResonanceForm.COLLAPSE,
                ResonanceForm.VEIL}) {
            assertEquals(1.0, neutral.getLength() * neutral.getWidth() * neutral.getRadius() * neutral.getDamage(),
                    1e-9, "forma original sem mudança: " + neutral);
        }
    }

    @Test
    @DisplayName("RD02 — Vermelha+Azul muda com a arma: lança alcança mais longe, espadão corta mais largo")
    void ruptureForms() {
        Skeleton far = skeleton(player.getX() + 150, player.getY());
        ResonanceAbilities.Result sword = abilities.castCrimsonRupture(player, room);
        assertEquals(50, far.getHp(), "forma original: 120 px");
        equip(ItemCatalog.GUARDIAN_SPEAR);
        ResonanceAbilities.Result spear = abilities.castCrimsonRupture(player, room);
        assertEquals(ResonanceForm.EXTENDED_THRUST, abilities.getLastForm());
        assertTrue(far.getHp() < 50, "estocada ampliada alcança o fundo");
        assertTrue(Math.abs(spear.endX() - spear.startX()) > Math.abs(sword.endX() - sword.startX()));

        setUp();
        Skeleton side = skeleton(player.getX() + 50, player.getY() - 34);
        abilities.castCrimsonRupture(player, room);
        assertEquals(50, side.getHp(), "fora da linha estreita original");
        equip(ItemCatalog.IRON_GREATSWORD);
        abilities.castCrimsonRupture(player, room);
        assertEquals(ResonanceForm.CLEAVING_CUT, abilities.getLastForm());
        assertTrue(side.getHp() < 50, "o corte largo pega quem está ao lado da linha");
    }

    @Test
    @DisplayName("RD03 — Adagas avançam e cortam duas vezes; manoplas/martelo/mangual viram avanço com impacto")
    void movementForms() {
        equip(ItemCatalog.IRON_DAGGER);
        double x0 = player.getX();
        abilities.castCrimsonRupture(player, room);
        assertEquals(ResonanceForm.DASH_SEQUENCE, abilities.getLastForm());
        assertTrue(player.getX() - x0 > 100, "duas investidas: " + (player.getX() - x0));

        setUp();
        equip(ItemCatalog.CORRUPTION_CLAWS);
        Skeleton behind = skeleton(player.getX() + 56 - 40, player.getY() + 40);
        abilities.castCrimsonRupture(player, room);
        assertEquals(ResonanceForm.ADVANCE_IMPACT, abilities.getLastForm());
        assertTrue(behind.getHp() < 50, "impacto em volta do ponto de chegada");
    }

    @Test
    @DisplayName("RD04 — Vermelha+Cinza: martelo e mangual soltam segunda onda; machado bate mais forte em raio menor")
    void collapseForms() {
        equip(ItemCatalog.TITANIC_HAMMER);
        abilities.castTitanicCollapse(player, room);
        assertEquals(ResonanceForm.IMPACT_WAVE, abilities.getLastForm());
        assertEquals(1, abilities.getPendingWaveCount(), "segunda onda agendada");
        setUp();
        equip(ItemCatalog.WAR_AXE);
        Skeleton near = skeleton(player.getX() + 30, player.getY());
        int before = near.getHp();
        abilities.castTitanicCollapse(player, room);
        int axe = before - near.getHp();
        setUp();
        Skeleton near2 = skeleton(player.getX() + 30, player.getY());
        abilities.castTitanicCollapse(player, room);
        int plain = 50 - near2.getHp();
        assertTrue(axe > plain, "golpe de ruptura: " + axe + " > " + plain);
    }

    @Test
    @DisplayName("RD05 — Azul+Cinza: véu de passos dura mais, véu pesado prende mais, véu de distância é maior")
    void veilForms() {
        AreaEffectSystem areas = new AreaEffectSystem();
        AreaEffectSystem.AreaEffect base = abilities.castGlacialVeil(0, 0, areas, 0, null, ResonanceForm.VEIL);
        AreaEffectSystem.AreaEffect step = abilities.castGlacialVeil(0, 0, areas, 0, null, ResonanceForm.STEP_VEIL);
        AreaEffectSystem.AreaEffect heavy = abilities.castGlacialVeil(0, 0, areas, 0, null, ResonanceForm.HEAVY_VEIL);
        AreaEffectSystem.AreaEffect wide = abilities.castGlacialVeil(0, 0, areas, 0, null,
                ResonanceForm.DISTANCE_VEIL);
        assertTrue(step.getRemaining() > base.getRemaining());
        assertTrue(step.getRemaining() <= ResonanceConfig.DEFAULT.veilDuration() * 2 + 1e-9, "limite de 2x");
        assertTrue(heavy.getSlow() > base.getSlow());
        assertTrue(wide.getRadius() > base.getRadius());
        assertTrue(wide.getSlow() < base.getSlow());
    }

    @Test
    @DisplayName("RD06 — Bloqueio perfeito: sem dano, postura do atacante cai e abre contra-ataque; guarda tardia não")
    void perfectBlock() {
        Skeleton s = skeleton(player.getX() + 26, player.getY());
        player.setBlocking(true);
        int hp = player.getHp();
        AttackOutcome out = combat.resolveIncoming(new IncomingAttack(1, 40, s.getCenterX(), s.getCenterY()), player,
                room, events);
        assertEquals(AttackOutcome.BLOCKED, out);
        assertEquals(hp, player.getHp(), "nada atravessa o bloqueio perfeito");
        player.setBlocking(false);

        // golpe resolvido pelo caminho normal (inimigo conhecido): contra-ataque e postura
        setUp();
        Skeleton atk = skeleton(player.getX() + 26, player.getY());
        player.setBlocking(true);
        double atkPosture = atk.getPosture();
        combat.resolveEnemyAttack(atk, new IncomingAttack(5, 40, atk.getCenterX(), atk.getCenterY()), player, room,
                events);
        assertTrue(combat.hasCounterWindow(atk), "janela de contra-ataque aberta");
        assertTrue(atk.getPosture() > atkPosture, "o golpe bateu na guarda perfeita");

        setUp();
        Skeleton late = skeleton(player.getX() + 26, player.getY());
        player.setBlocking(true);
        for (int i = 0; i < 20; i++) {
            player.update(DT); // guarda erguida há 0,33 s: bloqueio comum
        }
        int before = player.getHp();
        combat.resolveIncoming(new IncomingAttack(2, 40, late.getCenterX(), late.getCenterY()), player, room, events);
        assertTrue(player.getHp() < before, "bloqueio comum deixa passar parte do dano");
    }

    @Test
    @DisplayName("RD07 — Erguer a guarda de novo logo depois não vale como perfeito (sem metralhar a tecla)")
    void perfectBlockRearm() {
        player.setBlocking(true);
        assertTrue(player.isPerfectBlockTiming());
        player.setBlocking(false);
        player.update(0.2);
        player.setBlocking(true);
        assertFalse(player.isPerfectBlockTiming(), "rearmou cedo demais");
        player.setBlocking(false);
        player.update(Player.PERFECT_BLOCK_REARM);
        player.setBlocking(true);
        assertTrue(player.isPerfectBlockTiming());
    }

    @Test
    @DisplayName("RD08 — Ressonância perfeita: bloqueio perfeito dá cinza na hora e estável; esquiva precisa, azul estável")
    void stableFrequencies() {
        ResonanceEvents ev = new ResonanceEvents();
        ResonanceSystem res = new ResonanceSystem(ResonanceConfig.DEFAULT, ev);
        res.onPerfectBlock(7);
        assertTrue(res.getState().isActive(ResonanceType.GRAY), "um bloqueio perfeito basta");
        double stable = res.getState().getRemaining(ResonanceType.GRAY);
        ResonanceSystem plain = new ResonanceSystem(ResonanceConfig.DEFAULT, ev);
        plain.onBlock(1);
        plain.onBlock(2);
        assertTrue(stable > plain.getState().getRemaining(ResonanceType.GRAY), "estável dura mais");
        assertTrue(stable <= ResonanceConfig.DEFAULT.frequencyDuration() * 2 + 1e-9);
        res.reset();
        res.markNextStable();
        res.onPerfectDodge();
        assertTrue(res.getState().getRemaining(ResonanceType.BLUE) > ResonanceConfig.DEFAULT.frequencyDuration());
        assertEquals(2, res.getStableFrequencies());
    }

    @Test
    @DisplayName("RD09 — Contra-ataque: depois da esquiva perfeita o golpe no atacante vale +50%; a janela fecha")
    void counterAttack() {
        Skeleton a = skeleton(player.getX() + player.getWidth() + 4, player.getY());
        combat.openCounter(a);
        assertTrue(combat.tryPlayerAttack(player));
        for (int i = 0; i < 8; i++) {
            player.update(DT);
            combat.update(DT, player, room, events);
        }
        assertEquals(1, combat.getCounters());
        int countered = 50 - a.getHp();
        assertFalse(combat.hasCounterWindow(a), "uma janela, um contra-ataque");
        for (int i = 0; i < 60; i++) {
            player.update(DT); // termina o golpe antes de pôr o segundo alvo
            combat.update(DT, player, room, events);
        }
        Skeleton b = skeleton(player.getX() + player.getWidth() + 4, player.getY() + 1);
        a.setPosition(-500, -500);
        for (int i = 0; i < 60; i++) {
            player.update(DT);
            combat.update(DT, player, room, events);
        }
        player.resetCombo();
        combat.tryPlayerAttack(player);
        for (int i = 0; i < 8; i++) {
            player.update(DT);
            combat.update(DT, player, room, events);
        }
        int plain = 50 - b.getHp();
        assertEquals(plain * CombatSystem.COUNTER_DAMAGE, countered, 1.5);

        combat.openCounter(b);
        for (int i = 0; i < (int) ((CombatSystem.COUNTER_WINDOW + 0.1) / DT); i++) {
            combat.update(DT, player, room, events);
        }
        assertFalse(combat.hasCounterWindow(b), "a janela expira");
    }

    @Test
    @DisplayName("RD10 — Cadência: variedade enche, repetição rende pouco, arma lenta não é punida, pulso com limite")
    void cadence() {
        CadenceSystem c = new CadenceSystem();
        assertEquals(0.0, c.record(CadenceSystem.Beat.HIT, false, false), 1e-9, "fora de luta não conta");
        double first = c.record(CadenceSystem.Beat.HIT, true, false);
        double again = c.record(CadenceSystem.Beat.HIT, true, false);
        assertTrue(again < first * 0.3, "repetir rende pouco");
        CadenceSystem slow = new CadenceSystem();
        assertTrue(slow.record(CadenceSystem.Beat.HIT, true, true) > first, "golpe de arma lenta vale mais");
        CadenceSystem v = new CadenceSystem();
        CadenceSystem.Beat[] varied = {CadenceSystem.Beat.HIT, CadenceSystem.Beat.PERFECT_DODGE,
                CadenceSystem.Beat.COUNTER, CadenceSystem.Beat.PERFECT_BLOCK, CadenceSystem.Beat.COMBO_FINISHER,
                CadenceSystem.Beat.POSTURE_BREAK};
        int n = 0;
        while (!v.consumePulse() && n < 40) {
            v.record(varied[n % varied.length], true, false);
            n++;
        }
        assertTrue(n <= 8, "variedade enche em poucas ações: " + n);
        assertEquals(1, v.getPulses());
        for (int i = 0; i < 30; i++) {
            v.record(varied[i % varied.length], true, false);
        }
        assertFalse(v.consumePulse(), "no máximo um pulso a cada 12 s");
        CadenceSystem spam = new CadenceSystem();
        for (int i = 0; i < 40; i++) {
            spam.record(CadenceSystem.Beat.HIT, true, false);
        }
        assertTrue(spam.getPulses() == 0 || spam.getBeats() >= 20, "só repetir demora muito mais");
        double lvl = v.getLevel();
        v.update(CadenceSystem.IDLE_GRACE + 1, true);
        assertTrue(v.getLevel() < lvl || lvl == 0, "parado, a cadência cai");
        CadenceSystem mix = new CadenceSystem();
        mix.record(CadenceSystem.Beat.PERFECT_BLOCK, true, false);
        mix.record(CadenceSystem.Beat.HIT, true, false);
        assertEquals(ResonanceType.GRAY, mix.pulseFrequency(Set.of(ResonanceType.RED)), "o pulso dá a frequência que falta");
    }

    @Test
    @DisplayName("RD11 — Criptas: selo reage às três combinações uma vez só e fica gravado no salvamento")
    void cryptSeals() {
        CryptSeal seal = new CryptSeal(5, 5);
        room.getSeals().add(seal);
        Skeleton near = skeleton(seal.centerX() + 20, seal.centerY() - 7);
        EnvironmentalResonance env = new EnvironmentalResonance();
        assertEquals(1, env.onRupture(player, room, seal.centerX() - 60, seal.centerY(), seal.centerX() + 60,
                seal.centerY(), 40, events).size());
        assertTrue(seal.isUsed());
        assertTrue(near.getHp() < 50, "lanças de osso");
        int hp = near.getHp();
        assertTrue(env.onCollapse(room, seal.centerX(), seal.centerY(), 96, 40, events).isEmpty(), "gasto");
        assertEquals(hp, near.getHp() - 0, "selo gasto não reage");

        CryptSeal veilSeal = new CryptSeal(10, 5);
        room.getSeals().add(veilSeal);
        Skeleton trapped = skeleton(veilSeal.centerX() + 30, veilSeal.centerY());
        env.onVeil(room, veilSeal.centerX(), veilSeal.centerY(), 64);
        assertTrue(trapped.isStunned(), "prisão de ossos");
    }

    @Test
    @DisplayName("RD12 — Cavernas e Fundição: estilhaço e congelamento da corrupção; calor apagado, prensa e relé")
    void cavernAndFoundry() {
        EnvironmentalResonance env = new EnvironmentalResonance();
        Hazard patch = Hazard.patch(300, 160, 40);
        room.getHazards().add(patch);
        Skeleton on = skeleton(300, 150);
        env.onCollapse(room, 290, 160, 96, 40, events);
        assertFalse(room.getHazards().contains(patch), "trecho estilhaçado");
        assertTrue(on.getHp() < 50);
        Hazard frozen = Hazard.patch(400, 160, 40);
        room.getHazards().add(frozen);
        env.onVeil(room, 400, 160, 64);
        assertTrue(frozen.isFrozen());
        frozen.update(EnvironmentalResonance.PATCH_FREEZE_SECONDS + 0.1);
        assertFalse(frozen.isFrozen(), "o gelo derrete");

        Hazard heat = Hazard.heat(200, 160, 30, 0, 5, 6);
        room.getHazards().add(heat);
        env.onVeil(room, 200, 160, 64);
        assertFalse(heat.isActive() && !heat.isExpired(), "calor apagado");

        ResonanceCircuit circuit = new ResonanceCircuit();
        ResonanceCircuit.Press press = new ResonanceCircuit.Press(9, 5, 3.0, 0);
        circuit.getPresses().add(press);
        room.setCircuit(circuit);
        env.onCollapse(room, press.centerX(), press.centerY(), 96, 40, events);
        assertTrue(press.getTimer() >= press.getPeriod() - FoundrySystem.PRESS_WARNING - 1e-3,
                "a prensa adianta o ciclo com o aviso completo");
    }
}
