package dungeonzero.core;

import dungeonzero.dungeon.Room;
import dungeonzero.systems.OptionsStore;

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import java.awt.GridLayout;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Ferramenta de diagnóstico — <b>só para builds de desenvolvimento</b> (1.4.2).
 *
 * <p>Abre o jogo direto num andar (1–30) ou na sala de um dos seis chefes, com nível e equipamento de uma partida de
 * verdade: o bot de balanceamento joga os andares anteriores sem janela (alguns segundos) e entrega o controle.</p>
 *
 * <p><b>Fora do jogo comercial:</b> esta classe fica na árvore de testes ({@code src/test/java}); o Maven nunca põe
 * classes de teste no {@code DungeonZero.jar}, no portátil nem no instalador. O workflow do Windows monta à parte o
 * {@code DungeonZero-DEV-diagnostico.jar} e confere que o JAR do jogo não contém esta classe.</p>
 *
 * <p><b>Salvamentos normais intocados:</b> tudo é gravado em {@code %APPDATA%\DungeonZero-dev} (ou
 * {@code ~/.dungeonzero-dev}); da pasta normal só as opções (teclas, volume, vídeo) são <i>lidas</i> e copiadas.</p>
 *
 * <p>Uso: {@code java -jar DungeonZero-DEV-diagnostico.jar} (janela de escolha) ou com argumentos
 * {@code --andar=20 --chefe --perfil=BALANCED --categoria=CROSSBOW --seed=1001} ({@code --verificar} prepara sem abrir
 * a janela e sai — usado no workflow). {@code --audio} abre a avaliação de áudio ({@link AudioLab}).
 * {@code --medir-fps=30 --saida=fps.txt} (1.4.3) abre a janela de verdade, deixa o bot lutar na sala escolhida
 * (numa sala comum: a primeira sala de combate com inimigos) e mede o tempo de cada quadro do loop do jogo; descarta
 * os 3 primeiros segundos (carregamento e compilação) e grava mediana, p95, p99, pior quadro e FPS obtido.</p>
 */
public final class DevDiagnostics {

    /** Andares dos chefes e seus nomes (para a janela de escolha). */
    static final String[] BOSSES = {"5 — Dungeon Keeper", "10 — Cavaleiro Profanado", "15 — Mantenedor Fúngico",
            "20 — Malakar", "25 — Varkos", "30 — Axioma"};
    static final String[] PROFILES = {"BALANCED", "POOR", "HIGH_RARITY", "STARTER_FORGED"};
    static final String[] PROFILE_LABELS = {"Evolução equilibrada", "Recompensas desfavoráveis", "Raridade elevada",
            "Espada inicial com forja"};
    static final String[] CATEGORIES = {"", "SWORD", "GREATSWORD", "DAGGER", "DUAL_BLADES", "AXE", "HAMMER", "SPEAR",
            "HALBERD", "SCYTHE", "FLAIL", "RAPIER", "SABER", "GAUNTLETS", "CROSSBOW"};

    /** O que preparar. */
    record Choice(int floor, boolean boss, String profile, String category, long seed) {
        Choice {
            if (floor < 1 || floor > 30) {
                throw new IllegalArgumentException("andar fora de 1–30: " + floor);
            }
        }
    }

    /** Partida pronta para entregar à janela. */
    record Prepared(BalanceBot bot, GameManager game, String summary) {
    }

    private DevDiagnostics() {
    }

