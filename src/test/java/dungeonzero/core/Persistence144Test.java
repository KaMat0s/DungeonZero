package dungeonzero.core;

import dungeonzero.combat.ResonanceConfig;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.ItemStack;
import dungeonzero.systems.InputHandler;
import dungeonzero.systems.OptionsStore;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PS01–PS03 (1.4.4, §6) — Persistência sem perda e sem duplicação, com partidas de verdade (o bot de balanceamento
 * joga). Pastas temporárias; nunca a pasta do jogador.
 */
class Persistence144Test {
    private static final double DT = 1 / 60.0;
    /** Campos que mudam a cada gravação sem ser estado do jogo. */
    private static final Set<String> VOLATILE = Set.of("checksum", "savedAt", "saveTime", "timestamp", "written");

    static TreeMap<String, String> read(Path file) throws IOException {
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            p.load(in);
        }
        TreeMap<String, String> m = new TreeMap<>();
        for (String k : p.stringPropertyNames()) {
            if (!VOLATILE.contains(k)) {
                m.put(k, canonical(p.getProperty(k)));
            }
        }
        return m;
    }

    /** Mapas gravados ("m:chave=valor;...") em ordem de chave: a ordem do HashMap não é estado do jogo. */
    static String canonical(String v) {
        if (v == null || !v.startsWith("m:") || v.length() == 2) {
            return v;
        }
        String[] entries = v.substring(2).split(";");
        java.util.Arrays.sort(entries);
        return "m:" + String.join(";", entries);
    }

    static GameManager open(Path dir) {
        return new GameManager(new InputHandler(), ResonanceConfig.DEFAULT, new OptionsStore(dir.resolve("options.properties")));
    }

    /** Grava, abre a gravação numa pasta nova, grava de novo e compara: tudo o que voltou é tudo o que foi. */
    static List<String> roundTrip(GameManager g, Path dir) throws IOException {
        assertTrue(g.saveNow(true));
        g.flushSaves();
        TreeMap<String, String> a = read(dir.resolve(RunSave.FILE_NAME));
        Path copy = Files.createTempDirectory("dz-ps144-copy");
        for (String f : new String[]{RunSave.FILE_NAME, "checkpoint.properties", "legacy.properties", "options.properties"}) {
            if (Files.exists(dir.resolve(f))) {
                Files.copy(dir.resolve(f), copy.resolve(f), StandardCopyOption.REPLACE_EXISTING);
            }
        }
        GameManager reopened = open(copy);
        assertTrue(reopened.loadSavedRun(), "continuar");
        assertTrue(reopened.saveNow(true));
        reopened.flushSaves();
        TreeMap<String, String> b = read(copy.resolve(RunSave.FILE_NAME));
        List<String> diff = new ArrayList<>();
        for (String k : a.keySet()) {
            if (!a.get(k).equals(b.get(k))) {
                diff.add(k + ": " + a.get(k) + " -> " + b.get(k));
            }
        }
        for (String k : b.keySet()) {
            if (!a.containsKey(k)) {
                diff.add(k + ": (ausente) -> " + b.get(k));
            }
        }
        return diff;
    }

    @Test
    @DisplayName("PS01 — Ida e volta em momentos aleatórios de partidas reais (Criptas, Cavernas, Fundição): o que foi gravado volta igual, sem perder nem duplicar nada")
    void roundTripDuringRealRuns() throws Exception {
        int[][] cases = {{3, 1001}, {12, 1002}, {23, 1003}};
        Random rnd = new Random(144);
        int checks = 0;
        for (int[] c : cases) {
            Path dir = Files.createTempDirectory("dz-ps144");
            DevDiagnostics.Prepared prep = DevDiagnostics.prepare(new DevDiagnostics.Choice(c[0], false, "BALANCED", "", c[1]), dir);
            GameManager g = prep.game();
            BalanceBot bot = prep.bot();
            for (int k = 0; k < 4; k++) {
                int frames = 60 + rnd.nextInt(600);
                for (int f = 0; f < frames && g.getPlayer().isAlive(); f++) {
                    bot.drive();
                    g.update(DT);
                    if (g.getState() == GameState.LEVEL_UP || g.getState() == GameState.PAUSED) {
                        g.forceState(GameState.PLAYING);
                    }
                }
                if (!g.getPlayer().isAlive() || g.getState() != GameState.PLAYING) {
                    break;
                }
                List<String> diff = roundTrip(g, dir);
                assertTrue(diff.isEmpty(), "andar " + g.getFloorNumber() + ": " + diff.subList(0, Math.min(8, diff.size())));
                checks++;
            }
        }
        assertTrue(checks >= 8, "conferências feitas: " + checks);
    }

    private static List<String> carried(GameManager g) {
        List<String> s = new ArrayList<>();
        s.add("ouro=" + g.getPlayer().getGold());
        for (int i = 0; i < dungeonzero.items.Inventory.SIZE; i++) {
            ItemStack st = g.getPlayer().getInventory().get(i);
            s.add(i + "=" + (st == null ? "-" : st.getItem().getId() + "x" + st.getCount()));
        }
        s.add("itens no chão=" + g.getCurrentRoom().getItems().size());
        return s;
    }

    @Test
    @DisplayName("PS02 — Encerramento inesperado logo depois de pegar, descartar e ganhar ouro: ao abrir de novo nada some e nada aparece duas vezes (ouro gravado em até 2 s)")
    void crashRightAfterInventoryChanges() throws Exception {
        Path dir = Files.createTempDirectory("dz-ps144b");
        GameManager g = DevDiagnostics.prepare(new DevDiagnostics.Choice(4, false, "BALANCED", "", 1004), dir).game();
        g.forceState(GameState.PLAYING);
        String[] steps = {"pegar", "descartar", "beber", "ouro"};
        for (String step : steps) {
            switch (step) {
                case "pegar" -> g.getPlayer().getInventory().add(ItemCatalog.create(ItemCatalog.POTION_SMALL));
                case "descartar" -> g.getPlayer().getInventory().takeOne(firstStack(g));
                case "beber" -> g.getPlayer().getInventory().add(ItemCatalog.create(ItemCatalog.POTION_MEDIUM));
                case "ouro" -> g.getPlayer().addGold(37);
                default -> {
                }
            }
            // a mudança no inventário pede gravação na hora (impressão digital do estado); o ouro, em até 2 s
            int frames = step.equals("ouro") ? (int) ((GameManager.GOLD_SAVE_SECONDS + 0.2) * 60) : 2;
            for (int f = 0; f < frames; f++) {
                g.update(DT);
            }
            g.flushSaves();
            List<String> before = carried(g);
            // "queda": sem gravação ao fechar; o que vale é o que já estava no disco
            GameManager reopened = open(dir);
            assertTrue(reopened.loadSavedRun(), step);
            assertEquals(before, carried(reopened), "depois de " + step);
        }
    }

    private static int firstStack(GameManager g) {
        for (int i = 0; i < dungeonzero.items.Inventory.SIZE; i++) {
            if (g.getPlayer().getInventory().get(i) != null) {
                return i;
            }
        }
        return 0;
    }

    @Test
    @DisplayName("PS03 — Arquivo temporário largado por uma queda no meio da gravação não estraga nada: o salvo anterior continua valendo")
    void leftoverTempFile() throws Exception {
        Path dir = Files.createTempDirectory("dz-ps144c");
        GameManager g = DevDiagnostics.prepare(new DevDiagnostics.Choice(2, false, "BALANCED", "", 1005), dir).game();
        assertTrue(g.saveNow(true));
        List<String> before = carried(g);
        Path tmp = dir.resolve(RunSave.FILE_NAME + ".tmp");
        Files.writeString(tmp, "floor=9\nplayer.gold=99999\n"); // gravação interrompida no meio
        GameManager reopened = open(dir);
        assertTrue(reopened.loadSavedRun());
        assertEquals(before, carried(reopened), "o temporário pela metade é ignorado");
        assertTrue(reopened.saveNow(true));
        assertTrue(Files.notExists(tmp) || !Files.readString(tmp).contains("99999"), "a gravação seguinte substitui o temporário");
    }

    @Test
    @DisplayName("PS04 — O salvo não guarda o balanceamento da ressonância (um salvo com números antigos abre com os desta versão) e guarda a frequência estável ativa (a habilidade seguinte sai harmonizada depois de continuar)")
    void resonanceConfigAndStableMarks() throws Exception {
        Path dir = Files.createTempDirectory("dz-ps144d");
        GameManager g = DevDiagnostics.prepare(new DevDiagnostics.Choice(2, false, "BALANCED", "", 1006), dir).game();
        g.getResonance().markNextStable();
        g.getResonance().onPerfectDodge(); // azul estável ativo no momento da gravação
        assertTrue(g.saveNow(true));
        g.flushSaves();
        Path file = dir.resolve(RunSave.FILE_NAME);
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            p.load(in);
        }
        assertTrue(p.stringPropertyNames().stream().noneMatch(k -> k.endsWith(".config")),
                "o balanceamento não vai ao salvo");
        // salvo de outra versão, com outros multiplicadores e outra regra da Fortaleza gravados junto da partida
        p.setProperty("res.config", "r:3,2.0,0.15,2,5.0,8.0,10.0,1.0,120.0,28.0,64.0,4.0,0.45,96.0,1.0,40.0,0.0");
        p.setProperty("res.tracker.config", "r:3,2.0,0.15,5,5.0,8.0,10.0,1.0,120.0,28.0,64.0,4.0,0.45,96.0,1.0,40.0,0.0");
        p.setProperty("checksum", RunSave.checksum(p));
        try (var out = Files.newOutputStream(file)) {
            p.store(out, null);
        }
        GameManager reopened = open(dir);
        assertTrue(reopened.loadSavedRun(), "continuar");
        assertEquals(ResonanceConfig.DEFAULT, reopened.getResonance().getConfig(), "números desta versão");
        for (int i = 0; i < ResonanceConfig.DEFAULT.redHitsRequired(); i++) {
            reopened.getResonance().onValidAttack();
            reopened.getResonance().update(0.3);
        }
        assertEquals(dungeonzero.combat.ResonanceCombination.CRIMSON_RUPTURE,
                reopened.getResonance().getState().getPrepared());
        assertTrue(reopened.getResonance().isPreparedHarmonized(), "o azul estável continuou estável depois de continuar");
    }
}
