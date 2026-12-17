package dungeonzero.shop;

/** Os três mercadores do Santuário do Abismo. */
public enum MerchantId {
    CHLOE("Chloe", "A Armeira do Abismo", "A Forja da Chloe"),
    LUKE("Luke", "O Alquimista do Abismo", "O Caldeirão do Luke"),
    CHRYS("Chrys", "A Tecelã de Ressonâncias", "O Ateliê da Chrys");

    private final String displayName;
    private final String title;
    private final String shopName;

    MerchantId(String displayName, String title, String shopName) {
        this.displayName = displayName;
        this.title = title;
        this.shopName = shopName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** Título do mercador ("A Armeira do Abismo"). */
    public String getTitle() {
        return title;
    }

    /** Nome do estabelecimento, igual ao da placa. */
    public String getShopName() {
        return shopName;
    }
}
