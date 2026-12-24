package dungeonzero.items;

/**
 * Categorias de arma. Cada categoria define o comportamento do golpe; dano, recarga e alcance vêm de cada arma.
 * <ul>
 *   <li>{@code lateral}: largura lateral da área (pixels) em {@link HitboxShape#FRONT}/{@link HitboxShape#LINE},
 *       ou abertura (graus) em {@link HitboxShape#ARC};</li>
 *   <li>{@code swingSeconds}: janela em que o golpe acerta (o jogador fica comprometido com o golpe);</li>
 *   <li>{@code knockback}: empurrão aplicado ao inimigo atingido (respeita colisões e imunidade);</li>
 *   <li>{@code maxTargets}: quantos inimigos o mesmo golpe pode atingir (os mais próximos primeiro);</li>
 *   <li>{@code alternating}: golpes alternam o lado (lâminas duplas);</li>
 *   <li>{@code windupSeconds}: preparação antes do golpe acertar (armas pesadas avisam e se comprometem);</li>
 *   <li>{@code postureDamage}: pressão sobre a postura do inimigo por acerto;</li>
 *   <li>{@code interruptPower}: força para interromper a preparação de um inimigo (0 = não interrompe);</li>
 *   <li>{@code armorPierce}: fração da defesa do inimigo ignorada (armas de impacto contra protegidos).</li>
 * </ul>
 * Todos os valores de balanceamento das categorias ficam aqui; nenhuma categoria é só "mais dano".
 */
public enum WeaponCategory {
    DAGGER("Adaga", HitboxShape.FRONT, 26, 0.10, 8, 1, false, 0.00, 4, 0, 0.0),
    SWORD("Espada", HitboxShape.FRONT, 40, 0.15, 12, 3, false, 0.00, 8, 1, 0.0),
    SABER("Sabre", HitboxShape.FRONT, 34, 0.12, 10, 2, false, 0.00, 7, 1, 0.0),
    AXE("Machado", HitboxShape.ARC, 150, 0.24, 16, Integer.MAX_VALUE, false, 0.10, 16, 2, 0.25),
    SPEAR("Lança", HitboxShape.LINE, 18, 0.20, 10, 2, false, 0.04, 9, 1, 0.15), // 1.4: largura 14 → 18
    HAMMER("Martelo", HitboxShape.FRONT, 44, 0.28, 36, 3, false, 0.18, 28, 3, 0.50),
    SCYTHE("Foice", HitboxShape.ARC, 170, 0.24, 14, Integer.MAX_VALUE, false, 0.08, 12, 1, 0.0),
    DUAL_BLADES("Lâminas duplas", HitboxShape.FRONT, 24, 0.09, 6, 1, true, 0.00, 3, 0, 0.0),
    GREATSWORD("Espadão", HitboxShape.ARC, 120, 0.26, 22, 4, false, 0.16, 22, 2, 0.20),
    // 1.3: categorias novas
    /** Estocadas estreitas e precisas: ignoram parte da armadura, um alvo só. */
    RAPIER("Rapier", HitboxShape.LINE, 10, 0.11, 6, 1, false, 0.00, 6, 1, 0.30),
    /** Haste longa: varre em arco e, na sequência, estoca à distância. */
    HALBERD("Alabarda", HitboxShape.ARC, 140, 0.22, 14, 3, false, 0.08, 16, 2, 0.15),
    /** Bola com corrente: giro quase circular em volta do corpo, recuperação longa. */
    FLAIL("Mangual", HitboxShape.ARC, 300, 0.30, 18, Integer.MAX_VALUE, false, 0.14, 20, 2, 0.35),
    /** Socos encouraçados: alcance curto, sequências rápidas e muita postura no fim. */
    GAUNTLETS("Manoplas", HitboxShape.FRONT, 22, 0.08, 7, 1, true, 0.00, 9, 1, 0.20),
    /** Disparo à distância com virotes e recarga; o corpo a corpo fica para as outras armas. */
    CROSSBOW("Besta", HitboxShape.LINE, 12, 0.12, 10, 1, false, 0.10, 8, 1, 0.25);

    private final String displayName;
    private final HitboxShape shape;
    private final double lateral;
    private final double swingSeconds;
    private final double knockback;
    private final int maxTargets;
    private final boolean alternating;
    private final double windupSeconds;
    private final double postureDamage;
    private final int interruptPower;
    private final double armorPierce;

    WeaponCategory(String displayName, HitboxShape shape, double lateral, double swingSeconds, double knockback,
                   int maxTargets, boolean alternating, double windupSeconds, double postureDamage,
                   int interruptPower, double armorPierce) {
        this.displayName = displayName;
        this.shape = shape;
        this.lateral = lateral;
        this.swingSeconds = swingSeconds;
        this.knockback = knockback;
        this.maxTargets = maxTargets;
        this.alternating = alternating;
        this.windupSeconds = windupSeconds;
        this.postureDamage = postureDamage;
        this.interruptPower = interruptPower;
        this.armorPierce = armorPierce;
    }

    public double getWindupSeconds() {
        return windupSeconds;
    }

    public double getPostureDamage() {
        return postureDamage;
    }

    public int getInterruptPower() {
        return interruptPower;
    }

    public double getArmorPierce() {
        return armorPierce;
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

    // ---------- identidade além do golpe: mobilidade, defesa e ressonância ----------

    /** Multiplicador da velocidade de caminhada com a arma em mãos (leves soltam, pesadas prendem). */
    public double getMoveSpeedFactor() {
        return switch (this) {
            case DUAL_BLADES -> 1.10;
            case DAGGER -> 1.08;
            case SABER -> 1.04;
            case SWORD -> 1.0;
            case SPEAR -> 0.98;
            case SCYTHE -> 0.97;
            case AXE -> 0.95;
            case GREATSWORD -> 0.93;
            case HAMMER -> 0.92;
            case RAPIER -> 1.05;
            case GAUNTLETS -> 1.06;
            case HALBERD -> 0.95;
            case FLAIL -> 0.94;
            case CROSSBOW -> 0.97;
        };
    }

    /** Multiplicador da eficiência do bloqueio (lâminas longas aparam melhor; adagas quase não aparam). */
    public double getBlockFactor() {
        return switch (this) {
            case GREATSWORD -> 1.20;
            case SWORD -> 1.15;
            case SABER, HAMMER -> 1.10;
            case SPEAR -> 1.0;
            case AXE -> 0.95;
            case SCYTHE -> 0.90;
            case DAGGER -> 0.85;
            case DUAL_BLADES -> 0.80;
            case RAPIER, HALBERD -> 1.05;
            case GAUNTLETS -> 0.95;
            case FLAIL -> 0.85;
            case CROSSBOW -> 0.80;
        };
    }

    /** Arma de disparo: o golpe comum é um virote (sistema de projéteis do jogador e recarga). */
    public boolean isRanged() {
        return this == CROSSBOW;
    }

    /** Descrição curta da área atingida (comparação de armas). */
    public String describeTargets() {
        if (maxTargets == Integer.MAX_VALUE) {
            return "Atinge todos na área";
        }
        return maxTargets == 1 ? "Atinge 1 alvo" : "Atinge até " + maxTargets + " alvos";
    }
}
