package dungeonzero.ai;

import dungeonzero.ai.control.AIController;
import dungeonzero.ai.core.AIState;
import dungeonzero.ai.core.Strategy;
import dungeonzero.ai.navigation.NavigationPath;
import dungeonzero.ai.navigation.NavigationSystem;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomLayouts;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.DungeonKeeper;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import dungeonzero.entities.Slime;
import dungeonzero.systems.CollisionSystem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;

import static dungeonzero.ai.AITestSupport.Arena;
import static dungeonzero.ai.AITestSupport.px;
import static dungeonzero.ai.AITestSupport.py;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** AI20–AI24 e AI34: percepção, investigação, navegação, recuperação de bloqueios e colisões. */
class PerceptionNavigationTest {

    @Test
    @DisplayName("AI20 — Inimigos não detectam o jogador através de paredes (nem pelas costas antes de alertados)")
    void noDetectionThroughWalls() {
        Player player = new Player(px(13), py(5));
        Arena arena = new Arena(11, AITestSupport.WALLED, player);
        Skeleton skeleton = arena.add(new Skeleton(px(6), py(5), Difficulty.NORMAL));
        double x = skeleton.getX();
        arena.run(2);
        AIController c = arena.ctl(skeleton);
        assertFalse(c.isVisible());
        assertFalse(c.isAware());
        assertFalse(skeleton.isAggro());
        assertEquals(AIState.PATROL, c.getState());
        assertTrue(Math.abs(skeleton.getX() - x) < 3 * 32, "Só patrulha perto de casa");

        // Campo de visão: de costas e desatento, não vê o jogador logo atrás.
        Player behind = new Player(px(10), py(8));
        Arena open = new Arena(11, AITestSupport.OPEN, behind);
        Skeleton turned = open.add(new Skeleton(px(14), py(8), Difficulty.NORMAL)); // olhando para a direita
        open.step();
        assertFalse(open.ctl(turned).isVisible());
        turned.setFacingLeft(true);
        open.step();
        assertTrue(open.ctl(turned).isVisible());
    }

    @Test
    @DisplayName("AI21 — Inimigos investigam a última posição conhecida (e sons de combate próximos)")
    void investigateLastKnown() {
        Player player = new Player(px(12), py(4));
        Arena arena = new Arena(12, AITestSupport.WALLED, player);
        arena.combatEnabled = false;
        Skeleton skeleton = arena.add(new Skeleton(px(14), py(4), Difficulty.NORMAL));
        skeleton.setFacingLeft(true);
        arena.run(0.6);
        AIController c = arena.ctl(skeleton);
        assertTrue(c.isAware());
        // O jogador some atrás do muro.
        player.setPosition(px(4), py(4));
        double lkx = c.getMemory().getLastKnownX();
        assertTrue(Math.abs(lkx - (px(12) + 10)) < 40, "Última posição: onde o jogador foi visto, não onde está");
        boolean investigated = false;
        double closest = Double.MAX_VALUE;
        for (int f = 0; f < 60 * 4; f++) {
            arena.step();
            investigated |= c.getState() == AIState.INVESTIGATE;
            closest = Math.min(closest, Math.hypot(skeleton.getCenterX() - lkx,
                    skeleton.getCenterY() - c.getMemory().getLastKnownY()));
        }
        assertTrue(investigated, "Foi investigar");
        assertTrue(closest < 30, "Chegou à última posição conhecida: " + closest);
        arena.run(8);
        assertFalse(c.isAware(), "Sem encontrar o jogador, desiste e volta a patrulhar");
        assertFalse(c.getMemory().hasLastKnown());

        // Som: um golpe do jogador perto de um inimigo de costas faz ele investigar o local.
        Player noisy = new Player(px(10), py(8));
        Arena hear = new Arena(12, AITestSupport.OPEN, noisy);
        hear.combatEnabled = false;
        Slime slime = hear.add(new Slime(px(14), py(8), Difficulty.NORMAL)); // de costas para o jogador
        hear.step();
        assertFalse(hear.ctl(slime).isVisible());
        noisy.beginAttack();
        hear.step();
        assertEquals(AIState.INVESTIGATE, hear.ctl(slime).getState());
    }

    @Test
    @DisplayName("AI22 — Navegação contorna obstáculos (A* sem cortar quinas)")
    void navigationAroundObstacles() {
        Room room = AITestSupport.room(AITestSupport.WALLED);
        NavigationSystem nav = new NavigationSystem(4);
        nav.beginFrame();
        NavigationPath path = nav.findPath(room, px(6) + 10, py(5) + 7, px(13) + 10, py(5) + 7, null);
        assertNotNull(path);
        assertTrue(path.isComplete());
        boolean passedBelow = false;
        for (Point2D.Double p : path.getPoints()) {
            assertFalse(room.isSolid((int) Math.floor(p.x / 32), (int) Math.floor(p.y / 32)));
            passedBelow |= p.y >= 15 * 32;
        }
        assertTrue(passedBelow, "Contorna o muro pela passagem inferior");

        Player player = new Player(px(13), py(5));
        Arena arena = new Arena(13, AITestSupport.WALLED, player);
        arena.combatEnabled = false;
        Skeleton skeleton = arena.add(new Skeleton(px(6), py(5), Difficulty.NORMAL));
        arena.alert(skeleton);
        arena.run(10);
        assertTrue(skeleton.distanceTo(player) < 48, "Distância final: " + skeleton.distanceTo(player));
        assertTrue(skeleton.getX() > 10 * 32, "Atravessou para o lado do jogador");
    }

