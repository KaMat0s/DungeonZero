package dungeonzero.ui;

import dungeonzero.combat.ResonanceCombination;
import dungeonzero.combat.ResonanceEnchantment;
import dungeonzero.combat.ResonanceLoadout;
import dungeonzero.combat.ResonanceModifier;
import dungeonzero.combat.ResonanceWeavingSystem;
import dungeonzero.entities.Player;
import dungeonzero.entities.npc.Merchant;
import dungeonzero.entities.npc.MerchantProfile;
import dungeonzero.items.BuffPotion;
import dungeonzero.items.Consumable;
import dungeonzero.items.Equipment;
import dungeonzero.items.Item;
import dungeonzero.items.ItemStack;
import dungeonzero.items.Potion;
import dungeonzero.items.Rarity;
import dungeonzero.items.Weapon;
import dungeonzero.shop.ForgeSystem;
import dungeonzero.shop.MerchantId;
import dungeonzero.shop.ShopConfig;
import dungeonzero.shop.PriceCalculator;
import dungeonzero.shop.ShopInventory;
import dungeonzero.shop.ShopItem;
import dungeonzero.utils.AssetManager;
import dungeonzero.utils.GameConfig;
import dungeonzero.utils.Palette;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Locale;

/**
 * Interface das lojas: componentes compartilhados (retrato animado, fala, ouro, listas, botões e comparações)
 * com tema próprio de cada mercador. A Tecelagem de Ressonâncias usa a mesma base com abas e comparação
 * original x modificada. Raridades usam cor e símbolo (losangos), nunca só cor.
 */
public final class ShopPanel {

    private static final Font TITLE = new Font(Font.SERIF, Font.BOLD, 26);
    private static final Font SUBTITLE = new Font(Font.SERIF, Font.ITALIC, 15);
    private static final Font HEADER = new Font(Font.MONOSPACED, Font.BOLD, 13);
    private static final Font BODY = new Font(Font.MONOSPACED, Font.PLAIN, 12);
    private static final Font BODY_BOLD = new Font(Font.MONOSPACED, Font.BOLD, 12);
    private static final Font SPEECH = new Font(Font.SERIF, Font.ITALIC, 15);
    private static final Font MENU = new Font(Font.SERIF, Font.BOLD, 19);
    private static final Color OVERLAY = new Color(6, 3, 10, 190);
    private static final Color BETTER = new Color(110, 220, 120);
    private static final Color WORSE = new Color(240, 96, 96);
    private static final Color TEXT = Palette.UI_TEXT;
    private static final Color MUTED = Palette.UI_TEXT_MUTED;

    /** Tema de cores de cada loja. */
    private record Theme(Color panel, Color inner, Color border, Color accent, Color highlight) {
    }

    private static final Theme FORGE = new Theme(new Color(34, 14, 16, 245), new Color(52, 22, 24),
            new Color(176, 104, 52), new Color(214, 162, 58), new Color(150, 30, 44));
    private static final Theme ALCHEMY = new Theme(new Color(30, 20, 16, 245), new Color(48, 32, 26),
            new Color(140, 92, 54), new Color(214, 162, 58), new Color(118, 62, 170));
    private static final Theme ATELIER = new Theme(new Color(20, 12, 30, 245), new Color(34, 20, 48),
            new Color(120, 70, 180), new Color(214, 162, 58), new Color(98, 44, 140));

    private final AssetManager assets;

    public ShopPanel(AssetManager assets) {
        this.assets = assets;
    }

    private static Theme theme(MerchantId id) {
        return switch (id) {
            case CHLOE -> FORGE;
            case LUKE -> ALCHEMY;
            case CHRYS -> ATELIER;
        };
    }

    public void render(Graphics2D g, GameView view) {
        MerchantSessionView session = view.getShopSession();
        if (session == null || !session.isOpen()) {
            return;
        }
        MerchantId id = session.getMerchant();
        Theme theme = theme(id);
        Player player = view.getPlayer();
        g.setColor(OVERLAY);
        ScreenBounds.fill(g);
        Rectangle p = ShopLayout.PANEL;
        g.setColor(theme.panel());
        g.fillRect(p.x, p.y, p.width, p.height);
        Stroke old = g.getStroke();
        g.setStroke(new BasicStroke(3f));
        g.setColor(theme.border());
        g.drawRect(p.x, p.y, p.width, p.height);
        g.setStroke(old);
        g.setColor(theme.accent());
        g.drawRect(p.x + 5, p.y + 5, p.width - 10, p.height - 10);

        drawHeader(g, session, theme, player);
        drawLeftColumn(g, view, session, theme, player);
        switch (session.getScreen()) {
            case MENU -> drawMenu(g, session, theme);
            case BUY -> {
                switch (id) {
                    case LUKE -> drawPotionShop(g, session, theme, player);
                    case CHLOE -> drawWeaponShop(g, session, theme, player);
                    case CHRYS -> drawAccessoryShop(g, session, theme, player);
                }
            }
            case SELL, SALVAGE -> drawSell(g, session, theme, player);
            case TALK -> drawTalk(g, session, theme);
            case WEAVE -> drawWeave(g, view, session, theme);
            case ENCHANT -> drawEnchant(g, view, session, theme);
            case CONSULT -> drawConsult(g, view, theme);
            case UPGRADE -> drawForge(g, session, theme, player);
        }
        drawButtons(g, session, theme);
        drawFooter(g, session);
    }

    // =====================================================================================
    // Partes comuns
    // =====================================================================================

