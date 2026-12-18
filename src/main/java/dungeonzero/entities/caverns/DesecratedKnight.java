package dungeonzero.entities.caverns;

import java.util.Random;

/**
 * Cavaleiro Profanado — chefe principal do 10º andar. Antigo cavaleiro do Abismo corrompido por cristais profanos.
 * Três fases (100–70%, 70–35%, abaixo de 35%); os ataques são os da folha oficial: horizontal, pesado, investida
 * e ataque de corrupção (cristais que brotam do chão). Sprites e animações recortados da folha.
 */
public class DesecratedKnight extends CavernBoss {

    public static final int BASE_HP = 1800;
    public static final int BASE_ATTACK = 30;
    public static final int DEFENSE = 6;

    public DesecratedKnight(double x, double y) {
        super(x, y, 30, 20, BASE_HP, BASE_ATTACK, 84, 1.2, 0.55, 28, 0.70, 0.35);
    }

    @Override
    public String getPhaseName(int phase) {
        return switch (phase) {
            case 1 -> "O Juramento Quebrado";
            case 2 -> "Profanação";
            default -> "Lâmina do Abismo";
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
        return "Cavaleiro Profanado";
    }

    /** Quadro conforme a ação: investida, conjuração, golpe pesado ou normal (preparação e impacto) e caminhada. */
    @Override
    public String getSpriteKey() {
        switch (getPose()) {
            case CHARGE_WINDUP:
                return "boss_knight_ch_" + (getPoseProgress() < 0.5 ? 0 : 1);
            case CHARGING:
                return "boss_knight_ch_2";
            case CAST:
                return "boss_knight_co_" + (getPoseProgress() < 0.5 ? 0 : 1);
            default:
                break;
        }
        if (isWindingUp()) {
            boolean heavy = getWindupKind() == StrikeKind.HEAVY || getWindupKind() == StrikeKind.SLAM;
            return (heavy ? "boss_knight_hv_" : "boss_knight_hz_") + (getWindupProgress() < 0.5 ? 0 : 1);
        }
        if (isShowingStrike()) {
            return "boss_knight_hz_2";
        }
        if (getFacingY() < -0.6) {
            return "boss_knight_back";
        }
        if (isMoving()) {
            return "boss_knight_walk_" + ((int) (getAnimationTime() / 0.18) % 3);
        }
        return "boss_knight_front";
    }

    @Override
    public int rollGold(Random random) {
        return 120 + random.nextInt(60);
    }
}
