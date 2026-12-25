package dungeonzero.items;


import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Sequências de golpes por categoria de arma (1.3). Cada golpe da sequência muda de verdade alcance, abertura,
 * dano, postura, preparação e recuperação; o último fecha a sequência com uma recuperação maior.
 * <p>
 * Regras contra abuso: o próximo golpe só começa depois do intervalo do golpe atual (nada de cancelar um golpe em
 * outro), a janela para continuar a sequência é curta ({@link #WINDOW} s depois da recuperação) e esquivar, bloquear
 * ou receber dano recomeça a sequência. Os valores do primeiro golpe são os da própria arma (multiplicadores 1).
 */
public final class ComboSystem {

    /** Tempo, depois do fim da recuperação, para emendar o próximo golpe da sequência. */
    public static final double WINDOW = 0.45;

    private static final Map<WeaponCategory, List<ComboStep>> MOVESETS = new EnumMap<>(WeaponCategory.class);

    static {
        // nome, dano, alcance, abertura, forma, preparação extra, duração, recuperação, postura, empurrão, avanço, alvos
        MOVESETS.put(WeaponCategory.SWORD, List.of(
                step("Corte", 1.0, 1.0, 1.0, null, 0, 1.0, 1.0, 1.0, 1.0, 0, 0),
                step("Contracorte", 1.1, 1.05, 1.15, null, 0, 1.0, 1.0, 1.1, 1.0, 4, 0),
                step("Estocada final", 1.45, 1.2, 0.7, HitboxShape.LINE, 0.04, 1.1, 1.45, 1.6, 1.5, 10, 0)));
        MOVESETS.put(WeaponCategory.GREATSWORD, List.of(
                step("Varrida", 1.0, 1.0, 1.0, null, 0, 1.0, 1.0, 1.0, 1.0, 0, 0),
                step("Golpe descendente", 1.6, 1.1, 1.35, null, 0.10, 1.15, 1.55, 1.8, 1.6, 8, 0)));
        MOVESETS.put(WeaponCategory.DAGGER, List.of(
                step("Corte rápido", 1.0, 1.0, 1.0, null, 0, 1.0, 1.0, 1.0, 1.0, 0, 0),
                step("Corte reverso", 0.95, 1.0, 1.1, null, 0, 0.9, 0.9, 1.0, 1.0, 6, 0),
                step("Perfuração", 1.0, 1.1, 0.8, null, 0, 0.9, 0.9, 1.1, 1.0, 6, 0),
                step("Golpe de saída", 1.25, 1.15, 1.2, null, 0, 1.0, 1.35, 1.4, 1.6, 12, 0))); // 1.4: 1,35 → 1,25
        MOVESETS.put(WeaponCategory.DUAL_BLADES, List.of(
                step("Lâmina direita", 1.0, 1.0, 1.0, null, 0, 1.0, 1.0, 1.0, 1.0, 0, 0),
                step("Lâmina esquerda", 0.95, 1.0, 1.0, null, 0, 0.9, 0.9, 1.0, 1.0, 3, 0),
                step("Tesoura", 1.0, 1.0, 1.3, null, 0, 0.9, 0.9, 1.0, 1.0, 3, 2),
                step("Lâmina direita", 1.0, 1.0, 1.0, null, 0, 0.9, 0.9, 1.0, 1.0, 3, 0),
                step("Redemoinho", 1.2, 1.0, 1.0, HitboxShape.ARC, 0, 1.2, 1.5, 1.3, 1.3, 0, 4))); // 1.4: 1,3 → 1,2
        MOVESETS.put(WeaponCategory.SABER, List.of(
                step("Corte", 1.0, 1.0, 1.0, null, 0, 1.0, 1.0, 1.0, 1.0, 0, 0),
                step("Corte cruzado", 1.05, 1.05, 1.2, null, 0, 0.95, 0.95, 1.05, 1.0, 4, 0),
                // 1.4.4 (§5): o golpe final do Sabre é um talho curvo em arco de 150° (até 3 alvos) — antes uma cópia
                // estreita do golpe final da Espada (a auditoria mostrou o par mais parecido das 14 categorias). Mesmo
                // dano, mesma postura, mesmo avanço: muda a geometria, não os números.
                step("Talho", 1.25, 1.1, 150 / 360.0, HitboxShape.ARC, 0, 1.05, 1.4, 1.3, 1.3, 8, 3))); // 1.4: 1,35 → 1,25
        MOVESETS.put(WeaponCategory.AXE, List.of(
                step("Talho", 1.0, 1.0, 1.0, null, 0, 1.0, 1.0, 1.0, 1.0, 0, 0),
                step("Machadada", 1.5, 1.05, 0.55, HitboxShape.FRONT, 0.08, 1.1, 1.35, 1.6, 1.4, 6, 1))); // 1.4: recuperação 1,5 → 1,35
        MOVESETS.put(WeaponCategory.HAMMER, List.of(
                step("Pancada", 1.0, 1.0, 1.0, null, 0, 1.0, 1.0, 1.0, 1.0, 0, 0),
                step("Esmagamento", 1.65, 0.9, 1.0, HitboxShape.ARC, 0.12, 1.2, 1.6, 1.9, 1.8, 0, 0)));
        MOVESETS.put(WeaponCategory.SPEAR, List.of(
                step("Estocada", 1.0, 1.0, 1.0, null, 0, 1.0, 1.0, 1.0, 1.0, 0, 0),
                step("Estocada dupla", 1.0, 1.1, 1.0, null, 0, 0.95, 0.95, 1.0, 1.0, 4, 0),
                step("Estocada longa", 1.35, 1.3, 1.0, null, 0.04, 1.1, 1.4, 1.4, 1.6, 10, 3)));
        MOVESETS.put(WeaponCategory.SCYTHE, List.of(
                step("Ceifa", 1.0, 1.0, 1.0, null, 0, 1.0, 1.0, 1.0, 1.0, 0, 0),
                step("Ceifa reversa", 1.3, 1.1, 1.25, null, 0.04, 1.15, 1.45, 1.3, 1.3, 0, 0)));
        MOVESETS.put(WeaponCategory.RAPIER, List.of(
                step("Estocada", 1.0, 1.0, 1.0, null, 0, 1.0, 1.0, 1.0, 1.0, 0, 0),
                step("Finta", 0.9, 1.05, 1.0, null, 0, 0.85, 0.85, 0.9, 0.8, 6, 0),
                step("Estocada precisa", 1.55, 1.15, 0.8, null, 0.03, 1.0, 1.35, 1.2, 1.0, 10, 0)));
        MOVESETS.put(WeaponCategory.HALBERD, List.of(
                step("Varredura", 1.0, 1.0, 1.0, null, 0, 1.0, 1.0, 1.0, 1.0, 0, 0),
                step("Estocada da haste", 1.4, 1.35, 1.0, HitboxShape.LINE, 0.04, 1.0, 1.45, 1.4, 1.6, 8, 2)));
        MOVESETS.put(WeaponCategory.FLAIL, List.of(
                step("Giro", 1.0, 1.0, 1.0, null, 0, 1.0, 1.0, 1.0, 1.0, 0, 0),
                step("Giro completo", 1.35, 1.2, 1.2, null, 0.06, 1.2, 1.7, 1.5, 1.6, 0, 0)));
        MOVESETS.put(WeaponCategory.GAUNTLETS, List.of(
                step("Direto", 1.0, 1.0, 1.0, null, 0, 1.0, 1.0, 1.0, 1.0, 0, 0),
                step("Cruzado", 1.0, 1.0, 1.0, null, 0, 0.9, 1.0, 1.0, 1.0, 4, 0),
                step("Gancho", 1.05, 1.0, 1.2, null, 0, 0.9, 1.0, 1.15, 1.0, 4, 0),
                // 1.4: recuperação dos golpes do meio 0,9 → 1,0; golpe final 1,5 → 1,35 e postura 2,0 → 1,7
                step("Martelo de punho", 1.35, 1.1, 1.3, null, 0.05, 1.1, 1.45, 1.7, 1.8, 8, 2)));
        MOVESETS.put(WeaponCategory.CROSSBOW, List.of(
                step("Disparo", 1.0, 1.0, 1.0, null, 0, 1.0, 1.0, 1.0, 1.0, 0, 0)));
    }

    private ComboSystem() {
    }

    private static ComboStep step(String name, double damage, double reach, double width, HitboxShape shape,
                                  double extraWindup, double duration, double recovery, double posture,
                                  double knockback, double lunge, int maxTargets) {
        return new ComboStep(name, damage, reach, width, shape, extraWindup, duration, recovery, posture, knockback,
                lunge, maxTargets);
    }

    /** Sequência da categoria (sempre ao menos um golpe). */
    public static List<ComboStep> moveset(WeaponCategory category) {
        return MOVESETS.getOrDefault(category, MOVESETS.get(WeaponCategory.SWORD));
    }

    /** Tamanho da sequência da categoria. */
    public static int length(WeaponCategory category) {
        return moveset(category).size();
    }

    /**
     * Índice do próximo golpe: continua a sequência se a janela ainda está aberta, senão recomeça.
     *
     * @param lastIndex índice do último golpe dado (-1 se nenhum)
     */
    public static int nextIndex(WeaponCategory category, int lastIndex, boolean windowOpen) {
        if (!windowOpen || lastIndex < 0) {
            return 0;
        }
        return (lastIndex + 1) % length(category);
    }

    /**
     * Um golpe da sequência (multiplicadores sobre os valores da arma).
     *
     * @param shape      forma própria do golpe (null = a da categoria)
     * @param lunge      avanço do corpo durante o golpe (px; mobilidade durante o ataque)
     * @param maxTargets alvos próprios do golpe (0 = os da categoria)
     */
    public record ComboStep(String name, double damage, double reach, double width, HitboxShape shape,
                            double extraWindup, double duration, double recovery, double posture, double knockback,
                            double lunge, int maxTargets) {
    }
}