    private void drawHeader(Graphics2D g, MerchantSessionView session, Theme theme, Player player) {
        MerchantId id = session.getMerchant();
        boolean atelier = id == MerchantId.CHRYS && session.getScreen() != ShopScreen.MENU
                && session.getScreen() != ShopScreen.TALK && session.getScreen() != ShopScreen.BUY;
        g.setFont(TITLE);
        HUD.shadowText(g, atelier ? "Tecelagem de Ressonâncias" : id.getShopName(), ShopLayout.CONTENT_X, 62,
                theme.accent());
        g.setFont(SUBTITLE);
        String sub = switch (session.getScreen()) {
            case MENU -> "O que deseja?";
            case BUY -> switch (id) {
                case CHLOE -> "Armas à venda — andar " + session.getFloor();
                case LUKE -> "Poções à venda — andar " + session.getFloor();
                case CHRYS -> "Acessórios à venda — andar " + session.getFloor();
            };
            case SELL -> "Revenda: 40% do preço base";
            case SALVAGE -> "Fundir: 60% do preço base vira crédito da forja (guardado: "
                    + player.getWallet().getForgeCredit() + "/" + dungeonzero.items.Wallet.MAX_FORGE_CREDIT + ")";
            case TALK -> "Conversa";
            case WEAVE -> "Modificações de Ressonância";
            case ENCHANT -> "Encantamentos de frequência (apenas um equipado)";
            case CONSULT -> "Suas modificações";
            case UPGRADE -> "Forja — andar " + session.getFloor() + " (limite: nível "
                    + ShopConfig.maxUpgradeLevel(session.getFloor()) + ")";
        };
        HUD.shadowText(g, sub, ShopLayout.CONTENT_X, 84, MUTED);
    }

    private void drawLeftColumn(Graphics2D g, GameView view, MerchantSessionView session, Theme theme,
                                Player player) {
        MerchantId id = session.getMerchant();
        Rectangle box = ShopLayout.PORTRAIT;
        g.setColor(theme.inner());
        g.fillRect(box.x - 6, box.y - 6, box.width + 12, box.height + 12);
        g.setColor(theme.border());
        g.drawRect(box.x - 6, box.y - 6, box.width + 12, box.height + 12);
        // Retrato da imagem individual; pisca e fala junto com o sprite do mercador no Santuário.
        Merchant merchant = view.getCurrentRoom().getMerchant(id);
        BufferedImage frame = assets.get(portraitKey(id, merchant));
        g.setClip(box.x - 5, box.y - 5, box.width + 10, box.height + 10);
        g.drawImage(frame, box.x + (box.width - frame.getWidth()) / 2, box.y + box.height - frame.getHeight(), null);
        g.setClip(null);
        g.setFont(MENU);
        HUD.shadowText(g, id.getDisplayName(), box.x - 4, box.y + box.height + 30, TEXT);
        g.setFont(SUBTITLE);
        HUD.shadowText(g, id.getTitle(), box.x - 4, box.y + box.height + 50, theme.accent());
        // Ouro disponível
        g.setFont(HEADER);
        int goldX = box.x + box.width + 14;
        g.drawImage(assets.get("coin_0"), goldX, box.y + 2, 24, 24, null);
        HUD.shadowText(g, String.valueOf(player.getGold()), goldX, box.y + 46, Palette.UI_TEXT_GOLD);
        HUD.shadowText(g, "ouro", goldX, box.y + 62, MUTED);
        // Fala
        Rectangle s = ShopLayout.SPEECH;
        g.setColor(theme.inner());
        g.fillRect(s.x, s.y, s.width, s.height);
        g.setColor(theme.border());
        g.drawRect(s.x, s.y, s.width, s.height);
        g.setFont(SPEECH);
        FontMetrics fm = g.getFontMetrics();
        int y = s.y + 24;
        for (String line : TutorialOverlay.wrap("\u201C" + session.getSpeech() + "\u201D", fm, s.width - 24)) {
            HUD.shadowText(g, line, s.x + 12, y, TEXT);
            y += 20;
            if (y > s.y + s.height - 6) {
                break;
            }
        }
    }

    /** Quadro do retrato: fala/reação abrem a boca, a piscada do sprite fecha os olhos. */
    static String portraitKey(MerchantId id, Merchant merchant) {
        String base = "portrait_" + MerchantProfile.of(id).getSpritePrefix();
        if (merchant == null) {
            return base;
        }
        String key = merchant.getSpriteKey();
        if (key.endsWith("_talk_0") || key.endsWith("_react_0")) {
            return base + "_talk";
        }
        if (key.endsWith("_blink_0")) {
            return base + "_blink";
        }
        return base;
    }

    private void drawMenu(Graphics2D g, MerchantSessionView session, Theme theme) {
        List<String> options = session.getMenuOptions();
        g.setFont(MENU);
        for (int i = 0; i < options.size(); i++) {
            Rectangle r = ShopLayout.menuRow(i);
            boolean selected = i == session.getMenuIndex();
            g.setColor(selected ? theme.highlight() : theme.inner());
            g.fillRect(r.x, r.y, r.width, r.height);
            g.setColor(selected ? theme.accent() : theme.border());
            g.drawRect(r.x, r.y, r.width, r.height);
            HUD.shadowText(g, (selected ? "▸ " : "  ") + options.get(i), r.x + 16, r.y + 32,
                    selected ? Palette.UI_TEXT_GOLD : TEXT);
        }
    }

    private void drawRow(Graphics2D g, Rectangle r, boolean selected, Theme theme, boolean dim) {
        g.setColor(selected ? theme.highlight() : theme.inner());
        g.fillRect(r.x, r.y, r.width, r.height);
        g.setColor(selected ? theme.accent() : (dim ? new Color(60, 50, 70) : theme.border()));
        g.drawRect(r.x, r.y, r.width, r.height);
    }

    private void drawDetailBox(Graphics2D g, Theme theme) {
        Rectangle d = ShopLayout.DETAIL;
        g.setColor(theme.inner());
        g.fillRect(d.x, d.y, d.width, d.height);
        g.setColor(theme.border());
        g.drawRect(d.x, d.y, d.width, d.height);
    }

