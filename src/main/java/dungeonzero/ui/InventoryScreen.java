package dungeonzero.ui;

import dungeonzero.entities.Player;
import dungeonzero.items.Equipment;
import dungeonzero.items.EquipmentSlot;
import dungeonzero.items.Inventory;
import dungeonzero.items.Item;
import dungeonzero.items.ItemStack;
import dungeonzero.items.Potion;
import dungeonzero.utils.AssetManager;
import dungeonzero.utils.GameConfig;
import dungeonzero.utils.Palette;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.image.BufferedImage;

/**
 * Tela de inventário (modal, mundo congelado): 12 espaços, itens equipados, atributos atuais com prévia da troca
 * e descrição do item selecionado com a ação contextual.
 */
public class InventoryScreen {

    private static final Font TITLE = new Font(Font.SERIF, Font.BOLD, 30);
    private static final Font HEADER = new Font(Font.MONOSPACED, Font.BOLD, 13);
    private static final Font BODY = new Font(Font.MONOSPACED, Font.PLAIN, 12);
    private static final Font NAME = new Font(Font.MONOSPACED, Font.BOLD, 15);
    private static final Font COUNT = new Font(Font.MONOSPACED, Font.BOLD, 12);
    private static final Color OVERLAY = new Color(6, 3, 10, 200);
    private static final Color SLOT = new Color(24, 18, 32);
    private static final Color SLOT_BORDER = new Color(70, 58, 86);
    private static final Color BETTER = new Color(110, 220, 120);
    private static final Color WORSE = new Color(240, 96, 96);

    static final int PANEL_X = 110;
    static final int PANEL_Y = 54;
    static final int PANEL_W = 740;
    static final int PANEL_H = 532;
    static final int SLOT_SIZE = 64;
    static final int GAP = 10;
    static final int GRID_X = 420;
    static final int GRID_Y = 150;
    static final int EQUIP_X = 146;
    static final int EQUIP_Y = 150;
    static final int EQUIP_STEP = 80;
    private static final int COLUMNS = 4;

    private final AssetManager assets;

    public InventoryScreen(AssetManager assets) {
        this.assets = assets;
    }

    public void render(Graphics2D g, GameView view) {
        Player player = view.getPlayer();
        Inventory inventory = player.getInventory();
        int selection = view.getInventorySelection();
        g.setColor(OVERLAY);
        ScreenBounds.fill(g);
        HUD.drawPanel(g, PANEL_X, PANEL_Y, PANEL_W, PANEL_H);
        g.setFont(TITLE);
        centered(g, "INVENTÁRIO", PANEL_Y + 44, Palette.UI_TEXT_GOLD);

        g.setFont(HEADER);
        HUD.shadowText(g, "EQUIPADO", EQUIP_X, EQUIP_Y - 12, Palette.UI_TEXT_GOLD);
        HUD.shadowText(g, "MOCHILA " + inventory.usedSlots() + "/" + Inventory.SIZE, GRID_X, GRID_Y - 12,
                Palette.UI_TEXT_GOLD);

        EquipmentSlot[] equipmentSlots = EquipmentSlot.values();
        for (int i = 0; i < equipmentSlots.length; i++) {
            Equipment equipped = inventory.getEquipped(equipmentSlots[i]);
            int x = EQUIP_X;
            int y = EQUIP_Y + i * EQUIP_STEP;
            drawSlot(g, x, y, equipped, 1, selection == Inventory.SIZE + i);
            g.setFont(BODY);
            HUD.shadowText(g, equipmentSlots[i].getDisplayName(), x + SLOT_SIZE + 10, y + 22, Palette.UI_TEXT_MUTED);
            g.setFont(COUNT);
            HUD.shadowText(g, equipped == null ? "—" : shorten(equipped.getName(), 20), x + SLOT_SIZE + 10, y + 42,
                    equipped == null ? Palette.UI_TEXT_MUTED : HUDColors.of(equipped.getRarity()));
        }

        for (int i = 0; i < Inventory.SIZE; i++) {
            ItemStack stack = inventory.get(i);
            drawSlot(g, slotX(i), slotY(i), stack == null ? null : stack.getItem(), stack == null ? 0 : stack.getCount(),
                    selection == i);
        }

        Item selected = selectedItem(inventory, selection);
        drawStats(g, player, selected, selection >= Inventory.SIZE);
        drawDescription(g, selected, selection >= Inventory.SIZE);

        g.setFont(BODY);
        String feedback = view.getInventoryFeedback();
        if (feedback != null && !feedback.isEmpty()) {
            centered(g, feedback, PANEL_Y + PANEL_H - 40, Palette.UI_TEXT_GOLD);
        }
        centered(g, "[Setas/WASD] mover   [Enter/Espaço] equipar ou beber   [X] descartar   [R] poção   [I/ESC] fechar",
                PANEL_Y + PANEL_H - 16, Palette.UI_TEXT_MUTED);
    }

