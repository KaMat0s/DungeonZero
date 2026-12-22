package dungeonzero.ai;

import dungeonzero.ai.behavior.BehaviorEvent;
import dungeonzero.ai.behavior.PlayStyle;
import dungeonzero.ai.behavior.PlayerBehaviorProfile;
import dungeonzero.ai.control.AIController;
import dungeonzero.ai.control.AIWorld;
import dungeonzero.ai.core.AIConfig;
import dungeonzero.ai.core.CombatRole;
import dungeonzero.ai.core.Personality;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.decision.AIContext;
import dungeonzero.ai.decision.AdaptiveWeightSystem;
import dungeonzero.ai.decision.UtilityEvaluator;
import dungeonzero.ai.enemies.GoblinArcherAI;
import dungeonzero.ai.enemies.SkeletonAI;
import dungeonzero.ai.enemies.SlimeAI;
import dungeonzero.ai.navigation.NavigationPath;
import dungeonzero.ai.navigation.NavigationSystem;
import dungeonzero.combat.ResonanceCombination;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.GoblinArcher;
import dungeonzero.entities.Player;
import dungeonzero.entities.Projectile;
import dungeonzero.entities.Skeleton;
import dungeonzero.entities.Slime;
import dungeonzero.systems.AreaEffectSystem;
import dungeonzero.systems.LineOfSight;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

import static dungeonzero.ai.AITestSupport.Arena;
import static dungeonzero.ai.AITestSupport.DT;
import static dungeonzero.ai.AITestSupport.Ids;
import static dungeonzero.ai.AITestSupport.Style;
import static dungeonzero.ai.AITestSupport.px;
import static dungeonzero.ai.AITestSupport.py;
import static dungeonzero.ai.AITestSupport.simulate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** AI15–AI19, AI35–AI39: adaptação dos inimigos comuns, reações à Ressonância e possibilidade de enganar. */
class EnemyAdaptationTest {

    private static AIWorld world(Arena arena, int floor) {
        return new AIWorld(arena.room, arena.player, arena.ai.getTime(), floor, AIConfig.DEFAULT, arena.areas,
                arena.collision, arena.ai.getPerception(), arena.ai.getNavigation(), arena.ai.getReservations(),
                arena.ai.getCoordinator(), new UtilityEvaluator(AIConfig.DEFAULT), arena.ai.getStatistics(),
                null, arena.ai.getEchoes());
    }

    /** Faz o inimigo "presenciar" um estilo de jogo (eventos observáveis) antes do combate. */
    private static void prime(Arena arena, AIController c, Style style, double seconds) {
        simulate(c.getWitness(), style, arena.ai.getTime() - seconds, seconds, new Ids());
    }

    @Test
    @DisplayName("AI15 — Slime adapta seus intervalos de ataque (ritmo variável contra quem esquiva no aviso)")
    void slimeVariesWindup() {
        Player player = new Player(px(10), py(8));
        Arena adaptive = new Arena(20, AITestSupport.OPEN, player).floor(5);
        adaptive.combatEnabled = false;
        Slime slime = adaptive.add(new Slime(px(12), py(8), Difficulty.NORMAL));
        adaptive.alert(slime);
        AIController c = adaptive.ctl(slime);
        prime(adaptive, c, Style.EVASIVE, 30);
        for (int i = 0; i < 4; i++) {
            c.getMemory().recordAttackDodged();
        }
        adaptive.run(1.0);
        assertTrue(c.getAppliedAdaptation() > 0.3, "Adaptação aplicada: " + c.getAppliedAdaptation());
        double min = 10;
        double max = 0;
        for (int i = 0; i < 300; i++) {
            double w = c.getBehavior().windupSeconds(Strategy.ATTACK, c);
            assertTrue(w >= Enemy.MIN_WINDUP_SECONDS && w >= 0.32 - 1e-9 && w <= 0.75 + 1e-9, "preparação " + w);
            min = Math.min(min, w);
            max = Math.max(max, w);
        }
        assertTrue(max - min > 0.2, "Variação de ritmo: " + min + "–" + max);

        Player p2 = new Player(px(10), py(8));
        Arena basic = new Arena(20, AITestSupport.OPEN, p2);
        basic.combatEnabled = false;
        Slime naive = basic.add(new Slime(px(12), py(8), Difficulty.NORMAL));
        basic.alert(naive);
        basic.run(1.0);
        AIController n = basic.ctl(naive);
        for (int i = 0; i < 50; i++) {
            assertEquals(naive.getDefaultWindup(), n.getBehavior().windupSeconds(Strategy.ATTACK, n), 1e-9,
                    "Sem observações, ritmo padrão");
        }
    }