    @Test
    @DisplayName("AI23 — Navegação trata destinos inacessíveis (vai ao ponto alcançável mais próximo)")
    void unreachableDestination() {
        Room room = AITestSupport.room(AITestSupport.SEALED);
        NavigationSystem nav = new NavigationSystem(4);
        nav.beginFrame();
        NavigationPath path = nav.findPath(room, px(4), py(8), px(22) + 10, py(8) + 7, null);
        assertNotNull(path);
        assertFalse(path.isComplete());
        Point2D.Double end = path.getPoints().get(path.getPoints().size() - 1);
        assertTrue(Math.hypot(end.x - (px(22) + 10), end.y - (py(8) + 7)) < 5 * 32, "Termina junto à câmara");

        // Limite de buscas por quadro.
        NavigationSystem limited = new NavigationSystem(2);
        limited.beginFrame();
        assertNotNull(limited.findPath(room, px(4), py(8), px(10), py(8), null));
        assertNotNull(limited.findPath(room, px(4), py(8), px(10), py(9), null));
        assertFalse(limited.hasBudget());

        // Um inimigo cujo alvo está trancado não treme nem atravessa paredes.
        Player player = new Player(px(22), py(8));
        Arena arena = new Arena(14, AITestSupport.SEALED, player);
        arena.combatEnabled = false;
        Skeleton skeleton = arena.add(new Skeleton(px(4), py(8), Difficulty.NORMAL));
        arena.alert(skeleton);
        CollisionSystem collision = new CollisionSystem();
        for (int f = 0; f < 60 * 6; f++) {
            arena.step();
            assertFalse(collision.overlapsSolid(skeleton.getX(), skeleton.getY(), skeleton.getWidth(),
                    skeleton.getHeight(), arena.room));
        }
        assertTrue(skeleton.getX() > px(12), "Aproximou-se o máximo possível");
    }

    @Test
    @DisplayName("AI24 — Inimigos não ficam presos indefinidamente")
    void notStuckForever() {
        Player player = new Player(px(20), py(8));
        Arena arena = new Arena(15, AITestSupport.OPEN, player);
        arena.combatEnabled = false;
        Skeleton skeleton = arena.add(new Skeleton(px(6), py(8), Difficulty.NORMAL));
        arena.alert(skeleton);
        AIController c = arena.ctl(skeleton);
        double fx = skeleton.getX();
        double fy = skeleton.getY();
        boolean repositioned = false;
        for (int f = 0; f < 60 * 4; f++) {
            arena.step();
            skeleton.setPosition(fx, fy); // obstáculo externo impede qualquer avanço
            repositioned |= c.getStrategy() == Strategy.REPOSITION;
        }
        assertTrue(c.getStuckRecoveries() >= 3, "Recuperações: " + c.getStuckRecoveries());
        assertTrue(repositioned, "Depois de insistir, muda de abordagem");

        // Sala real com obstáculos: alcança o jogador partindo do canto oposto.
        Player target = new Player(px(26), py(16));
        Arena hallsArena = new Arena(15, RoomLayouts.COMBAT_HALLS, target);
        hallsArena.combatEnabled = false;
        Slime slime = hallsArena.add(new Slime(px(2), py(3), Difficulty.NORMAL));
        hallsArena.alert(slime);
        hallsArena.run(25);
        assertTrue(slime.distanceTo(target) < 48, "Distância final: " + slime.distanceTo(target));
    }

    @Test
    @DisplayName("AI34 — Inimigos respeitam colisões (inclusive a investida do Guardião)")
    void collisionsRespected() {
        CollisionSystem collision = new CollisionSystem();
        Player player = new Player(px(15), py(10));
        Arena arena = new Arena(16, RoomLayouts.COMBAT_CRYPT, player);
        Enemy[] enemies = {
                arena.add(new Skeleton(px(3), py(4), Difficulty.NORMAL)),
                arena.add(new Slime(px(26), py(4), Difficulty.NORMAL)),
                arena.add(new dungeonzero.entities.GoblinArcher(px(3), py(16), Difficulty.NORMAL))
        };
        for (Enemy e : enemies) {
            arena.alert(e);
        }
        for (int f = 0; f < 60 * 12; f++) {
            if (f % 50 == 0) {
                player.startDodge(f % 100 == 0 ? 1 : -1, 0, false);
            }
            arena.step();
            for (Enemy e : enemies) {
                if (e.isAlive()) {
                    assertFalse(collision.overlapsSolid(e.getX(), e.getY(), e.getWidth(), e.getHeight(), arena.room),
                            e.getName() + " dentro de parede");
                }
            }
        }

        Player p2 = new Player(px(3), py(10));
        Arena boss = new Arena(17, RoomLayouts.BOSS_ARENA, p2);
        boss.floor(5);
        DungeonKeeper keeper = boss.add(new DungeonKeeper(px(24), py(10)));
        boss.alert(keeper);
        for (int f = 0; f < 60 * 20; f++) {
            boss.step();
            assertFalse(collision.overlapsSolid(keeper.getX(), keeper.getY(), keeper.getWidth(), keeper.getHeight(),
                    boss.room));
            if (!p2.isAlive()) {
                break;
            }
        }
    }
}
