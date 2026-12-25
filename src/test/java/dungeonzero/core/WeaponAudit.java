package dungeonzero.core;

import dungeonzero.combat.WeaponResonance;
import dungeonzero.combat.ResonanceType;
import dungeonzero.items.HitboxShape;
import dungeonzero.items.Item;
import dungeonzero.items.ItemCatalog;
import dungeonzero.items.Rarity;
import dungeonzero.items.Weapon;
import dungeonzero.items.WeaponAbility;
import dungeonzero.items.WeaponCategory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Auditoria das 14 categorias de arma (1.4.4, §5) — ferramenta de desenvolvimento (fica fora do jogo).
 *
 * <p>Monta, para cada categoria, um perfil com o que o jogo usa de fato: dano por segundo relativo (arma da categoria
 * contra a mediana das armas da mesma raridade), alcance relativo, cobertura da área (forma × largura × alcance ×
 * alvos), comprometimento (preparação + janela do golpe), empurrão, postura por segundo, interrupção, perfuração,
 * passo, bloqueio, a habilidade [F] (recarga, dano somado, postura somada, abertura, avanço, aparo/invulnerável) e a
 * afinidade de ressonância. Cada traço é padronizado (média 0, desvio 1) entre as 14 categorias e a distância entre
 * duas categorias é a distância euclidiana nesses traços. Duas categorias muito perto em TODOS os traços jogam igual:
 * candidatas a redundância, que depois precisam ser confirmadas em jogo (arena de armas).</p>
 *
 * <p>Uso: {@code WeaponAudit saida.md [saida.csv]}</p>
 */
public final class WeaponAudit {

    private WeaponAudit() {
    }

    static final String[] TRAITS = {"dps_rel", "alcance_rel", "cobertura", "comprometimento", "empurrao",
            "postura_s", "interrupcao", "perfuracao", "passo", "bloqueio", "hab_recarga", "hab_dano", "hab_postura",
            "hab_abertura", "hab_avanco", "hab_defesa", "res_azul", "res_vermelho", "res_cinza", "combo_golpes",
            "cobertura_final"};

    record Profile(WeaponCategory category, int weapons, double[] raw) {
    }

    static List<Weapon> weapons() {
        List<Weapon> out = new ArrayList<>();
        for (String id : ItemCatalog.ids()) {
            Item item = ItemCatalog.create(id);
            if (item instanceof Weapon w) {
                out.add(w);
            }
        }
        return out;
    }

    static double median(List<Double> v) {
        List<Double> s = new ArrayList<>(v);
        s.sort(Double::compare);
        return s.isEmpty() ? 0 : s.get(s.size() / 2);
    }

    /** Área aproximada (px²) que um golpe cobre: frente = largura × alcance, arco = setor, linha = largura × alcance. */
    static double area(HitboxShape shape, double lateral, double reach) {
        return switch (shape) {
            case ARC -> Math.PI * reach * reach * Math.min(360, lateral) / 360.0;
            case FRONT, LINE -> lateral * reach;
            default -> lateral * reach;
        };
    }