    static int slotX(int index) {
        return GRID_X + (index % COLUMNS) * (SLOT_SIZE + GAP);
    }

    static int slotY(int index) {
        return GRID_Y + (index / COLUMNS) * (SLOT_SIZE + GAP);
    }

    private static Item selectedItem(Inventory inventory, int selection) {
        if (selection >= Inventory.SIZE) {
            return inventory.getEquipped(EquipmentSlot.values()[selection - Inventory.SIZE]);
        }
        ItemStack stack = inventory.get(selection);
        return stack == null ? null : stack.getItem();
    }

    private void drawSlot(Graphics2D g, int x, int y, Item item, int count, boolean selected) {
        g.setColor(SLOT);
        g.fillRect(x, y, SLOT_SIZE, SLOT_SIZE);
        Color border = item == null ? SLOT_BORDER : HUDColors.of(item.getRarity());
        g.setColor(HUDColors.withAlpha(border, item == null ? 255 : 150));
        g.drawRect(x, y, SLOT_SIZE - 1, SLOT_SIZE - 1);
        if (item != null) {
            BufferedImage sprite = assets.get(item.getSpriteKey());
            g.drawImage(sprite, x + (SLOT_SIZE - sprite.getWidth()) / 2, y + (SLOT_SIZE - sprite.getHeight()) / 2, null);
            if (count > 1) {
                g.setFont(COUNT);
                HUD.shadowText(g, "x" + count, x + SLOT_SIZE - 22, y + SLOT_SIZE - 6, Palette.UI_TEXT);
            }
        }
        if (selected) {
            Stroke old = g.getStroke();
            g.setStroke(new BasicStroke(3f));
            g.setColor(Palette.UI_TEXT_GOLD);
            g.drawRect(x - 3, y - 3, SLOT_SIZE + 5, SLOT_SIZE + 5);
            g.setStroke(old);
        }
    }

    /** Atributos atuais; com um equipamento da mochila selecionado, mostra o valor depois da troca. */
    private void drawStats(Graphics2D g, Player player, Item selected, boolean equippedSelected) {
        int x = EQUIP_X;
        int y = EQUIP_Y + 3 * EQUIP_STEP + 10;
        if (selected instanceof dungeonzero.items.Weapon candidate && !equippedSelected) {
            drawWeaponComparison(g, x, y, player.getWeapon(), candidate);
            return;
        }
        g.setFont(HEADER);
        HUD.shadowText(g, "ATRIBUTOS", x, y, Palette.UI_TEXT_GOLD);
        int attack = player.getAttack();
        int defense = player.getDefense();
        int maxHp = player.getMaxHp();
        int newAttack = attack;
        int newDefense = defense;
        int newMaxHp = maxHp;
        if (selected instanceof Equipment candidate && !equippedSelected) {
            Equipment current = player.getInventory().getEquipped(candidate.getSlot());
            int curAtk = current == null ? 0 : current.getAttackBonus();
            int curDef = current == null ? 0 : current.getDefenseBonus();
            int curHp = current == null ? 0 : current.getMaxHpBonus();
            newAttack = attack - curAtk + candidate.getAttackBonus();
            newDefense = defense - curDef + candidate.getDefenseBonus();
            newMaxHp = maxHp - curHp + candidate.getMaxHpBonus();
        }
        g.setFont(BODY);
        statLine(g, x, y + 22, "Vida", player.getHp() + "/" + maxHp, maxHp, newMaxHp);
        statLine(g, x, y + 40, "Ataque", String.valueOf(attack), attack, newAttack);
        statLine(g, x, y + 58, "Defesa", String.valueOf(defense), defense, newDefense);
        statLine(g, x, y + 76, "Ouro", String.valueOf(player.getGold()), 0, 0);
    }

