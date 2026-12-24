package dungeonzero.core;

import dungeonzero.combat.ResonanceCombination;
import dungeonzero.combat.ResonanceEnchantment;
import dungeonzero.combat.ResonanceLoadout;
import dungeonzero.combat.ResonanceModifier;
import dungeonzero.combat.ResonanceWeavingSystem;
import dungeonzero.entities.Player;
import dungeonzero.entities.npc.Merchant;
import dungeonzero.items.Equipment;
import dungeonzero.items.EquipmentSlot;
import dungeonzero.items.Inventory;
import dungeonzero.items.ItemStack;
import dungeonzero.items.Weapon;
import dungeonzero.shop.ForgeSystem;
import dungeonzero.shop.MerchantId;
import dungeonzero.shop.ShopConfig;
import dungeonzero.shop.ShopInventory;
import dungeonzero.shop.ShopItem;
import dungeonzero.shop.ShopSystem;
import dungeonzero.shop.ShopTransaction;
import dungeonzero.systems.DialogueSystem;
import dungeonzero.systems.DialogueSystem.Context;
import dungeonzero.systems.GameAction;
import dungeonzero.systems.InputHandler;
import dungeonzero.ui.MerchantSessionView;
import dungeonzero.ui.ShopLayout;
import dungeonzero.ui.ShopScreen;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Sessão de loja com um mercador: menu, compra, venda, conversa e, no Ateliê, a Tecelagem de Ressonâncias.
 * Teclado: setas/WASD navegam, Enter/E/Espaço confirmam, X faz a ação secundária, ESC volta (ou fecha no menu).
 * Mouse: passar o cursor seleciona, clicar confirma (as áreas vêm de {@link ShopLayout}).
 * Enquanto a sessão está aberta, o mundo não é simulado (estado SHOP/DIALOGUE).
 */
final class MerchantController implements MerchantSessionView {

    /** Resultado de um quadro. */
    enum Outcome { NONE, CLOSE, CHANGED }

    private record MenuEntry(String label, ShopScreen screen) {
    }

    private final InputHandler input;
    private final ShopSystem shops;
    private final DialogueSystem dialogue;
    private final ResonanceWeavingSystem weaving;

    private Merchant merchant;
    private int floor;
    private ShopScreen screen = ShopScreen.MENU;
    private List<MenuEntry> menu = List.of();
    private Weapon forgeTarget;
    private int menuIndex;
    private int listIndex;
    private int quantity = 1;
    private int tab;
    private String speech = "";
    private String feedback = "";
    private boolean feedbackPositive;
    private String farewell = "";

    MerchantController(InputHandler input, ShopSystem shops, DialogueSystem dialogue, ResonanceWeavingSystem weaving) {
        this.input = input;
        this.shops = shops;
        this.dialogue = dialogue;
        this.weaving = weaving;
    }

    // =====================================================================================
    // Abertura e fechamento
    // =====================================================================================

    void open(Merchant target, Player player, int floorNumber) {
        merchant = target;
        floor = floorNumber;
        screen = ShopScreen.MENU;
        menuIndex = 0;
        listIndex = 0;
        quantity = 1;
        tab = 0;
        feedback = "";
        farewell = "";
        menu = buildMenu(target.getId());
        boolean lowHp = player.getHp() <= player.getMaxHp() * 0.35;
        speech = dialogue.greet(target.getId(), lowHp);
        shops.getStatistics().recordVisit(target.getId());
        target.setTalking(true);
        getSellableSlots(player.getInventory());
        forgeTarget = player.getInventory().getEquipped(EquipmentSlot.WEAPON) instanceof Weapon w ? w : null;
    }

    void close() {
        if (merchant != null) {
            merchant.setTalking(false);
        }
        merchant = null;
        screen = ShopScreen.MENU;
    }

    /** Fala de despedida da última sessão fechada (vazia se fechada sem despedida). */
    String getFarewell() {
        return farewell;
    }

    boolean isTalking() {
        return merchant != null && screen == ShopScreen.TALK;
    }

