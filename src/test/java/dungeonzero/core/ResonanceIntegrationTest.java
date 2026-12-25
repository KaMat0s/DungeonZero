package dungeonzero.core;

import dungeonzero.combat.CombatStatistics;
import dungeonzero.combat.ResonanceCombination;
import dungeonzero.combat.ResonanceState;
import dungeonzero.combat.ResonanceType;
import dungeonzero.dungeon.Door;
import dungeonzero.dungeon.Floor;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomType;
import dungeonzero.dungeon.Tile;
import dungeonzero.entities.Direction;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import dungeonzero.systems.InputHandler;
import dungeonzero.combat.ResonanceConfig;
import dungeonzero.utils.GameConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.awt.event.KeyEvent;
import java.awt.geom.Point2D;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ressonância integrada ao jogo, acionada pelo teclado, como o jogador faria.
 */
class ResonanceIntegrationTest {

    private static final double DT = 1 / 60.0;

    private InputHandler input;
    private GameManager game;

    /** Boneco de treino: recebe golpes, nunca ataca (preparação infinita) e não foge. */
    static final class TrainingDummy extends Enemy {
        TrainingDummy(double x, double y) {
            super(x, y, 18, 14, 500, 1, 0.0001, 0, 999, 999, 0);
        }

        @Override
        public String getName() {
            return "Boneco";
        }

        @Override
        public String getSpriteKey() {
            return "skeleton_0";
        }

        @Override
        public int rollGold(Random random) {
            return 1;
        }
    }

    @BeforeEach
    void setUp() {
        input = new InputHandler();
        game = new GameManager(input);
    }

    private void run(int frames) {
        for (int i = 0; i < frames; i++) {
            game.update(DT);
        }
    }

    private void press(int key) {
        input.keyPressed(key);
        game.update(DT);
        input.keyReleased(key);
    }

    /** Limpar a sala dá experiência: escolhe as melhorias pendentes e desfaz o efeito delas (o teste mede outra
     * coisa). */
    private void resolveLevelUps() {
        for (int i = 0; i < 2000; i++) {
            boolean open = game.getState() == GameState.LEVEL_UP;
            if (!open && game.getPlayer().getProgress().getPendingLevelUps() == 0) {
                // Os testes daqui medem outros sistemas: a melhoria sorteada não pode mudar os números.
                game.getPlayer().getAttributes().resetProgress();
                game.getPlayer().onEquipmentChanged();
                return;
            }
            if (open && game.getLevelUp().getOpenSeconds() > 0.4) {
                input.keyPressed(KeyEvent.VK_ENTER);
                game.update(DT);
                input.keyReleased(KeyEvent.VK_ENTER);
            } else {
                game.update(DT);
            }
        }
        throw new AssertionError("Escolha de nível não terminou");
    }

    private ResonanceState state() {
        return game.getResonanceState();
    }

    /** Partida em uma sala de combate vazia (inimigos removidos), com as portas trancadas por um boneco. */
    private Room combatArena() {
        for (long seed = 1; seed < 400; seed++) {
            game.newGame(seed);
            for (Room room : game.getFloor().getRooms()) {
                if (room.getType() == RoomType.COMBAT) {
                    room.getEnemies().clear();
                    room.getSeals().clear(); // selos das Criptas (1.3) reagem às combinações: fora do teste base
                    game.placePlayer(room, 15 * 32 + 6, 10 * 32 + 9);
                    game.update(DT);
                    resolveLevelUps();
                    return room;
                }
            }
        }
        throw new AssertionError("Sem sala de combate");
    }

    private void faceRight() {
        input.keyPressed(KeyEvent.VK_D);
        game.update(DT);
        input.keyReleased(KeyEvent.VK_D);
        game.update(DT);
    }

    /** Três golpes reais (Espaço) em um boneco à frente, respeitando a recarga. */
    private void threeValidAttacks(Room room) {
        Player p = game.getPlayer();
        room.addEnemy(new TrainingDummy(p.getX() + p.getWidth() + 4, p.getY()));
        for (int i = 0; i < 3; i++) {
            press(KeyEvent.VK_SPACE);
            run((int) Math.ceil(GameConfig.PLAYER_ATTACK_COOLDOWN / DT) + 1);
        }
    }

    private void prepare(ResonanceType a, ResonanceType b) {
        generate(a);
        generate(b);
    }

