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
        if (!wallet.canAfford(priceFor(weapon))) {
            return Result.NOT_ENOUGH_GOLD;
        }
        return Result.UPGRADED;
    }

    /** Aprimora a arma se possível, cobrando o preço. */
    public static Result upgrade(Weapon weapon, int floor, Wallet wallet) {
        Result result = check(weapon, floor, wallet);
        if (result == Result.UPGRADED) {
            wallet.spend(priceFor(weapon));
            weapon.upgrade();
        }
        return result;
    }
}