    private static List<MenuEntry> buildMenu(MerchantId id) {
        return switch (id) {
            case CHLOE -> List.of(new MenuEntry("Comprar armas", ShopScreen.BUY),
                    new MenuEntry("Aprimorar arma", ShopScreen.UPGRADE),
                    new MenuEntry("Vender equipamentos", ShopScreen.SELL),
                    new MenuEntry("Fundir equipamento (crédito da forja)", ShopScreen.SALVAGE),
                    new MenuEntry("Conversar", ShopScreen.TALK), new MenuEntry("Sair", null));
            case LUKE -> List.of(new MenuEntry("Comprar poções", ShopScreen.BUY),
                    new MenuEntry("Vender consumíveis", ShopScreen.SELL),
                    new MenuEntry("Conversar", ShopScreen.TALK), new MenuEntry("Sair", null));
            case CHRYS -> List.of(new MenuEntry("Comprar acessórios", ShopScreen.BUY),
                    new MenuEntry("Modificar Ressonâncias", ShopScreen.WEAVE),
                    new MenuEntry("Adquirir encantamentos", ShopScreen.ENCHANT),
                    new MenuEntry("Consultar modificações", ShopScreen.CONSULT),
                    new MenuEntry("Conversar", ShopScreen.TALK), new MenuEntry("Sair", null));
        };
    }

    // =====================================================================================
    // Atualização
    // =====================================================================================

    Outcome update(Player player) {
        if (merchant == null) {
            return Outcome.CLOSE;
        }
        getSellableSlots(player.getInventory());
        forgeTarget = player.getInventory().getEquipped(EquipmentSlot.WEAPON) instanceof Weapon w ? w : null;
        if (input.wasPressed(GameAction.PAUSE)) {
            if (screen == ShopScreen.MENU) {
                return leave();
            }
            screen = ShopScreen.MENU;
            feedback = "";
            return Outcome.NONE;
        }
        Point click = input.getClick();
        return switch (screen) {
            case MENU -> updateMenu(click);
            case TALK -> updateTalk(click);
            case BUY -> updateBuy(player, click);
            case SELL -> updateSell(player, click);
            case WEAVE -> updateWeave(player, click);
            case ENCHANT -> updateEnchant(player, click);
            case CONSULT -> confirmPressed() || click != null ? backToMenu() : Outcome.NONE;
            case UPGRADE -> updateUpgrade(player, click);
            case SALVAGE -> updateSalvage(player, click);
        };
    }

    /**
     * Fundir (1.3): o equipamento guardado vira crédito para a forja (60% do preço base, mais que a revenda).
     * Um caminho para partidas com azar: armas de categoria que não servem viram aprimoramento da arma em uso.
     */
    private Outcome updateSalvage(Player player, Point click) {
        List<Integer> slots = getSalvageSlots(player.getInventory());
        navigateList(slots.size(), false, click);
        boolean primary = confirmPressed() || (click != null && ShopLayout.PRIMARY.contains(click));
        if (click != null && ShopLayout.SECONDARY.contains(click)) {
            return backToMenu();
        }
        if (!primary || slots.isEmpty()) {
            return Outcome.NONE;
        }
        int slot = slots.get(Math.min(listIndex, slots.size() - 1));
        dungeonzero.items.ItemStack stack = player.getInventory().get(slot);
        if (stack == null) {
            return Outcome.NONE;
        }
        int value = ForgeSystem.salvageValue(stack.getItem());
        if (player.getWallet().getForgeCredit() >= dungeonzero.items.Wallet.MAX_FORGE_CREDIT) {
            setFeedback("O crédito da forja está no limite (" + dungeonzero.items.Wallet.MAX_FORGE_CREDIT
                    + "). Aprimore a arma primeiro.", false);
            return Outcome.NONE;
        }
        dungeonzero.items.Item item = player.getInventory().takeOne(slot);
        int added = player.getWallet().addForgeCredit(value);
        shops.getStatistics().recordSalvage(added);
        setFeedback("Fundido: " + item.getName() + " → +" + added + " de crédito da forja.", true);
        speech = dialogue.line(MerchantId.CHLOE, Context.SALE);
        merchant.react();
        listIndex = Math.max(0, Math.min(listIndex, getSalvageSlots(player.getInventory()).size() - 1));
        return Outcome.CHANGED;
    }

