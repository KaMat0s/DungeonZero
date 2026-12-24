package dungeonzero.systems;

import dungeonzero.dungeon.Hazard;
import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomLayouts;
import dungeonzero.entities.Player;
import dungeonzero.utils.GameConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * HD01–HD03 (1.4.1) — A invulnerabilidade da esquiva vale para os golpes únicos do chão.
 *
 * <p>Regressão do defeito achado ao investigar as mortes da besta no Malakar: a onda de choque, os cristais, as
 * explosões, as prensas e os ecos só olhavam a proteção depois de apanhar; esquivar não salvava de nada, embora o
 * jogo diga que "esquivar no momento certo atravessa a onda".</p>
 */
class HazardDodge141Test {

    private static final double DT = 1 / 60.0;

    private static Room room() {
        Room r = RoomLayouts.createStartRoom();
        r.getHazards().clear();
        return r;
    }

    private static Player playerAt(double x, double feetY) {
        Player p = new Player(x, feetY);
        p.setPosition(x - p.getWidth() / 2.0, feetY - p.getHeight() + 2);
        return p;
    }

    private static void step(CorruptionSystem s, Room room, Player p) {
        p.update(DT);
        s.update(DT, room, p);
    }

    /** Raio em que o anel começa a ferir quem está a {@code distance} do centro (a borda de fora chega ao pé). */
    private static int framesUntilRing(double start, double speed, double distance) {
        return (int) Math.floor((distance - start) / speed / DT);
    }

    @Test
    @DisplayName("HD01 — Onda de choque: esquivar quando o anel chega atravessa sem dano; parado, o anel fere uma vez")
    void dodgeThroughShockwave() {
        Room room = room();
        CorruptionSystem s = new CorruptionSystem();
        double cx = 300;
        double cy = 300;
        double distance = 120;

        Player still = playerAt(cx + distance, cy);
        room.getHazards().add(Hazard.shockwave(cx, cy, 20, 230, 1.6, 30));
        int hp = still.getHp();
        for (int i = 0; i < 120; i++) {
            step(s, room, still);
        }
        assertTrue(still.getHp() < hp, "parado, o anel fere");
        assertEquals(30, hp - still.getHp(), "um golpe só (o anel fere uma vez)");

        room.getHazards().clear();
        Player dodger = playerAt(cx + distance, cy);
        room.getHazards().add(Hazard.shockwave(cx, cy, 20, 230, 1.6, 30));
        int before = framesUntilRing(20, 230, distance) - 2; // dois quadros antes de o anel chegar
        for (int i = 0; i < before; i++) {
            step(s, room, dodger);
        }
        assertEquals(dodger.getMaxHp(), dodger.getHp(), "o anel ainda não chegou");
        dodger.startDodge(0, 1, false); // a esquiva aqui não muda a distância ao centro (teste da invulnerabilidade)
        for (int i = 0; i < 120; i++) {
            step(s, room, dodger);
        }
        assertEquals(dodger.getMaxHp(), dodger.getHp(), "esquivando no momento certo, o anel passa sem ferir");
    }

    @Test
    @DisplayName("HD02 — A esquiva não apaga o perigo: terminada a invulnerabilidade dentro de um cristal ativo, ele fere")
    void dodgeEndingInsideStillHits() {
        Room room = room();
        CorruptionSystem s = new CorruptionSystem();
        Player p = playerAt(200, 200);
        room.getHazards().add(Hazard.spike(200, 200, 24, 0.2, 25));
        for (int i = 0; i < 10; i++) { // quase no fim do aviso (0,2 s = 12 quadros)
            step(s, room, p);
        }
        p.startDodge(0, 1, false);
        for (int i = 0; i < 6; i++) { // o cristal brota durante a invulnerabilidade (0,15 s = 9 quadros)
            step(s, room, p);
        }
        assertTrue(room.getHazards().get(0).isActive(), "o cristal já está ativo");
        assertEquals(p.getMaxHp(), p.getHp(), "na invulnerabilidade da esquiva, o cristal não fere");
        int frames = (int) Math.ceil(GameConfig.DODGE_INVULNERABILITY / DT) + 2;
        for (int i = 0; i < frames; i++) {
            step(s, room, p);
        }
        assertTrue(p.getHp() < p.getMaxHp(), "a invulnerabilidade acabou dentro do cristal ainda ativo: fere");
    }

    @Test
    @DisplayName("HD03 — Golpe único fere só uma vez, com ou sem esquiva antes")
    void singleHitOnce() {
        Room room = room();
        CorruptionSystem s = new CorruptionSystem();
        Player p = playerAt(200, 200);
        room.getHazards().add(Hazard.spike(200, 200, 24, 0.1, 10));
        for (int i = 0; i < 60; i++) {
            step(s, room, p);
        }
        int afterFirst = p.getHp();
        assertTrue(afterFirst < p.getMaxHp());
        for (int i = 0; i < 60; i++) {
            step(s, room, p);
        }
        assertEquals(afterFirst, p.getHp(), "o mesmo cristal não fere de novo");
    }
}