    private void generate(ResonanceType type) {
        switch (type) {
            case RED -> {
                for (int i = 0; i < 3; i++) {
                    game.getResonance().onValidAttack();
                }
            }
            case BLUE -> game.getResonance().onPerfectDodge();
            case GRAY -> {
                game.getResonance().onBlock(Enemy.nextAttackId());
                game.getResonance().onBlock(Enemy.nextAttackId());
            }
        }
    }

    @Test
    @DisplayName("R01 (integrado) — Três golpes reais com Espaço geram Fúria")
    void keyboardFury() {
        Room room = combatArena();
        faceRight();
        threeValidAttacks(room);
        assertTrue(state().isActive(ResonanceType.RED));
        assertEquals(3, game.getStatistics().getValidAttacks());
        assertEquals(1, game.getStatistics().getGenerated(ResonanceType.RED));
    }

    @Test
    @DisplayName("R02 — Golpes no vazio não geram frequência")
    void whiffsGenerateNothing() {
        game.newGame(5);
        for (int i = 0; i < 6; i++) {
            press(KeyEvent.VK_SPACE);
            run(30);
        }
        assertTrue(state().getActiveTypes().isEmpty());
        assertEquals(0, game.getActionTracker().getAttackStreak());
        assertEquals(0, game.getStatistics().getValidAttacks());
    }

    @Test
    @DisplayName("R08 — Segurar Q sem receber ataques não gera Fortaleza")
    void holdingBlockGeneratesNothing() {
        combatArena();
        input.keyPressed(KeyEvent.VK_Q);
        run(60 * 6);
        input.keyReleased(KeyEvent.VK_Q);
        assertTrue(game.getPlayer().getHp() == 100);
        assertEquals(0, game.getActionTracker().getBlockProgress());
        assertFalse(state().isActive(ResonanceType.GRAY));
    }

    @Test
    @DisplayName("R12 + R17 + R28 + R32 — Fluxo real: Fúria + Fortaleza → Colapso Titânico pelo teclado")
    void fullFlowCollapse() {
        Room room = combatArena();
        faceRight();
        threeValidAttacks(room);
        assertTrue(state().isActive(ResonanceType.RED));

        // Dois bloqueios reais: Skeleton à frente golpeia enquanto Q está pressionado.
        Player p = game.getPlayer();
        Skeleton attacker = new Skeleton(p.getX() + p.getWidth() + 6, p.getY(), dungeonzero.entities.Difficulty.NORMAL);
        attacker.setFacingLeft(true); // de frente para o jogador: a IA só reage ao que vê
        room.addEnemy(attacker);
        input.keyPressed(KeyEvent.VK_Q);
        for (int i = 0; i < 60 * 4 && state().getPrepared() == null; i++) {
            game.update(DT);
        }
        input.keyReleased(KeyEvent.VK_Q);
        game.update(DT);
        CombatStatistics stats = game.getStatistics();
        assertEquals(2, stats.getBlockedAttacks());
        assertEquals(1, stats.getGenerated(ResonanceType.GRAY));
        assertEquals(ResonanceCombination.TITANIC_COLLAPSE, state().getPrepared());
        assertEquals(1, stats.getCombinations());
        assertTrue(p.getHp() >= 100 - 2 * 3, "Somente dano residual dos bloqueios");

        run((int) Math.ceil(GameConfig.PLAYER_ATTACK_COOLDOWN / DT));
        int validBefore = stats.getValidAttacks();
        press(KeyEvent.VK_SPACE);
        assertNull(state().getPrepared(), "R17: consumida após o uso");
        assertEquals(1, stats.getAbilityUses(ResonanceCombination.TITANIC_COLLAPSE));
        assertTrue(stats.getSpecialDamage() > 0);
        run(20);
        assertEquals(validBefore, stats.getValidAttacks(), "R28: golpe especial não conta como ataque válido");
        assertEquals(0, game.getActionTracker().getAttackStreak());
        assertTrue(state().getActiveTypes().isEmpty(), "R28: habilidade não gera nova frequência");
        assertEquals(ResonanceCombination.TITANIC_COLLAPSE, stats.getMostUsedCombination());
    }