    /** Equipamentos guardados (não equipados) que podem ser fundidos. */
    List<Integer> getSalvageSlots(dungeonzero.items.Inventory inventory) {
        List<Integer> slots = new java.util.ArrayList<>();
        for (int i = 0; i < dungeonzero.items.Inventory.SIZE; i++) {
            dungeonzero.items.ItemStack stack = inventory.get(i);
            if (stack != null && stack.getItem() instanceof dungeonzero.items.Equipment
                    && ShopSystem.accepts(MerchantId.CHLOE, stack.getItem())) {
                slots.add(i); // os mesmos itens que a Chloe compra (a tela usa a mesma lista)
            }
        }
        return slots;
    }

    private Outcome updateUpgrade(Player player, Point click) {
        boolean primary = confirmPressed() || (click != null && ShopLayout.PRIMARY.contains(click));
        if (click != null && ShopLayout.SECONDARY.contains(click)) {
            return backToMenu();
        }
        if (!primary) {
            return Outcome.NONE;
        }
        Weapon weapon = forgeTarget;
        int price = weapon == null ? 0 : ForgeSystem.priceFor(weapon);
        ForgeSystem.Result result = ForgeSystem.upgrade(weapon, floor, player.getWallet());
        if (result.isSuccess()) {
            player.onEquipmentChanged();
            shops.getStatistics().recordForge(price);
            setFeedback(result.getMessage() + " " + weapon.getName() + ".", true);
            speech = dialogue.line(MerchantId.CHLOE, Context.PURCHASE);
            merchant.react();
            return Outcome.CHANGED;
        }
        setFeedback(result.getMessage(), false);
        if (result == ForgeSystem.Result.NOT_ENOUGH_GOLD) {
            speech = dialogue.line(MerchantId.CHLOE, Context.NOT_ENOUGH_GOLD);
        }
        return Outcome.NONE;
    }

    @Override
    public Weapon getForgeTarget() {
        return forgeTarget;
    }

    private boolean confirmPressed() {
        return input.wasPressed(GameAction.CONFIRM) || input.wasPressed(GameAction.INTERACT)
                || input.wasPressed(GameAction.ATTACK);
    }

    private int vertical() {
        return (input.wasPressed(GameAction.MOVE_DOWN) ? 1 : 0) - (input.wasPressed(GameAction.MOVE_UP) ? 1 : 0);
    }

    private int horizontal() {
        return (input.wasPressed(GameAction.MOVE_RIGHT) ? 1 : 0) - (input.wasPressed(GameAction.MOVE_LEFT) ? 1 : 0);
    }

    private Outcome leave() {
        farewell = merchant.getId().getDisplayName() + ": \u201C" + dialogue.line(merchant.getId(), Context.FAREWELL)
                + "\u201D";
        return Outcome.CLOSE;
    }

    private Outcome backToMenu() {
        screen = ShopScreen.MENU;
        return Outcome.NONE;
    }

    private Outcome updateMenu(Point click) {
        if (input.wasMouseMoved()) {
            int hover = ShopLayout.menuIndexAt(input.getMouseX(), input.getMouseY(), menu.size());
            if (hover >= 0) {
                menuIndex = hover;
            }
        }
        menuIndex = Math.floorMod(menuIndex + vertical(), menu.size());
        boolean chosen = confirmPressed();
        if (click != null) {
            int at = ShopLayout.menuIndexAt(click.x, click.y, menu.size());
            if (at >= 0) {
                menuIndex = at;
                chosen = true;
            }
        }
        if (!chosen) {
            return Outcome.NONE;
        }
        MenuEntry entry = menu.get(menuIndex);
        if (entry.screen() == null) {
            return leave();
        }
        screen = entry.screen();
        listIndex = 0;
        quantity = 1;
        feedback = "";
        if (screen == ShopScreen.TALK) {
            speech = dialogue.line(merchant.getId(), Context.CONVERSATION);
        }
        return Outcome.NONE;
    }

