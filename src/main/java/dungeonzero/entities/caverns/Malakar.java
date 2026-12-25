package dungeonzero.entities.caverns;

import java.util.Random;

/**
 * Malakar, o Coração Corrompido — chefe principal do 20º andar e fim da campanha. Criatura colossal de armadura
 * corrompida com o núcleo violeta exposto no peito. Três fases:
 * <ul>
 *   <li>O Despertar (100–70%): esmagamentos, ondas de choque, projéteis cristalinos e investidas;</li>
 *   <li>A Corrupção (70–35%): cristais destrutíveis que o fortalecem, áreas contaminadas e ataques combinados;</li>
 *   <li>O Colapso (abaixo de 35%): núcleo instável — combinações maiores, ondas de corrupção e janelas em que o
 *       núcleo fica exposto (dano extra).</li>
 * </ul>
 * Enquanto houver cristais de corrupção vivos, recebe menos dano.
 */
public class Malakar extends CavernBoss {

    public static final int BASE_HP = 3400;
    public static final int BASE_ATTACK = 42;
    public static final int DEFENSE = 8;
    /** Dano recebido enquanto algum cristal o fortalece. */
    public static final double EMPOWERED_DAMAGE = 0.5;
    /** Dano extra recebido com o núcleo exposto. */
    public static final double EXPOSED_CORE_DAMAGE = 1.6;
    /** Habilidades de Ressonância no núcleo exposto (além do bônus do núcleo). */
    public static final double EXPOSED_CORE_RESONANCE = 1.5;

    private int empoweringCrystals;
    private double coreExposed;

    public Malakar(double x, double y) {
        super(x, y, 40, 26, BASE_HP, BASE_ATTACK, 66, 1.4, 0.65, 34, 0.70, 0.35);
        setVisualHeight(121); // 1.4.3: corpo desenhado atingível (getHurtBounds)
        useAnimation("boss_malakar"); // 1.4.3: folha articulada (antes três vistas fixas)
    }

    @Override
    public void update(double deltaSeconds) {
        super.update(deltaSeconds);
        coreExposed = Math.max(0, coreExposed - deltaSeconds);
        if (coreExposed <= 0) {
            disruptedThisExposure = false; // nova exposição, nova chance de desestabilizar
        }
    }

    public void setEmpoweringCrystals(int count) {
        empoweringCrystals = Math.max(0, count);
    }

    public int getEmpoweringCrystals() {
        return empoweringCrystals;
    }

    /** Núcleo exposto por alguns segundos (instabilidade da fase 3 ou cristais destruídos). */
    public void exposeCore(double seconds) {
        if (coreExposed <= 0) {
            playClipAnimation("exposed"); // 1.4.3: o peito se abre e o núcleo pulsa
        }
        coreExposed = Math.max(coreExposed, seconds);
    }

    public boolean isCoreExposed() {
        return coreExposed > 0;
    }

    @Override
    public double incomingDamageFactor(double sourceX, double sourceY) {
        double f = super.incomingDamageFactor(sourceX, sourceY);
        if (coreExposed > 0) {
            f *= EXPOSED_CORE_DAMAGE;
        }
        if (empoweringCrystals > 0) {
            f *= EMPOWERED_DAMAGE;
        }
        return f;
    }

    /** Exposição extra quando uma Ressonância atinge o núcleo instável no Colapso (1.4.1). */
    public static final double RESONANCE_EXTENSION = 1.5;
    private boolean disruptedThisExposure;
    private boolean disruptionPending;

    /** Consome o aviso de desestabilização (a IA mostra a mensagem). */
    public boolean consumeResonanceDisruption() {
        boolean d = disruptionPending;
        disruptionPending = false;
        return d;
    }

    /**
     * Fator de dano das habilidades de Ressonância. Chamado só quando uma habilidade vai ferir Malakar; no Colapso,
     * com o núcleo exposto, a primeira habilidade de cada exposição a prolonga.
     */
    @Override
    public double abilityDamageFactor() {
        if (coreExposed > 0 && getPhase() >= 3 && !disruptedThisExposure) {
            disruptedThisExposure = true;
            disruptionPending = true;
            coreExposed += RESONANCE_EXTENSION;
        }
        double f = super.abilityDamageFactor();
        if (coreExposed > 0) {
            f *= EXPOSED_CORE_DAMAGE * EXPOSED_CORE_RESONANCE; // o núcleo instável ressoa com as frequências
        }
        if (empoweringCrystals > 0) {
            f *= EMPOWERED_DAMAGE;
        }
        return f;
    }

    @Override
    public String getPhaseName(int phase) {
        return switch (phase) {
            case 1 -> "O Despertar";
            case 2 -> "A Corrupção";
            default -> "O Colapso";
        };
    }

    @Override
    public boolean isMainBoss() {
        return true;
    }

    @Override
    public int getDefense() {
        return DEFENSE;
    }

    @Override
    public String getName() {
        return "Malakar";
    }

    @Override
    public String getSpriteKey() {
        boolean charge = getPose() == Pose.CHARGING || getPose() == Pose.CHARGE_WINDUP;
        if (charge && isVerticalCharge()) {
            // 1.4.4: investida vertical de frente/de costas, na direção travada (antes o perfil para baixo)
            return getChargeDirY() < 0 ? "boss_malakar_back" : "boss_malakar_front";
        }
        if (getFacingY() < -0.6) {
            return "boss_malakar_back";
        }
        if (charge || Math.abs(getFacingX()) > 0.85 && isMoving()) {
            return "boss_malakar_side";
        }
        return "boss_malakar_front";
    }

    @Override
    public int rollGold(Random random) {
        return 300;
    }
}