    /** Símbolo da raridade: losangos (1 a 4) na cor da raridade, mais o nome. */
    static void drawRarity(Graphics2D g, Rarity rarity, int x, int y) {
        Color color = HUDColors.of(rarity);
        for (int i = 0; i < rarity.getTier(); i++) {
            int cx = x + 4 + i * 9;
            int[] xs = {cx, cx + 4, cx, cx - 4};
            int[] ys = {y - 8, y - 4, y, y - 4};
            g.setColor(color);
            g.fillPolygon(xs, ys, 4);
            g.setColor(Color.BLACK);
            g.drawPolygon(xs, ys, 4);
        }
        g.setFont(BODY);
        HUD.shadowText(g, rarity.getDisplayName(), x + 8 + rarity.getTier() * 9, y, color);
    }

    private void drawButtons(Graphics2D g, MerchantSessionView session, Theme theme) {
        drawButton(g, ShopLayout.PRIMARY, session.getPrimaryLabel(), theme, true);
        drawButton(g, ShopLayout.SECONDARY, session.getSecondaryLabel(), theme, false);
    }

    private void drawButton(Graphics2D g, Rectangle r, String label, Theme theme, boolean primary) {
        if (label == null || label.isEmpty()) {
            return;
        }
        g.setColor(primary ? theme.highlight() : theme.inner());
        g.fillRect(r.x, r.y, r.width, r.height);
        g.setColor(theme.accent());
        g.drawRect(r.x, r.y, r.width, r.height);
        g.setFont(BODY_BOLD);
        FontMetrics fm = g.getFontMetrics();
        String text = (primary ? "[Enter] " : "[X] ") + label;
        if (fm.stringWidth(text) > r.width - 8) {
            text = label;
        }
        HUD.shadowText(g, text, r.x + (r.width - fm.stringWidth(text)) / 2, r.y + 23, TEXT);
    }

    private void drawFooter(Graphics2D g, MerchantSessionView session) {
        g.setFont(BODY);
        int y = ShopLayout.PANEL.y + ShopLayout.PANEL.height - 16;
        String hints = switch (session.getScreen()) {
            case MENU -> "[↑↓] escolher   [Enter] confirmar   [ESC] sair   (mouse: clique)";
            case BUY -> switch (session.getMerchant()) {
                case LUKE -> "[↑↓] produto   [←→] quantidade   [Enter] comprar   [ESC] voltar";
                case CHLOE -> "[↑↓] arma   [Enter] comprar   [ESC] voltar";
                case CHRYS -> "[↑↓] acessório   [Enter] comprar   [ESC] voltar";
            };
            case SELL -> "[↑↓] item   [Enter] vender uma unidade   [ESC] voltar";
            case SALVAGE -> "[↑↓] item   [Enter] fundir em crédito da forja   [ESC] voltar";
            case TALK -> "[Enter] continuar   [ESC] voltar";
            case WEAVE -> "[←→] combinação   [↑↓] modificação   [Enter] comprar/equipar   [X] original   [ESC] voltar";
            case ENCHANT -> "[↑↓] encantamento   [Enter] comprar/equipar   [X] remover   [ESC] voltar";
            case CONSULT -> "[Enter] ou [ESC] voltar";
            case UPGRADE -> "[Enter] aprimorar a arma equipada   [ESC] voltar";
        };
        HUD.shadowText(g, hints, ShopLayout.PANEL.x + 20, y, MUTED);
        String feedback = session.getFeedback();
        if (feedback != null && !feedback.isEmpty()) {
            g.setFont(BODY_BOLD);
            HUD.shadowText(g, feedback, ShopLayout.CONTENT_X, ShopLayout.PRIMARY.y + 22 - 40,
                    session.isFeedbackPositive() ? BETTER : WORSE);
        }
    }

    // =====================================================================================
    // Chloe: armas e comparação com a arma equipada
    // =====================================================================================

    private void drawWeaponShop(Graphics2D g, MerchantSessionView session, Theme theme, Player player) {
        ShopInventory stock = session.getStock();
        drawOfferList(g, session, theme, stock);
        drawDetailBox(g, theme);
        ShopItem offer = stock.get(session.getListIndex());
        if (offer == null || !(offer.getItem() instanceof Weapon weapon)) {
            return;
        }
        Rectangle d = ShopLayout.DETAIL;
        int x = d.x + 12;
        int y = d.y + 22;
        g.drawImage(assets.get(weapon.getSpriteKey()), x, y - 14, 32, 32, null);
        g.setFont(HEADER);
        HUD.shadowText(g, weapon.getName(), x + 40, y, HUDColors.of(weapon.getRarity()));
        drawRarity(g, weapon.getRarity(), x + 40, y + 18);
        y += 40;
        g.setFont(BODY);
        for (String line : TutorialOverlay.wrap(weapon.getDescription(), g.getFontMetrics(), d.width - 24)) {
            HUD.shadowText(g, line, x, y, MUTED);
            y += 15;
        }
        y += 6;
        Weapon current = player.getWeapon();
        g.setFont(BODY_BOLD);
        HUD.shadowText(g, "Equipada: " + (current == null ? "nenhuma" : current.getName()), x, y, TEXT);
        y += 20;
        int base = player.getBaseAttack();
        y = compare(g, x, y, "Dano", "+" + weapon.getAttackBonus(), current == null ? 0 : current.getAttackBonus(),
                weapon.getAttackBonus(), true);
        y = compare(g, x, y, "Alcance", weapon.getReach() + " px", current == null ? 30 : current.getReach(),
                weapon.getReach(), true);
        y = compareD(g, x, y, "Recarga", fmt(weapon.getCooldown()) + " s",
                current == null ? GameConfig.PLAYER_ATTACK_COOLDOWN : current.getCooldown(), weapon.getCooldown(),
                false);
        y = compareD(g, x, y, "Velocidade", fmt(weapon.getAttacksPerSecond()) + "/s",
                current == null ? 1 / GameConfig.PLAYER_ATTACK_COOLDOWN : current.getAttacksPerSecond(),
                weapon.getAttacksPerSecond(), true);
        double dpsNow = current == null ? base / GameConfig.PLAYER_ATTACK_COOLDOWN : current.estimatedDps(base);
        y = compareD(g, x, y, "DPS estimado*", fmt(weapon.estimatedDps(base)), dpsNow, weapon.estimatedDps(base),
                true);
        g.setFont(BODY);
        HUD.shadowText(g, "Categoria: " + weapon.getWeaponCategory().getDisplayName(), x, y, TEXT);
        y += 15;
        HUD.shadowText(g, "Área: " + weapon.getWeaponCategory().getShape().getDisplayName() + " · "
                + weapon.getWeaponCategory().describeTargets(), x, y, TEXT);
        y += 15;
        HUD.shadowText(g, dungeonzero.combat.WeaponResonance.describe(weapon.getWeaponCategory()), x, y, TEXT);
        y += 15;
        HUD.shadowText(g, "Efeito: " + weapon.getEffect().getDescription(), x, y, TEXT);
        y += 18;
        HUD.shadowText(g, "* estimativa sem defesa inimiga", x, y, MUTED);
    }