    /** Conta quantas vezes o Skeleton entra em guarda durante o cenário. */
    private static int guardsUnderPressure(boolean pressure, long seed) {
        Player player = new Player(px(10), py(8));
        Arena arena = new Arena(seed, AITestSupport.OPEN, player).floor(4);
        arena.combatEnabled = false;
        Skeleton skeleton = arena.add(new Skeleton(px(11), py(8), Difficulty.NORMAL));
        skeleton.setFacingLeft(true);
        AITestSupport.face(player, 1, 0);
        int guards = 0;
        boolean was = false;
        for (int f = 0; f < 60 * 12; f++) {
            if (pressure && f % 28 == 0 && player.beginAttack()) {
                arena.step();
                // Golpe frontal que acertou (relatado como o CombatSystem relataria).
                arena.ai.onPlayerAttackLanded(skeleton);
                arena.ai.onEnemyDamaged(skeleton, 4);
            } else {
                arena.step();
            }
            if (skeleton.isGuarding() && !was) {
                guards++;
            }
            was = skeleton.isGuarding();
        }
        return guards;
    }

    @Test
    @DisplayName("AI16 — Skeleton reage a ataques frontais repetitivos (guarda limitada com recarga)")
    void skeletonGuardsAgainstFrontalPressure() {
        int pressured = 0;
        int idle = 0;
        for (long seed = 1; seed <= 3; seed++) {
            pressured += guardsUnderPressure(true, seed);
            idle += guardsUnderPressure(false, seed);
        }
        assertTrue(pressured >= 3, "Guardas sob pressão: " + pressured);
        assertEquals(0, idle, "Sem pressão frontal não há motivo para guarda");
        assertTrue(pressured <= 3 * 5, "Recarga de 3 s limita a guarda (máx. ~4 por 12 s)");
    }

    private static int flankFrames(boolean blocking, long seed) {
        Player player = new Player(px(10), py(8));
        Arena arena = new Arena(seed, AITestSupport.OPEN, player).floor(4);
        Skeleton skeleton = arena.add(new Skeleton(px(12), py(8), Difficulty.NORMAL));
        skeleton.setFacingLeft(true);
        AITestSupport.face(player, 1, 0);
        player.setBlocking(blocking);
        int frames = 0;
        for (int f = 0; f < 60 * 12 && player.isAlive(); f++) {
            arena.step();
            AIController c = arena.ctl(skeleton);
            if (c != null && c.getStrategy() == Strategy.FLANK) {
                frames++;
            }
        }
        return frames;
    }

    @Test
    @DisplayName("AI17 — Skeleton consegue selecionar flanqueamento (contra quem bloqueia de frente)")
    void skeletonFlanksBlocker() {
        int vsBlocker = 0;
        int vsOpen = 0;
        for (long seed = 1; seed <= 3; seed++) {
            vsBlocker += flankFrames(true, seed);
            vsOpen += flankFrames(false, seed);
        }
        assertTrue(vsBlocker > 60, "Quadros flanqueando contra bloqueio: " + vsBlocker);
        assertTrue(vsBlocker > vsOpen * 2, vsBlocker + " vs " + vsOpen);
    }