    static Map<WeaponCategory, Profile> profiles() {
        List<Weapon> all = weapons();
        Map<Rarity, List<Double>> dpsByRarity = new EnumMap<>(Rarity.class);
        Map<Rarity, List<Double>> reachByRarity = new EnumMap<>(Rarity.class);
        for (Weapon w : all) {
            dpsByRarity.computeIfAbsent(w.getRarity(), k -> new ArrayList<>()).add(w.getAttackBonus() / w.getCooldown());
            reachByRarity.computeIfAbsent(w.getRarity(), k -> new ArrayList<>()).add((double) w.getReach());
        }
        Map<WeaponCategory, Profile> out = new LinkedHashMap<>();
        for (WeaponCategory c : WeaponCategory.values()) {
            List<Double> dps = new ArrayList<>();
            List<Double> reach = new ArrayList<>();
            List<Double> cooldown = new ArrayList<>();
            int n = 0;
            for (Weapon w : all) {
                if (w.getWeaponCategory() != c) {
                    continue;
                }
                n++;
                dps.add((w.getAttackBonus() / w.getCooldown()) / median(dpsByRarity.get(w.getRarity())));
                reach.add(w.getReach() / median(reachByRarity.get(w.getRarity())));
                cooldown.add(w.getCooldown());
            }
            double reachPx = 50 * median(reach);
            double targets = Math.min(4, c.getMaxTargets());
            WeaponAbility a = WeaponAbility.of(c);
            double abDamage = 0;
            double abPosture = 0;
            double abAngle = 0;
            for (WeaponAbility.Strike s : a.getStrikes()) {
                abDamage += s.damage() * Math.min(3, Math.max(1, s.maxTargets() == 0 ? 3 : s.maxTargets()));
                abPosture += s.posture();
                abAngle = Math.max(abAngle, s.shape() == HitboxShape.ARC ? s.width() : s.width() / 4.0);
            }
            if (a.getParryWindow() > 0) {
                abDamage += a.getRiposteMultiplier();
            }
            // 1.4.4: a sequência inteira também conta (antes só o primeiro golpe): tamanho e área do golpe final
            java.util.List<dungeonzero.items.ComboSystem.ComboStep> combo = dungeonzero.items.ComboSystem.moveset(c);
            dungeonzero.items.ComboSystem.ComboStep last = combo.get(combo.size() - 1);
            dungeonzero.combat.Attack finisher = new dungeonzero.combat.Attack(dungeonzero.entities.Direction.RIGHT, c,
                    reachPx * last.reach(), false, last);
            double finisherTargets = Math.min(4, finisher.getMaxTargets());
            ResonanceType aff = WeaponResonance.affinity(c);
            double[] raw = {
                    median(dps),
                    median(reach),
                    Math.log(1 + area(c.getShape(), c.getLateral(), reachPx) * targets),
                    c.getWindupSeconds() + c.getSwingSeconds(),
                    c.getKnockback(),
                    c.getPostureDamage() / median(cooldown),
                    c.getInterruptPower(),
                    c.getArmorPierce(),
                    c.getMoveSpeedFactor(),
                    c.getBlockFactor(),
                    a.getCooldown(),
                    abDamage,
                    abPosture,
                    abAngle,
                    Math.abs(a.getDash()) / 40.0,
                    (a.isDashInvulnerable() ? 1 : 0) + (a.getParryWindow() > 0 ? 1 : 0) + (a.getDash() < 0 ? 0.5 : 0),
                    aff == ResonanceType.BLUE ? 1 : aff == null ? 0.33 : 0,
                    aff == ResonanceType.RED ? 1 : aff == null ? 0.33 : 0,
                    aff == ResonanceType.GRAY ? 1 : aff == null ? 0.33 : 0,
                    combo.size(),
                    Math.log(1 + area(finisher.getShape(), finisher.getLateral(), finisher.getReach()) * finisherTargets)};
            out.put(c, new Profile(c, n, raw));
        }
        return out;
    }

    /** Traços padronizados (média 0, desvio 1 entre as 14 categorias). */
    static Map<WeaponCategory, double[]> standardized(Map<WeaponCategory, Profile> p) {
        int k = TRAITS.length;
        double[] mean = new double[k];
        double[] sd = new double[k];
        for (Profile pr : p.values()) {
            for (int i = 0; i < k; i++) {
                mean[i] += pr.raw()[i] / p.size();
            }
        }
        for (Profile pr : p.values()) {
            for (int i = 0; i < k; i++) {
                sd[i] += Math.pow(pr.raw()[i] - mean[i], 2) / p.size();
            }
        }
        Map<WeaponCategory, double[]> out = new LinkedHashMap<>();
        for (Profile pr : p.values()) {
            double[] z = new double[k];
            for (int i = 0; i < k; i++) {
                z[i] = sd[i] < 1e-12 ? 0 : (pr.raw()[i] - mean[i]) / Math.sqrt(sd[i]);
            }
            out.put(pr.category(), z);
        }
        return out;
    }

