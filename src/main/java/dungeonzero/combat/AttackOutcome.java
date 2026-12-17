package dungeonzero.combat;

/**
 * Resultado de um ataque inimigo contra o jogador.
 */
public enum AttackOutcome {
    /** Evitado durante a invulnerabilidade da esquiva. */
    DODGED,
    /** Bloqueado pela defesa frontal (dano reduzido). */
    BLOCKED,
    /** Dano total aplicado. */
    HIT,
    /** Ignorado pela invulnerabilidade pós-dano. */
    IGNORED,
    /** Não alcançou o jogador (golpe no vazio, flecha na parede ou fora de alcance). */
    MISSED
}
