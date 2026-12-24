package dungeonzero.ui;

import dungeonzero.combat.ResonanceCombination;
import dungeonzero.combat.ResonanceConfig;
import dungeonzero.combat.ResonanceType;
import dungeonzero.utils.AssetManager;
import dungeonzero.utils.GameConfig;
import dungeonzero.utils.Palette;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;

/**
 * "Como jogar": controles, combate, frequências e combinações de Ressonância. Aberta pelo menu inicial e pelo menu
 * de pausa (com a partida congelada por trás).
 */
public class HowToPlayScreen {

    private static final Font TITLE = new Font(Font.SERIF, Font.BOLD, 40);
    private static final Font HEADER = new Font(Font.MONOSPACED, Font.BOLD, 14);
    private static final Font BODY = new Font(Font.MONOSPACED, Font.PLAIN, 12);
    private static final Font BODY_BOLD = new Font(Font.MONOSPACED, Font.BOLD, 12);
    private static final Color OVERLAY = new Color(6, 3, 10, 215);

    private final AssetManager assets;

    public HowToPlayScreen(AssetManager assets) {
        this.assets = assets;
    }

    public void render(Graphics2D g, ResonanceConfig cfg) {
        int w = GameConfig.SCREEN_WIDTH;
        g.setColor(OVERLAY);
        ScreenBounds.fill(g);
        g.setFont(TITLE);
        centered(g, "COMO JOGAR", 70, Palette.UI_TEXT_GOLD);

        int lx = 40;
        int top = 100;
        HUD.drawPanel(g, lx, top, 330, 482);
        g.setFont(HEADER);
        HUD.shadowText(g, "CONTROLES", lx + 16, top + 26, Palette.UI_TEXT_GOLD);
        String[][] controls = {
                {"W A S D / setas", "mover"},
                {"ESPAÇO", "atacar"},
                {"SHIFT", "esquivar"},
                {"Q (segurar)", "bloquear (frente)"},
                {"E", "interagir / lojas"},
                {"I", "inventário"},
                {"R", "beber poção"},
                {"ESC", "menu de pausa"},
                {"ENTER", "confirmar"},
                {"F3", "depuração"},
        };
        int y = top + 52;
        for (String[] c : controls) {
            g.setFont(BODY_BOLD);
            HUD.shadowText(g, c[0], lx + 16, y, Palette.UI_TEXT);
            g.setFont(BODY);
            HUD.shadowText(g, c[1], lx + 170, y, Palette.UI_TEXT_MUTED);
            y += 18;
        }
        y += 14;
        g.setFont(HEADER);
        HUD.shadowText(g, "COMBATE", lx + 16, y, Palette.UI_TEXT_GOLD);
        String[] combat = {
                "\"!\" sobre o inimigo = golpe a caminho.",
                "Esquiva: invulnerável no início,",
                "  recarga de " + format(GameConfig.DODGE_COOLDOWN) + " s.",
                "Bloqueio: reduz " + (int) (GameConfig.BLOCK_DAMAGE_REDUCTION * 100) + "% do dano,",
                "  só protege a frente (" + (int) GameConfig.BLOCK_ARC_DEGREES + "°),",
                "  anda mais devagar e não ataca.",
                "Besta: segure ESPAÇO e recue atirando.",
        };
        y += 24;
        g.setFont(BODY);
        for (String line : combat) {
            HUD.shadowText(g, line, lx + 16, y, Palette.UI_TEXT);
            y += 18;
        }
        y += 8;
        g.setFont(HEADER);
        HUD.shadowText(g, "OBJETIVO", lx + 16, y, Palette.UI_TEXT_GOLD);
        String[] goal = {
                "Limpe as salas, desça " + GameConfig.FINAL_FLOOR + " andares",
                "  e derrote Axioma, o chefe final.",
                "Santuário: lojas seguras (E).",
        };
        y += 22;
        g.setFont(BODY);
        for (String line : goal) {
            HUD.shadowText(g, line, lx + 16, y, Palette.UI_TEXT);
            y += 18;
        }

        int rx = 390;
        HUD.drawPanel(g, rx, top, 530, 482);
        g.setFont(HEADER);
        HUD.shadowText(g, "RESSONÂNCIA", rx + 16, top + 26, Palette.UI_TEXT_GOLD);
        String[] how = {
                "Acerte " + cfg.redHitsRequired() + " golpes seguidos (máx. " + format(cfg.redMaxInterval())
                        + " s entre eles).",
                "Esquive no instante do golpe (janela de "
                        + (int) Math.round(cfg.perfectDodgeWindow() * 1000) + " ms).",
                "Bloqueie " + cfg.grayBlocksRequired() + " ataques diferentes em "
                        + format(cfg.grayWindow()) + " s.",
        };
        y = top + 52;
        int i = 0;
        for (ResonanceType type : ResonanceType.values()) {
            g.drawImage(assets.get(type.getSymbolKey()), rx + 16, y - 16, null);
            g.setFont(BODY_BOLD);
            HUD.shadowText(g, type.getDisplayName(), rx + 48, y - 4, HUDColors.of(type));
            g.setFont(BODY);
            HUD.shadowText(g, how[i++], rx + 48, y + 12, Palette.UI_TEXT);
            y += 40;
        }
        g.setFont(BODY);
        HUD.shadowText(g, "Cada frequência dura " + format(cfg.frequencyDuration())
                + " s. Duas DIFERENTES se combinam:", rx + 16, y, Palette.UI_TEXT_MUTED);
        y += 26;
        String[] effects = {
                "próximo ataque: corte perfurante, " + (int) Math.round(cfg.ruptureDamageMultiplier() * 100) + "%",
                "próxima esquiva: área que deixa inimigos lentos",
                "próximo ataque: onda de impacto, " + (int) Math.round(cfg.collapseDamageMultiplier() * 100) + "%",
        };
        int e = 0;
        for (ResonanceCombination c : ResonanceCombination.values()) {
            g.drawImage(assets.get(c.getFirst().getSymbolKey()), rx + 16, y - 14, 18, 18, null);
            g.drawImage(assets.get(c.getSecond().getSymbolKey()), rx + 32, y - 14, 18, 18, null);
            g.setFont(BODY_BOLD);
            HUD.shadowText(g, c.getDisplayName() + "  [" + c.getTrigger().getKeyLabel() + "]", rx + 58, y,
                    Palette.RES_COMBO);
            g.setFont(BODY);
            HUD.shadowText(g, effects[e++], rx + 58, y + 16, Palette.UI_TEXT);
            y += 42;
        }
        HUD.shadowText(g, "A habilidade dura " + format(cfg.abilityDuration())
                + " s. Enquanto durar, não surgem frequências novas.", rx + 16, y + 4, Palette.UI_TEXT_MUTED);

        g.setFont(HEADER);
        double pulse = 0.6 + 0.4 * Math.sin(System.nanoTime() / 2.5e8);
        centered(g, "[ESC] / [ENTER]  Voltar", 612, HUDColors.withAlpha(Palette.UI_TEXT_GOLD, (int) (255 * pulse)));
    }

    private static String format(double value) {
        return value == Math.rint(value) ? String.valueOf((int) value) : String.valueOf(value).replace('.', ',');
    }

    private static void centered(Graphics2D g, String text, int y, Color color) {
        FontMetrics fm = g.getFontMetrics();
        HUD.shadowText(g, text, (GameConfig.SCREEN_WIDTH - fm.stringWidth(text)) / 2, y, color);
    }
}
