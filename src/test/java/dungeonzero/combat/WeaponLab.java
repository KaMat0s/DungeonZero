package dungeonzero.combat;

import dungeonzero.dungeon.Room;
import dungeonzero.dungeon.RoomType;
import dungeonzero.entities.Difficulty;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.Player;
import dungeonzero.entities.Skeleton;
import dungeonzero.entities.caverns.CorruptedKnight;
import dungeonzero.entities.caverns.CrystalCrawler;
import dungeonzero.entities.foundry.BronzeWarden;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.Weapon;
import dungeonzero.items.WeaponCategory;
import dungeonzero.systems.DifficultyScaler;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * Laboratório de armas (1.4): mede cada arma do catálogo, sem bot e sem sorte, contra alvos reais parados (sem IA):
 * tempo para derrubar um alvo resistente, um grupo, um alvo blindado, tempo até a primeira quebra de postura e a
 * fração do tempo em que o herói fica comprometido com o golpe (sem poder esquivar). Mede com e sem a habilidade da
 * arma. O herói anda até o alvo na velocidade dele (o empurrão custa tempo de verdade).
 *
 * <p>Uso: {@code java ... dungeonzero.combat.WeaponLab saida.csv [nível de aprimoramento]}. Também usado por
 * {@code WeaponBandTest} para verificar as faixas de equilíbrio.</p>
 */
public final class WeaponLab {

    static final double DT = 1 / 60.0;
    static final double LIMIT = 90;

    /** Arena aberta 48×12 (sem pilares): espaço para o empurrão e para a besta. */
    static Room arena() {
        String[] rows = new String[12];
        rows[0] = "#".repeat(48);
        rows[11] = rows[0];
        for (int i = 1; i < 11; i++) {
            rows[i] = "#" + ".".repeat(46) + "#";
        }
        return Room.fromLayout(RoomType.COMBAT, rows);
    }

    /** Resultado de uma arma. */
    public record Result(String id, String name, WeaponCategory category, String rarity, int attack, double cooldown,
                         int reach, double solo, double soloAbility, double group, double armored, double firstBreak,
                         double committed) {
        /** Dano de um alvo resistente por segundo de luta, normalizado (100 = referência). */
        public double soloScore(double reference) {
            return 100 * reference / solo;
        }
    }

    private WeaponLab() {
    }

    static Difficulty floor(int n) {
        return new DifficultyScaler().difficultyFor(n);
    }

    /** Mede uma arma do catálogo. */
    public static Result measure(String id, int upgrade) {
        Weapon w = ItemCatalog.weapon(id);
        for (int i = 0; i < upgrade; i++) {
            w.upgrade();
        }
        double solo = fight(w, upgrade, false, p -> List.of(new CorruptedKnight(p, 0, floor(12))), false)[0];
        double soloAbility = fight(w, upgrade, true, p -> List.of(new CorruptedKnight(p, 0, floor(12))), false)[0];
        double group = fight(w, upgrade, false, p -> List.of(new CrystalCrawler(p, -20, floor(8)),
                new CrystalCrawler(p + 26, 18, floor(8)), new CrystalCrawler(p + 8, 30, floor(8)),
                new CrystalCrawler(p + 34, -12, floor(8))), false)[0];
        double armored = fight(w, upgrade, false, p -> List.of(new BronzeWarden(p, 0, floor(20))), false)[0];
        double[] posture = fight(w, upgrade, false, p -> List.of(new CorruptedKnight(p, 0, floor(12))), true);
        return new Result(id, w.getName(), w.getWeaponCategory(), w.getRarity().name(), w.getAttackBonus(),
                w.getCooldown(), (int) w.getReach(), solo, soloAbility, group, armored, posture[0], posture[1]);
    }