    private Outcome updateTalk(Point click) {
        if (confirmPressed() || (click != null && ShopLayout.PRIMARY.contains(click))) {
            speech = dialogue.line(merchant.getId(), Context.CONVERSATION);
        } else if (click != null && ShopLayout.SECONDARY.contains(click)) {
            return backToMenu();
        }
        return Outcome.NONE;
    }

    /** Navegação comum das listas (teclado, cursor e clique na linha). Retorna verdadeiro se clicou na linha. */
    private boolean navigateList(int rows, boolean tabs, Point click) {
        if (rows == 0) {
            listIndex = 0;
            return false;
        }
        if (input.wasMouseMoved()) {
            int hover = ShopLayout.listIndexAt(input.getMouseX(), input.getMouseY(), rows, tabs);
            if (hover >= 0) {
                listIndex = hover;
            }
        }
        int move = vertical();
        if (move != 0) {
            listIndex = Math.floorMod(listIndex + move, rows);
            quantity = 1;
        }
        listIndex = Math.min(listIndex, rows - 1);
        if (click != null) {
            int at = ShopLayout.listIndexAt(click.x, click.y, rows, tabs);
            if (at >= 0) {
                if (at != listIndex) {
                    quantity = 1;
                }
                listIndex = at;
                return true;
            }
        }
        return false;
    }

    // ---------- Compra (Chloe e Luke) ----------

    private Outcome updateBuy(Player player, Point click) {
        ShopInventory stock = getStock();
        navigateList(stock.size(), false, click);
        ShopItem offer = stock.get(listIndex);
        if (offer == null) {
            return Outcome.NONE;
        }
        if (merchant.getId() == MerchantId.LUKE) {
            int delta = horizontal();
            if (click != null && ShopLayout.QUANTITY_MINUS.contains(click)) {
                delta = -1;
            } else if (click != null && ShopLayout.QUANTITY_PLUS.contains(click)) {
                delta = 1;
            }
            int max = Math.max(1, Math.min(ShopConfig.MAX_PURCHASE_QUANTITY, offer.getStock()));
            quantity = Math.max(1, Math.min(max, quantity + delta));
        }
        boolean buy = confirmPressed() || (click != null && ShopLayout.PRIMARY.contains(click));
        if (!buy) {
            return Outcome.NONE;
        }
        int amount = merchant.getId() == MerchantId.LUKE ? quantity : 1;
        ShopTransaction t = shops.buy(merchant.getId(), floor, listIndex, amount, player.getInventory(),
                player.getWallet());
        if (t.isSuccess()) {
            String hint = offer.getItem() instanceof Equipment ? " Equipe pelo inventário [I]." : "";
            setFeedback("Comprado: " + offer.getItem().getName() + (amount > 1 ? " x" + amount : "") + " por "
                    + t.gold() + " de ouro." + hint, true);
            speech = dialogue.line(merchant.getId(), Context.PURCHASE);
            merchant.react();
            quantity = 1;
            return Outcome.CHANGED;
        }
        setFeedback(t.status().getMessage(), false);
        if (t.status() == ShopTransaction.Status.NOT_ENOUGH_GOLD) {
            speech = dialogue.line(merchant.getId(), Context.NOT_ENOUGH_GOLD);
        }
        return Outcome.NONE;
    }

    // ---------- Venda ----------

    private Outcome updateSell(Player player, Point click) {
        List<Integer> slots = getSellableSlots(player.getInventory());
        navigateList(slots.size(), false, click);
        boolean sell = confirmPressed() || (click != null && ShopLayout.PRIMARY.contains(click));
        if (!sell || slots.isEmpty()) {
            if (sell && merchant.getId() == MerchantId.CHRYS) {
                speech = dialogue.line(merchant.getId(), Context.NOT_ACCEPTED);
            }
            return Outcome.NONE;
        }
        ShopTransaction t = shops.sell(merchant.getId(), player.getInventory(), slots.get(listIndex),
                player.getWallet());
        if (t.isSuccess()) {
            setFeedback("Vendido: " + t.item().getName() + " por " + t.gold() + " de ouro.", true);
            speech = dialogue.line(merchant.getId(), Context.SALE);
            int remaining = getSellableSlots(player.getInventory()).size();
            listIndex = Math.max(0, Math.min(listIndex, remaining - 1));
            return Outcome.CHANGED;
        }
        setFeedback(t.status().getMessage(), false);
        if (t.status() == ShopTransaction.Status.NOT_ACCEPTED) {
            speech = dialogue.line(merchant.getId(), Context.NOT_ACCEPTED);
        }
        return Outcome.NONE;
    }