    @Test
    @DisplayName("AI18 — Goblin Archer utiliza previsão limitada de movimento (flecha reta, sem perseguição)")
    void archerLimitedLead() {
        Player player = new Player(px(8), py(8));
        Arena arena = new Arena(21, AITestSupport.OPEN, player).floor(5);
        arena.combatEnabled = false;
        GoblinArcher archer = arena.add(new GoblinArcher(px(13), py(8), Difficulty.NORMAL));
        arena.alert(archer);
        AIController c = arena.ctl(archer);
        prime(arena, c, Style.EVASIVE, 30);
        arena.run(0.6);
        GoblinArcherAI behavior = (GoblinArcherAI) c.getBehavior();
        AIWorld w = world(arena, 5);

        // Parado: o desvio vem só da direção de esquiva observada (o estilo simulado esquiva mais à esquerda).
        Point2D.Double still = behavior.aimPoint(c, w, true);
        assertEquals(dungeonzero.entities.Direction.LEFT, c.getWitness().dodgeTendency().direction());
        assertTrue(still.x < player.getCenterX() && player.getCenterX() - still.x <= 22 + 1e-9,
                "Mira deslocada para o lado preferido: " + (still.x - player.getCenterX()));
        assertEquals(player.getCenterY(), still.y, 1e-9);
        Point2D.Double plain = behavior.aimPoint(c, w, false);
        assertEquals(player.getCenterX(), plain.x, 1e-9);

        player.setMoveInput(0, 1);
        Point2D.Double lead = behavior.aimPoint(c, w, true);
        double offset = lead.y - player.getCenterY();
        assertTrue(offset > 10, "Antecipa o movimento: " + offset);
        assertTrue(Math.hypot(lead.x - player.getCenterX(), offset) <= AIConfig.DEFAULT.maxLeadPixels() + 1e-9);

        // Com menos adaptação (1º andar, nada observado) a antecipação é menor.
        Player p2 = new Player(px(8), py(8));
        Arena early = new Arena(21, AITestSupport.OPEN, p2);
        early.combatEnabled = false;
        GoblinArcher a2 = early.add(new GoblinArcher(px(13), py(8), Difficulty.NORMAL));
        early.alert(a2);
        early.run(0.6);
        p2.setMoveInput(0, 1);
        AIController c2 = early.ctl(a2);
        double earlyOffset = ((GoblinArcherAI) c2.getBehavior()).aimPoint(c2, world(early, 1), true).y
                - p2.getCenterY();
        assertTrue(earlyOffset < offset, earlyOffset + " < " + offset);

        // A flecha segue em linha reta: a velocidade definida no disparo nunca muda.
        Projectile arrow = new Projectile(0, 0, 100, 0, 240, 5, 1, a2);
        double vx = arrow.getVelocityX();
        double vy = arrow.getVelocityY();
        for (int i = 0; i < 30; i++) {
            arrow.update(DT);
        }
        assertEquals(vx, arrow.getVelocityX(), 1e-12);
        assertEquals(vy, arrow.getVelocityY(), 1e-12);
    }

    @Test
    @DisplayName("AI19 — Goblin Archer busca uma linha de visão alternativa")
    void archerFindsLineOfSight() {
        Player player = new Player(px(14), py(6));
        Arena arena = new Arena(22, AITestSupport.WALLED, player);
        arena.combatEnabled = false;
        GoblinArcher archer = arena.add(new GoblinArcher(px(6), py(6), Difficulty.NORMAL));
        arena.alert(archer);
        AIController c = arena.ctl(archer);
        assertFalse(LineOfSight.isClear(arena.room, archer.getCenterX(), archer.getCenterY(),
                player.getCenterX(), player.getCenterY()));
        Point2D.Double spot = c.getBehavior().repositionTarget(c, world(arena, 1));
        assertNotNull(spot);
        assertTrue(LineOfSight.isClear(arena.room, spot.x, spot.y, player.getCenterX(), player.getCenterY()));
        double d = Math.hypot(spot.x - player.getCenterX(), spot.y - player.getCenterY());
        assertTrue(d >= GoblinArcher.MIN_DISTANCE && d <= GoblinArcher.MAX_DISTANCE, "distância " + d);

        boolean gotSight = false;
        int shots = 0;
        for (int f = 0; f < 60 * 12; f++) {
            int before = arena.room.getProjectiles().size();
            arena.step();
            gotSight |= c.isVisible();
            if (arena.room.getProjectiles().size() > before) {
                shots++;
            }
        }
        assertTrue(gotSight, "Encontrou um ângulo com visão do jogador");
        assertTrue(shots >= 1, "E disparou de lá");
    }

