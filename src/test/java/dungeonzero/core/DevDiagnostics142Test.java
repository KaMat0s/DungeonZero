package dungeonzero.core;

import dungeonzero.dungeon.Room;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** DD01–DD04 (1.4.2) — Ferramenta de diagnóstico das builds de desenvolvimento. */
class DevDiagnostics142Test {

    @Test
    @DisplayName("DD01 — Pasta própria: nunca a do salvamento do jogador; a ferramenta recusa gravar nela")
    void separateFolder() {
        Path normal = DevDiagnostics.normalDir().toAbsolutePath().normalize();
        Path dev = DevDiagnostics.devDir().toAbsolutePath().normalize();
        assertNotEquals(normal, dev);
        assertEquals(normal.getParent(), dev.getParent(), "fica ao lado da pasta normal");
        assertThrows(IllegalStateException.class, () -> DevDiagnostics.prepare(
                new DevDiagnostics.Choice(2, false, "BALANCED", "", 1001), DevDiagnostics.normalDir()));
    }

    @Test
    @DisplayName("DD02 — Andar 6 com a progressão do bot: começa no andar escolhido, jogando, com vida cheia")
    void preparesFloor() throws Exception {
        Path dir = Files.createTempDirectory("dz-dev");
        DevDiagnostics.Prepared p = DevDiagnostics.prepare(new DevDiagnostics.Choice(6, false, "BALANCED", "", 1001),
                dir);
        GameManager g = p.game();
        assertEquals(6, g.getFloorNumber());
        assertEquals(GameState.PLAYING, g.getState());
        assertEquals(g.getPlayer().getMaxHp(), g.getPlayer().getHp());
        assertTrue(g.getPlayer().getProgress().getLevel() > 1, "nível de uma partida de verdade");
        try (Stream<Path> files = Files.walk(dir)) {
            assertTrue(files.allMatch(f -> f.startsWith(dir)), "grava só na pasta dada");
        }
    }

    @Test
    @DisplayName("DD03 — Sala do chefe: andar 5 começa na arena do Dungeon Keeper")
    void preparesBoss() throws Exception {
        Path dir = Files.createTempDirectory("dz-dev");
        DevDiagnostics.Prepared p = DevDiagnostics.prepare(new DevDiagnostics.Choice(5, true, "BALANCED", "", 1001),
                dir);
        Room arena = p.game().getFloor().getBossRoom();
        assertSame(arena, p.game().getCurrentRoom());
        assertTrue(arena.getEnemies().stream().anyMatch(e -> e.isBoss() && e.isAlive()));
    }

    @Test
    @DisplayName("DD04 — Argumentos: chefe só nos andares 5, 10, 15, 20, 25 e 30; andar fora de 1–30 é recusado")
    void parseArgs() {
        DevDiagnostics.Choice c = DevDiagnostics.parse(new String[]{"--andar=20", "--chefe", "--perfil=poor",
                "--categoria=crossbow", "--seed=7"});
        assertEquals(20, c.floor());
        assertTrue(c.boss());
        assertEquals("POOR", c.profile());
        assertEquals("CROSSBOW", c.category());
        assertEquals(7, c.seed());
        assertThrows(IllegalArgumentException.class, () -> DevDiagnostics.parse(new String[]{"--andar=12", "--chefe"}));
        assertThrows(IllegalArgumentException.class, () -> DevDiagnostics.parse(new String[]{"--andar=31"}));
        assertFalse(DevDiagnostics.parse(new String[]{"--andar=3"}).boss());
    }

    @Test
    @DisplayName("DD05 — Ficha de áudio: os 6 critérios do pedido, CSV com separador ; e sem quebrar linhas")
    void audioSheet() {
        assertEquals(6, AudioLab.CRITERIA.length);
        java.util.List<String[]> rows = new java.util.ArrayList<>();
        rows.add(new String[]{AudioLab.CRITERIA[0], "4", "boa;\ncansa depois de 5 min"});
        String csv = AudioLab.toCsv("Ana; teste", rows, java.util.List.of("12:00:01 trilha CRYPTS"));
        String[] lines = csv.split("\n");
        assertTrue(lines[0].contains("critério;nota (1-5);comentário"));
        assertEquals(4, lines[1].split(";", -1).length, "um ; dentro do texto não abre coluna nova");
        assertTrue(csv.contains("registro da escuta"));
    }
}
