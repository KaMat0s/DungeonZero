package dungeonzero.ui;

import dungeonzero.dungeon.Floor;
import dungeonzero.entities.Player;
import dungeonzero.systems.MessageSystem;
import dungeonzero.utils.AssetManager;
import dungeonzero.utils.GameConfig;
import dungeonzero.utils.Palette;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;

/**
 * Interface sobreposta à partida: vida, ataque, defesa, ouro, andar, salas limpas, tempo e avisos.
 * Somente exibe valores reais do jogo.
 */
public class HUD {

    private static final Font FONT = new Font(Font.MONOSPACED, Font.BOLD, 13);
    private static final Font FONT_SMALL = new Font(Font.MONOSPACED, Font.BOLD, 11);
    private static final Font FONT_MESSAGE = new Font(Font.SERIF, Font.BOLD, 18);
    private static final int MARGIN = 8;
    private static final int PANEL_HEIGHT = 46;
    private static final int LEFT_PANEL_WIDTH = 252;
    private static final int RIGHT_PANEL_WIDTH = 232;
    private static final int BAR_WIDTH = 170;
    private static final int BAR_HEIGHT = 12;

    private final AssetManager assets;

    public HUD(AssetManager assets) {
        this.assets = assets;
    }

    public void render(Graphics2D g, GameView view) {
        drawStatusPanel(g, view.getPlayer());
        drawPotionPanel(g, view.getPlayer());
        drawBuffs(g, view.getPlayer());
        drawFloorPanel(g, view.getFloor(), view.getPlayTimeSeconds());
        drawInteractionHint(g, view.getPlayer(), view.getInteractionHint());
        drawMessage(g, view.getMessages());
    }

    private void drawStatusPanel(Graphics2D g, Player player) {
        int x = MARGIN;
        int y = MARGIN - 2;
        drawPanel(g, x, y, LEFT_PANEL_WIDTH, PANEL_HEIGHT);

        g.drawImage(assets.get("icon_heart"), x + 10, y + 8, null);
        int barX = x + 30;
        int barY = y + 8;
        g.setColor(Palette.UI_BORDER_DARK);
        g.fillRect(barX - 2, barY - 2, BAR_WIDTH + 4, BAR_HEIGHT + 4);
        g.setColor(Palette.HP_BACKGROUND);
        g.fillRect(barX, barY, BAR_WIDTH, BAR_HEIGHT);
        int fill = (int) Math.round(BAR_WIDTH * (player.getHp() / (double) player.getMaxHp()));
        if (fill > 0) {
            g.setPaint(new GradientPaint(0, barY, Palette.HP_FILL_TOP, 0, barY + BAR_HEIGHT, Palette.HP_FILL_BOTTOM));
            g.fillRect(barX, barY, fill, BAR_HEIGHT);
        }
        g.setFont(FONT_SMALL);
        shadowText(g, player.getHp() + "/" + player.getMaxHp(), barX + BAR_WIDTH + 8, barY + 10, Palette.UI_TEXT);

        int statsY = y + 26;
        g.drawImage(assets.get("icon_sword"), x + 10, statsY, null);
        shadowText(g, "ATK " + player.getAttack(), x + 30, statsY + 12, Palette.UI_TEXT);
        g.drawImage(assets.get("icon_shield"), x + 92, statsY, null);
        shadowText(g, "DEF " + player.getDefense(), x + 110, statsY + 12, Palette.UI_TEXT);
        g.drawImage(assets.get("coin_0"), x + 170, statsY - 1, null);
        shadowText(g, String.valueOf(player.getGold()), x + 190, statsY + 12, Palette.UI_TEXT_GOLD);
    }