    @Test
    @DisplayName("AI35 — Inimigos reagem ao Véu Glacial (saem da área e a evitam quando há alternativa)")
    void reactToVeil() {
        Player player = new Player(px(20), py(8));
        Arena arena = new Arena(23, AITestSupport.OPEN, player);
        arena.combatEnabled = false;
        Skeleton skeleton = arena.add(new Skeleton(px(10), py(8), Difficulty.NORMAL));
        arena.alert(skeleton);
        arena.areas.add(AreaEffectSystem.Kind.GLACIAL_VEIL, skeleton.getCenterX(), skeleton.getCenterY(), 60, 8, 0.4);
        boolean avoided = false;
        double outsideAt = -1;
        for (int f = 0; f < 60 * 3; f++) {
            arena.step();
            AIController c = arena.ctl(skeleton);
            avoided |= c.getStrategy() == Strategy.AVOID_AREA;
            AreaEffectSystem.AreaEffect veil = arena.areas.getAreas().get(0);
            if (outsideAt < 0 && Math.hypot(skeleton.getCenterX() - veil.getX(), skeleton.getCenterY() - veil.getY())
                    > veil.getRadius()) {
                outsideAt = f * DT;
            }
        }
        assertTrue(avoided, "Escolheu sair da área (ação emergencial)");
        assertTrue(outsideAt >= 0 && outsideAt < 2.0, "Saiu da área em " + outsideAt + " s");

        // Caminho: contorna a área quando existe alternativa.
        Room room = AITestSupport.room(AITestSupport.OPEN);
        AreaEffectSystem areas = new AreaEffectSystem();
        areas.add(AreaEffectSystem.Kind.GLACIAL_VEIL, px(14) + 10, py(8) + 7, 70, 8, 0.4);
        NavigationSystem nav = new NavigationSystem(4);
        nav.beginFrame();
        NavigationPath path = nav.findPath(room, px(8) + 10, py(8) + 7, px(20) + 10, py(8) + 7, areas);
        for (Point2D.Double p : path.getPoints()) {
            assertTrue(Math.hypot(p.x - (px(14) + 10), p.y - (py(8) + 7)) > 70 - 16, "Ponto dentro da área: " + p);
        }
    }

    /** Pontuações de reposicionamento com e sem a habilidade presenciada (mesma situação). */
    private static double repositionGain(boolean aligned, boolean clustered, boolean sawRupture, boolean sawCollapse) {
        UtilityEvaluator evaluator = new UtilityEvaluator(AITestSupport.NO_NOISE);
        AdaptiveWeightSystem w = new AdaptiveWeightSystem(AIConfig.DEFAULT);
        AIContext ctx = new AIContext(60, 1.0, true, true, true, false, true, CombatRole.PRIMARY_ATTACKER, 2,
                PlayerBehaviorProfile.UNKNOWN, null, null, false, false, false, 0, 0, 0, 0, false, aligned, clustered,
                sawRupture, sawCollapse, 0.55, true, false, false, 1);
        Map<Strategy, Double> scores = evaluator.evaluate(new SkeletonAI(), ctx, Personality.NEUTRAL, w,
                PlayStyle.UNKNOWN, null, new Random(0)).scores();
        return scores.get(Strategy.REPOSITION);
    }

