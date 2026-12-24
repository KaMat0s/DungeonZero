package dungeonzero.ui;

import dungeonzero.combat.CombatActionTracker;
import dungeonzero.combat.ResonanceCombination;
import dungeonzero.combat.ResonanceConfig;
import dungeonzero.combat.ResonanceState;
import dungeonzero.combat.ResonanceType;
import dungeonzero.entities.Player;
import dungeonzero.systems.MessageSystem;
import dungeonzero.utils.AssetManager;
import dungeonzero.utils.GameConfig;
import dungeonzero.utils.Palette;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Painel de Ressonância (canto inferior esquerdo) e faixas de evento (centro da tela).
 * <ul>
 *   <li>Três espaços com símbolo próprio: apagado quando inativo, aceso com barra de tempo quando ativo.</li>
 *   <li>Progresso: golpes da Fúria (pontos), recarga da esquiva (Reflexo) e bloqueios da Fortaleza (pontos).</li>
 *   <li>Habilidade preparada: nome, tempo restante e tecla de ativação.</li>
 * </ul>
 */
public class ResonanceHUD {

    public static final int PANEL_WIDTH = 288;
    public static final int PANEL_HEIGHT = 96;
    private static final int MARGIN = 8;
    private static final int SLOT_WIDTH = 88;
    private static final Font LABEL = new Font(Font.MONOSPACED, Font.BOLD, 10);
    private static final Font ABILITY = new Font(Font.SERIF, Font.BOLD, 15);
    private static final Font BANNER = new Font(Font.SERIF, Font.BOLD, 28);
    private static final Font BANNER_SUB = new Font(Font.MONOSPACED, Font.BOLD, 12);
    private static final Color DIM = new Color(120, 108, 136);
    private static final Color BAR_BACK = new Color(30, 22, 40);

    private final AssetManager assets;

    public ResonanceHUD(AssetManager assets) {
        this.assets = assets;
    }

    private dungeonzero.combat.ResonanceLoadout loadout;

    /** Lembrete "combine 2 frequências" só nos primeiros andares e com as dicas ligadas (1.4.2). */
    private boolean hints = true;

    public void render(Graphics2D g, GameView view) {
        loadout = view.getResonanceLoadout();
        hints = view.getTutorial() == null || view.getTutorial().showsHints(view.getFloorNumber());
        int x = HudFrame.width() - PANEL_WIDTH - MARGIN; // canto inferior direito
        int y = HudFrame.height() - PANEL_HEIGHT - MARGIN;
        ResonanceState state = view.getResonanceState();
        boolean idle = state.getPrepared() == null;
        for (ResonanceType type : ResonanceType.values()) {
            idle &= !state.isActive(type);
        }
        // Recolhe quando esconderia um aviso de ataque, ou na HUD compacta enquanto não há frequência ativa.
        if (HudFrame.hidesTelegraph(x, y, PANEL_WIDTH, PANEL_HEIGHT) || (HudFrame.isCompact() && idle)) {
            drawBanner(g, view.getMessages());
            drawToast(g, view.getMessages(), x, y + PANEL_HEIGHT - 4);
            return;
        }
        java.awt.Composite old = HudFrame.fade(g, x, y, PANEL_WIDTH, PANEL_HEIGHT);
        HUD.drawPanel(g, x, y, PANEL_WIDTH, PANEL_HEIGHT);
        CombatActionTracker tracker = view.getActionTracker();
        ResonanceConfig config = view.getResonanceConfig();
        boolean locked = state.getPrepared() != null;
        int i = 0;
        for (ResonanceType type : ResonanceType.values()) {
            drawSlot(g, x + 8 + i * SLOT_WIDTH, y + 6, type, state, tracker, config, view.getPlayer(), locked);
            i++;
        }
        drawAbilityLine(g, x + 10, y + 66, state);
        double cadence = view.getCadenceFraction();
        if (cadence > 0.02) {
            // Cadência de Combate: só um fio no topo do painel, sem tirar a atenção da luta
            g.setColor(new java.awt.Color(20, 16, 24, 200));
            g.fillRect(x + 8, y + 2, PANEL_WIDTH - 16, 3);
            g.setColor(cadence >= 0.95 ? Palette.UI_TEXT_GOLD : new java.awt.Color(200, 204, 222, 200));
            g.fillRect(x + 8, y + 2, (int) Math.round((PANEL_WIDTH - 16) * Math.min(1, cadence)), 3);
        }
        g.setComposite(old);
        drawBanner(g, view.getMessages());
        drawToast(g, view.getMessages(), x, y);
    }

