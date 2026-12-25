package dungeonzero.ui;

import dungeonzero.entities.Direction;
import dungeonzero.entities.Player;
import dungeonzero.items.WeaponCategory;
import dungeonzero.utils.GameConfig;

/**
 * Escolhe o clipe e o quadro do herói "Modelo D" (1.4.1) pela situação real do jogo, quadro a quadro.
 * <p>
 * Prioridade: morte &gt; esquiva &gt; dano &gt; habilidade da arma &gt; golpe (preparação, golpe A/B ou
 * contra-ataque) &gt; bloqueio perfeito &gt; bloqueio &gt; poção &gt; Ressonância &gt; recuperação &gt; recarga da besta
 * &gt; corrida/caminhada &gt; parado. O golpe usa os quadros da categoria da arma (14 categorias); o quadro do
 * impacto coincide com a janela de acerto, porque é escolhido pelo próprio progresso do golpe.
 */
public final class HeroAnimator {

    /** Clipe e índice do quadro. */
    public record Pick(String clip, int index) {
    }

    public static final double DEATH_FRAME_SECONDS = 0.16;
    public static final double WALK_FRAME_SECONDS = 0.14;
    public static final double RUN_FRAME_SECONDS = 0.07; // 1.4.3: 6 quadros próprios (ciclo de 0,42 s)
    /** Quadros dos clipes direcionais da 1.4.3 (corrida, queda, poção e ressonância). */
    public static final int RUN_FRAMES = 6;
    public static final int DEATH_FRAMES = 4;
    public static final int POSE_FRAMES = 3;
    public static final double IDLE_FRAME_SECONDS = 0.55;
    /** A partir desta razão de velocidade o herói corre (bônus de movimento). */
    public static final double RUN_SPEED_RATIO = 1.15;
    public static final double SPECIAL_SECONDS = 0.35;

    private HeroAnimator() {
    }

    /** Grupo de pose da arma: uma mão, duas lâminas, pesada (duas mãos), manoplas ou besta. */
    public static String group(WeaponCategory c) {
        if (c == null) {
            return "one";
        }
        return switch (c) {
            case DUAL_BLADES -> "dual";
            case GREATSWORD, HAMMER, HALBERD, SCYTHE, SPEAR -> "heavy";
            case GAUNTLETS -> "fist";
            case CROSSBOW -> "bow";
            default -> "one";
        };
    }

    /** Armas que usam a preparação pesada (mais carregada). */
    public static boolean heavy(WeaponCategory c) {
        return switch (c) {
            case HAMMER, GREATSWORD, FLAIL, AXE, HALBERD, SCYTHE -> true;
            default -> false;
        };
    }

    public static String view(Direction d) {
        return d == null ? "down" : d.getSpriteKey();
    }

    static int frameOf(double progress, int frames) {
        return Math.max(0, Math.min(frames - 1, (int) Math.floor(progress * frames)));
    }

    /**
     * @param deadSeconds segundos desde que o herói caiu (só com ele morto)
     * @param time        relógio da renderização (respiração do parado)
     */
    public static Pick pick(Player p, double deadSeconds, double time) {
        WeaponCategory c = p.getWeaponCategory() == null ? WeaponCategory.SWORD : p.getWeaponCategory();
        String g = group(c);
        boolean attacking = p.isSwinging() || p.isUsingAbility();
        String v = view(attacking ? p.getAttackDirection() : p.getFacing());
        if (!p.isAlive()) {
            return new Pick("death." + v, (int) Math.min(DEATH_FRAMES - 1, Math.max(0, deadSeconds) / DEATH_FRAME_SECONDS));
        }
        if (p.isDodging()) {
            return new Pick("dodge." + v, frameOf(p.getDodgeElapsed() / GameConfig.DODGE_DURATION, 4));
        }
        if (p.isHurtPose()) {
            return new Pick("hurt." + g + "." + v, frameOf(p.getHurtPoseProgress(), 2));
        }
        if (p.isUsingAbility()) {
            return new Pick("spc." + c.name() + "." + v, frameOf(p.getAbilityElapsed() / SPECIAL_SECONDS, 4));
        }
        if (p.isSwinging()) {
            if (p.isAttackWindingUp()) {
                String part = heavy(c) ? "heavy" : "windup";
                return new Pick("atk." + c.name() + "." + v + "." + part, frameOf(p.getWindupProgress(), 2));
            }
            if (p.isCounterStrike()) {
                return new Pick("counter." + g + "." + v, frameOf(p.getAttackProgress(), 3));
            }
            boolean b = p.getComboIndex() % 2 == 1;
            if (c == WeaponCategory.DUAL_BLADES || c == WeaponCategory.GAUNTLETS) {
                b = p.isLeftHandStrike();
            }
            return new Pick("atk." + c.name() + "." + v + (b ? ".strikeB" : ".strikeA"),
                    frameOf(p.getAttackProgress(), 3));
        }
        if (p.isParryPose()) {
            return new Pick("parry." + g + "." + v, frameOf(p.getParryPoseProgress(), 2));
        }
        if (p.isBlocking()) {
            return new Pick("block." + g + "." + v, p.getBlockTime() < 0.08 ? 0 : 1);
        }
        if (p.isPotionPose()) {
            return new Pick("potion." + v, frameOf(p.getPotionPoseProgress(), POSE_FRAMES));
        }
        if (p.isCastPose()) {
            return new Pick("cast." + v, frameOf(p.getCastPoseProgress(), POSE_FRAMES));
        }
        if (p.isRecoveryPose()) {
            return new Pick("atk." + c.name() + "." + v + ".recovery", frameOf(p.getRecoveryProgress(), 2));
        }
        if (c == WeaponCategory.CROSSBOW && p.isReloading()) {
            return new Pick("reload." + v, ((int) (time / 0.18)) % 2);
        }
        if (p.isMoving()) {
            boolean run = p.getSpeedRatio() >= RUN_SPEED_RATIO;
            double step = run ? RUN_FRAME_SECONDS : WALK_FRAME_SECONDS;
            return new Pick((run ? "run." : "walk.") + g + "." + v, ((int) (p.getAnimationTime() / step)) % (run ? RUN_FRAMES : 4));
        }
        return new Pick("idle." + g + "." + v, ((int) (time / IDLE_FRAME_SECONDS)) % 2);
    }
}