    /** Arma da mochila contra a equipada (1.3): cada atributo com a diferença colorida. */
    private static void drawWeaponComparison(Graphics2D g, int x, int y, dungeonzero.items.Weapon current,
                                             dungeonzero.items.Weapon candidate) {
        g.setFont(HEADER);
        HUD.shadowText(g, "COMPARAÇÃO", x, y, Palette.UI_TEXT_GOLD);
        g.setFont(BODY);
        HUD.shadowText(g, "atual", x + 92, y, Palette.UI_TEXT_MUTED);
        HUD.shadowText(g, "nova", x + 172, y, Palette.UI_TEXT_MUTED);
        int ly = y + 20;
        for (dungeonzero.items.WeaponComparison.Row row : dungeonzero.items.WeaponComparison.compare(current,
                candidate)) {
            HUD.shadowText(g, row.label(), x, ly, Palette.UI_TEXT_MUTED);
            if (row.label().equals("Habilidade")) {
                boolean changed = !row.current().equals(row.candidate());
                HUD.shadowText(g, shorten(row.candidate(), 24), x + 92, ly,
                        changed ? Palette.UI_TEXT_GOLD : Palette.UI_TEXT);
            } else {
                HUD.shadowText(g, row.current(), x + 92, ly, Palette.UI_TEXT);
                HUD.shadowText(g, row.candidate(), x + 172, ly,
                        row.sign() > 0 ? BETTER : row.sign() < 0 ? WORSE : Palette.UI_TEXT);
            }
            ly += 16;
        }
    }

    private static void statLine(Graphics2D g, int x, int y, String label, String value, int now, int after) {
        HUD.shadowText(g, label, x, y, Palette.UI_TEXT_MUTED);
        HUD.shadowText(g, value, x + 80, y, Palette.UI_TEXT);
        if (after != now) {
            HUD.shadowText(g, "→ " + after, x + 150, y, after > now ? BETTER : WORSE);
        }
    }

    private void drawDescription(Graphics2D g, Item item, boolean equippedSelected) {
        int x = GRID_X;
        int y = GRID_Y + 3 * (SLOT_SIZE + GAP) + 12;
        int w = PANEL_X + PANEL_W - 30 - x;
        int h = 164;
        g.setColor(new Color(16, 11, 22, 220));
        g.fillRect(x, y, w, h);
        g.setColor(SLOT_BORDER);
        g.drawRect(x, y, w - 1, h - 1);
        if (item == null) {
            g.setFont(BODY);
            HUD.shadowText(g, equippedSelected ? "Nenhum item equipado aqui." : "Espaço vazio.", x + 12, y + 24,
                    Palette.UI_TEXT_MUTED);
            return;
        }
        g.setFont(NAME);
        HUD.shadowText(g, item.getName(), x + 12, y + 24, HUDColors.of(item.getRarity()));
        g.setFont(BODY);
        HUD.shadowText(g, item.getCategory().getDisplayName() + " · " + item.getRarity().getDisplayName(),
                x + 12, y + 42, Palette.UI_TEXT_MUTED);
        int ly = y + 62;
        for (String line : item.getEffectLines()) {
            HUD.shadowText(g, line, x + 12, ly, Equipment.isDrawbackLine(line) ? WORSE : BETTER);
            ly += 16;
        }
        HUD.shadowText(g, item.getDescription(), x + 12, ly + 2, Palette.UI_TEXT_MUTED);
        String action = equippedSelected ? "[Enter] desequipar"
                : item instanceof Potion ? "[Enter] beber   [X] descartar"
                : "[Enter] equipar   [X] descartar";
        HUD.shadowText(g, action, x + 12, y + h - 10, Palette.UI_TEXT_GOLD);
    }

    private static String shorten(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }

    private static void centered(Graphics2D g, String text, int y, Color color) {
        FontMetrics fm = g.getFontMetrics();
        HUD.shadowText(g, text, (GameConfig.SCREEN_WIDTH - fm.stringWidth(text)) / 2, y, color);
    }
}
