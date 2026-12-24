package dungeonzero.ui;

import dungeonzero.items.WeaponCategory;

/**
 * Pose do herói num quadro (1.3): ângulo e distância da arma na mão, deslocamento e "amassado" do corpo. Cálculo
 * puro (sem desenho), a partir do estado visível do herói, para cada categoria ter um movimento com peso próprio:
 * adaga estoca rápido e curto, martelo ergue devagar e desce com o corpo inteiro, alabarda varre longe, mangual
 * gira, manoplas socam alternando as mãos, besta mira e recua.
 * <p>
 * Ângulos em graus na tela (0 = direita, 90 = baixo), relativos ao mundo; a direção do golpe entra como
 * {@code facing}. O corpo é desenhado deslocado por (bodyDx, bodyDy) e escalado por (scaleX, scaleY) a partir dos
 * pés.
 */
public record HeroPose(double weaponAngle, double weaponDist, double bodyDx, double bodyDy, double scaleX,
                       double scaleY, boolean weaponVisible, double weaponScale) {

    /** Estado visível do herói usado na pose. */
    public record Input(WeaponCategory category, double facingAngle, boolean windup, double windupProgress,
                        boolean striking, double strikeProgress, int comboIndex, boolean leftHand,
                        boolean moving, double time, boolean blocking, boolean dodging, double dodgeProgress,
                        boolean hurt, boolean alive, boolean reloading, boolean ability, double abilityTime) {
    }

    public static HeroPose of(Input in) {
        WeaponCategory c = in.category() == null ? WeaponCategory.SWORD : in.category();
        double f = in.facingAngle();
        double scale = weaponScale(c);
        if (!in.alive()) {
            return new HeroPose(f + 170, 14, 0, 2, 1.08, 0.55, true, scale); // caído, arma no chão
        }
        if (in.dodging()) {
            double p = in.dodgeProgress();
            double squash = 1 - 0.22 * Math.sin(Math.PI * p);
            return new HeroPose(f + 110, 6, 0, 0, 1 + (1 - squash) * 0.6, squash, false, scale); // rolamento
        }
        double fx = Math.cos(Math.toRadians(f));
        double fy = Math.sin(Math.toRadians(f));
        if (in.hurt()) {
            return new HeroPose(f + 120, 7, -fx * 2, -fy * 2 - 1, 0.96, 1.04, true, scale); // recuo do impacto
        }
        if (in.blocking()) {
            return new HeroPose(f + (c.isRanged() ? 20 : -80), 7, -fx, -fy, 1.02, 0.97, true, scale);
        }
        if (in.windup()) {
            return windup(c, f, fx, fy, ease(in.windupProgress()), scale, in);
        }
        if (in.striking() || in.ability()) {
            double p = in.ability() ? Math.min(1, in.abilityTime() / 0.35) : in.strikeProgress();
            return strike(c, f, fx, fy, p, scale, in);
        }
        if (c == WeaponCategory.CROSSBOW && in.reloading()) {
            double bob = Math.sin(in.time() * 10) * 6;
            return new HeroPose(f + 60 + bob, 5, 0, 0, 1, 1, true, scale); // inclinada, carregando o virote
        }
        double bob = in.moving() ? Math.abs(Math.sin(in.time() * 9)) : 0;
        double sway = in.moving() ? Math.sin(in.time() * 9) * 8 : Math.sin(in.time() * 2) * 3;
        double rest = c.isRanged() ? f + 25 : f + 105;
        return new HeroPose(rest + sway, 8, 0, -bob, 1, 1 + (in.moving() ? 0 : 0.01 * Math.sin(in.time() * 2)),
                true, scale);
    }

    /** Preparação: quanto mais pesada a arma, mais para trás e mais o corpo estica. */
    private static HeroPose windup(WeaponCategory c, double f, double fx, double fy, double p, double scale,
                                   Input in) {
        return switch (c) {
            case HAMMER -> new HeroPose(f - 160 * p, 9 + 3 * p, -fx * 3 * p, -fy * 3 * p - 2 * p, 1 - 0.05 * p,
                    1 + 0.08 * p, true, scale);
            case GREATSWORD -> new HeroPose(f - 120 * p, 10, -fx * 2 * p, -fy * 2 * p, 1 + 0.05 * p, 1 + 0.03 * p,
                    true, scale);
            case AXE -> new HeroPose(f - 130 * p, 9, -fx * 2 * p, -fy * 2 * p - p, 1, 1 + 0.05 * p, true, scale);
            case HALBERD -> new HeroPose(f + 150 * p, 11, -fx * 3 * p, -fy * 3 * p, 1, 1 + 0.04 * p, true, scale);
            case FLAIL -> new HeroPose(f + 360 * p * 1.5, 12 + 4 * p, 0, 0, 1, 1, true, scale); // gira antes
            case SPEAR, RAPIER -> new HeroPose(f, 2 - 4 * p, -fx * 3 * p, -fy * 3 * p, 1, 1, true, scale);
            case CROSSBOW -> new HeroPose(f, 6, -fx * p, -fy * p, 1, 1, true, scale);
            case SCYTHE -> new HeroPose(f + 120 * p, 12, -fx * 2 * p, -fy * 2 * p, 1, 1 + 0.03 * p, true, scale);
            default -> new HeroPose(f - 60 * p, 8, -fx * p, -fy * p, 1, 1, true, scale);
        };
    }

    /** Golpe: arco, estocada, giro ou soco, com avanço e "peso" do corpo no impacto. */
    private static HeroPose strike(WeaponCategory c, double f, double fx, double fy, double p, double scale,
                                   Input in) {
        double impact = Math.sin(Math.PI * Math.min(1, p * 1.4)); // pico no começo do acerto
        int step = in.comboIndex();
        double side = step % 2 == 0 ? 1 : -1; // golpes da sequência alternam o lado
        return switch (c) {
            case DAGGER -> new HeroPose(f + side * 8, 4 + 12 * jab(p), fx * 3 * jab(p), fy * 3 * jab(p), 1, 1, true,
                    scale);
            case DUAL_BLADES -> {
                double hand = in.leftHand() ? -1 : 1;
                yield new HeroPose(f + hand * (45 - 90 * ease(p)), 9, fx * 2 * impact, fy * 2 * impact, 1, 1, true,
                        scale);
            }
            case GAUNTLETS -> {
                double hand = in.leftHand() ? -1 : 1;
                yield new HeroPose(f + hand * 12, 3 + 11 * jab(p), fx * 3 * jab(p), fy * 3 * jab(p) - impact,
                        1 + 0.03 * impact, 1 - 0.03 * impact, true, scale);
            }
            case RAPIER -> new HeroPose(f, 4 + 16 * jab(p), fx * 4 * jab(p), fy * 4 * jab(p), 1 + 0.04 * jab(p),
                    1 - 0.03 * jab(p), true, scale);
            case SPEAR -> new HeroPose(f, 2 + 20 * jab(p), fx * 4 * jab(p), fy * 4 * jab(p), 1, 1, true, scale);
            case CROSSBOW -> new HeroPose(f - 8 * impact, 6 - 4 * impact, -fx * 2 * impact, -fy * 2 * impact, 1, 1,
                    true, scale); // recuo do disparo
            case HAMMER -> new HeroPose(f - 160 + 175 * ease(Math.min(1, p * 2.2)), 12, fx * 4 * impact,
                    fy * 4 * impact + 2 * impact, 1 + 0.12 * impact, 1 - 0.12 * impact, true, scale); // desce e amassa
            case AXE -> new HeroPose(f - 130 + 150 * ease(Math.min(1, p * 2)), 11, fx * 3 * impact,
                    fy * 3 * impact + impact, 1 + 0.08 * impact, 1 - 0.08 * impact, true, scale);
            case GREATSWORD -> new HeroPose(f + side * (-110 + 220 * ease(p)), 12, fx * 3 * impact, fy * 3 * impact,
                    1 + 0.06 * impact, 1 - 0.05 * impact, true, scale);
            case HALBERD -> new HeroPose(f + 150 - 200 * ease(p), 14 + 4 * impact, fx * 5 * impact,
                    fy * 5 * impact, 1 + 0.05 * impact, 1 - 0.05 * impact, true, scale);
            case SCYTHE -> new HeroPose(f + 120 - 240 * ease(p), 14, fx * 2 * impact, fy * 2 * impact, 1, 1, true,
                    scale); // ceifa ao contrário
            case FLAIL -> new HeroPose(f + 540 + 720 * p, 16 + 2 * impact, 0, -impact, 1, 1, true, scale);
            case SABER -> new HeroPose(f + side * (-80 + 140 * ease(Math.min(1, p * 1.3))), 10, fx * 3 * impact,
                    fy * 3 * impact, 1, 1, true, scale);
            case SWORD -> new HeroPose(f + side * (-70 + 140 * ease(p)), 10, fx * 2 * impact, fy * 2 * impact, 1, 1,
                    true, scale);
        };
    }

    /** Estocada: avança rápido e volta. */
    static double jab(double p) {
        return p < 0.35 ? ease(p / 0.35) : 1 - 0.6 * ease((p - 0.35) / 0.65);
    }

    static double ease(double t) {
        double x = Math.max(0, Math.min(1, t));
        return x * x * (3 - 2 * x);
    }

    /** Tamanho da arma na mão em relação ao ícone de 16 px. */
    public static double weaponScale(WeaponCategory c) {
        return switch (c) {
            case DAGGER, DUAL_BLADES, GAUNTLETS -> 1.1;
            case HAMMER, GREATSWORD, HALBERD, SCYTHE -> 1.9;
            case SPEAR, AXE, FLAIL -> 1.7;
            default -> 1.5;
        };
    }
}
