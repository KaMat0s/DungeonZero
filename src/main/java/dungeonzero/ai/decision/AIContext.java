package dungeonzero.ai.decision;

import dungeonzero.ai.behavior.BehaviorPattern;
import dungeonzero.ai.behavior.PlayerBehaviorProfile;
import dungeonzero.ai.behavior.PlayerBehaviorTracker;
import dungeonzero.ai.core.CombatRole;

/**
 * Situação percebida por um inimigo no momento da decisão. Contém apenas informação observável no mundo
 * (nunca teclas pressionadas, recargas privadas do jogador ou habilidade preparada).
 *
 * @param distance              distância até o jogador (ou até a última posição conhecida)
 * @param hpRatio               vida do inimigo (0 a 1)
 * @param playerVisible         vê o jogador agora
 * @param canAttack             recarga pronta e livre para atacar
 * @param canGuard              guarda disponível (habilidade + recarga)
 * @param inStrikeRange         jogador dentro da área do golpe
 * @param attackPermission      tem ou pode obter permissão de ataque corpo a corpo
 * @param role                  papel de coordenação
 * @param alliesNear            aliados a até 96 px
 * @param profile               perfil do jogador conhecido por este inimigo
 * @param pattern               padrão presenciado (ou null)
 * @param dodgeTendency         tendência de direção de esquiva presenciada (ou null)
 * @param playerBlockingTowardMe jogador bloqueando com a frente voltada para este inimigo
 * @param playerAttackingTowardMe jogador golpeando na direção deste inimigo
 * @param playerRecovering      jogador logo após golpe ou esquiva (janela de oportunidade)
 * @param frontalPressure       golpes frontais recebidos recentemente
 * @param flankHits             golpes recebidos pelos lados/costas recentemente
 * @param recentDamage          dano recebido recentemente
 * @param dodgedByPlayer        ataques deste inimigo esquivados recentemente
 * @param insideSlowArea        dentro de uma área de lentidão
 * @param alignedWithAlly       alinhado com um aliado em relação ao jogador (alvo fácil da Ruptura)
 * @param clustered             agrupado com aliados (alvo fácil do Colapso)
 * @param sawRupture            presenciou a Ruptura Carmesim
 * @param sawCollapse           presenciou o Colapso Titânico
 * @param adaptation            influência máxima da adaptação (andar × personalidade)
 * @param hasLastKnown          conhece uma última posição do jogador
 * @param counterReady          acabou de defender um golpe (contra-ataque possível)
 * @param noEscape              encurralado (poucas saídas livres ao redor)
 * @param phase                 fase do chefe (1 para inimigos comuns)
 * @param weaponStyle           estilo da arma do jogador reconhecido por este inimigo (1.3)
 * @param playerReloading       recarga da besta vista (depois do tempo de reação)
 * @param guardBreakRecent      este inimigo usou quebra de guarda há pouco
 */
public record AIContext(
        double distance, double hpRatio, boolean playerVisible, boolean canAttack, boolean canGuard,
        boolean inStrikeRange, boolean attackPermission, CombatRole role, int alliesNear,
        PlayerBehaviorProfile profile, BehaviorPattern pattern, PlayerBehaviorTracker.DirectionTendency dodgeTendency,
        boolean playerBlockingTowardMe, boolean playerAttackingTowardMe, boolean playerRecovering,
        double frontalPressure, double flankHits, double recentDamage, double dodgedByPlayer,
        boolean insideSlowArea, boolean alignedWithAlly, boolean clustered, boolean sawRupture, boolean sawCollapse,
        double adaptation, boolean hasLastKnown, boolean counterReady, boolean noEscape, int phase,
        dungeonzero.ai.behavior.WeaponStyle weaponStyle, boolean playerReloading, boolean guardBreakRecent) {

    /** Contexto sem leitura de arma (testes e inimigos antigos). */
    public AIContext(
            double distance, double hpRatio, boolean playerVisible, boolean canAttack, boolean canGuard,
            boolean inStrikeRange, boolean attackPermission, CombatRole role, int alliesNear,
            PlayerBehaviorProfile profile, BehaviorPattern pattern,
            PlayerBehaviorTracker.DirectionTendency dodgeTendency, boolean playerBlockingTowardMe,
            boolean playerAttackingTowardMe, boolean playerRecovering, double frontalPressure, double flankHits,
            double recentDamage, double dodgedByPlayer, boolean insideSlowArea, boolean alignedWithAlly,
            boolean clustered, boolean sawRupture, boolean sawCollapse, double adaptation, boolean hasLastKnown,
            boolean counterReady, boolean noEscape, int phase) {
        this(distance, hpRatio, playerVisible, canAttack, canGuard, inStrikeRange, attackPermission, role,
                alliesNear, profile, pattern, dodgeTendency, playerBlockingTowardMe, playerAttackingTowardMe,
                playerRecovering, frontalPressure, flankHits, recentDamage, dodgedByPlayer, insideSlowArea,
                alignedWithAlly, clustered, sawRupture, sawCollapse, adaptation, hasLastKnown, counterReady,
                noEscape, phase, dungeonzero.ai.behavior.WeaponStyle.UNKNOWN, false, false);
    }

    public AIContext {
        weaponStyle = weaponStyle == null ? dungeonzero.ai.behavior.WeaponStyle.UNKNOWN : weaponStyle;
    }

    /** Confiança das previsões: padrão presenciado × consistência do jogador. */
    public double predictionConfidence() {
        double patternConfidence = pattern == null ? 0 : pattern.confidence();
        double tendency = dodgeTendency == null ? 0 : dodgeTendency.share();
        return Math.max(patternConfidence, tendency) * (1 - 0.5 * profile.diversity());
    }
}
