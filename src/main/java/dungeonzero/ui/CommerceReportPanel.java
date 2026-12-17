package dungeonzero.ui;

import dungeonzero.combat.CombatStatistics;
import dungeonzero.combat.ResonanceEnchantment;
import dungeonzero.combat.ResonanceModifier;
import dungeonzero.items.Wallet;
import dungeonzero.shop.MerchantId;
import dungeonzero.shop.TradeStatistics;
import dungeonzero.utils.Palette;

import java.awt.Font;
import java.awt.Graphics2D;

/** Relatório de comércio no fim da partida, montado apenas com dados registrados durante a partida. */
final class CommerceReportPanel {

    private static final Font HEADER = new Font(Font.SERIF, Font.BOLD, 18);
    private static final Font BODY = new Font(Font.MONOSPACED, Font.PLAIN, 13);

    private CommerceReportPanel() {
    }

    static void render(Graphics2D g, GameView view, int x, int y, int w, int h) {
        HUD.drawPanel(g, x, y, w, h);
        g.setFont(HEADER);
        HUD.shadowText(g, "COMÉRCIO E SANTUÁRIOS", x + 20, y + 28, Palette.UI_TEXT_GOLD);
        g.setFont(BODY);
        Wallet wallet = view.getPlayer().getWallet();
        TradeStatistics trade = view.getTradeStatistics();
        CombatStatistics combat = view.getStatistics();
        int row = y + 54;
        int valueX = x + w - 150;
        row = line(g, x, valueX, row, "Ouro coletado", String.valueOf(wallet.getCollected()));
        row = line(g, x, valueX, row, "Ouro gasto", String.valueOf(wallet.getSpent()));
        row = line(g, x, valueX, row, "Ouro restante", String.valueOf(wallet.getAvailable()));
        row = line(g, x, valueX, row, "Ouro obtido em vendas", String.valueOf(wallet.getSalesIncome()));
        row = line(g, x, valueX, row, "Compras / vendas", trade.getPurchases() + " / " + trade.getSales());
        row = line(g, x, valueX, row, "Poções compradas / usadas",
                trade.getPotionsBought() + " / " + combat.getPotionsUsed());
        row = line(g, x, valueX, row, "Armas compradas", String.valueOf(trade.getWeaponsBought()));
        String weapon = combat.getMostUsedWeapon();
        row = line(g, x, valueX, row, "Arma mais utilizada", weapon == null ? "—" : weapon);
        row = line(g, x, valueX, row, "Modificações compradas", String.valueOf(trade.getModificationsBought()));
        ResonanceModifier mod = combat.getMostUsedModifier();
        row = line(g, x, valueX, row, "Modificação mais usada", mod == null ? "—" : mod.getDisplayName());
        ResonanceEnchantment enchantment = view.getResonanceLoadout().getEnchantment();
        row = line(g, x, valueX, row, "Encantamento equipado", enchantment == null ? "—" : enchantment.getDisplayName());
        row = line(g, x, valueX, row, "Santuários visitados", String.valueOf(view.getSanctuaryVisits()));
        MerchantId favorite = trade.mostVisited().orElse(null);
        line(g, x, valueX, row, "Mercador mais visitado", favorite == null ? "—" : favorite.getDisplayName());
        HUD.shadowText(g, "[I] alterna com o relatório da IA", x + 20, y + h - 12, Palette.UI_TEXT_MUTED);
    }

    private static int line(Graphics2D g, int x, int valueX, int y, String label, String value) {
        HUD.shadowText(g, label, x + 20, y, Palette.UI_TEXT_MUTED);
        HUD.shadowText(g, value, valueX, y, Palette.UI_TEXT);
        return y + 21;
    }
}