    /** Chrys: acessórios, com efeitos (penalidades em vermelho) e o acessório equipado para comparar. */
    private void drawAccessoryShop(Graphics2D g, MerchantSessionView session, Theme theme, Player player) {
        ShopInventory stock = session.getStock();
        drawOfferList(g, session, theme, stock);
        drawDetailBox(g, theme);
        ShopItem offer = stock.get(session.getListIndex());
        if (offer == null || !(offer.getItem() instanceof Equipment item)) {
            return;
        }
        Rectangle d = ShopLayout.DETAIL;
        int x = d.x + 12;
        int y = d.y + 22;
        g.drawImage(assets.get(item.getSpriteKey()), x, y - 14, 32, 32, null);
        g.setFont(HEADER);
        HUD.shadowText(g, item.getName(), x + 40, y, HUDColors.of(item.getRarity()));
        drawRarity(g, item.getRarity(), x + 40, y + 18);
        y += 40;
        g.setFont(BODY);
        for (String line : TutorialOverlay.wrap(item.getDescription(), g.getFontMetrics(), d.width - 24)) {
            HUD.shadowText(g, line, x, y, MUTED);
            y += 15;
        }
        y += 6;
        g.setFont(BODY_BOLD);
        HUD.shadowText(g, "Efeitos", x, y, TEXT);
        y += 17;
        g.setFont(BODY);
        for (String line : item.getEffectLines()) {
            HUD.shadowText(g, line, x, y, Equipment.isDrawbackLine(line) ? WORSE : BETTER);
            y += 15;
        }
        y += 8;
        Equipment current = player.getInventory().getEquipped(item.getSlot());
        g.setFont(BODY_BOLD);
        HUD.shadowText(g, "Equipado: " + (current == null ? "nenhum" : current.getName()), x, y, TEXT);
        if (current != null) {
            y += 16;
            g.setFont(BODY);
            for (String line : current.getEffectLines()) {
                HUD.shadowText(g, line, x, y, MUTED);
                y += 15;
            }
        }
    }

    private int compare(Graphics2D g, int x, int y, String label, String value, int now, int after,
                        boolean higherIsBetter) {
        return compareD(g, x, y, label, value, now, after, higherIsBetter);
    }

    /** Linha de comparação: valor novo e seta ▲ (melhor) ou ▼ (pior) em relação ao equipado. */
    private int compareD(Graphics2D g, int x, int y, String label, String value, double now, double after,
                         boolean higherIsBetter) {
        g.setFont(BODY);
        HUD.shadowText(g, label, x, y, MUTED);
        HUD.shadowText(g, value, x + 120, y, TEXT);
        if (Math.abs(after - now) > 1e-6) {
            boolean better = (after > now) == higherIsBetter;
            HUD.shadowText(g, better ? "▲ melhor" : "▼ pior", x + 196, y, better ? BETTER : WORSE);
        } else {
            HUD.shadowText(g, "= igual", x + 196, y, MUTED);
        }
        return y + 16;
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.2f", v).replace('.', ',');
    }

    private void drawOfferList(Graphics2D g, MerchantSessionView session, Theme theme, ShopInventory stock) {
        for (int i = 0; i < Math.min(stock.size(), ShopLayout.MAX_LIST_ROWS); i++) {
            ShopItem offer = stock.get(i);
            Rectangle r = ShopLayout.listRow(i, false);
            drawRow(g, r, i == session.getListIndex(), theme, offer.isSoldOut());
            Item item = offer.getItem();
            g.drawImage(assets.get(item.getSpriteKey()), r.x + 4, r.y + 4, 32, 32, null);
            g.setFont(BODY_BOLD);
            HUD.shadowText(g, item.getName(), r.x + 42, r.y + 17,
                    offer.isSoldOut() ? MUTED : HUDColors.of(item.getRarity()));
            g.setFont(BODY);
            String right = offer.isSoldOut() ? "esgotado" : offer.getPrice() + " ouro";
            HUD.shadowText(g, right, r.x + r.width - 8 - g.getFontMetrics().stringWidth(right), r.y + 17,
                    offer.isSoldOut() ? WORSE : Palette.UI_TEXT_GOLD);
            HUD.shadowText(g, "estoque " + offer.getStock(), r.x + 42, r.y + 33, MUTED);
        }
        if (stock.size() == 0) {
            g.setFont(BODY);
            HUD.shadowText(g, "Nada à venda.", ShopLayout.CONTENT_X, ShopLayout.CONTENT_TOP + 20, MUTED);
        }
    }