    private static int repositionsAfterWitness(ResonanceCombination witnessed, boolean lined, long seed) {
        Player player = new Player(px(8), py(8));
        Arena arena = new Arena(seed, AITestSupport.OPEN, player).floor(5);
        arena.combatEnabled = false;
        Skeleton a = arena.add(new Skeleton(px(11), py(8), Difficulty.NORMAL));
        Skeleton b = arena.add(lined ? new Skeleton(px(13), py(8), Difficulty.NORMAL)
                : new Skeleton(px(11), py(9), Difficulty.NORMAL));
        arena.alert(a);
        arena.alert(b);
        if (witnessed != null) {
            arena.ctl(a).witness(BehaviorEvent.special(9001, arena.ai.getTime(), witnessed));
            arena.ctl(b).witness(BehaviorEvent.special(9002, arena.ai.getTime(), witnessed));
        }
        int count = 0;
        for (int f = 0; f < 60 * 6; f++) {
            arena.step();
            for (Skeleton s : new Skeleton[]{a, b}) {
                if (arena.ctl(s).getStrategy() == Strategy.REPOSITION) {
                    count++;
                }
            }
        }
        return count;
    }

    @Test
    @DisplayName("AI36 — Inimigos evitam alinhamentos após observar Ruptura Carmesim")
    void avoidAlignmentAfterRupture() {
        assertTrue(repositionGain(true, false, true, false) > repositionGain(true, false, false, false) + 0.3);
        assertEquals(repositionGain(false, false, true, false), repositionGain(false, false, false, false), 1e-9,
                "Sem alinhamento, a habilidade vista não muda nada");
        int seen = 0;
        int unseen = 0;
        for (long seed = 1; seed <= 3; seed++) {
            seen += repositionsAfterWitness(ResonanceCombination.CRIMSON_RUPTURE, true, seed);
            unseen += repositionsAfterWitness(null, true, seed);
        }
        assertTrue(seen > unseen, "Reposicionamentos: viu a Ruptura " + seen + " vs não viu " + unseen);
    }

    @Test
    @DisplayName("AI37 — Inimigos evitam agrupamentos após observar Colapso Titânico")
    void avoidClusteringAfterCollapse() {
        assertTrue(repositionGain(false, true, false, true) > repositionGain(false, true, false, false) + 0.3);
        int seen = 0;
        int unseen = 0;
        for (long seed = 1; seed <= 3; seed++) {
            seen += repositionsAfterWitness(ResonanceCombination.TITANIC_COLLAPSE, false, seed);
            unseen += repositionsAfterWitness(null, false, seed);
        }
        assertTrue(seen > unseen, "Reposicionamentos: viu o Colapso " + seen + " vs não viu " + unseen);
    }

    @Test
    @DisplayName("AI38 — Adaptação não altera secretamente atributos (dano, vida, velocidade, defesa, avisos)")
    void noSecretAttributeChanges() {
        Player player = new Player(px(10), py(8));
        Arena arena = new Arena(24, AITestSupport.OPEN, player).floor(5);
        Skeleton skeleton = arena.add(new Skeleton(px(13), py(8), Difficulty.NORMAL));
        Slime slime = arena.add(new Slime(px(13), py(10), Difficulty.NORMAL));
        GoblinArcher archer = arena.add(new GoblinArcher(px(20), py(8), Difficulty.NORMAL));
        Enemy[] all = {skeleton, slime, archer};
        Map<Enemy, double[]> before = new java.util.IdentityHashMap<>();
        for (Enemy e : all) {
            arena.alert(e);
            before.put(e, attributes(e));
            prime(arena, arena.ctl(e), Style.EVASIVE, 30);
        }
        Map<Enemy, Double> windupStart = new java.util.IdentityHashMap<>();
        double minWindup = 10;
        for (int f = 0; f < 60 * 20 && player.isAlive(); f++) {
            if (f % 40 == 0) {
                player.startDodge(f % 80 == 0 ? 1 : -1, 0, false);
            }
            arena.step();
            for (Enemy e : all) {
                if (e.isWindingUp() && !windupStart.containsKey(e)) {
                    windupStart.put(e, f * DT);
                } else if (!e.isWindingUp() && windupStart.containsKey(e)) {
                    if (e.getWindupKind() != Enemy.StrikeKind.FEINT) {
                        minWindup = Math.min(minWindup, f * DT - windupStart.get(e));
                    }
                    windupStart.remove(e);
                }
            }
        }
        for (Enemy e : all) {
            double[] a = before.get(e);
            double[] b = attributes(e);
            for (int i = 0; i < a.length; i++) {
                assertEquals(a[i], b[i], 1e-12, e.getName() + " atributo " + i);
            }
        }
        assertTrue(arena.ai.getStatistics().getAdaptations() > 0, "Houve adaptação no cenário");
        assertTrue(minWindup >= Enemy.MIN_WINDUP_SECONDS - DT, "Menor aviso observado: " + minWindup);
    }