    /** Indicador de poções (quantidade e tecla de uso rápido) e atalho do inventário. */
    private void drawPotionPanel(Graphics2D g, Player player) {
        int x = MARGIN;
        int y = MARGIN + PANEL_HEIGHT + 2;
        int w = LEFT_PANEL_WIDTH;
        int h = 26;
        drawPanel(g, x, y, w, h);
        int potions = player.getInventory().countPotions();
        g.drawImage(assets.get("potion_small"), x + 4, y - 3, 24, 24, null);
        g.setFont(FONT_SMALL);
        shadowText(g, "x" + potions, x + 30, y + 17, potions > 0 ? Palette.UI_TEXT : Palette.UI_TEXT_MUTED);
        shadowText(g, "[R] beber", x + 58, y + 17, Palette.UI_TEXT_MUTED);
        String bag = "[I] itens " + player.getInventory().usedSlots() + "/12";
        FontMetrics fm = g.getFontMetrics();
        shadowText(g, bag, x + w - 10 - fm.stringWidth(bag), y + 17,
                player.getInventory().freeSlots() == 0 ? Palette.DAMAGE_TO_PLAYER : Palette.UI_TEXT_MUTED);
    }

    /**
     * Efeitos temporários ativos: ícone, nome, tempo restante e descrição curta. Empilhados de baixo para cima,
     * logo acima do painel da Ressonância (não cobrem as placas do Santuário).
     */
    private void drawBuffs(Graphics2D g, Player player) {
        int x = MARGIN;
        int w = BUFF_PANEL_WIDTH;
        int h = 30;
        int y = GameConfig.SCREEN_HEIGHT - ResonanceHUD.PANEL_HEIGHT - MARGIN - h - 4;
        g.setFont(FONT_SMALL);
        FontMetrics fm = g.getFontMetrics();
        for (dungeonzero.entities.PlayerBuffs.Active buff : player.getBuffs().getActive().values()) {
            dungeonzero.items.BuffType type = buff.getType();
            drawPanel(g, x, y, w, h);
            g.drawImage(assets.get(BUFF_ICONS.get(type)), x + 4, y + 7, 16, 16, null);
            String time = Math.max(0, Math.round(Math.ceil(buff.getRemaining()))) + "s";
            shadowText(g, type.getDisplayName(), x + 24, y + 13, Palette.UI_TEXT);
            shadowText(g, time, x + w - 8 - fm.stringWidth(time), y + 13, Palette.UI_TEXT_GOLD);
            shadowText(g, type.getShortDescription(), x + 24, y + 25, Palette.UI_TEXT_MUTED);
            g.setColor(Palette.UI_TEXT_GOLD);
            g.fillRect(x + 24, y + h - 3, (int) Math.round((w - 32) * buff.getFraction()), 1);
            y -= h + 2;
        }
    }

    private static final int BUFF_PANEL_WIDTH = 196;

    /** Ícone de cada efeito: o frasco da poção correspondente. */
    private static final java.util.Map<dungeonzero.items.BuffType, String> BUFF_ICONS = java.util.Map.of(
            dungeonzero.items.BuffType.FURY, dungeonzero.items.ItemCatalog.POTION_FURY,
            dungeonzero.items.BuffType.FORTITUDE, dungeonzero.items.ItemCatalog.POTION_FORTITUDE,
            dungeonzero.items.BuffType.AGILITY, dungeonzero.items.ItemCatalog.POTION_AGILITY,
            dungeonzero.items.BuffType.REFLEX, dungeonzero.items.ItemCatalog.POTION_REFLEX,
            dungeonzero.items.BuffType.REGENERATION, dungeonzero.items.ItemCatalog.POTION_REGENERATION,
            dungeonzero.items.BuffType.RESONANCE, dungeonzero.items.ItemCatalog.ELIXIR_RESONANCE,
            dungeonzero.items.BuffType.ABYSS, dungeonzero.items.ItemCatalog.ELIXIR_ABYSS);

    /** Dica curta acima do jogador quando há algo para interagir ao alcance. */
    private void drawInteractionHint(Graphics2D g, Player player, String hint) {
        if (hint == null) {
            return;
        }
        g.setFont(FONT_SMALL);
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(hint) + 14;
        int x = (int) Math.round(player.getCenterX() - w / 2.0);
        x = Math.max(4, Math.min(GameConfig.SCREEN_WIDTH - w - 4, x));
        int y = (int) Math.round(player.getY()) - 46;
        g.setColor(new Color(16, 11, 22, 200));
        g.fillRect(x, y, w, 18);
        g.setColor(Palette.UI_BORDER_GOLD);
        g.drawRect(x, y, w - 1, 17);
        shadowText(g, hint, x + 7, y + 13, Palette.UI_TEXT_GOLD);
    }

