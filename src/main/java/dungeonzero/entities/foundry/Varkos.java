package dungeonzero.entities.foundry;

import dungeonzero.entities.caverns.CavernBoss;

import java.util.Random;

/**
 * Varkos, Mestre das Prensas — miniboss do 25º andar. Massa de bronze movida a pistões, com a fornalha no peito.
 * <ul>
 *   <li>Pressão mecânica (100–50%): golpes pesados com o pistão, investidas direcionais, ondas curtas de impacto e
 *       prensas da arena alternadas; depois de cada onda há uma janela de recuperação.</li>
 *   <li>Sobrecarga (abaixo de 50%): sequências de golpes, prensas em padrões (linhas e colunas, sempre com caminho
 *       livre), mais calor na arena e falhas temporárias na armadura. O relé defensivo da arena desliga as prensas.</li>
 * </ul>
 * A armadura frontal absorve parte do dano fora das janelas (recuperação, falha na armadura, quebra de postura).
 */
public class Varkos extends CavernBoss {

    public static final int BASE_HP = 2300;
    public static final int BASE_ATTACK = 38;
    public static final int DEFENSE = 9;
    public static final double ARMOR_DAMAGE = 0.7;
    public static final double GAP_DAMAGE = 1.5;
    public static final double FRONT_COS = 0.2;

    private double armorGap;
    private int gaps;

    public Varkos(double x, double y) {
        super(x, y, 36, 24, BASE_HP, BASE_ATTACK, 70, 1.3, 0.6, 32, 0.50);
        useAnimation("fdy_varkos");
    }

    @Override
    public void update(double deltaSeconds) {
        super.update(deltaSeconds);
        armorGap = Math.max(0, armorGap - deltaSeconds);
    }

    /** Falha temporária na armadura (fase de Sobrecarga): dano extra de qualquer direção. */
    public void openArmorGap(double seconds) {
        if (armorGap <= 0) {
            gaps++;
            playClipAnimation("exposed");
        }
        armorGap = Math.max(armorGap, seconds);
    }

    public boolean isArmorOpen() {
        return armorGap > 0;
    }

    public int getGaps() {
        return gaps;
    }

    @Override
    public double incomingDamageFactor(double sourceX, double sourceY) {
        double f = super.incomingDamageFactor(sourceX, sourceY);
        if (armorGap > 0) {
            return f * GAP_DAMAGE;
        }
        if (isPostureBroken() || isPostureExposed() || isStunned()) {
            return f;
        }
        boolean front = FoundrySprites.isFrontal(getCenterX(), getCenterY(), getFacingX(), getFacingY(), sourceX,
                sourceY, FRONT_COS);
        return front ? f * ARMOR_DAMAGE : f;
    }

    @Override
    public double abilityDamageFactor() {
        return super.abilityDamageFactor() * (armorGap > 0 ? GAP_DAMAGE : 1.0);
    }

    @Override
    public String getPhaseName(int phase) {
        return phase == 1 ? "Pressão mecânica" : "Sobrecarga";
    }

    @Override
    public String getStatusLabel() {
        return armorGap > 0 ? "ARMADURA ABERTA" : null;
    }

    @Override
    public boolean isMainBoss() {
        return false;
    }

    @Override
    public int getDefense() {
        return DEFENSE;
    }

    @Override
    public boolean isMetallic() {
        return true;
    }

    @Override
    public String getName() {
        return "Varkos";
    }

    @Override
    public String getSpriteKey() {
        return "boss_varkos_front";
    }

    @Override
    public int rollGold(Random random) {
        return 260;
    }
}
