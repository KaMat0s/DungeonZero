package dungeonzero.items;

/**
 * Categorias de arma. Cada categoria define o comportamento do golpe; dano, recarga e alcance vêm de cada arma.
 * <ul>
 *   <li>{@code lateral}: largura lateral da área (pixels) em {@link HitboxShape#FRONT}/{@link HitboxShape#LINE},
 *       ou abertura (graus) em {@link HitboxShape#ARC};</li>
 *   <li>{@code swingSeconds}: janela em que o golpe acerta (o jogador fica comprometido com o golpe);</li>
 *   <li>{@code knockback}: empurrão aplicado ao inimigo atingido (respeita colisões e imunidade);</li>
 *   <li>{@code maxTargets}: quantos inimigos o mesmo golpe pode atingir (os mais próximos primeiro);</li>
 *   <li>{@code alternating}: golpes alternam o lado (lâminas duplas).</li>
 * </ul>
 * Todos os valores de balanceamento das categorias ficam aqui.
 */
public enum WeaponCategory {
    DAGGER("Adaga", HitboxShape.FRONT, 26, 0.10, 8, 1, false),
    SWORD("Espada", HitboxShape.FRONT, 40, 0.15, 12, 3, false),
    SABER("Sabre", HitboxShape.FRONT, 34, 0.12, 10, 2, false),
    AXE("Machado", HitboxShape.ARC, 150, 0.24, 16, Integer.MAX_VALUE, false),
    SPEAR("Lança", HitboxShape.LINE, 14, 0.20, 10, 2, false),
    HAMMER("Martelo", HitboxShape.FRONT, 44, 0.28, 36, 3, false),
    SCYTHE("Foice", HitboxShape.ARC, 170, 0.24, 14, Integer.MAX_VALUE, false),
    DUAL_BLADES("Lâminas duplas", HitboxShape.FRONT, 24, 0.09, 6, 1, true);

    private final String displayName;
    private final HitboxShape shape;
    private final double lateral;
    private final double swingSeconds;
    private final double knockback;
    private final int maxTargets;
    private final boolean alternating;

    WeaponCategory(String displayName, HitboxShape shape, double lateral, double swingSeconds, double knockback,
                   int maxTargets, boolean alternating) {
        this.displayName = displayName;
        this.shape = shape;
        this.lateral = lateral;
        this.swingSeconds = swingSeconds;
        this.knockback = knockback;
        this.maxTargets = maxTargets;
        this.alternating = alternating;
    }

    public String getDisplayName() {
        return displayName;
    }

    public HitboxShape getShape() {
        return shape;
    }

    public double getLateral() {
        return lateral;
    }

    public double getSwingSeconds() {
        return swingSeconds;
    }

    public double getKnockback() {
        return knockback;
    }

    public int getMaxTargets() {
        return maxTargets;
    }

    public boolean isMultiTarget() {
        return maxTargets > 1;
    }

    public boolean isAlternating() {
        return alternating;
    }

    /** Descrição curta da área atingida (comparação de armas). */
    public String describeTargets() {
        if (maxTargets == Integer.MAX_VALUE) {
            return "Atinge todos na área";
        }
        return maxTargets == 1 ? "Atinge 1 alvo" : "Atinge até " + maxTargets + " alvos";
    }
}