    static double distance(double[] a, double[] b) {
        double d = 0;
        for (int i = 0; i < a.length; i++) {
            d += (a[i] - b[i]) * (a[i] - b[i]);
        }
        return Math.sqrt(d);
    }

    /** Pares de categorias em ordem de semelhança (mais perto primeiro). */
    static List<Object[]> pairs(Map<WeaponCategory, double[]> z) {
        List<Object[]> out = new ArrayList<>();
        WeaponCategory[] cs = z.keySet().toArray(new WeaponCategory[0]);
        for (int i = 0; i < cs.length; i++) {
            for (int j = i + 1; j < cs.length; j++) {
                out.add(new Object[]{cs[i], cs[j], distance(z.get(cs[i]), z.get(cs[j]))});
            }
        }
        out.sort((x, y) -> Double.compare((double) x[2], (double) y[2]));
        return out;
    }

    public static void main(String[] args) throws IOException {
        Map<WeaponCategory, Profile> p = profiles();
        Map<WeaponCategory, double[]> z = standardized(p);
        List<Object[]> pairs = pairs(z);
        double medianPair = (double) pairs.get(pairs.size() / 2)[2];
        StringBuilder md = new StringBuilder("# Auditoria das 14 categorias (1.4.4)\n\n| Categoria | armas | ")
                .append(String.join(" | ", TRAITS)).append(" |\n|---|---|");
        for (int i = 0; i < TRAITS.length; i++) {
            md.append("---|");
        }
        md.append('\n');
        StringBuilder csv = new StringBuilder("categoria,armas," + String.join(",", TRAITS) + "\n");
        for (Profile pr : p.values()) {
            md.append("| ").append(pr.category().getDisplayName()).append(" | ").append(pr.weapons()).append(" | ");
            csv.append(pr.category()).append(',').append(pr.weapons());
            for (double v : pr.raw()) {
                md.append(String.format(Locale.ROOT, "%.2f", v)).append(" | ");
                csv.append(',').append(String.format(Locale.ROOT, "%.4f", v));
            }
            md.append('\n');
            csv.append('\n');
        }
        md.append("\nDistância mediana entre pares: ").append(String.format(Locale.ROOT, "%.2f", medianPair))
                .append("\n\n| Par | distância | × mediana | vizinho mais perto de ambos? |\n|---|---|---|---|\n");
        for (int i = 0; i < pairs.size(); i++) {
            Object[] x = pairs.get(i);
            WeaponCategory a = (WeaponCategory) x[0];
            WeaponCategory b = (WeaponCategory) x[1];
            boolean mutual = nearest(pairs, a) == b && nearest(pairs, b) == a;
            if (i < 12) {
                md.append("| ").append(a.getDisplayName()).append(" × ").append(b.getDisplayName()).append(" | ")
                        .append(String.format(Locale.ROOT, "%.2f", (double) x[2])).append(" | ")
                        .append(String.format(Locale.ROOT, "%.2f", (double) x[2] / medianPair)).append(" | ")
                        .append(mutual ? "sim" : "não").append(" |\n");
            }
        }
        System.out.print(md);
        Files.writeString(Path.of(args[0]), md.toString(), StandardCharsets.UTF_8);
        if (args.length > 1) {
            Files.writeString(Path.of(args[1]), csv.toString(), StandardCharsets.UTF_8);
        }
    }

    static WeaponCategory nearest(List<Object[]> pairs, WeaponCategory c) {
        for (Object[] x : pairs) {
            if (x[0] == c) {
                return (WeaponCategory) x[1];
            }
            if (x[1] == c) {
                return (WeaponCategory) x[0];
            }
        }
        return null;
    }
}
