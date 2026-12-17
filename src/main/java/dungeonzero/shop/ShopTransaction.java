package dungeonzero.shop;

import dungeonzero.items.Item;

/**
 * Resultado de uma compra ou venda. Transações recusadas não alteram ouro, estoque nem inventário.
 *
 * @param gold ouro pago (compra) ou recebido (venda); zero quando recusada
 */
public record ShopTransaction(Status status, MerchantId merchant, Item item, int quantity, int gold) {

    public enum Status {
        BOUGHT("Compra realizada."),
        SOLD("Venda realizada."),
        NOT_ENOUGH_GOLD("Ouro insuficiente."),
        OUT_OF_STOCK("Estoque insuficiente."),
        INVALID_QUANTITY("Quantidade inválida."),
        INVENTORY_FULL("Inventário sem espaço."),
        NOT_AVAILABLE("Produto indisponível neste andar."),
        ALREADY_OWNED("Você já possui isto."),
        REQUIREMENT_NOT_MET("Requisito não cumprido."),
        NOT_ACCEPTED("Este mercador não compra este item."),
        EMPTY_SLOT("Nada para vender neste espaço.");

        private final String message;

        Status(String message) {
            this.message = message;
        }

        public String getMessage() {
            return message;
        }
    }

    public static ShopTransaction refused(Status status, MerchantId merchant, Item item, int quantity) {
        return new ShopTransaction(status, merchant, item, quantity, 0);
    }

    public boolean isSuccess() {
        return status == Status.BOUGHT || status == Status.SOLD;
    }
}
