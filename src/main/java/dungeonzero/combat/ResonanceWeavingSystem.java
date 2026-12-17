package dungeonzero.combat;

import dungeonzero.items.Wallet;

/**
 * Tecelagem de Ressonâncias: compra, equipa e restaura modificações e encantamentos.
 * Compras são atômicas (verificam andar, posse e saldo antes de gastar). Trocar uma modificação não muda uma
 * habilidade já preparada: o ResonanceSystem guarda a modificação no momento da preparação.
 * Alterações só podem ser feitas no Ateliê (a interface só existe lá).
 */
public final class ResonanceWeavingSystem {

    /** Resultado de uma operação. */
    public enum Result {
        BOUGHT("Adquirido."),
        EQUIPPED("Equipado."),
        RESTORED("Versão original restaurada."),
        NOT_ENOUGH_GOLD("Ouro insuficiente."),
        ALREADY_OWNED("Você já possui isto."),
        NOT_OWNED("Adquira primeiro."),
        NOT_AVAILABLE("Ainda não disponível neste andar."),
        ALREADY_EQUIPPED("Já está equipado.");

        private final String message;

        Result(String message) {
            this.message = message;
        }

        public String getMessage() {
            return message;
        }

        public boolean isSuccess() {
            return this == BOUGHT || this == EQUIPPED || this == RESTORED;
        }
    }

    private final ResonanceLoadout loadout = new ResonanceLoadout();

    public ResonanceLoadout getLoadout() {
        return loadout;
    }

    public void newGame() {
        loadout.clear();
    }

    public static boolean isAvailable(ResonanceModifier modifier, int floor) {
        return floor >= modifier.getMinFloor();
    }

    public static boolean isAvailable(ResonanceEnchantment enchantment, int floor) {
        return floor >= enchantment.getMinFloor();
    }

    /** Compra uma modificação (não a equipa automaticamente). */
    public Result buy(ResonanceModifier modifier, int floor, Wallet wallet) {
        if (loadout.owns(modifier)) {
            return Result.ALREADY_OWNED;
        }
        if (!isAvailable(modifier, floor)) {
            return Result.NOT_AVAILABLE;
        }
        if (!wallet.spend(modifier.getPrice())) {
            return Result.NOT_ENOUGH_GOLD;
        }
        loadout.addOwned(modifier);
        return Result.BOUGHT;
    }

    public Result buy(ResonanceEnchantment enchantment, int floor, Wallet wallet) {
        if (loadout.owns(enchantment)) {
            return Result.ALREADY_OWNED;
        }
        if (!isAvailable(enchantment, floor)) {
            return Result.NOT_AVAILABLE;
        }
        if (!wallet.spend(enchantment.getPrice())) {
            return Result.NOT_ENOUGH_GOLD;
        }
        loadout.addOwned(enchantment);
        return Result.BOUGHT;
    }

    /** Equipa gratuitamente uma modificação adquirida (substitui a anterior da mesma combinação). */
    public Result equip(ResonanceModifier modifier) {
        if (!loadout.owns(modifier)) {
            return Result.NOT_OWNED;
        }
        if (loadout.modifierFor(modifier.getCombination()) == modifier) {
            return Result.ALREADY_EQUIPPED;
        }
        loadout.equip(modifier);
        return Result.EQUIPPED;
    }

    public Result equip(ResonanceEnchantment enchantment) {
        if (!loadout.owns(enchantment)) {
            return Result.NOT_OWNED;
        }
        if (loadout.getEnchantment() == enchantment) {
            return Result.ALREADY_EQUIPPED;
        }
        loadout.equip(enchantment);
        return Result.EQUIPPED;
    }

    /** Volta gratuitamente à versão original da combinação. */
    public Result restore(ResonanceCombination combination) {
        if (loadout.modifierFor(combination) == null) {
            return Result.ALREADY_EQUIPPED;
        }
        loadout.restore(combination);
        return Result.RESTORED;
    }

    /** Retira o encantamento equipado. */
    public Result unequipEnchantment() {
        if (loadout.getEnchantment() == null) {
            return Result.ALREADY_EQUIPPED;
        }
        loadout.equip((ResonanceEnchantment) null);
        return Result.RESTORED;
    }
}
