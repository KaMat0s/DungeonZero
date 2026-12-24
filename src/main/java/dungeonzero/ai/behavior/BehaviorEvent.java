package dungeonzero.ai.behavior;

import dungeonzero.combat.ResonanceCombination;
import dungeonzero.combat.ResonanceType;

/**
 * Acontecimento real do combate observado na masmorra.
 *
 * @param type        tipo do evento
 * @param id          identificador para descartar duplicatas (ex.: id do ataque bloqueado, número da esquiva)
 * @param time        instante (tempo de partida)
 * @param dirX        direção associada (esquiva/ataque), ou 0
 * @param dirY        direção associada, ou 0
 * @param value       valor associado (dano, distância...), ou 0
 * @param flag        informação booleana associada (ex.: ataque pelas costas)
 * @param combination habilidade usada, quando houver
 * @param frequency   frequência gerada, quando houver
 */
public record BehaviorEvent(Type type, long id, double time, double dirX, double dirY, double value, boolean flag,
                            ResonanceCombination combination, ResonanceType frequency) {

    /** Tipos de evento. */
    public enum Type {
        ATTACK, ATTACK_HIT, DODGE, PERFECT_DODGE, BLOCK_START, BLOCK_END, BLOCK_SUCCESS,
        DAMAGE_TAKEN, SPECIAL_USED, FREQUENCY, COMBINATION, POTION_USED,
        /** Arma vista no golpe (1.3): value = ordinal da categoria, ou -1 de mãos nuas. */
        WEAPON_SEEN
    }

    public static BehaviorEvent of(Type type, long id, double time) {
        return new BehaviorEvent(type, id, time, 0, 0, 0, false, null, null);
    }

    public static BehaviorEvent directional(Type type, long id, double time, double dx, double dy, double value) {
        return new BehaviorEvent(type, id, time, dx, dy, value, false, null, null);
    }

    public static BehaviorEvent flagged(Type type, long id, double time, double value, boolean flag) {
        return new BehaviorEvent(type, id, time, 0, 0, value, flag, null, null);
    }

    public static BehaviorEvent special(long id, double time, ResonanceCombination combination) {
        return new BehaviorEvent(Type.SPECIAL_USED, id, time, 0, 0, 0, false, combination, null);
    }

    public static BehaviorEvent frequency(long id, double time, ResonanceType type) {
        return new BehaviorEvent(Type.FREQUENCY, id, time, 0, 0, 0, false, null, type);
    }
}