    private static double[] attributes(Enemy e) {
        return new double[]{e.getAttack(), e.getMaxHp(), e.getSpeed(), e.getDefense(), e.getDefaultWindup(),
                e.getAttackInterval(), e.getDetectionRange(), e.getStrikeReach(), e.getMaxSlow()};
    }

    @Test
    @DisplayName("AI39 — Jogador consegue enganar inimigos mudando de estratégia")
    void playerCanDeceive() {
        Player player = new Player(px(10), py(8));
        Arena arena = new Arena(25, AITestSupport.OPEN, player).floor(5);
        arena.combatEnabled = false;
        Skeleton skeleton = arena.add(new Skeleton(px(11), py(8), Difficulty.NORMAL));
        arena.alert(skeleton);
        AIController c = arena.ctl(skeleton);
        Ids ids = new Ids();
        double t = simulate(c.getWitness(), Style.EVASIVE, -40, 40, ids);
        for (int i = 0; i < 6; i++) {
            c.getWeights().reward(Strategy.FEINT, PlayStyle.EVASIVE, true, 1); // fintas funcionaram
        }
        Map<Strategy, Integer> evasive = distribution(c);
        assertTrue(evasive.getOrDefault(Strategy.FEINT, 0) > 250, "Contra o esquivador, finta: " + evasive);

        // O jogador muda: passa a bloquear em vez de esquivar.
        simulate(c.getWitness(), Style.DEFENSIVE, t, 60, ids);
        assertEquals(PlayStyle.DEFENSIVE, c.getWitness().profile().dominant());
        Map<Strategy, Integer> defensive = distribution(c);
        assertTrue(defensive.getOrDefault(Strategy.FEINT, 0) < evasive.get(Strategy.FEINT) / 2,
                "A finta aprendida perde espaço: " + defensive);
        int heavyOrFlank = defensive.getOrDefault(Strategy.HEAVY_ATTACK, 0) + defensive.getOrDefault(Strategy.FLANK, 0);
        assertTrue(heavyOrFlank > evasive.getOrDefault(Strategy.HEAVY_ATTACK, 0)
                + evasive.getOrDefault(Strategy.FLANK, 0), "Novas respostas ao bloqueio: " + defensive);

        // E o aprendizado antigo se desfaz com o tempo (o jogador pode voltar a usar o truque).
        for (int i = 0; i < 60 * 120; i++) {
            c.getWeights().decay(DT);
        }
        assertEquals(1.0, c.getWeights().get(Strategy.FEINT, PlayStyle.EVASIVE), 0.05);
    }

    /** Distribuição das escolhas da Utility AI na situação de combate corpo a corpo, com o perfil presenciado. */
    private static Map<Strategy, Integer> distribution(AIController c) {
        PlayerBehaviorProfile profile = c.getBehavior().combineProfile(c.getPrior(), c.getWitness().profile());
        AIContext ctx = new AIContext(30, 1.0, true, true, true, true, true, CombatRole.PRIMARY_ATTACKER, 0,
                profile, null, null, profile.defense() > 0.5, false, false, 0, 0, 0, 0, false, false, false, false,
                false, 0.7, true, false, false, 1);
        UtilityEvaluator evaluator = new UtilityEvaluator(AIConfig.DEFAULT);
        Random random = new Random(5);
        Map<Strategy, Integer> counts = new EnumMap<>(Strategy.class);
        for (int i = 0; i < 500; i++) {
            Strategy s = evaluator.evaluate(c.getBehavior(), ctx, c.getPersonality(), c.getWeights(),
                    profile.dominant(), null, random).strategy();
            counts.merge(s, 1, Integer::sum);
        }
        return counts;
    }
}
