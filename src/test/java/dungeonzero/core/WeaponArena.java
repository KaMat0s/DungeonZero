package dungeonzero.core;

import dungeonzero.items.ItemCatalog;
import dungeonzero.items.Rarity;
import dungeonzero.items.Weapon;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Arena de armas e de chefes (1.4). Separa a arma do resto da partida: o bot equilibrado joga até o começo do andar
 * F (nível, armadura, acessórios, poções e ouro de uma partida real), grava esse ponto e, para cada arma, recarrega o
 * mesmo ponto, troca só a arma (mesmo nível de forja da arma que o bot tinha) e joga o andar F inteiro — salas e,
 * nos andares 5, 10, 15, 20, 25 e 30, o chefe. Mesmo ponto de partida, mesma seed, mesmo andar: a diferença entre as
 * linhas é a arma.
 *
 * <p>Uso: {@code WeaponArena saida.csv seeds andares armas [primeiraSeed]}; {@code andares} como "4,10,24";
 * {@code armas} = ALL (todas as liberadas no andar com raridade até o teto do andar) ou ids separados por vírgula.</p>
 */
public final class WeaponArena {

    private WeaponArena() {
    }

    /** Teto de raridade por andar (o mesmo do experimento por categoria da 1.3). */
    static Rarity cap(int floor) {
        return floor <= 5 ? Rarity.UNCOMMON : floor <= 10 ? Rarity.RARE : floor <= 20 ? Rarity.EPIC : Rarity.LEGENDARY;
    }

    /** Armas liberadas no andar até o teto (e no máximo dois níveis abaixo dele). */
    static List<String> candidates(int floor) {
        List<String> out = new ArrayList<>();
        Rarity cap = cap(floor);
        for (Rarity r : Rarity.values()) {
            if (r.ordinal() > cap.ordinal() || r.ordinal() < cap.ordinal() - 2) {
                continue;
            }
            for (String id : ItemCatalog.equipmentIds(r, floor)) {
                if (ItemCatalog.create(id) instanceof Weapon) {
                    out.add(id);
                }
            }
        }
        return out;
    }

    public static void main(String[] args) throws Exception {
        Path out = Path.of(args[0]);
        int seeds = Integer.parseInt(args[1]);
        String[] floors = args[2].split(",");
        String weapons = args[3];
        int first = args.length > 4 ? Integer.parseInt(args[4]) : 1;
        StringBuilder sb = new StringBuilder("andar,seed,arma,categoria,raridade,forja,ref_arma,ref_raridade,nivel,"
                + "morreu,tempo_esgotado,dano,vida_max,pocoes,combate_s,chefe_s,chefe_dano,virotes,virotes_acerto,flanco\n");
        for (String fs : floors) {
            int floor = Integer.parseInt(fs.strip());
            for (int s = first; s < first + seeds; s++) {
                Path dir = Files.createTempDirectory("dz-arena");
                BalanceBot base = new BalanceBot(BalanceBot.Profile.BALANCED, 1000L + s, dir);
                BalanceBot.RunResult r = base.play(floor - 1);
                if (r.deathFloor > 0 || base.game().getFloorNumber() != floor - 1 && floor > 1) {
                    System.out.printf(Locale.ROOT, "andar %d seed %d: o bot não chegou (morreu no %d)%n", floor, s,
                            r.deathFloor);
                    continue;
                }
                if (floor > 1) {
                    base.game().advanceFloor();
                }
                base.game().forceState(GameState.PLAYING);
                base.game().saveNow(true);
                Weapon ref = base.game().getPlayer().getWeapon();
                int forge = ref == null ? 0 : ref.getUpgradeLevel();
                List<String> list = weapons.equals("ALL") ? candidates(floor) : List.of(weapons.split(","));
                java.util.Map<String, byte[]> snapshot = new java.util.HashMap<>();
                try (var files = Files.list(dir)) {
                    for (Path f : (Iterable<Path>) files::iterator) {
                        if (Files.isRegularFile(f) && !f.getFileName().toString().startsWith("options")) {
                            snapshot.put(f.getFileName().toString(), Files.readAllBytes(f));
                        }
                    }
                }
                for (String id : list) {
                    // cada arma começa do mesmo ponto gravado (a anterior regravou a partida ao jogar o andar)
                    Path run = Files.createTempDirectory("dz-arena-run");
                    for (var e : snapshot.entrySet()) {
                        Files.write(run.resolve(e.getKey()), e.getValue());
                    }
                    BalanceBot bot = new BalanceBot(BalanceBot.Profile.BALANCED, 1000L + s, run);
                    bot.lockWeapon = true;
                    GameManager g = bot.game();
                    if (!g.loadSavedRun()) {
                        throw new IllegalStateException("arena: ponto gravado não carregou");
                    }
                    g.forceState(GameState.PLAYING);
                    Weapon w = ItemCatalog.weapon(id.strip());
                    for (int i = 0; i < forge; i++) {
                        w.upgrade();
                    }
                    g.getPlayer().getInventory().forceEquip(w);
                    g.getPlayer().onEquipmentChanged();
                    BalanceBot.FloorStats f = bot.playCurrentFloor();
                    var wa = g.getCombat().getWeaponAbilities();
                    sb.append(String.format(Locale.ROOT, "%d,%d,%s,%s,%s,%d,%s,%s,%d,%b,%b,%d,%d,%d,%.1f,%.1f,%d,%d,%d,%d%n",
                            floor, s, id.strip(), w.getWeaponCategory(), w.getRarity(), forge,
                            ref == null ? "-" : ref.getId(), ref == null ? "-" : ref.getRarity(),
                            g.getPlayer().getProgress().getLevel(), f.died, f.timeout, f.damageTaken,
                            g.getPlayer().getMaxHp(), f.potionsUsed, f.combatSeconds, f.bossSeconds, f.bossDamage,
                            wa.getBoltsFired(), wa.getBoltHits(), g.getCombat().getFlankHits()));
                }
                System.out.printf(Locale.ROOT, "andar %d seed %d: %d armas%n", floor, s, list.size());
                Files.writeString(out, sb.toString(), StandardCharsets.UTF_8);
            }
        }
        Files.writeString(out, sb.toString(), StandardCharsets.UTF_8);
    }
}