    /**
     * Luta até derrubar todos os alvos (ou até a primeira quebra de postura).
     *
     * @return {tempo, fração comprometida}
     */
    static double[] fight(Weapon template, int upgrade, boolean useAbility, Function<Double, List<Enemy>> spawn,
                          boolean untilBreak) {
        CombatSystem combat = CombatTestSupport.combat(ResonanceConfig.DEFAULT);
        Room room = arena();
        Player player = new Player(120, 180);
        Weapon w = ItemCatalog.weapon(template.getId());
        for (int i = 0; i < upgrade; i++) {
            w.upgrade();
        }
        player.getInventory().forceEquip(w);
        CombatTestSupport.Recorder events = new CombatTestSupport.Recorder();
        double startX = player.getX() + 140;
        List<Enemy> targets = new ArrayList<>();
        for (Enemy e : spawn.apply(startX)) {
            e.setPosition(e.getX(), player.getY() + e.getY() - (e.getHeight() - player.getHeight()) / 2.0);
            room.addEnemy(e);
            targets.add(e);
        }
        boolean ranged = w.getWeaponCategory().isRanged();
        double t = 0;
        double committed = 0;
        while (t < LIMIT) {
            Enemy target = null;
            double best = Double.MAX_VALUE;
            for (Enemy e : targets) {
                if (e.isAlive()) {
                    double d = Math.hypot(e.getCenterX() - player.getCenterX(), e.getCenterY() - player.getCenterY());
                    if (d < best) {
                        best = d;
                        target = e;
                    }
                }
            }
            if (target == null || (untilBreak && !events.postureBreaks.isEmpty())) {
                break;
            }
            double dx = target.getCenterX() - player.getCenterX();
            double dy = target.getCenterY() - player.getCenterY();
            double want = ranged ? 150
                    : player.getWidth() / 2.0 + target.getWidth() / 2.0 + Math.max(6, w.getReach() * 0.55);
            boolean inRange = Math.abs(dx) <= want + 3 && Math.abs(dy) <= 14;
            if (!player.isAttacking() && !player.isUsingAbility()) {
                double step = player.getSpeed() * DT;
                double mx = Math.abs(dx) > want ? Math.signum(dx) * Math.min(step, Math.abs(dx) - want) : 0;
                double my = Math.abs(dy) > 4 ? Math.signum(dy) * Math.min(step, Math.abs(dy)) : 0;
                if (mx != 0 || my != 0) {
                    player.setPosition(player.getX() + mx, player.getY() + my);
                }
                CombatTestSupport.face(player, dx >= 0 ? 1 : -1, 0);
            }
            if (inRange) {
                if (useAbility && player.canUseAbility()) {
                    combat.getWeaponAbilities().tryActivate(player);
                } else if (player.canAttack()) {
                    combat.tryPlayerAttack(player);
                }
            }
            if (player.isAttacking() || player.isUsingAbility()) {
                committed += DT;
            }
            player.update(DT);
            for (Enemy e : targets) {
                if (e.isAlive() && !e.isStunned() && !e.isPostureBroken()) {
                    e.faceToward(player.getCenterX(), player.getCenterY()); // como com a IA: de frente para o herói
                }
                e.update(DT);
            }
            combat.update(DT, player, room, events);
            t += DT;
        }
        return new double[]{t, t > 0 ? committed / t : 0};
    }

    /** Todas as armas do catálogo. */
    public static List<Result> all(int upgrade) {
        List<Result> out = new ArrayList<>();
        for (String id : ItemCatalog.ids()) {
            if (ItemCatalog.create(id) instanceof Weapon) {
                out.add(measure(id, upgrade));
            }
        }
        return out;
    }

    public static void main(String[] args) throws IOException {
        int upgrade = args.length > 1 ? Integer.parseInt(args[1]) : 0;
        StringBuilder sb = new StringBuilder(
                "id,nome,categoria,raridade,ataque,intervalo,alcance,solo_s,solo_hab_s,grupo_s,blindado_s,"
                        + "quebra_s,comprometido\n");
        for (Result r : all(upgrade)) {
            sb.append(String.format(Locale.ROOT, "%s,\"%s\",%s,%s,%d,%.2f,%d,%.1f,%.1f,%.1f,%.1f,%.1f,%.2f%n",
                    r.id(), r.name(), r.category(), r.rarity(), r.attack(), r.cooldown(), r.reach(), r.solo(),
                    r.soloAbility(), r.group(), r.armored(), r.firstBreak(), r.committed()));
        }
        Files.writeString(Path.of(args[0]), sb.toString());
        System.out.print(sb);
    }
}
