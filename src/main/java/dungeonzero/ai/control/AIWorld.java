package dungeonzero.ai.control;

import dungeonzero.ai.coordination.AttackReservationSystem;
import dungeonzero.ai.coordination.EnemyCoordinator;
import dungeonzero.ai.core.AIConfig;
import dungeonzero.ai.core.AIStatistics;
import dungeonzero.ai.decision.UtilityEvaluator;
import dungeonzero.ai.navigation.NavigationSystem;
import dungeonzero.ai.perception.PerceptionSystem;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.Player;
import dungeonzero.systems.AreaEffectSystem;
import dungeonzero.systems.CollisionSystem;

/**
 * Serviços e situação compartilhados por todos os controladores em um quadro.
 *
 * @param room         sala ativa
 * @param player       jogador
 * @param time         tempo de partida (só avança em PLAYING)
 * @param floor        andar atual
 * @param config       parâmetros da IA
 * @param areas        áreas de efeito (Véu Glacial)
 * @param collision    colisão física
 * @param perception   percepção
 * @param navigation   navegação
 * @param reservations permissões de ataque corpo a corpo
 * @param coordinator  papéis de combate
 * @param evaluator    Utility AI
 * @param stats        estatísticas da IA
 * @param events       retorno ao jogador
 */
public record AIWorld(Room room, Player player, double time, int floor, AIConfig config, AreaEffectSystem areas,
                      CollisionSystem collision, PerceptionSystem perception, NavigationSystem navigation,
                      AttackReservationSystem reservations, EnemyCoordinator coordinator,
                      UtilityEvaluator evaluator, AIStatistics stats, AIEvents events) {

    /** Influência máxima de adaptação do andar atual. */
    public double adaptationCap() {
        return config.adaptationCap(floor);
    }
}
