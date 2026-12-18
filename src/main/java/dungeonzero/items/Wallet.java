package dungeonzero.items;

/**
 * Carteira do jogador. Separa o saldo disponível das estatísticas:
 * <ul>
 *   <li>ouro coletado (exploração: inimigos, baús e recompensas) — gastar nunca reduz este valor;</li>
 *   <li>ouro recebido por vendas aos mercadores;</li>
 *   <li>ouro gasto em compras.</li>
 * </ul>
 * Invariante: disponível = coletado + vendas − gasto, sempre ≥ 0.
 */
public final class Wallet {

    private int available;
    private int collected;
    private int salesIncome;
    private int spent;

    /** Ouro obtido na exploração (moedas, baús, recompensas). */
    public void collect(int amount) {
        requireNonNegative(amount);
        available = Math.addExact(available, amount);
        collected = Math.addExact(collected, amount);
    }

    /** Ouro recebido pela venda de um item. Não conta como ouro coletado. */
    public void receiveSale(int amount) {
        requireNonNegative(amount);
        available = Math.addExact(available, amount);
        salesIncome = Math.addExact(salesIncome, amount);
    }

    public boolean canAfford(int amount) {
        return amount >= 0 && amount <= available;
    }

    /**
     * Gasta ouro, se houver saldo.
     *
     * @return falso (sem alterar nada) se o valor for negativo ou maior que o saldo
     */
    public boolean spend(int amount) {
        if (!canAfford(amount)) {
            return false;
        }
        available -= amount;
        spent += amount;
        return true;
    }

    /** Restaura a carteira gravada no ponto de salvamento. */
    public void restore(int savedAvailable, int savedCollected, int savedSalesIncome, int savedSpent) {
        available = Math.max(0, savedAvailable);
        collected = Math.max(0, savedCollected);
        salesIncome = Math.max(0, savedSalesIncome);
        spent = Math.max(0, savedSpent);
    }

    public int getAvailable() {
        return available;
    }

    public int getCollected() {
        return collected;
    }

    public int getSalesIncome() {
        return salesIncome;
    }

    public int getSpent() {
        return spent;
    }

    private static void requireNonNegative(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Valor de ouro negativo: " + amount);
        }
    }
}
