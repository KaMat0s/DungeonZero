package dungeonzero.shop;

import dungeonzero.items.Wallet;
import dungeonzero.items.Weapon;

/**
 * Forja da Chloe: aprimora a arma equipada (+1 nível por vez). O limite de nível sobe com o andar, e o preço
 * cresce a cada nível. É o caminho para quem quer continuar com a mesma arma — inclusive a espada inicial.
 */
public final class ForgeSystem {

    /** Resultado de uma tentativa de aprimoramento. */
    public enum Result {
        UPGRADED("Aprimorado:"),
        NO_WEAPON("Equipe uma arma primeiro."),
        MAX_LEVEL("Esta arma já está no máximo."),
        FLOOR_LIMIT("A Chloe precisa de materiais de andares mais fundos para ir além."),
        NOT_ENOUGH_GOLD("Ouro insuficiente.");

        private final String message;

        Result(String message) {
            this.message = message;
        }

        public String getMessage() {
            return message;
        }

        public boolean isSuccess() {
            return this == UPGRADED;
        }
    }

    private ForgeSystem() {
    }

    /** Preço do próximo nível da arma. */
    public static int priceFor(Weapon weapon) {
        return ShopConfig.upgradePrice(weapon.getBasePrice(), weapon.getUpgradeLevel());
    }

    /** O que aconteceria ao tentar aprimorar agora (sem gastar nada). */
    public static Result check(Weapon weapon, int floor, Wallet wallet) {
        if (weapon == null) {
            return Result.NO_WEAPON;
        }
        if (weapon.getUpgradeLevel() >= Weapon.MAX_UPGRADE) {
            return Result.MAX_LEVEL;
        }
        if (weapon.getUpgradeLevel() >= ShopConfig.maxUpgradeLevel(floor)) {
            return Result.FLOOR_LIMIT;
        }
        if (!wallet.canAfford(Math.max(0, priceFor(weapon) - wallet.getForgeCredit()))) {
            return Result.NOT_ENOUGH_GOLD;
        }
        return Result.UPGRADED;
    }

    /** Aprimora a arma se possível, cobrando o preço. */
    public static Result upgrade(Weapon weapon, int floor, Wallet wallet) {
        Result result = check(weapon, floor, wallet);
        if (result == Result.UPGRADED) {
            int price = priceFor(weapon);
            int credit = wallet.useForgeCredit(price);
            wallet.spend(price - credit);
            weapon.upgrade();
        }
        return result;
    }

    /** Fração do preço base de um equipamento que vira crédito da forja ao ser fundido (mais que a revenda, 40%). */
    public static final double SALVAGE_RATE = 0.60;

    /** Crédito que fundir o item renderia (só equipamentos). */
    public static int salvageValue(dungeonzero.items.Item item) {
        if (!(item instanceof dungeonzero.items.Equipment)) {
            return 0;
        }
        return Math.max(1, (int) Math.round(item.getBasePrice() * SALVAGE_RATE));
    }
}
