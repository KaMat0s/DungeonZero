package dungeonzero.ui;

/** Telas da interface de um mercador. */
public enum ShopScreen {
    MENU,
    BUY,
    SELL,
    TALK,
    /** Chrys: modificações de Ressonância por combinação. */
    WEAVE,
    /** Chrys: encantamentos de frequência. */
    ENCHANT,
    /** Chrys: resumo das modificações adquiridas e equipadas. */
    CONSULT,
    /** Chloe: forja (aprimora a arma equipada). */
    UPGRADE,
    /** Chloe: fundir equipamento guardado em crédito para a forja (1.3). */
    SALVAGE
}