    // =====================================================================================
    // Luke: poções com quantidade
    // =====================================================================================

    private void drawPotionShop(Graphics2D g, MerchantSessionView session, Theme theme, Player player) {
        ShopInventory stock = session.getStock();
        drawOfferList(g, session, theme, stock);
        drawDetailBox(g, theme);
        ShopItem offer = stock.get(session.getListIndex());
        if (offer == null) {
            return;
        }
        Item item = offer.getItem();
        Rectangle d = ShopLayout.DETAIL;
        int x = d.x + 12;
        int y = d.y + 22;
        g.drawImage(assets.get(item.getSpriteKey()), x, y - 14, 32, 32, null);
        g.setFont(HEADER);
        HUD.shadowText(g, item.getName(), x + 40, y, HUDColors.of(item.getRarity()));
        drawRarity(g, item.getRarity(), x + 40, y + 18);
        y += 40;
        g.setFont(BODY);
        for (String line : TutorialOverlay.wrap(item.getDescription(), g.getFontMetrics(), d.width - 24)) {
            HUD.shadowText(g, line, x, y, MUTED);
            y += 15;
        }
        y += 6;
        g.setFont(BODY_BOLD);
        String effect = item instanceof BuffPotion b ? b.getBuff().getShortDescription()
                : ((Potion) item).getEffectLines().get(0);
        HUD.shadowText(g, "Efeito: " + effect, x, y, BETTER);
        y += 18;
        g.setFont(BODY);
        String duration = item instanceof BuffPotion b ? Math.round(b.getDurationSeconds()) + " s"
                : "instantânea";
        HUD.shadowText(g, "Duração: " + duration, x, y, TEXT);
        y += 16;
        HUD.shadowText(g, "Você possui: " + player.getInventory().count(item.getId()), x, y, TEXT);
        y += 16;
        HUD.shadowText(g, "Em estoque: " + offer.getStock(), x, y, TEXT);
        y += 16;
        HUD.shadowText(g, "Preço unitário: " + offer.getPrice() + " ouro", x, y, TEXT);
        // Quantidade
        Rectangle minus = ShopLayout.QUANTITY_MINUS;
        Rectangle plus = ShopLayout.QUANTITY_PLUS;
        for (Rectangle r : new Rectangle[]{minus, plus}) {
            g.setColor(theme.highlight());
            g.fillRect(r.x, r.y, r.width, r.height);
            g.setColor(theme.accent());
            g.drawRect(r.x, r.y, r.width, r.height);
        }
        g.setFont(HEADER);
        HUD.shadowText(g, "−", minus.x + 13, minus.y + 20, TEXT);
        HUD.shadowText(g, "+", plus.x + 13, plus.y + 20, TEXT);
        HUD.shadowText(g, "x" + session.getQuantity(), minus.x + 50, minus.y + 20, TEXT);
        int total = offer.getPrice() * session.getQuantity();
        HUD.shadowText(g, "Total: " + total + " ouro", minus.x, minus.y + 56,
                player.getGold() >= total ? Palette.UI_TEXT_GOLD : WORSE);
        g.setFont(BODY);
        HUD.shadowText(g, "Efeitos iguais não acumulam: renovam.", minus.x, minus.y + 76, MUTED);
    }

    // =====================================================================================
    // Venda
    // =====================================================================================

    private void drawSell(Graphics2D g, MerchantSessionView session, Theme theme, Player player) {
        List<Integer> slots = session.getSellableSlots();
        drawDetailBox(g, theme);
        if (slots.isEmpty()) {
            g.setFont(BODY);
            String what = session.getMerchant() == MerchantId.LUKE ? "consumíveis" : "equipamentos guardados";
            HUD.shadowText(g, "Você não tem " + what + " para vender.", ShopLayout.CONTENT_X,
                    ShopLayout.CONTENT_TOP + 20, MUTED);
            HUD.shadowText(g, "Itens equipados não podem ser vendidos.", ShopLayout.CONTENT_X,
                    ShopLayout.CONTENT_TOP + 40, MUTED);
            return;
        }
        for (int i = 0; i < Math.min(slots.size(), ShopLayout.MAX_LIST_ROWS); i++) {
            ItemStack stack = player.getInventory().get(slots.get(i));
            if (stack == null) {
                continue;
            }
            Item item = stack.getItem();
            Rectangle r = ShopLayout.listRow(i, false);
            drawRow(g, r, i == session.getListIndex(), theme, false);
            g.drawImage(assets.get(item.getSpriteKey()), r.x + 4, r.y + 4, 32, 32, null);
            g.setFont(BODY_BOLD);
            HUD.shadowText(g, item.getName() + (stack.getCount() > 1 ? " x" + stack.getCount() : ""), r.x + 42,
                    r.y + 17, HUDColors.of(item.getRarity()));
            g.setFont(BODY);
            String price = session.getScreen() == ShopScreen.SALVAGE
                    ? "+" + dungeonzero.shop.ForgeSystem.salvageValue(item) + " crédito"
                    : PriceCalculator.resalePrice(item) + " ouro";
            HUD.shadowText(g, price, r.x + r.width - 8 - g.getFontMetrics().stringWidth(price), r.y + 17,
                    Palette.UI_TEXT_GOLD);
        }
        ItemStack selected = player.getInventory().get(slots.get(Math.min(session.getListIndex(), slots.size() - 1)));
        if (selected == null) {
            return;
        }
        Item item = selected.getItem();
        Rectangle d = ShopLayout.DETAIL;
        int x = d.x + 12;
        int y = d.y + 22;
        g.setFont(HEADER);
        HUD.shadowText(g, item.getName(), x, y, HUDColors.of(item.getRarity()));
        drawRarity(g, item.getRarity(), x, y + 18);
        y += 40;
        g.setFont(BODY);
        for (String line : item.getEffectLines()) {
            HUD.shadowText(g, line, x, y, Equipment.isDrawbackLine(line) ? Palette.UI_TEXT_DANGER : TEXT);
            y += 15;
        }
        y += 8;
        HUD.shadowText(g, "Preço base: " + item.getBasePrice() + " ouro", x, y, MUTED);
        y += 16;
        g.setFont(BODY_BOLD);
        HUD.shadowText(g, "Você recebe: " + PriceCalculator.resalePrice(item) + " ouro", x, y,
                Palette.UI_TEXT_GOLD);
        if (item instanceof Consumable && selected.getCount() > 1) {
            g.setFont(BODY);
            HUD.shadowText(g, "Vende uma unidade por vez.", x, y + 18, MUTED);
        }
    }

