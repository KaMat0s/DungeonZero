package dungeonzero.shop;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/** Estatísticas comerciais da partida, registradas apenas por transações e visitas reais. */
public final class TradeStatistics implements java.io.Serializable {

    private static final long serialVersionUID = 1L;

    private int purchases;
    private int sales;
    private int potionsBought;
    private int weaponsBought;
    private int modificationsBought;
    private int enchantmentsBought;
    private int forgeUpgrades;
    private int goldSpentOnForge;
    private final Map<MerchantId, Integer> visits = new EnumMap<>(MerchantId.class);

    void recordPurchase(int quantity, boolean potion, boolean weapon) {
        purchases++;
        if (potion) {
            potionsBought += quantity;
        }
        if (weapon) {
            weaponsBought += quantity;
        }
    }

    void recordSale() {
        sales++;
    }

    /** Compra de uma modificação de Ressonância no Ateliê. */
    public void recordModificationPurchase() {
        purchases++;
        modificationsBought++;
    }

    /** Compra de um encantamento no Ateliê. */
    public void recordEnchantmentPurchase() {
        purchases++;
        enchantmentsBought++;
    }

    /** Aprimoramento de arma na forja da Chloe. */
    public void recordForge(int price) {
        purchases++;
        forgeUpgrades++;
        goldSpentOnForge += price;
    }

    private int salvaged;
    private int salvageCredit;

    /** Equipamento fundido em crédito da forja (1.3). */
    public void recordSalvage(int credit) {
        salvaged++;
        salvageCredit += Math.max(0, credit);
    }

    public int getSalvaged() {
        return salvaged;
    }

    public int getSalvageCredit() {
        return salvageCredit;
    }

    public int getForgeUpgrades() {
        return forgeUpgrades;
    }

    public int getGoldSpentOnForge() {
        return goldSpentOnForge;
    }

    /** Abertura da interface de um mercador. */
    public void recordVisit(MerchantId merchant) {
        visits.merge(merchant, 1, Integer::sum);
    }

    public int getPurchases() {
        return purchases;
    }

    public int getSales() {
        return sales;
    }

    public int getPotionsBought() {
        return potionsBought;
    }

    public int getWeaponsBought() {
        return weaponsBought;
    }

    public int getModificationsBought() {
        return modificationsBought;
    }

    public int getEnchantmentsBought() {
        return enchantmentsBought;
    }

    public int getVisits(MerchantId merchant) {
        return visits.getOrDefault(merchant, 0);
    }

    /** Mercador mais visitado (empate: o primeiro na ordem Chloe, Luke, Chrys); vazio sem visitas. */
    public Optional<MerchantId> mostVisited() {
        MerchantId best = null;
        int bestCount = 0;
        for (MerchantId merchant : MerchantId.values()) {
            int count = getVisits(merchant);
            if (count > bestCount) {
                best = merchant;
                bestCount = count;
            }
        }
        return Optional.ofNullable(best);
    }
}
