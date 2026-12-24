package dungeonzero.ai.decision;

import dungeonzero.ai.behavior.WeaponStyle;
import dungeonzero.ai.core.Strategy;

/**
 * Resposta dos inimigos à arma reconhecida (1.3). Entra no termo adaptativo da utilidade, então passa pelo mesmo
 * limite de adaptação do andar e da personalidade: nos primeiros andares quase não pesa. Nada aqui lê comando futuro;
 * tudo depende de golpes e recargas já vistos (entregues depois do tempo de reação).
 * <ul>
 *   <li>Pesada: recua quando o golpe vem na direção dele e ataca na recuperação.</li>
 *   <li>Rápida: guarda e reposicionamento valem mais; trocar golpe vale menos.</li>
 *   <li>Alcance: perseguir e flanquear para entrar por dentro da ponta.</li>
 *   <li>Besta: aproximar e flanquear; atacar durante a recarga vista.</li>
 *   <li>Jogador defensivo: quebra de guarda (ataque pesado contra a guarda) limitada a uma a cada
 *       {@link #GUARD_BREAK_INTERVAL} s por inimigo.</li>
 * </ul>
 */
public final class WeaponAdaptation {

    public static final double GUARD_BREAK_INTERVAL = 4.0;

    private WeaponAdaptation() {
    }

    public static double term(Strategy s, AIContext c) {
        double value = switch (c.weaponStyle()) {
            case HEAVY -> switch (s) {
                case ATTACK, HEAVY_ATTACK, FLANK -> c.playerRecovering() ? 0.35 : 0;
                case RETREAT, REPOSITION -> c.playerAttackingTowardMe() ? 0.3 : 0;
                case WAIT -> c.playerRecovering() ? -0.3 : 0.1;
                default -> 0;
            };
            case FAST -> switch (s) {
                case DEFEND -> c.canGuard() ? 0.35 : 0;
                case REPOSITION, FLANK -> 0.2;
                case ATTACK -> c.playerAttackingTowardMe() ? -0.3 : 0;
                default -> 0;
            };
            case REACH -> switch (s) {
                case CHASE -> c.distance() > 40 && c.distance() < 120 ? 0.3 : 0;
                case FLANK -> 0.25;
                case RETREAT, WAIT -> -0.15;
                default -> 0;
            };
            case RANGED -> switch (s) {
                case CHASE, FLANK -> c.distance() > 70 ? 0.35 : 0;
                case ATTACK, HEAVY_ATTACK, CHARGE -> c.playerReloading() ? 0.45 : 0;
                case RETREAT, WAIT -> c.playerReloading() ? -0.4 : -0.1;
                case DEFEND -> c.playerReloading() ? -0.3 : 0;
                default -> 0;
            };
            default -> 0;
        };
        if (s == Strategy.HEAVY_ATTACK && c.guardBreakRecent()
                && c.profile().defense() >= dungeonzero.ai.behavior.PlayerBehaviorProfile.RELEVANT) {
            value -= 1.0; // jogador defensivo: não metralha a quebra de guarda
        }
        return value;
    }
}