    public static void main(String[] args) {
        boolean audio = java.util.Arrays.asList(args).contains("--audio");
        if (args.length == 0) {
            int pick = JOptionPane.showOptionDialog(null, "O que abrir? (ferramenta de desenvolvimento — salvamento"
                            + " separado; o seu não é tocado)", "Dungeon Zero — diagnóstico", JOptionPane.DEFAULT_OPTION,
                    JOptionPane.PLAIN_MESSAGE, null, new String[]{"Jogo num andar ou chefe", "Avaliação de áudio"},
                    "Jogo num andar ou chefe");
            if (pick < 0) {
                return;
            }
            audio = pick == 1;
        }
        if (audio) {
            AudioLab.main(args);
            return;
        }
        Choice choice = args.length > 0 ? parse(args) : ask();
        if (choice == null) {
            return;
        }
        if (!choice.category().isEmpty()) {
            // lida uma vez quando o bot é carregado: precisa vir antes de qualquer uso do BalanceBot
            System.setProperty("bot.category", choice.category());
        }
        Path dir = devDir();
        try {
            resetDevDir(dir);
            System.out.println("[diagnóstico] pasta de desenvolvimento: " + dir);
            Prepared prepared = prepare(choice, dir);
            System.out.println("[diagnóstico] " + prepared.summary());
            int measure = intArg(args, "--medir-fps=", 0);
            if (measure > 0) {
                measure(prepared, measure, Path.of(stringArg(args, "--saida=", "fps-medicao.txt")));
                return;
            }
            if (java.util.Arrays.asList(args).contains("--verificar")) {
                // workflow do Windows: prepara sem abrir janela e sai
                System.out.println("DIAGNOSTICO OK: " + prepared.summary());
                System.exit(0);
            }
            prepared.bot().releaseAll();
            new Game().startPrepared(prepared.game(), prepared.bot().input(),
                    "Dungeon Zero — DIAGNÓSTICO (desenvolvimento) — " + prepared.summary());
        } catch (IllegalStateException e) {
            if (java.util.Arrays.asList(args).contains("--verificar") || intArg(args, "--medir-fps=", 0) > 0) {
                // workflow: sem janela de aviso (ninguém para fechá-la); a mensagem vai para o registro
                System.out.println("DIAGNOSTICO FALHOU: " + e.getMessage());
                System.exit(3);
            }
            JOptionPane.showMessageDialog(null, e.getMessage(), "Dungeon Zero — diagnóstico",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    /**
     * Joga os andares anteriores com o bot e deixa o jogador no começo do andar escolhido (ou na sala do chefe).
     *
     * @param dir pasta de salvamento própria (nunca a do jogador)
     */
    static Prepared prepare(Choice choice, Path dir) {
        if (dir.toAbsolutePath().normalize().equals(normalDir().toAbsolutePath().normalize())) {
            throw new IllegalStateException("a ferramenta não grava na pasta de salvamento do jogador");
        }
        BalanceBot.Profile profile = BalanceBot.Profile.valueOf(choice.profile());
        BalanceBot bot = new BalanceBot(profile, choice.seed(), dir);
        GameManager game = bot.game();
        if (choice.floor() == 1) {
            game.newGame(ExpeditionMode.EXPEDITION);
            game.newGame(choice.seed());
        } else {
            BalanceBot.RunResult run = bot.play(choice.floor() - 1);
            if (run.deathFloor > 0 || game.getFloorNumber() != choice.floor() - 1) {
                throw new IllegalStateException(String.format(Locale.ROOT,
                        "O bot (%s, semente %d) não passou do andar %d. Tente outra semente ou o perfil "
                                + "\"Raridade elevada\".", PROFILE_LABELS[indexOf(PROFILES, choice.profile())],
                        choice.seed(), Math.max(run.deathFloor, game.getFloorNumber())));
            }
            game.advanceFloor();
        }
        game.forceState(GameState.PLAYING);
        game.getPlayer().heal(game.getPlayer().getMaxHp());
        if (choice.boss()) {
            Room arena = game.getFloor().getBossRoom();
            if (arena == null) {
                throw new IllegalStateException("o andar " + choice.floor() + " não tem chefe");
            }
            game.placePlayer(arena, arena.getSpawnTile().x * 32 + 4, arena.getSpawnTile().y * 32 + 4);
        }
        String summary = String.format(Locale.ROOT, "andar %d%s · %s · nível %d · %s · semente %d",
                choice.floor(), choice.boss() ? " (chefe)" : "",
                PROFILE_LABELS[indexOf(PROFILES, choice.profile())], game.getPlayer().getProgress().getLevel(),
                game.getPlayer().getWeapon() == null ? "sem arma" : game.getPlayer().getWeapon().getName(),
                choice.seed());
        return new Prepared(bot, game, summary);
    }

    /** Segundos iniciais descartados na medição (carregamento de folhas, compilação JIT, música). */
    static final double WARMUP_SECONDS = 3;

    /**
     * Medição de quadros na janela de verdade (1.4.3). O loop do jogo é o mesmo da versão normal (60 quadros por
     * segundo como alvo); o bot só aperta as teclas de cada quadro e a vida do herói é reposta para a luta não acabar.
     * Sai do programa ao terminar (código 0; 2 se nenhum quadro foi medido).
     */
    static void measure(Prepared prepared, int seconds, Path out) {
        GameManager game = prepared.game();
        BalanceBot bot = prepared.bot();
        Room room = game.getCurrentRoom();
        if (room == null || room.getType() != dungeonzero.dungeon.RoomType.BOSS) {
            for (Room r : game.getFloor().getRooms()) {
                if (r.getType() == dungeonzero.dungeon.RoomType.COMBAT && !r.getEnemies().isEmpty()) {
                    game.placePlayer(r, r.getSpawnTile().x * 32 + 4, r.getSpawnTile().y * 32 + 4);
                    break;
                }
            }
        }
        FrameStats stats = new FrameStats((int) ((seconds + WARMUP_SECONDS + 5) * 240));
        long[] start = {0};
        long warmupNanos = (long) (WARMUP_SECONDS * 1e9);
        long totalNanos = warmupNanos + seconds * 1_000_000_000L;
        int[] enemiesSeen = {0};
        Game window = new Game();
        GameLoop.FrameObserver observer = (dt, w) -> {
            long now = System.nanoTime();
            if (start[0] == 0) {
                start[0] = now;
            }
            long t = now - start[0];
            if (t >= warmupNanos) {
                stats.frame(dt, w, game, (t - warmupNanos) / 1e9);
            } else {
                stats.baseline(game);
            }
            if (t >= totalNanos) {
                report(prepared.summary(), stats, (t - warmupNanos) / 1e9, enemiesSeen[0], out);
                Runtime.getRuntime().halt(stats.n > 0 ? 0 : 2);
            }
        };
        Runnable perFrame = () -> {
            if (game.getState() == GameState.PAUSED) {
                game.forceState(GameState.PLAYING); // a janela do runner pode perder o foco: a medição segue lutando
            }
            game.getPlayer().heal(game.getPlayer().getMaxHp());
            Room current = game.getCurrentRoom();
            if (current != null) {
                enemiesSeen[0] = Math.max(enemiesSeen[0], current.getEnemies().size());
            }
            bot.drive();
        };
        bot.releaseAll();
        window.startMeasured(game, bot.input(), "Dungeon Zero — MEDIÇÃO DE QUADROS (desenvolvimento) — "
                + prepared.summary(), perFrame, observer);
    }

    /**
     * Quadros medidos (1.4.4): intervalo, trabalho, memória e coleta de lixo, e o contexto de cada pico (troca de
     * sala, coleta de lixo no quadro, quantidade de inimigos/projéteis/perigos) para achar a causa.
     */
    static final class FrameStats {
        final long[] interval;
        final long[] work;
        int n;
        long gcCount0 = -1;
        long gcTime0;
        long lastGcCount;
        long lastGcTime;
        long heapMax;
        long heapStart = -1;
        Object lastRoom;
        int roomChanges;
        /** Os piores picos (trabalho), no máximo 25, com o texto da linha. */
        final java.util.TreeMap<Long, String> spikes = new java.util.TreeMap<>();
        int spikeCount;
        long lastJit = -1;
        final java.util.Map<String, Integer> causes = new java.util.TreeMap<>();
        static final long SPIKE_NANOS = 25_000_000L;

        FrameStats(int capacity) {
            interval = new long[capacity];
            work = new long[capacity];
        }

        static long[] gc() {
            long c = 0;
            long t = 0;
            for (java.lang.management.GarbageCollectorMXBean b
                    : java.lang.management.ManagementFactory.getGarbageCollectorMXBeans()) {
                c += Math.max(0, b.getCollectionCount());
                t += Math.max(0, b.getCollectionTime());
            }
            return new long[]{c, t};
        }

        /** Tempo total de compilação do JIT (ms) ou -1 se a JVM não informa. */
        static long jitMillis() {
            java.lang.management.CompilationMXBean c = java.lang.management.ManagementFactory.getCompilationMXBean();
            return c != null && c.isCompilationTimeMonitoringSupported() ? c.getTotalCompilationTime() : -1;
        }

        static long heapUsed() {
            return java.lang.management.ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed();
        }

        void baseline(GameManager game) {
            long[] g = gc();
            gcCount0 = g[0];
            gcTime0 = g[1];
            lastGcCount = g[0];
            lastGcTime = g[1];
            lastRoom = game.getCurrentRoom();
        }

        void frame(long dt, long w, GameManager game, double t) {
            if (gcCount0 < 0) {
                baseline(game);
            }
            long[] g = gc();
            long gcFrames = g[0] - lastGcCount;
            long gcMs = g[1] - lastGcTime;
            lastGcCount = g[0];
            lastGcTime = g[1];
            long jit = jitMillis();
            long jitMs = lastJit < 0 || jit < 0 ? 0 : jit - lastJit;
            lastJit = jit;
            Object roomNow = game.getCurrentRoom();
            boolean roomChanged = roomNow != lastRoom;
            lastRoom = roomNow;
            roomChanges += roomChanged ? 1 : 0;
            if (n % 30 == 0) {
                long used = heapUsed();
                heapMax = Math.max(heapMax, used);
                if (heapStart < 0) {
                    heapStart = used;
                }
            }
            if (n < interval.length) {
                interval[n] = dt;
                work[n] = w;
                n++;
            }
            if (dt > SPIKE_NANOS || w > SPIKE_NANOS) {
                spikeCount++;
                // 1.4.4: compilação do JIT no mesmo intervalo também é causa provável (as threads do compilador
                // disputam os núcleos com o jogo nas primeiras dezenas de segundos)
                String cause = roomChanged ? "troca de sala" : gcFrames > 0 ? "coleta de lixo (" + gcMs + " ms)"
                        : jitMs >= 5 ? "compilação JIT (" + jitMs + " ms)" : "outra";
                causes.merge(cause.replaceAll(" \\(.*", ""), 1, Integer::sum);
                long key = Math.max(dt, w) * 1000 + spikeCount % 1000;
                if (spikes.size() < 25 || key > spikes.firstKey()) {
                    Room r = game.getCurrentRoom();
                    spikes.put(key, String.format(Locale.ROOT,
                            "  %.2f s · intervalo %.1f ms · trabalho %.1f ms · %s · inimigos %d · projéteis %d · perigos %d",
                            t, dt / 1e6, w / 1e6, cause, r == null ? 0 : r.getEnemies().size(),
                            r == null ? 0 : r.getProjectiles().size(), r == null ? 0 : r.getHazards().size()));
                    if (spikes.size() > 25) {
                        spikes.pollFirstEntry();
                    }
                }
            }
        }
    }

    static void report(String summary, FrameStats st, double seconds, int enemies, Path out) {
        int n = st.n;
        long[] interval = st.interval;
        long[] work = st.work;
        StringBuilder sb = new StringBuilder();
        java.awt.Rectangle screen = java.awt.GraphicsEnvironment.isHeadless() ? null
                : java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice()
                .getDefaultConfiguration().getBounds();
        sb.append("Medição de quadros — Dungeon Zero (ferramenta de desenvolvimento)\n");
        sb.append("Cena: ").append(summary).append(" · inimigos na sala (máx.): ").append(enemies).append('\n');
        sb.append("Sistema: ").append(System.getProperty("os.name")).append(' ').append(System.getProperty("os.version"))
                .append(" · Java ").append(System.getProperty("java.version"))
                .append(" · núcleos ").append(Runtime.getRuntime().availableProcessors())
                .append(" · tela ").append(screen == null ? "?" : screen.width + "x" + screen.height)
                .append(" · heap máx. ").append(Runtime.getRuntime().maxMemory() / (1024 * 1024)).append(" MB\n");
        // 1.4.4: opções da JVM e coletor — o pior quadro depende delas (o jogo empacotado usa pausa-alvo de 8 ms)
        java.util.List<String> jvm = java.lang.management.ManagementFactory.getRuntimeMXBean().getInputArguments().stream()
                .filter(a -> a.startsWith("-X")).toList();
        StringBuilder collectors = new StringBuilder();
        for (java.lang.management.GarbageCollectorMXBean b
                : java.lang.management.ManagementFactory.getGarbageCollectorMXBeans()) {
            collectors.append(collectors.length() == 0 ? "" : ", ").append(b.getName());
        }
        sb.append("Opções da JVM: ").append(jvm.isEmpty() ? "padrão" : String.join(" ", jvm)).append(" · coletor: ")
                .append(collectors).append('\n');
        sb.append(String.format(Locale.ROOT, "Quadros medidos: %d em %.1f s (após %.0f s de aquecimento) -> %.1f FPS%n",
                n, seconds, WARMUP_SECONDS, n / Math.max(1e-9, seconds)));
        if (n > 0) {
            long[] iv = java.util.Arrays.copyOf(interval, n);
            long[] wk = java.util.Arrays.copyOf(work, n);
            double meanIv = java.util.Arrays.stream(iv).average().orElse(0) / 1e6;
            double meanWk = java.util.Arrays.stream(wk).average().orElse(0) / 1e6;
            java.util.Arrays.sort(iv);
            java.util.Arrays.sort(wk);
            int over17 = 0;
            int over25 = 0;
            int over33 = 0;
            for (long v : iv) {
                over17 += v > 17_500_000L ? 1 : 0;
                over25 += v > 25_000_000L ? 1 : 0;
                over33 += v > 33_400_000L ? 1 : 0;
            }
            sb.append(String.format(Locale.ROOT, "Intervalo entre quadros (ms): média %.2f · mediana %.2f · p95 %.2f · p99 %.2f · pior %.2f%n",
                    meanIv, pct(iv, 0.5), pct(iv, 0.95), pct(iv, 0.99), iv[n - 1] / 1e6));
            sb.append(String.format(Locale.ROOT, "Trabalho por quadro, atualizar + desenhar (ms): média %.2f · mediana %.2f · p95 %.2f · p99 %.2f · pior %.2f%n",
                    meanWk, pct(wk, 0.5), pct(wk, 0.95), pct(wk, 0.99), wk[n - 1] / 1e6));
            sb.append(String.format(Locale.ROOT, "Quadros acima de 17,5 ms: %.2f%% · acima de 25 ms: %.2f%% · acima de 33,4 ms: %.2f%%%n",
                    100.0 * over17 / n, 100.0 * over25 / n, 100.0 * over33 / n));
        }
        sb.append(String.format(Locale.ROOT, "Memória (heap usado): início %.0f MB · máximo %.0f MB%n",
                st.heapStart / 1048576.0, st.heapMax / 1048576.0));
        sb.append(String.format(Locale.ROOT, "Coleta de lixo durante a medição: %d coletas, %d ms no total%n",
                st.lastGcCount - st.gcCount0, st.lastGcTime - st.gcTime0));
        sb.append("Trocas de sala: ").append(st.roomChanges).append(" · picos (> 25 ms): ").append(st.spikeCount)
                .append(" ").append(st.causes).append('\n');
        if (!st.spikes.isEmpty()) {
            sb.append("Os piores picos (até 25, do maior para o menor):\n");
        }
        for (String sp : st.spikes.descendingMap().values()) {
            sb.append(sp).append('\n');
        }
        System.out.print(sb);
        System.out.flush();
        try {
            Files.writeString(out, sb.toString(), java.nio.charset.StandardCharsets.UTF_8,
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.out.println("[medição] não gravou " + out + ": " + e.getMessage());
        }
    }

    private static double pct(long[] sorted, double p) {
        return sorted[Math.min(sorted.length - 1, (int) Math.floor(p * sorted.length))] / 1e6;
    }

    private static int intArg(String[] args, String prefix, int def) {
        String v = stringArg(args, prefix, null);
        return v == null ? def : Integer.parseInt(v);
    }

    private static String stringArg(String[] args, String prefix, String def) {
        for (String a : args) {
            if (a.startsWith(prefix)) {
                return a.substring(prefix.length());
            }
        }
        return def;
    }

    /** Pasta normal do jogador (só lida). */
    static Path normalDir() {
        return OptionsStore.forCurrentUser().getFile().getParent();
    }

    /** Pasta própria das builds de desenvolvimento, ao lado da normal. */
    static Path devDir() {
        Path normal = normalDir();
        String name = normal.getFileName().toString();
        return normal.resolveSibling(name + "-dev");
    }

    /** Limpa a pasta de desenvolvimento e copia (só lê) as opções do jogador, para teclas e vídeo iguais. */
    static void resetDevDir(Path dir) {
        try {
            Files.createDirectories(dir);
            List<Path> old = new ArrayList<>();
            try (Stream<Path> s = Files.list(dir)) {
                s.filter(Files::isRegularFile).forEach(old::add);
            }
            for (Path f : old) {
                Files.deleteIfExists(f);
            }
            Path options = OptionsStore.forCurrentUser().getFile();
            if (Files.isRegularFile(options)) {
                Files.copy(options, dir.resolve("options.properties"), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static Choice parse(String[] args) {
        int floor = 1;
        boolean boss = false;
        String profile = "BALANCED";
        String category = "";
        long seed = 1001;
        for (String a : args) {
            if (a.startsWith("--andar=")) {
                floor = Integer.parseInt(a.substring(8));
            } else if (a.equals("--chefe")) {
                boss = true;
            } else if (a.startsWith("--perfil=")) {
                profile = a.substring(9).toUpperCase(Locale.ROOT);
            } else if (a.startsWith("--categoria=")) {
                category = a.substring(12).toUpperCase(Locale.ROOT);
            } else if (a.startsWith("--seed=")) {
                seed = Long.parseLong(a.substring(7));
            }
        }
        if (boss && floor % 5 != 0) {
            throw new IllegalArgumentException("chefes ficam nos andares 5, 10, 15, 20, 25 e 30");
        }
        return new Choice(floor, boss, profile, category, seed);
    }

    private static Choice ask() {
        String[] floors = new String[30];
        for (int i = 1; i <= 30; i++) {
            floors[i - 1] = i % 5 == 0 ? BOSSES[i / 5 - 1] : String.valueOf(i);
        }
        JComboBox<String> floor = new JComboBox<>(floors);
        floor.setSelectedIndex(9);
        JCheckBox boss = new JCheckBox("Começar na sala do chefe", true);
        floor.addActionListener(e -> boss.setEnabled((floor.getSelectedIndex() + 1) % 5 == 0));
        JComboBox<String> profile = new JComboBox<>(PROFILE_LABELS);
        String[] catLabels = CATEGORIES.clone();
        catLabels[0] = "A que o bot encontrar";
        JComboBox<String> category = new JComboBox<>(catLabels);
        JSpinner seed = new JSpinner(new SpinnerNumberModel(1001, 1, 999_999, 1));
        JPanel panel = new JPanel(new GridLayout(0, 2, 8, 6));
        panel.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        panel.add(new JLabel("Andar"));
        panel.add(floor);
        panel.add(new JLabel(""));
        panel.add(boss);
        panel.add(new JLabel("Progressão até lá"));
        panel.add(profile);
        panel.add(new JLabel("Categoria de arma"));
        panel.add(category);
        panel.add(new JLabel("Semente"));
        panel.add(seed);
        panel.add(new JLabel("<html><i>Só desenvolvimento. Salvamento separado; o seu não é tocado.</i></html>"));
        int ok = JOptionPane.showConfirmDialog(null, panel, "Dungeon Zero — diagnóstico (desenvolvimento)",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) {
            return null;
        }
        int f = floor.getSelectedIndex() + 1;
        return new Choice(f, boss.isEnabled() && boss.isSelected() && f % 5 == 0,
                PROFILES[profile.getSelectedIndex()], CATEGORIES[category.getSelectedIndex()],
                ((Number) seed.getValue()).longValue());
    }

    private static int indexOf(String[] values, String v) {
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(v)) {
                return i;
            }
        }
        return 0;
    }
}
