package dungeonzero.core;

import dungeonzero.combat.ResonanceConfig;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Arena de ressonância (1.4.4, §4) — experimento controlado. Para cada seed, o bot equilibrado joga uma partida
 * normal e grava o começo de cada andar escolhido (nível, equipamento, poções e ouro reais). Cada andar gravado é
 * jogado de novo três vezes, do mesmo ponto, com a mesma seed e a mesma arma; só a ressonância muda:
 * <ul>
 *   <li>{@code maestria} — a regra da 1.4.4 (habilidades + harmonia);</li>
 *   <li>{@code sem_harmonia} — habilidades da 1.4.3, sem a guarda aberta da habilidade harmonizada;</li>
 *   <li>{@code sem_habilidades} — Ruptura e Colapso neutralizados (multiplicador 0,01) e sem harmonia.</li>
 * </ul>
 * Uso: {@code ResonanceArena saida.csv seeds primeiraSeed andares}; habilidade do bot em {@code -Dbot.skill}
 * (0,70 se ausente) e decisões de maestria (buscar frequências no combate) em {@code -Dbot.res.combat=true}.
 * Ferramenta de desenvolvimento: fica nos testes e não vai para a build comercial.
 */
public final class ResonanceArena {

    private ResonanceArena() {
    }

    static Map<String, ResonanceConfig> variants() {
        Map<String, ResonanceConfig> v = new LinkedHashMap<>();
        v.put("maestria", ResonanceConfig.DEFAULT);
        v.put("sem_harmonia", ResonanceConfig.DEFAULT.withHarmonyExposure(0));
        v.put("sem_habilidades", ResonanceConfig.DEFAULT.withAbilityDamage(0.01, 0.01).withHarmonyExposure(0));
        return v;
    }

    public static void main(String[] args) throws Exception {
        Path out = Path.of(args[0]);
        int seeds = Integer.parseInt(args[1]);
        int first = Integer.parseInt(args[2]);
        java.util.Set<Integer> floors = new java.util.TreeSet<>();
        for (String f : args[3].split(",")) {
            floors.add(Integer.parseInt(f.strip()));
        }
        double skill = BalanceBot.SKILL_OVERRIDE > 0 ? BalanceBot.SKILL_OVERRIDE : 0.70;
        StringBuilder sb = new StringBuilder("andar,seed,variante,chefe,morreu,tempo_esgotado,dano,pocoes,combate_s,"
                + "chefe_s,chefe_dano,quebras,habilidades,aberturas,nivel,arma\n");
        for (int s = first; s < first + seeds; s++) {
            long seed = 1000L + s;
            Path dir = Files.createTempDirectory("dz-resarena");
            Map<Integer, Map<String, byte[]>> snapshots = new TreeMap<>();
            BalanceBot base = new BalanceBot(BalanceBot.Profile.BALANCED, seed, dir, skill, ResonanceConfig.DEFAULT);
            base.floorStartHook = b -> {
                int f = b.game().getFloorNumber();
                if (!floors.contains(f) || snapshots.containsKey(f)) {
                    return;
                }
                b.game().saveNow(true);
                snapshots.put(f, read(dir));
            };
            base.play(floors.stream().mapToInt(Integer::intValue).max().orElse(30));
            for (var snap : snapshots.entrySet()) {
                int floor = snap.getKey();
                for (var v : variants().entrySet()) {
                    Path run = Files.createTempDirectory("dz-resarena-run");
                    for (var e : snap.getValue().entrySet()) {
                        Files.write(run.resolve(e.getKey()), e.getValue());
                    }
                    BalanceBot bot = new BalanceBot(BalanceBot.Profile.BALANCED, seed, run, skill, v.getValue());
                    bot.lockWeapon = true;
                    GameManager g = bot.game();
                    if (!g.loadSavedRun()) {
                        throw new IllegalStateException("arena: ponto gravado não carregou (andar " + floor + ")");
                    }
                    g.forceState(GameState.PLAYING);
                    int open0 = g.harmonizedOpenings();
                    BalanceBot.FloorStats f = bot.playCurrentFloor();
                    sb.append(String.format(Locale.ROOT, "%d,%d,%s,%b,%b,%b,%d,%d,%.1f,%.1f,%d,%d,%d,%d,%d,\"%s\"%n",
                            floor, s, v.getKey(), floor % 5 == 0, f.died, f.timeout, f.damageTaken, f.potionsUsed,
                            f.combatSeconds, f.bossSeconds, f.bossDamage, f.postureBreaks, f.abilities,
                            g.harmonizedOpenings() - open0, g.getPlayer().getProgress().getLevel(),
                            g.getPlayer().getWeapon() == null ? "-" : g.getPlayer().getWeapon().getName()));
                    g.flushSaves();
                    deleteQuietly(run);
                }
            }
            base.game().flushSaves();
            deleteQuietly(dir);
            System.out.printf(Locale.ROOT, "seed %d: %d andares gravados%n", s, snapshots.size());
            Files.writeString(out, sb.toString(), StandardCharsets.UTF_8);
        }
        Files.writeString(out, sb.toString(), StandardCharsets.UTF_8);
    }

    private static Map<String, byte[]> read(Path dir) {
        Map<String, byte[]> snapshot = new HashMap<>();
        try (var files = Files.list(dir)) {
            for (Path f : (Iterable<Path>) files::iterator) {
                if (Files.isRegularFile(f) && !f.getFileName().toString().startsWith("options")) {
                    snapshot.put(f.getFileName().toString(), Files.readAllBytes(f));
                }
            }
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        return snapshot;
    }

    private static void deleteQuietly(Path dir) {
        try (var walk = Files.walk(dir)) {
            walk.sorted(java.util.Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        } catch (java.io.IOException | java.io.UncheckedIOException ignored) {
            // pasta temporária: o sistema limpa depois
        }
    }
}