    @Test
    @DisplayName("Véu Glacial pela esquiva real (Shift): cria a área, consome a habilidade e não gera Reflexo")
    void veilByKeyboard() {
        combatArena();
        prepare(ResonanceType.BLUE, ResonanceType.GRAY);
        assertEquals(ResonanceCombination.GLACIAL_VEIL, state().getPrepared());
        double ox = game.getPlayer().getCenterX();
        press(KeyEvent.VK_SHIFT);
        assertNull(state().getPrepared());
        assertEquals(1, game.getAreaEffects().getAreas().size());
        assertEquals(ox, game.getAreaEffects().getAreas().get(0).getX(), 1e-9);
        assertEquals(1, game.getStatistics().getAbilityUses(ResonanceCombination.GLACIAL_VEIL));
        run(30);
        assertFalse(state().isActive(ResonanceType.BLUE));
    }

    @Test
    @DisplayName("Ruptura Carmesim pelo teclado atinge o boneco e é consumida mesmo errando")
    void ruptureByKeyboard() {
        Room room = combatArena();
        faceRight();
        prepare(ResonanceType.RED, ResonanceType.BLUE);
        Player p = game.getPlayer();
        TrainingDummy dummy = new TrainingDummy(p.getX() + 80, p.getY());
        room.addEnemy(dummy);
        press(KeyEvent.VK_SPACE);
        // 1.4.2: o dano segue o multiplicador em vigor (ataque 10 x Ruptura; 150% até a 1.4.1, 300% desde a 1.4.2)
        int expected = (int) Math.round(10 * ResonanceConfig.DEFAULT.ruptureDamageMultiplier());
        assertEquals(500 - expected, dummy.getHp());
        assertEquals(expected, game.getStatistics().getSpecialDamage());
        // Errando: nova habilidade, ninguém na frente.
        run((int) Math.ceil(GameConfig.PLAYER_ATTACK_COOLDOWN / DT) + 1);
        prepare(ResonanceType.RED, ResonanceType.BLUE);
        input.keyPressed(KeyEvent.VK_A);
        game.update(DT);
        input.keyReleased(KeyEvent.VK_A);
        press(KeyEvent.VK_SPACE);
        assertNull(state().getPrepared(), "Consumida mesmo sem acertar");
    }

    @Test
    @DisplayName("R18 — Pausa (ESC) congela frequências, habilidade e progresso")
    void pauseFreezesTimers() {
        Room room = combatArena();
        faceRight();
        prepare(ResonanceType.RED, ResonanceType.BLUE);
        double before = state().getPreparedRemaining();
        press(KeyEvent.VK_ESCAPE);
        assertEquals(GameState.PAUSED, game.getState());
        run(60 * 15);
        assertEquals(before, state().getPreparedRemaining(), 1e-12);
        assertEquals(ResonanceCombination.CRIMSON_RUPTURE, state().getPrepared());
        press(KeyEvent.VK_ESCAPE);
        assertEquals(GameState.PLAYING, game.getState());
        run(60);
        assertEquals(before - 1.0 - DT, state().getPreparedRemaining(), 0.05);
        assertTrue(room.getEnemies().isEmpty());
    }

    @Test
    @DisplayName("R19 — Estado de inventário congela os temporizadores")
    void inventoryFreezesTimers() {
        combatArena();
        generate(ResonanceType.BLUE);
        double before = state().getRemaining(ResonanceType.BLUE);
        game.setState(GameState.INVENTORY);
        run(60 * 20);
        assertEquals(before, state().getRemaining(ResonanceType.BLUE), 1e-12);
        game.setState(GameState.PLAYING);
        run(60);
        assertTrue(state().getRemaining(ResonanceType.BLUE) < before);
    }

    @Test
    @DisplayName("Perder o foco da janela pausa a partida")
    void focusLossPauses() {
        game.newGame(3);
        game.pauseIfPlaying();
        assertEquals(GameState.PAUSED, game.getState());
    }