    private void drawFloorPanel(Graphics2D g, Floor floor, double playTimeSeconds) {
        int x = GameConfig.SCREEN_WIDTH - RIGHT_PANEL_WIDTH - MARGIN;
        int y = MARGIN - 2;
        drawPanel(g, x, y, RIGHT_PANEL_WIDTH, PANEL_HEIGHT);
        g.setFont(FONT);
        String floorLabel = "ANDAR " + floor.getNumber() + "/" + GameConfig.FINAL_FLOOR;
        shadowText(g, floorLabel, x + 12, y + 19, Palette.UI_TEXT_GOLD);
        String time = formatTime(playTimeSeconds);
        FontMetrics fm = g.getFontMetrics(FONT);
        shadowText(g, time, x + RIGHT_PANEL_WIDTH - 12 - fm.stringWidth(time), y + 19, Palette.UI_TEXT);

        g.setFont(FONT_SMALL);
        shadowText(g, GameConfig.floorName(floor.getNumber()).toUpperCase(), x + 12, y + 36, Palette.UI_TEXT_MUTED);
        String rooms = "SALAS " + floor.getClearedCombatRoomCount() + "/" + floor.getCombatRoomCount();
        FontMetrics small = g.getFontMetrics(FONT_SMALL);
        Color roomsColor = floor.isCleared() ? Palette.UI_TEXT_GOLD : Palette.UI_TEXT_MUTED;
        shadowText(g, rooms, x + RIGHT_PANEL_WIDTH - 12 - small.stringWidth(rooms), y + 36, roomsColor);
    }

    private void drawMessage(Graphics2D g, MessageSystem messages) {
        String text = messages.getText();
        if (text == null) {
            return;
        }
        int alpha = (int) Math.round(255 * messages.getAlpha());
        g.setFont(FONT_MESSAGE);
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(text) + 40;
        int h = 34;
        int x = (GameConfig.SCREEN_WIDTH - w) / 2;
        // Acima do painel de Ressonância (canto inferior esquerdo).
        int y = GameConfig.SCREEN_HEIGHT - ResonanceHUD.PANEL_HEIGHT - h - 22;
        g.setColor(new Color(16, 11, 22, Math.min(alpha, 210)));
        g.fillRect(x, y, w, h);
        Color gold = Palette.UI_BORDER_GOLD;
        g.setColor(new Color(gold.getRed(), gold.getGreen(), gold.getBlue(), alpha));
        g.drawRect(x, y, w - 1, h - 1);
        g.setColor(new Color(0, 0, 0, alpha));
        g.drawString(text, x + 21, y + 24);
        Color textColor = Palette.UI_TEXT;
        g.setColor(new Color(textColor.getRed(), textColor.getGreen(), textColor.getBlue(), alpha));
        g.drawString(text, x + 20, y + 23);
    }

    /** Formata segundos como mm:ss. */
    public static String formatTime(double seconds) {
        int total = (int) Math.max(0, Math.floor(seconds));
        return String.format("%02d:%02d", total / 60, total % 60);
    }

    static void drawPanel(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(Palette.UI_PANEL);
        g.fillRect(x, y, w, h);
        g.setColor(Palette.UI_BORDER_DARK);
        g.drawRect(x + 2, y + 2, w - 5, h - 5);
        g.setColor(Palette.UI_BORDER_GOLD);
        g.drawRect(x, y, w - 1, h - 1);
        g.fillRect(x - 1, y - 1, 3, 3);
        g.fillRect(x + w - 2, y - 1, 3, 3);
        g.fillRect(x - 1, y + h - 2, 3, 3);
        g.fillRect(x + w - 2, y + h - 2, 3, 3);
    }

    static void shadowText(Graphics2D g, String text, int x, int y, Color color) {
        g.setColor(Palette.UI_SHADOW);
        g.drawString(text, x + 1, y + 1);
        g.setColor(color);
        g.drawString(text, x, y);
    }
}