    // =====================================================================================
    // Conversa
    // =====================================================================================

    private void drawTalk(Graphics2D g, MerchantSessionView session, Theme theme) {
        Rectangle box = new Rectangle(ShopLayout.CONTENT_X, ShopLayout.CONTENT_TOP, 604, 300);
        g.setColor(theme.inner());
        g.fillRect(box.x, box.y, box.width, box.height);
        g.setColor(theme.border());
        g.drawRect(box.x, box.y, box.width, box.height);
        g.setFont(new Font(Font.SERIF, Font.ITALIC, 22));
        int y = box.y + 50;
        for (String line : TutorialOverlay.wrap("\u201C" + session.getSpeech() + "\u201D", g.getFontMetrics(),
                box.width - 40)) {
            HUD.shadowText(g, line, box.x + 20, y, TEXT);
            y += 32;
        }
    }

    // =====================================================================================
    // Chrys: Tecelagem de Ressonâncias
    // =====================================================================================

    private static final String[] COMBO_LABELS = {"Fúria + Reflexo", "Reflexo + Fortaleza", "Fúria + Fortaleza"};

    private void drawWeave(Graphics2D g, GameView view, MerchantSessionView session, Theme theme) {
        ResonanceLoadout loadout = view.getResonanceLoadout();
        ResonanceCombination combo = session.getWeaveCombination();
        ResonanceCombination[] combos = ResonanceCombination.values();
        for (int i = 0; i < combos.length; i++) {
            Rectangle t = ShopLayout.tab(i);
            boolean selected = combos[i] == combo;
            g.setColor(selected ? theme.highlight() : theme.inner());
            g.fillRect(t.x, t.y, t.width, t.height);
            g.setColor(selected ? theme.accent() : theme.border());
            g.drawRect(t.x, t.y, t.width, t.height);
            g.setFont(BODY_BOLD);
            HUD.shadowText(g, combos[i].getDisplayName(), t.x + 8, t.y + 20, selected ? Palette.UI_TEXT_GOLD : TEXT);
        }
        g.setFont(BODY);
        HUD.shadowText(g, COMBO_LABELS[combo.ordinal()] + " = " + combo.getDisplayName(), ShopLayout.CONTENT_X,
                ShopLayout.CONTENT_TOP + ShopLayout.TAB_HEIGHT + 9, MUTED);
        List<ResonanceModifier> rows = session.getWeaveRows();
        ResonanceModifier equipped = loadout.modifierFor(combo);
        for (int i = 0; i < rows.size(); i++) {
            ResonanceModifier mod = rows.get(i);
            Rectangle r = ShopLayout.listRow(i, true);
            r = new Rectangle(r.x, r.y + 10, r.width, r.height);
            boolean available = mod == null || ResonanceWeavingSystem.isAvailable(mod, session.getFloor());
            drawRow(g, r, i == session.getListIndex(), theme, !available);
            if (mod != null) {
                g.drawImage(assets.get(mod.getIconKey()), r.x + 4, r.y + 4, 32, 32, null);
            }
            g.setFont(BODY_BOLD);
            HUD.shadowText(g, mod == null ? combo.getDisplayName() + " (original)" : mod.getDisplayName(),
                    r.x + 42, r.y + 17, available ? TEXT : MUTED);
            g.setFont(BODY);
            String state;
            Color stateColor;
            if (mod == null ? equipped == null : equipped == mod) {
                state = "● equipada";
                stateColor = BETTER;
            } else if (mod == null || loadout.owns(mod)) {
                state = "adquirida";
                stateColor = TEXT;
            } else if (!available) {
                state = "andar " + mod.getMinFloor() + "+";
                stateColor = MUTED;
            } else {
                state = mod.getPrice() + " ouro";
                stateColor = Palette.UI_TEXT_GOLD;
            }
            HUD.shadowText(g, state, r.x + 42, r.y + 33, stateColor);
        }
        drawDetailBox(g, theme);
        ResonanceModifier selected = rows.get(Math.min(session.getListIndex(), rows.size() - 1));
        drawModifierComparison(g, combo, selected);
    }