    // ---------- Tecelagem (Chrys) ----------

    private Outcome updateWeave(Player player, Point click) {
        int tabMove = horizontal();
        if (click != null) {
            int at = ShopLayout.tabAt(click.x, click.y, ResonanceCombination.values().length);
            if (at >= 0) {
                tabMove = at - tab;
            }
        }
        if (tabMove != 0) {
            tab = Math.floorMod(tab + tabMove, ResonanceCombination.values().length);
            listIndex = 0;
            feedback = "";
            return Outcome.NONE;
        }
        List<ResonanceModifier> rows = getWeaveRows();
        navigateList(rows.size(), true, click);
        ResonanceModifier selected = rows.get(listIndex);
        boolean primary = confirmPressed() || (click != null && ShopLayout.PRIMARY.contains(click));
        boolean secondary = input.wasPressed(GameAction.DISCARD)
                || (click != null && ShopLayout.SECONDARY.contains(click));
        ResonanceWeavingSystem.Result result = null;
        if (primary) {
            if (selected == null) {
                result = weaving.restore(getWeaveCombination());
            } else if (!weaving.getLoadout().owns(selected)) {
                result = weaving.buy(selected, floor, player.getWallet());
                if (result.isSuccess()) {
                    shops.getStatistics().recordModificationPurchase();
                }
            } else {
                result = weaving.equip(selected);
            }
        } else if (secondary) {
            result = weaving.restore(getWeaveCombination());
        }
        return applyWeaveResult(result, selected == null ? getWeaveCombination().getDisplayName() + " original"
                : selected.getDisplayName());
    }

    private Outcome updateEnchant(Player player, Point click) {
        List<ResonanceEnchantment> rows = getEnchantmentRows();
        navigateList(rows.size(), false, click);
        ResonanceEnchantment selected = rows.get(listIndex);
        boolean primary = confirmPressed() || (click != null && ShopLayout.PRIMARY.contains(click));
        boolean secondary = input.wasPressed(GameAction.DISCARD)
                || (click != null && ShopLayout.SECONDARY.contains(click));
        ResonanceWeavingSystem.Result result = null;
        if (primary) {
            if (!weaving.getLoadout().owns(selected)) {
                result = weaving.buy(selected, floor, player.getWallet());
                if (result.isSuccess()) {
                    shops.getStatistics().recordEnchantmentPurchase();
                }
            } else {
                result = weaving.equip(selected);
            }
        } else if (secondary) {
            result = weaving.unequipEnchantment();
        }
        return applyWeaveResult(result, selected.getDisplayName());
    }

    private Outcome applyWeaveResult(ResonanceWeavingSystem.Result result, String name) {
        if (result == null) {
            return Outcome.NONE;
        }
        if (result.isSuccess()) {
            setFeedback(result.getMessage() + " " + name + ".", true);
            if (result == ResonanceWeavingSystem.Result.BOUGHT) {
                speech = dialogue.line(MerchantId.CHRYS, Context.PURCHASE);
                merchant.react();
            }
            return Outcome.CHANGED;
        }
        setFeedback(result.getMessage(), false);
        if (result == ResonanceWeavingSystem.Result.NOT_ENOUGH_GOLD) {
            speech = dialogue.line(MerchantId.CHRYS, Context.NOT_ENOUGH_GOLD);
        }
        return Outcome.NONE;
    }

    private void setFeedback(String text, boolean positive) {
        feedback = text;
        feedbackPositive = positive;
    }

    // =====================================================================================
    // MerchantSessionView
    // =====================================================================================