    @Test
    @DisplayName("R29 — Trocar de sala mantém (sem duplicar) frequência e habilidade")
    void roomChangeKeepsWithoutDuplicating() {
        game.newGame(9);
        Map.Entry<Direction, Door> exit = game.getCurrentRoom().getDoors().entrySet().iterator().next();
        prepare(ResonanceType.RED, ResonanceType.GRAY);
        generate(ResonanceType.BLUE); // bloqueada: há habilidade preparada
        Room before = game.getCurrentRoom();
        Point2D.Double entry = Door.entryPosition(exit.getKey());
        game.placePlayer(before, entry.x, entry.y);
        int key = switch (exit.getKey()) {
            case UP -> KeyEvent.VK_W;
            case DOWN -> KeyEvent.VK_S;
            case LEFT -> KeyEvent.VK_A;
            case RIGHT -> KeyEvent.VK_D;
        };
        input.keyPressed(key);
        for (int i = 0; i < 60 && game.getCurrentRoom() == before; i++) {
            game.update(DT);
        }
        input.keyReleased(key);
        assertSame(exit.getValue().getTarget(), game.getCurrentRoom());
        assertEquals(ResonanceCombination.TITANIC_COLLAPSE, state().getPrepared());
        assertTrue(state().getActiveTypes().isEmpty());
        assertEquals(1, game.getStatistics().getCombinations());
    }

    @Test
    @DisplayName("R30 — Avançar de andar reinicia frequências e habilidade")
    void descendResets() {
        game.newGame(7);
        Floor floor = game.getFloor();
        for (Room room : floor.getRooms()) {
            room.getEnemies().forEach(e -> e.takeDamage(10_000));
            room.updateClearedState();
        }
        prepare(ResonanceType.RED, ResonanceType.BLUE);
        generate(ResonanceType.GRAY);
        Point stairs = stairsOf(floor.getExitRoom());
        game.placePlayer(floor.getExitRoom(), stairs.x * 32 + 6, stairs.y * 32 + 9);
        press(KeyEvent.VK_E);
        assertEquals(2, game.getFloorNumber());
        assertNull(state().getPrepared());
        assertTrue(state().getActiveTypes().isEmpty());
        assertEquals(0, game.getActionTracker().getBlockProgress());
    }

    @Test
    @DisplayName("R31 — Nova partida reinicia Ressonância, estatísticas, áreas e partículas")
    void newGameResetsEverything() {
        Room room = combatArena();
        faceRight();
        prepare(ResonanceType.BLUE, ResonanceType.GRAY);
        press(KeyEvent.VK_SHIFT);
        assertFalse(game.getAreaEffects().getAreas().isEmpty());
        run(80);
        threeValidAttacks(room);
        game.getPlayer().takeDamage(10_000);
        game.update(DT);
        assertEquals(GameState.GAME_OVER, game.getState());
        assertTrue(game.getStatistics().getValidAttacks() > 0, "Estatísticas visíveis no Game Over");
        DefeatReveal.await(game);
        press(KeyEvent.VK_ENTER);
        assertEquals(GameState.PLAYING, game.getState());
        assertNull(state().getPrepared());
        assertTrue(state().getActiveTypes().isEmpty());
        assertEquals(0, game.getActionTracker().getAttackStreak());
        assertEquals(0, game.getStatistics().getValidAttacks());
        assertEquals(0, game.getStatistics().getAbilityUses(ResonanceCombination.GLACIAL_VEIL));
        assertTrue(game.getAreaEffects().getAreas().isEmpty());
        assertEquals(0, game.getParticles().size());
    }

    @Test
    @DisplayName("Morrer reinicia a Ressonância")
    void deathResetsResonance() {
        combatArena();
        prepare(ResonanceType.RED, ResonanceType.BLUE);
        game.getPlayer().takeDamage(10_000);
        game.update(DT);
        assertEquals(GameState.GAME_OVER, game.getState());
        assertNull(state().getPrepared());
    }

    @Test
    @DisplayName("Tutorial: dicas aparecem no 1º andar, uma vez por sessão, sem pausar o jogo")
    void tutorialTips() {
        game.newGame(4);
        run(1);
        assertEquals(dungeonzero.systems.TutorialSystem.Tip.CONTROLS, game.getTutorial().getCurrent());
        assertEquals(GameState.PLAYING, game.getState());
        game.newGame(4);
        run(1);
        assertNull(game.getTutorial().getCurrent(), "Não repete na mesma sessão");
    }

    private static Point stairsOf(Room room) {
        for (int r = 0; r < room.getRows(); r++) {
            for (int c = 0; c < room.getCols(); c++) {
                if (room.getTile(c, r) == Tile.STAIRS) {
                    return new Point(c, r);
                }
            }
        }
        throw new AssertionError("Sem escadaria");
    }
}