    /** Comparação lado a lado: original x modificada, com benefícios e penalidades. */
    private void drawModifierComparison(Graphics2D g, ResonanceCombination combo, ResonanceModifier mod) {
        Rectangle d = ShopLayout.DETAIL;
        int x = d.x + 12;
        int y = d.y + 22;
        g.setFont(HEADER);
        HUD.shadowText(g, mod == null ? combo.getDisplayName() : mod.getDisplayName(), x, y, Palette.UI_TEXT_GOLD);
        y += 18;
        g.setFont(BODY);
        String description = mod == null ? "Versão original da habilidade, sem modificações." : mod.getDescription();
        for (String line : TutorialOverlay.wrap(description, g.getFontMetrics(), d.width - 24)) {
            HUD.shadowText(g, line, x, y, MUTED);
            y += 15;
        }
        y += 8;
        g.setFont(BODY_BOLD);
        HUD.shadowText(g, "Original", x + 110, y, MUTED);
        HUD.shadowText(g, "Modificada", x + 190, y, TEXT);
        y += 18;
        g.setFont(BODY);
        double damage = mod == null ? 1 : mod.getDamageMultiplier();
        double size = mod == null ? 1 : mod.getSizeMultiplier();
        double duration = mod == null ? 1 : mod.getDurationMultiplier();
        y = sideBySide(g, x, y, "Dano", damage, true);
        String sizeLabel = combo == ResonanceCombination.CRIMSON_RUPTURE ? "Alcance" : "Raio";
        y = sideBySide(g, x, y, sizeLabel, size, true);
        if (combo == ResonanceCombination.GLACIAL_VEIL) {
            y = sideBySide(g, x, y, "Duração", duration, true);
            double slow = 45 + (mod == null ? 0 : mod.getSlowDelta() * 100);
            HUD.shadowText(g, "Lentidão", x, y, MUTED);
            HUD.shadowText(g, "45%", x + 110, y, MUTED);
            HUD.shadowText(g, Math.round(slow) + "%", x + 190, y, slow < 45 ? WORSE : TEXT);
            y += 16;
        }
        y += 8;
        if (mod != null) {
            g.setFont(BODY_BOLD);
            HUD.shadowText(g, "Benefícios", x, y, BETTER);
            y += 16;
            g.setFont(BODY);
            for (String b : mod.getBenefits()) {
                for (String line : TutorialOverlay.wrap("▲ " + b, g.getFontMetrics(), d.width - 24)) {
                    HUD.shadowText(g, line, x, y, BETTER);
                    y += 15;
                }
            }
            y += 4;
            g.setFont(BODY_BOLD);
            HUD.shadowText(g, "Penalidades", x, y, WORSE);
            y += 16;
            g.setFont(BODY);
            for (String p : mod.getPenalties()) {
                for (String line : TutorialOverlay.wrap("▼ " + p, g.getFontMetrics(), d.width - 24)) {
                    HUD.shadowText(g, line, x, y, WORSE);
                    y += 15;
                }
            }
        }
        g.setFont(BODY);
        HUD.shadowText(g, "Uma modificação por combinação.", x, d.y + d.height - 26, MUTED);
        HUD.shadowText(g, "Trocar não muda a já preparada.", x, d.y + d.height - 10, MUTED);
    }

    private int sideBySide(Graphics2D g, int x, int y, String label, double multiplier, boolean higherIsBetter) {
        HUD.shadowText(g, label, x, y, MUTED);
        HUD.shadowText(g, "100%", x + 110, y, MUTED);
        long pct = Math.round(multiplier * 100);
        Color color = pct == 100 ? TEXT : ((pct > 100) == higherIsBetter ? BETTER : WORSE);
        HUD.shadowText(g, pct + "%", x + 190, y, color);
        return y + 16;
    }

    private void drawEnchant(Graphics2D g, GameView view, MerchantSessionView session, Theme theme) {
        ResonanceLoadout loadout = view.getResonanceLoadout();
        List<ResonanceEnchantment> rows = session.getEnchantmentRows();
        for (int i = 0; i < rows.size(); i++) {
            ResonanceEnchantment e = rows.get(i);
            Rectangle r = ShopLayout.listRow(i, false);
            boolean available = ResonanceWeavingSystem.isAvailable(e, session.getFloor());
            drawRow(g, r, i == session.getListIndex(), theme, !available);
            g.drawImage(assets.get(e.getIconKey()), r.x + 4, r.y + 4, 32, 32, null);
            g.setFont(BODY_BOLD);
            HUD.shadowText(g, e.getDisplayName(), r.x + 42, r.y + 17, available ? TEXT : MUTED);
            g.setFont(BODY);
            String state;
            Color color;
            if (loadout.getEnchantment() == e) {
                state = "● equipado";
                color = BETTER;
            } else if (loadout.owns(e)) {
                state = "adquirido";
                color = TEXT;
            } else if (!available) {
                state = "andar " + e.getMinFloor() + "+";
                color = MUTED;
            } else {
                state = e.getPrice() + " ouro";
                color = Palette.UI_TEXT_GOLD;
            }
            HUD.shadowText(g, state, r.x + 42, r.y + 33, color);
        }
        drawDetailBox(g, theme);
        ResonanceEnchantment selected = rows.get(Math.min(session.getListIndex(), rows.size() - 1));
        Rectangle d = ShopLayout.DETAIL;
        int x = d.x + 12;
        int y = d.y + 22;
        g.setFont(HEADER);
        HUD.shadowText(g, selected.getDisplayName(), x, y, Palette.UI_TEXT_GOLD);
        y += 20;
        g.setFont(BODY);
        for (String line : TutorialOverlay.wrap(selected.getDescription(), g.getFontMetrics(), d.width - 24)) {
            HUD.shadowText(g, line, x, y, TEXT);
            y += 15;
        }
        y += 10;
        HUD.shadowText(g, "▲ " + (selected.getFrequency() == null ? "Habilidade preparada: 100% → 130%"
                : "Duração da frequência: 100% → 150%"), x, y, BETTER);
        y += 16;
        HUD.shadowText(g, "▼ Ocupa o único espaço de encantamento", x, y, WORSE);
        y += 24;
        HUD.shadowText(g, "Limite global: nenhuma duração passa", x, y, MUTED);
        HUD.shadowText(g, "de 2x a original.", x, y + 15, MUTED);
    }

