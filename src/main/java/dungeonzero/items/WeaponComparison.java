package dungeonzero.items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Comparação lado a lado de duas armas (1.3): dano, velocidade, alcance, postura, perfuração de armadura e
 * habilidade da categoria (o efeito aparece na descrição). Cada linha diz se a nova arma melhora (+1), piora (−1) ou empata (0), para a tela
 * colorir a diferença.
 */
public final class WeaponComparison {

    /** Uma linha: rótulo, valor atual, valor novo e sentido da mudança. */
    public record Row(String label, String current, String candidate, int sign) {
    }

    private WeaponComparison() {
    }

    public static List<Row> compare(Weapon current, Weapon candidate) {
        List<Row> rows = new ArrayList<>();
        WeaponCategory cc = current == null ? null : current.getWeaponCategory();
        WeaponCategory nc = candidate.getWeaponCategory();
        rows.add(number("Dano", current == null ? 0 : current.getAttackBonus(), candidate.getAttackBonus(), "%d"));
        rows.add(decimal("Golpes/s", current == null ? 0 : current.getAttacksPerSecond(),
                candidate.getAttacksPerSecond()));
        rows.add(number("Alcance", current == null ? 0 : current.getReach(), candidate.getReach(), "%d px"));
        rows.add(decimal("Postura", cc == null ? 0 : cc.getPostureDamage(), nc.getPostureDamage()));
        rows.add(percent("Perfura", cc == null ? 0 : cc.getArmorPierce(), nc.getArmorPierce()));
        String curAbility = cc == null ? "—" : WeaponAbility.of(cc).getDisplayName();
        String newAbility = WeaponAbility.of(nc).getDisplayName();
        rows.add(new Row("Habilidade", curAbility, newAbility, 0));
        return rows;
    }

    private static Row number(String label, int now, int next, String fmt) {
        return new Row(label, String.format(Locale.ROOT, fmt, now), String.format(Locale.ROOT, fmt, next),
                Integer.compare(next, now));
    }

    private static Row decimal(String label, double now, double next) {
        int sign = Math.abs(next - now) < 0.005 ? 0 : next > now ? 1 : -1;
        return new Row(label, String.format(Locale.ROOT, "%.2f", now), String.format(Locale.ROOT, "%.2f", next),
                sign);
    }

    private static Row percent(String label, double now, double next) {
        int sign = Math.abs(next - now) < 0.005 ? 0 : next > now ? 1 : -1;
        return new Row(label, Math.round(now * 100) + "%", Math.round(next * 100) + "%", sign);
    }
}