    private static final Font TOAST = new Font(Font.SERIF, Font.BOLD, 15);

    /**
     * Aviso de Ressonância (1.4): logo acima do painel, alinhado à direita, com os símbolos das frequências. Fora do
     * centro da tela e fora da arena; some sozinho em {@link MessageSystem#TOAST_SECONDS} s.
     */
    private void drawToast(Graphics2D g, MessageSystem messages, int panelX, int panelY) {
        String title = messages.getToast();
        if (title == null) {
            return;
        }
        int a = (int) Math.round(255 * messages.getToastAlpha());
        Color color = toneColor(messages.getToastTone());
        String[] icons = messages.getToastIcons();
        g.setFont(VisualComfort.font(TOAST));
        FontMetrics fm = g.getFontMetrics();
        String sub = messages.getToastSubtitle();
        g.setFont(VisualComfort.font(LABEL));
        int subW = sub == null ? 0 : g.getFontMetrics().stringWidth(sub);
        int iconsW = icons.length * 18;
        int w = Math.max(fm.stringWidth(title), subW) + iconsW + 20;
        int h = sub == null ? 24 : 36;
        int x = panelX + PANEL_WIDTH - w;
        int y = panelY - h - 6;
        if (HudFrame.hidesTelegraph(x, y, w, h)) {
            return; // nunca cobre um aviso de ataque
        }
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a / 255f));
        HUD.drawPanel(g, x, y, w, h);
        g.setColor(color);
        g.fillRect(x + 2, y + 2, 3, h - 4);
        int ix = x + 10;
        for (String key : icons) {
            BufferedImage img = assets.get(key);
            if (img != null) {
                g.drawImage(img, ix, y + 4, 16, 16, null);
            }
            ix += 18;
        }
        g.setFont(VisualComfort.font(TOAST));
        HUD.shadowText(g, title, ix + 2, y + 17, color);
        if (sub != null) {
            g.setFont(VisualComfort.font(LABEL));
            HUD.shadowText(g, sub, ix + 2, y + 30, Palette.UI_TEXT);
        }
        g.setComposite(old);
    }

    private static Color toneColor(MessageSystem.Tone tone) {
        return switch (tone) {
            case RED -> Palette.RES_RED;
            case BLUE -> Palette.RES_BLUE;
            case GRAY -> Palette.RES_GRAY;
            case COMBO -> Palette.RES_COMBO;
            case NEUTRAL -> Palette.UI_TEXT_MUTED;
            case AI -> Palette.AI_VIOLET;
            case SANCTUARY -> Palette.UI_TEXT_GOLD;
        };
    }

    private void drawSlot(Graphics2D g, int x, int y, ResonanceType type, ResonanceState state,
                          CombatActionTracker tracker, ResonanceConfig config, Player player, boolean locked) {
        boolean active = state.isActive(type);
        Color color = HUDColors.of(type);
        BufferedImage symbol = assets.get(type.getSymbolKey());
        Composite old = g.getComposite();
        if (!active) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
        }
        g.drawImage(symbol, x, y, null);
        g.setComposite(old);
        if (active) {
            g.setColor(HUDColors.withAlpha(color, 160));
            g.drawRect(x - 2, y - 2, symbol.getWidth() + 3, symbol.getHeight() + 3);
        }
        g.setFont(VisualComfort.font(LABEL));
        HUD.shadowText(g, type.getDisplayName().toUpperCase(), x + 28, y + 9, active ? color : DIM);

        int barX = x + 28;
        int barY = y + 15;
        int barW = SLOT_WIDTH - 36;
        if (active) {
            double full = Math.max(0.01, state.getDuration(type));
            drawBar(g, barX, barY, barW, Math.min(1, state.getRemaining(type) / full), color);
            HUD.shadowText(g, String.format("%.1fs", state.getRemaining(type)), barX, barY + 18, Palette.UI_TEXT);
            return;
        }
        Color pipColor = locked ? DIM : color;
        switch (type) {
            case RED -> drawPips(g, barX, barY, tracker.getAttackStreak(), config.redHitsRequired(), pipColor);
            case GRAY -> drawPips(g, barX, barY, tracker.getBlockProgress(), config.grayBlocksRequired(), pipColor);
            case BLUE -> {
                double ready = 1 - player.getDodgeCooldown() / GameConfig.DODGE_COOLDOWN;
                drawBar(g, barX, barY, barW, ready, ready >= 1 ? pipColor : DIM);
                HUD.shadowText(g, ready >= 1 ? "SHIFT" : "recarga", barX, barY + 18, DIM);
            }
        }
        if (type == ResonanceType.RED && tracker.getStreakTimeRemaining() > 0 && !locked) {
            HUD.shadowText(g, String.format("%.1fs", tracker.getStreakTimeRemaining()), barX, barY + 18, DIM);
        } else if (type == ResonanceType.GRAY && tracker.getBlockWindowRemaining() > 0 && !locked) {
            HUD.shadowText(g, String.format("%.1fs", tracker.getBlockWindowRemaining()), barX, barY + 18, DIM);
        }
    }

    private static void drawPips(Graphics2D g, int x, int y, int filled, int total, Color color) {
        for (int i = 0; i < total; i++) {
            g.setColor(Palette.UI_BORDER_DARK);
            g.fillRect(x + i * 12, y, 9, 7);
            g.setColor(i < filled ? color : BAR_BACK);
            g.fillRect(x + i * 12 + 1, y + 1, 7, 5);
        }
    }

    private static void drawBar(Graphics2D g, int x, int y, int w, double fraction, Color color) {
        g.setColor(Palette.UI_BORDER_DARK);
        g.fillRect(x - 1, y - 1, w + 2, 7);
        g.setColor(BAR_BACK);
        g.fillRect(x, y, w, 5);
        g.setColor(color);
        g.fillRect(x, y, (int) Math.round(w * Math.max(0, Math.min(1, fraction))), 5);
    }

    private void drawAbilityLine(Graphics2D g, int x, int y, ResonanceState state) {
        ResonanceCombination prepared = state.getPrepared();
        g.setColor(Palette.UI_BORDER_DARK);
        g.drawLine(x - 2, y - 8, x + PANEL_WIDTH - 18, y - 8);
        if (prepared == null) {
            g.setFont(VisualComfort.font(LABEL));
            ResonanceType only = null;
            int activeCount = 0;
            for (ResonanceType t : ResonanceType.values()) {
                if (state.isActive(t)) {
                    only = t;
                    activeCount++;
                }
            }
            if (activeCount == 1) {
                // 1.4: frequência obtida ≠ combinação pronta — mostra o que falta para cada combinação
                int cx = x;
                for (ResonanceType other : ResonanceType.values()) {
                    if (other == only) {
                        continue;
                    }
                    ResonanceCombination c = ResonanceCombination.of(only, other);
                    if (c == null) {
                        continue;
                    }
                    HUD.shadowText(g, "+", cx, y + 8, HUDColors.of(other));
                    g.drawImage(assets.get(other.getSymbolKey()), cx + 8, y - 2, 12, 12, null);
                    String label = c.getDisplayName();
                    HUD.shadowText(g, label, cx + 23, y + 8, HUDColors.of(other));
                    cx += 23 + g.getFontMetrics().stringWidth(label) + 12;
                    if (cx > x + PANEL_WIDTH - 40) {
                        break;
                    }
                }
                return;
            }
            if (hints) {
                HUD.shadowText(g, "Combine 2 frequências diferentes", x, y + 8, DIM);
            }
            if (loadout != null && !loadoutSummary(loadout).isEmpty()) {
                HUD.shadowText(g, loadoutSummary(loadout), x, y + 22, Palette.AI_VIOLET);
            }
            return;
        }
        BufferedImage a = assets.get(prepared.getFirst().getSymbolKey());
        BufferedImage b = assets.get(prepared.getSecond().getSymbolKey());
        g.drawImage(a, x, y - 4, 16, 16, null);
        g.drawImage(b, x + 12, y - 4, 16, 16, null);
        g.setFont(VisualComfort.font(ABILITY));
        dungeonzero.combat.ResonanceModifier mod = state.getPreparedModifier();
        HUD.shadowText(g, mod == null ? prepared.getDisplayName() : mod.getDisplayName(), x + 34, y + 9,
                Palette.RES_COMBO);
        g.setFont(VisualComfort.font(LABEL));
        String key = "[" + prepared.getTrigger().getKeyLabel() + "]";
        FontMetrics fm = g.getFontMetrics();
        HUD.shadowText(g, key, x + PANEL_WIDTH - 26 - fm.stringWidth(key), y + 8, Palette.UI_TEXT);
        drawBar(g, x + 34, y + 15, PANEL_WIDTH - 62, state.getPreparedFraction(), Palette.RES_COMBO);
    }

    /** Resumo da Tecelagem: modificações ativas e encantamento (vazio se tudo original). */
    static String loadoutSummary(dungeonzero.combat.ResonanceLoadout loadout) {
        StringBuilder text = new StringBuilder();
        for (ResonanceCombination combination : ResonanceCombination.values()) {
            dungeonzero.combat.ResonanceModifier mod = loadout.modifierFor(combination);
            if (mod != null) {
                String name = mod.getDisplayName();
                text.append(text.isEmpty() ? "" : " · ").append(name.substring(name.indexOf(' ') + 1));
            }
        }
        if (loadout.getEnchantment() != null) {
            text.append(text.isEmpty() ? "" : " · ").append(loadout.getEnchantment().getDisplayName());
        }
        return text.toString();
    }

    /** Faixa central de eventos (FÚRIA DESPERTADA, RUPTURA CARMESIM PREPARADA...). */
    private void drawBanner(Graphics2D g, MessageSystem messages) {
        String title = messages.getBanner();
        if (title == null) {
            return;
        }
        double alpha = messages.getBannerAlpha();
        double enter = Math.min(1, messages.getBannerProgress() / 0.12);
        Color color = switch (messages.getBannerTone()) {
            case RED -> Palette.RES_RED;
            case BLUE -> Palette.RES_BLUE;
            case GRAY -> Palette.RES_GRAY;
            case COMBO -> Palette.RES_COMBO;
            case NEUTRAL -> Palette.UI_TEXT_MUTED;
            case AI -> Palette.AI_VIOLET;
            case SANCTUARY -> Palette.UI_TEXT_GOLD;
        };
        int a = (int) Math.round(255 * alpha);
        g.setFont(VisualComfort.font(BANNER));
        FontMetrics fm = g.getFontMetrics();
        // Abaixo da área das dicas do tutorial (que ficam no topo).
        int y = 214 - (int) Math.round((1 - enter) * 10);
        int width = fm.stringWidth(title);
        int x = (HudFrame.width() - width) / 2;
        g.setColor(new Color(8, 4, 12, Math.min(a, 170)));
        g.fillRect(x - 24, y - 30, width + 48, 50);
        g.setColor(HUDColors.withAlpha(color, a));
        g.fillRect(x - 24, y - 30, width + 48, 2);
        g.fillRect(x - 24, y + 18, width + 48, 2);
        g.setColor(new Color(0, 0, 0, a));
        g.drawString(title, x + 2, y + 2);
        g.setColor(HUDColors.withAlpha(color, a));
        g.drawString(title, x, y);
        String subtitle = messages.getBannerSubtitle();
        if (subtitle != null) {
            g.setFont(VisualComfort.font(BANNER_SUB));
            FontMetrics sm = g.getFontMetrics();
            g.setColor(HUDColors.withAlpha(Palette.UI_TEXT, a));
            g.drawString(subtitle, (HudFrame.width() - sm.stringWidth(subtitle)) / 2, y + 14);
        }
    }
}