    /** Forja da Chloe: arma equipada, nível atual, ganho do próximo nível, limite do andar e preço. */
    private void drawForge(Graphics2D g, MerchantSessionView session, Theme theme, Player player) {
        Rectangle box = new Rectangle(ShopLayout.CONTENT_X, ShopLayout.CONTENT_TOP, 604, 300);
        g.setColor(theme.inner());
        g.fillRect(box.x, box.y, box.width, box.height);
        g.setColor(theme.border());
        g.drawRect(box.x, box.y, box.width, box.height);
        int x = box.x + 18;
        int y = box.y + 30;
        Weapon weapon = session.getForgeTarget();
        if (weapon == null) {
            g.setFont(HEADER);
            HUD.shadowText(g, "Nenhuma arma equipada.", x, y, MUTED);
            return;
        }
        g.drawImage(assets.get(weapon.getSpriteKey()), x, y - 8, 64, 64, null);
        int tx = x + 80;
        g.setFont(HEADER);
        HUD.shadowText(g, weapon.getName(), tx, y + 6, HUDColors.of(weapon.getRarity()));
        g.setFont(BODY);
        HUD.shadowText(g, weapon.getWeaponCategory().getDisplayName() + " · " + weapon.getRarity().getDisplayName(),
                tx, y + 24, MUTED);
        int level = weapon.getUpgradeLevel();
        int cap = ShopConfig.maxUpgradeLevel(session.getFloor());
        for (int i = 0; i < Weapon.MAX_UPGRADE; i++) {
            int px = tx + i * 18;
            int py = y + 34;
            g.setColor(i < level ? Palette.UI_TEXT_GOLD : i < cap ? theme.border() : new Color(40, 32, 48));
            g.fillRect(px, py, 14, 10);
            g.setColor(Palette.UI_SHADOW);
            g.drawRect(px, py, 14, 10);
        }
        y += 84;
        g.setFont(BODY_BOLD);
        int now = weapon.getAttackBonus();
        if (level >= Weapon.MAX_UPGRADE) {
            HUD.shadowText(g, "Ataque da arma: +" + now + "  (nível máximo)", x, y, BETTER);
            return;
        }
        if (level >= cap) {
            HUD.shadowText(g, "Ataque da arma: +" + now, x, y, BETTER);
        } else {
            HUD.shadowText(g, "Ataque da arma: +" + now + "  →  +" + (now + weapon.getUpgradeStep()), x, y, BETTER);
        }
        y += 20;
        g.setFont(BODY);
        HUD.shadowText(g, "Cada nível soma +" + weapon.getUpgradeStep()
                + " de ataque (15% do bônus base, no mínimo +3).", x, y, TEXT);
        y += 18;
        HUD.shadowText(g, "O limite sobe com o andar: 2 nas Criptas, depois 3, 4 e 5.", x, y, MUTED);
        y += 28;
        g.setFont(BODY_BOLD);
        if (level >= cap) {
            HUD.shadowText(g, "Limite deste andar atingido: volte mais fundo na masmorra.", x, y, WORSE);
            return;
        }
        int price = ForgeSystem.priceFor(weapon);
        int credit = Math.min(price, player.getWallet().getForgeCredit());
        int pay = price - credit;
        HUD.shadowText(g, "Preço: " + price + " ouro" + (credit > 0 ? "  (crédito da forja: -" + credit + " → " + pay
                + " ouro)" : ""), x, y, player.getGold() >= pay ? Palette.UI_TEXT_GOLD : WORSE);
        if (credit == 0) {
            g.setFont(BODY);
            HUD.shadowText(g, "Equipamento que não serve pode ser fundido aqui em crédito para a forja.", x, y + 18,
                    MUTED);
        }
    }

    private void drawConsult(Graphics2D g, GameView view, Theme theme) {
        ResonanceLoadout loadout = view.getResonanceLoadout();
        Rectangle box = new Rectangle(ShopLayout.CONTENT_X, ShopLayout.CONTENT_TOP, 604, 410);
        g.setColor(theme.inner());
        g.fillRect(box.x, box.y, box.width, box.height);
        g.setColor(theme.border());
        g.drawRect(box.x, box.y, box.width, box.height);
        int x = box.x + 16;
        int y = box.y + 28;
        for (ResonanceCombination combo : ResonanceCombination.values()) {
            ResonanceModifier mod = loadout.modifierFor(combo);
            g.setFont(HEADER);
            HUD.shadowText(g, COMBO_LABELS[combo.ordinal()] + " = " + combo.getDisplayName(), x, y, TEXT);
            y += 18;
            g.setFont(BODY);
            HUD.shadowText(g, "Ativa: " + (mod == null ? "versão original" : mod.getDisplayName()), x + 16, y,
                    mod == null ? MUTED : BETTER);
            y += 15;
            StringBuilder owned = new StringBuilder();
            for (ResonanceModifier m : ResonanceModifier.of(combo)) {
                if (loadout.owns(m)) {
                    owned.append(owned.isEmpty() ? "" : ", ").append(m.getDisplayName());
                }
            }
            HUD.shadowText(g, "Adquiridas: " + (owned.isEmpty() ? "nenhuma" : owned), x + 16, y, TEXT);
            y += 26;
        }
        g.setFont(HEADER);
        ResonanceEnchantment enchantment = loadout.getEnchantment();
        HUD.shadowText(g, "Encantamento: " + (enchantment == null ? "nenhum" : enchantment.getDisplayName()), x, y,
                enchantment == null ? MUTED : BETTER);
        y += 26;
        g.setFont(BODY);
        HUD.shadowText(g, "Modificações ficam fora do inventário e duram até o fim da partida.", x, y, MUTED);
        HUD.shadowText(g, "Reequipar e restaurar o original é gratuito, apenas no Ateliê.", x, y + 16, MUTED);
    }
}
