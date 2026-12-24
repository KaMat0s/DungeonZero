package dungeonzero.core;

import dungeonzero.dungeon.Room;
import dungeonzero.entities.Enemy;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.MessageSystem;
import dungeonzero.systems.TutorialSystem;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** UI01–UI05 (1.4.2) — Interface de combate: nada grande no meio da arena; dicas que não ocupam espaço depois. */
class CombatUi142Test {

    private static final double DT = 1 / 60.0;

    private static GameManager bossFight(int floor, long seed) {
        GameManager g = new GameManager(new InputHandler());
        g.newGame(seed);
        while (g.getFloorNumber() < floor) {
            g.advanceFloor();
        }
        g.forceState(GameState.PLAYING);
        Room arena = g.getFloor().getBossRoom();
        g.placePlayer(arena, arena.getSpawnTile().x * 32 + 4, arena.getSpawnTile().y * 32 + 4);
        return g;
    }

    @Test
    @DisplayName("UI01 — Mudança de fase do chefe: vai para a barra do chefe (sem o nome repetido), nunca para a faixa do centro")
    void bossPhaseGoesToBar() {
        GameManager g = bossFight(10, 1001);
        Enemy boss = g.getCurrentRoom().getEnemies().stream().filter(Enemy::isBoss).findFirst().orElseThrow();
        for (int i = 0; i < 300 && g.getState() == GameState.PLAYING; i++) {
            g.update(DT);
            g.getPlayer().heal(100000);
        }
        boss.takeDamage((int) (boss.getMaxHp() * 0.45));
        MessageSystem m = g.getMessages();
        String note = null;
        for (int i = 0; i < 240 && note == null; i++) {
            g.update(DT);
            g.getPlayer().heal(100000);
            assertNull(m.getBanner(), "nenhuma faixa grande no meio da luta");
            note = m.getBossNote();
        }
        assertNotNull(note, "a fase nova aparece na barra do chefe");
        assertFalse(note.contains(boss.getName()), "o nome do chefe já está na barra: " + note);
    }

    @Test
    @DisplayName("UI02 — Texto da nota: \"Malakar — o colapso: …\" vira \"O colapso: …\"")
    void noteText() {
        assertEquals("O colapso: os cristais implodem", CombatEventHandler.bossNoteText(
                "Malakar — o colapso: os cristais implodem"));
        assertEquals("Fase 2: Duelo", CombatEventHandler.bossNoteText("Cavaleiro Profanado — fase 2: Duelo"));
        assertEquals("A fúria do guardião", CombatEventHandler.bossNoteText("fase 2 — a fúria do guardião"));
        assertEquals("", CombatEventHandler.bossNoteText(null));
    }

    @Test
    @DisplayName("UI03 — Nota do chefe some sozinha e o aviso da IA usa o aviso curto (não a faixa)")
    void transientNotices() {
        MessageSystem m = new MessageSystem();
        m.showBossNote("Fase 2");
        for (int i = 0; i < (int) Math.ceil(MessageSystem.BOSS_NOTE_SECONDS / DT) + 2; i++) {
            m.update(DT);
        }
        assertNull(m.getBossNote());
        m.showToast(CombatEventHandler.AI_TOAST_SECONDS, "A MASMORRA ESTÁ APRENDENDO", "estilo percebido",
                MessageSystem.Tone.AI);
        assertNotNull(m.getToast());
        assertNull(m.getBanner());
    }

    @Test
    @DisplayName("UI04 — Dica do 1º andar não atravessa a escada; lembretes de tecla só até o andar 3 e com as dicas ligadas")
    void tutorialLeavesAdvancedFloors() {
        GameManager g = new GameManager(new InputHandler());
        g.newGame(1001);
        g.forceState(GameState.PLAYING);
        g.update(DT);
        TutorialSystem t = g.getTutorial();
        assertNotNull(t.getCurrent(), "a dica de controles aparece no 1º andar");
        g.advanceFloor();
        assertNull(t.getCurrent(), "a dica não continua no 2º andar");
        assertTrue(t.showsHints(TutorialSystem.HINT_LAST_FLOOR));
        assertFalse(t.showsHints(TutorialSystem.HINT_LAST_FLOOR + 1), "andares avançados: sem lembretes de tecla");
        t.setEnabled(false);
        assertFalse(t.showsHints(1), "dicas desligadas nas opções: nenhum lembrete");
    }

    @Test
    @DisplayName("UI05 — Entrar numa sala de combate: aviso curto na faixa de baixo, sem faixa grande; chefe vivo conta como combate")
    void combatMessagesAreShort() {
        GameManager g = bossFight(5, 1001);
        assertTrue(g.inCombat(), "arena com o chefe vivo é combate");
        Room combat = null;
        GameManager h = new GameManager(new InputHandler());
        h.newGame(1001);
        h.forceState(GameState.PLAYING);
        for (Room r : h.getFloor().getRooms()) {
            if (r.getType() == dungeonzero.dungeon.RoomType.COMBAT) {
                combat = r;
                break;
            }
        }
        assertNotNull(combat);
        h.placePlayer(combat, combat.getSpawnTile().x * 32 + 4, combat.getSpawnTile().y * 32 + 4);
        String text = h.getMessages().getText();
        assertNotNull(text);
        assertTrue(text.length() <= 40, "aviso de entrada curto: " + text);
        assertNull(h.getMessages().getBanner());
    }
}