    @Override
    public boolean isOpen() {
        return merchant != null;
    }

    @Override
    public MerchantId getMerchant() {
        return merchant == null ? null : merchant.getId();
    }

    @Override
    public ShopScreen getScreen() {
        return screen;
    }

    @Override
    public List<String> getMenuOptions() {
        return menu.stream().map(MenuEntry::label).toList();
    }

    @Override
    public int getMenuIndex() {
        return menuIndex;
    }

    @Override
    public int getListIndex() {
        return listIndex;
    }

    @Override
    public int getQuantity() {
        return quantity;
    }

    @Override
    public String getSpeech() {
        return speech;
    }

    @Override
    public String getFeedback() {
        return feedback;
    }

    @Override
    public boolean isFeedbackPositive() {
        return feedbackPositive;
    }

    @Override
    public int getFloor() {
        return floor;
    }

    @Override
    public ShopInventory getStock() {
        return shops.stockFor(merchant.getId(), floor);
    }

    @Override
    public List<Integer> getSellableSlots() {
        return sellableCache;
    }

    private List<Integer> sellableCache = List.of();

    /** Atualiza e devolve os espaços vendíveis. */
    private List<Integer> getSellableSlots(Inventory inventory) {
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < Inventory.SIZE; i++) {
            ItemStack stack = inventory.get(i);
            if (stack != null && ShopSystem.accepts(merchant.getId(), stack.getItem())) {
                slots.add(i);
            }
        }
        sellableCache = List.copyOf(slots);
        return sellableCache;
    }

    @Override
    public ResonanceCombination getWeaveCombination() {
        return ResonanceCombination.values()[tab];
    }

    @Override
    public List<ResonanceModifier> getWeaveRows() {
        List<ResonanceModifier> rows = new ArrayList<>();
        rows.add(null);
        rows.addAll(ResonanceModifier.of(getWeaveCombination()));
        return rows;
    }

    @Override
    public List<ResonanceEnchantment> getEnchantmentRows() {
        return Arrays.asList(ResonanceEnchantment.values());
    }

    @Override
    public String getPrimaryLabel() {
        if (merchant == null) {
            return "";
        }
        ResonanceLoadout loadout = weaving.getLoadout();
        return switch (screen) {
            case BUY -> "Comprar";
            case SELL -> sellableCache.isEmpty() ? "" : "Vender";
            case SALVAGE -> sellableCache.isEmpty() ? "" : "Fundir";
            case TALK -> "Continuar";
            case WEAVE -> {
                ResonanceModifier selected = getWeaveRows().get(Math.min(listIndex, 3));
                if (selected == null) {
                    yield loadout.modifierFor(getWeaveCombination()) == null ? "" : "Restaurar";
                }
                if (!loadout.owns(selected)) {
                    yield ResonanceWeavingSystem.isAvailable(selected, floor) ? "Comprar" : "";
                }
                yield loadout.modifierFor(selected.getCombination()) == selected ? "" : "Equipar";
            }
            case ENCHANT -> {
                ResonanceEnchantment selected = getEnchantmentRows().get(Math.min(listIndex, 3));
                if (!loadout.owns(selected)) {
                    yield ResonanceWeavingSystem.isAvailable(selected, floor) ? "Comprar" : "";
                }
                yield loadout.getEnchantment() == selected ? "" : "Equipar";
            }
            case CONSULT -> "Voltar";
            case UPGRADE -> forgeTarget == null
                    || forgeTarget.getUpgradeLevel() >= Math.min(Weapon.MAX_UPGRADE, ShopConfig.maxUpgradeLevel(floor))
                    ? "" : "Aprimorar";
            case MENU -> "";
        };
    }

    @Override
    public String getSecondaryLabel() {
        if (merchant == null) {
            return "";
        }
        return switch (screen) {
            case WEAVE -> weaving.getLoadout().modifierFor(getWeaveCombination()) == null ? "" : "Restaurar original";
            case ENCHANT -> weaving.getLoadout().getEnchantment() == null ? "" : "Remover";
            case TALK, UPGRADE, SALVAGE -> "Voltar";
            default -> "";
        };
    }
}
