package dungeonzero.ai.behavior;

import dungeonzero.items.WeaponCategory;

/**
 * Estilo de arma que os inimigos reconhecem depois de ver o jogador golpear (1.3). Vem só do que aparece na tela:
 * a arma na mão e o ritmo dos golpes. Nada de teclas ou recargas escondidas.
 */
public enum WeaponStyle {
    /** Ainda não viu golpes suficientes com esta arma. */
    UNKNOWN,
    /** Golpes lentos e pesados: espera o golpe passar e pune a recuperação. */
    HEAVY,
    /** Golpes rápidos: defende e se reposiciona em vez de trocar golpes. */
    FAST,
    /** Alcance longo (lança, alabarda): entra por dentro da ponta ou pelo lado. */
    REACH,
    /** Distância (besta): aproxima e aproveita a recarga. */
    RANGED,
    /** Equilibrada: sem resposta especial. */
    BALANCED;

    /** Golpes vistos com a mesma arma até o estilo ser reconhecido. */
    public static final int SWINGS_TO_RECOGNIZE = 2;

    public static WeaponStyle of(WeaponCategory category) {
        if (category == null) {
            return BALANCED;
        }
        return switch (category) {
            case HAMMER, GREATSWORD, AXE, FLAIL -> HEAVY;
            case DAGGER, DUAL_BLADES, RAPIER, GAUNTLETS, SABER -> FAST;
            case SPEAR, HALBERD, SCYTHE -> REACH;
            case CROSSBOW -> RANGED;
            case SWORD -> BALANCED;
        };
    }
}
