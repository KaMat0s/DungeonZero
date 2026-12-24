package dungeonzero.ui;

import dungeonzero.combat.ResonanceConfig;
import dungeonzero.systems.RunRecords;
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
import java.util.List;

/**
 * Desenha as telas de menu: inicial ({@link TitleScreen}), pausa (sobre a partida congelada), opções,
 * estatísticas, créditos, confirmação de novo jogo e "Como jogar". A geometria vem de {@link MenuLayout} e
 * {@link TitleLayout}, as mesmas usadas pelo mouse.
 */
public class MenuScreen {

    private static final Font HEADER = new Font(Font.SERIF, Font.BOLD, 40);
    private static final Font HEADER_SMALL = new Font(Font.SERIF, Font.BOLD, 32);
    private static final Font ITEM = new Font(Font.MONOSPACED, Font.BOLD, 18);
    private static final Font SMALL = new Font(Font.MONOSPACED, Font.PLAIN, 12);
    private static final Color PAUSE_OVERLAY = new Color(6, 3, 10, 200);
    private static final Color ITEM_FILL = new Color(22, 15, 30, 225);
    private static final Color ITEM_FILL_SELECTED = new Color(60, 38, 24, 240);
    private static final Color BAR_BACK = new Color(40, 28, 50);
    private static final Stroke BORDER = new BasicStroke(2f);

    /** Créditos (linhas vazias separam blocos; linhas terminadas em ':' são títulos). */
    static final String[] CREDITS = {
            "Criação, design e direção:",
            "Kaique Matos Costa  ·  github.com/KaMat0s",
            "",
            "Desenvolvimento:",
            "Kaique Matos Costa, com o assistente Claude (Anthropic)",
            "",
            "Arte:",
            "Menu, Santuário, mercadores e dragão: imagens oficiais do projeto",
            "Herói, itens e masmorras: pixel art feita em código; Fundição: imagens oficiais do projeto",
            "",
            "Sons e música:",
            "Compostos e sintetizados pelo próprio jogo (sem arquivos de áudio)",
            "",
            "Tecnologia:",
            "Java 17 · Swing · Graphics2D · Maven",
    };

    private final TitleScreen title;
    private final HowToPlayScreen howToPlay;

    public MenuScreen(AssetManager assets) {
        this.title = new TitleScreen(assets);
        this.howToPlay = new HowToPlayScreen(assets);
    }

    /**
     * Fundo animado do menu inicial e, na tela principal, os itens (recortes da mesma arte). Desenhado com a
     * transformação da arte 16:9, que em tela cheia ocupa o monitor todo.
     */
    public void renderBackdrop(Graphics2D g, MenuView menu) {
        if (menu.getScreen() == MenuView.Screen.MAIN) {
            title.render(g, menu);
        } else {
            title.renderBackground(g, menu.getMenuTime());
        }
    }

    /**
     * Painéis do menu (opções, estatísticas, créditos, pausa…) e avisos. A tela principal fica em
     * {@link #renderBackdrop}.
     *
     * @param inGame verdadeiro quando há uma partida por trás (pausa): o fundo é a partida congelada
     */
    public void render(Graphics2D g, MenuView menu, ResonanceConfig config, boolean inGame) {
        switch (menu.getScreen()) {
            case MAIN -> {
                // Itens do menu inicial: desenhados com a arte, em renderBackdrop.
            }
            case PAUSE -> {
                overlay(g);
                g.setFont(HEADER);
                centered(g, "PAUSADO", 170, Palette.UI_TEXT_GOLD);
                renderList(g, menu);
            }
            case OPTIONS -> {
                overlay(g);
                renderOptions(g, menu);
            }
            case KEYS -> {
                overlay(g);
                renderKeys(g, menu);
            }
            case PAD -> {
                overlay(g);
                renderPad(g, menu);
            }
            case CONFIRM_NEW_GAME -> {
                overlay(g);
                g.setFont(HEADER);
                centered(g, "Começar um novo jogo?", 250, Palette.UI_TEXT_GOLD);
                g.setFont(SMALL);
                centered(g, "A partida em andamento será perdida.", 286, Palette.UI_TEXT_MUTED);
                renderList(g, menu);
            }
            case SELECT_MODE -> {
                overlay(g);
                g.setFont(HEADER);
                centered(g, "Escolha o modo da expedição", 214, Palette.UI_TEXT_GOLD);
                g.setFont(SMALL);
                centered(g, "Expedição: checkpoint em todos os andares — retente o andar depois de uma derrota.",
                        246, Palette.UI_TEXT_MUTED);
                centered(g, "Clássica: morte permanente. As duas salvam ao fechar o jogo; estatísticas separadas.",
                        266, Palette.UI_TEXT_MUTED);
                renderList(g, menu);
            }
            case HOW_TO_PLAY -> howToPlay.render(g, config);
            case STATISTICS -> {
                overlay(g);
                renderStatistics(g, menu.getRecords(), menu.getClassicRecords(), menu.getLegacyLine());
            }
            case CREDITS -> {
                overlay(g);
                renderCredits(g);
            }
        }
        if (!menu.getFeedback().isEmpty()) {
            g.setFont(SMALL);
            centered(g, menu.getFeedback(), 600, Palette.UI_TEXT_MUTED);
        }
    }

    private static String[] column(RunRecords r) {
        String fastest = r.getFastestVictorySeconds() > 0 ? RunRecords.formatDuration(r.getFastestVictorySeconds())
                : "—";
        String deepest = r.getDeepestFloor() > 0 ? r.getDeepestFloor() + "/" + GameConfig.FINAL_FLOOR : "—";
        return new String[]{String.valueOf(r.getRuns()), String.valueOf(r.getVictories()),
                r.getCleanVictories() + " / " + r.getCheckpointVictories(), String.valueOf(r.getCheckpointResumes()),
                String.valueOf(r.getDeaths()), String.valueOf(r.getAbandoned()), deepest,
                String.valueOf(r.getEnemiesDefeated()), String.valueOf(r.getGoldCollected()),
                RunRecords.formatDuration(r.getPlaySeconds()), fastest};
    }

    /** Expedição e Expedição Clássica lado a lado (estatísticas separadas por modo) e o Legado do Zero. */
    private void renderStatistics(Graphics2D g, RunRecords r, RunRecords classic, String legacy) {
        Rectangle p = MenuLayout.INFO_PANEL;
        HUD.drawPanel(g, p.x, p.y, p.width, p.height);
        g.setFont(HEADER);
        centered(g, "ESTATÍSTICAS", p.y + 46, Palette.UI_TEXT_GOLD);
        String[] labels = {"Partidas", "Vitórias", "Limpas / com retomada", "Retomadas de checkpoint", "Derrotas",
                "Abandonadas", "Andar mais profundo", "Inimigos derrotados", "Ouro coletado", "Tempo de jogo",
                "Vitória mais rápida"};
        String[] a = column(r);
        String[] b = column(classic);
        int colA = p.x + p.width - 200;
        int colB = p.x + p.width - 60;
        g.setFont(SMALL);
        FontMetrics hm = g.getFontMetrics();
        HUD.shadowText(g, "Expedição", colA - hm.stringWidth("Expedição"), p.y + 80, Palette.UI_TEXT_MUTED);
        HUD.shadowText(g, "Clássica", colB - hm.stringWidth("Clássica"), p.y + 80, Palette.UI_TEXT_MUTED);
        int y = p.y + 108;
        for (int i = 0; i < labels.length; i++) {
            g.setFont(SMALL);
            HUD.shadowText(g, labels[i], p.x + 40, y, Palette.UI_TEXT);
            FontMetrics fm = g.getFontMetrics();
            HUD.shadowText(g, a[i], colA - fm.stringWidth(a[i]), y, Palette.UI_TEXT_GOLD);
            String cb = i == 3 ? "—" : b[i];
            HUD.shadowText(g, cb, colB - fm.stringWidth(cb), y, Palette.UI_TEXT_GOLD);
            y += 26;
        }
        g.setFont(SMALL);
        if (legacy != null && !legacy.isEmpty()) {
            centered(g, legacy, p.y + p.height - 62, Palette.AI_EYE);
        }
        String note = r.getRuns() + classic.getRuns() == 0 ? "Nenhuma partida terminada ainda."
                : "Contam partidas vencidas, perdidas ou abandonadas.";
        centered(g, note, p.y + p.height - 40, Palette.UI_TEXT_MUTED);
        centered(g, "[ESC] / [ENTER]  Voltar", p.y + p.height - 18, Palette.UI_TEXT_MUTED);
    }

    private void renderCredits(Graphics2D g) {
        Rectangle p = MenuLayout.INFO_PANEL;
        HUD.drawPanel(g, p.x, p.y, p.width, p.height);
        g.setFont(HEADER);
        centered(g, "CRÉDITOS", p.y + 50, Palette.UI_TEXT_GOLD);
        int y = p.y + 96;
        for (String line : CREDITS) {
            if (line.isEmpty()) {
                y += 20;
                continue;
            }
            boolean heading = line.endsWith(":");
            g.setFont(heading ? ITEM : SMALL);
            centered(g, heading ? line.substring(0, line.length() - 1) : line, y,
                    heading ? Palette.UI_TEXT_GOLD : Palette.UI_TEXT);
            y += heading ? 26 : 22;
        }
        g.setFont(SMALL);
        centered(g, "[ESC] / [ENTER]  Voltar", p.y + p.height - 18, Palette.UI_TEXT_MUTED);
    }

    private void renderList(Graphics2D g, MenuView menu) {
        List<String> items = menu.getItems();
        g.setFont(ITEM);
        for (int i = 0; i < items.size(); i++) {
            Rectangle r = MenuLayout.listItem(menu.getScreen(), i);
            boolean selected = i == menu.getSelected();
            button(g, r, selected);
            String label = selected ? "›  " + items.get(i) + "  ‹" : items.get(i);
            FontMetrics fm = g.getFontMetrics();
            HUD.shadowText(g, label, r.x + (r.width - fm.stringWidth(label)) / 2,
                    r.y + (r.height + fm.getAscent()) / 2 - 3, selected ? Palette.UI_TEXT_GOLD : Palette.UI_TEXT);
        }
    }

    private void renderOptions(Graphics2D g, MenuView menu) {
        Rectangle p = MenuLayout.OPTIONS_PANEL;
        HUD.drawPanel(g, p.x, p.y, p.width, p.height);
        g.setFont(HEADER_SMALL);
        centered(g, "OPÇÕES", p.y + 40, Palette.UI_TEXT_GOLD);
        List<String> items = menu.getItems();
        for (int i = 0; i < items.size(); i++) {
            Rectangle row = MenuLayout.optionRow(i);
            boolean selected = i == menu.getSelected();
            button(g, row, selected);
            g.setFont(ITEM);
            FontMetrics fm = g.getFontMetrics();
            int baseline = row.y + (row.height + fm.getAscent()) / 2 - 3;
            HUD.shadowText(g, items.get(i), row.x + 18, baseline, selected ? Palette.UI_TEXT_GOLD : Palette.UI_TEXT);
            switch (i) {
                case 0 -> volume(g, i, menu.getMusicVolume(), selected);
                case 1 -> volume(g, i, menu.getEffectsVolume(), selected);
                case 2 -> toggle(g, i, menu.isTutorialEnabled(), selected);
                case 3 -> value(g, i, menu.getUiScale() + "%", selected);
                case 4 -> value(g, i, menu.isReduceShake() ? "Reduzido" : "Normal", selected);
                case 5 -> value(g, i, menu.isFullscreen() ? "Ligada" : "Janela", selected);
                case 6 -> value(g, i, menu.isReduceFlashes() ? "Reduzidos" : "Normais", selected);
                case 7 -> volume(g, i, menu.getMasterVolume(), selected);
                case 8 -> volume(g, i, menu.getBrightness(), selected);
                case 9 -> value(g, i, menu.getParticlesLabel(), selected);
                case 10 -> value(g, i, menu.getWindowLabel(), selected);
                case 11 -> {
                    g.setFont(SMALL);
                    HUD.shadowText(g, "ENTER para trocar", MenuLayout.VALUE_LEFT, baseline - 2,
                            Palette.UI_TEXT_MUTED);
                }
                case 12 -> value(g, i, menu.getDeadzoneLabel(), selected);
                case 13 -> volume(g, i, menu.getAmbienceVolume(), selected);
                case 14 -> value(g, i, menu.getTextSizeLabel(), selected);
                case 15 -> toggle(g, i, menu.isSoundCaptions(), selected);
                default -> {
                    // "Como jogar" e "Voltar": só o rótulo.
                }
            }
        }
        g.setFont(SMALL);
        String pad = menu.getGamepadStatus();
        centered(g, "◄ ► ajustam · ENTER confirma · ESC volta"
                + (pad.isEmpty() ? " · F11 tela cheia" : " · Controle: " + pad), p.y + p.height - 12,
                Palette.UI_TEXT_MUTED);
    }

    /** Tela de teclas (1.3): ação, tecla atual; ENTER espera a nova tecla. */
    private void renderKeys(Graphics2D g, MenuView menu) {
        Rectangle p = MenuLayout.OPTIONS_PANEL;
        HUD.drawPanel(g, p.x, p.y, p.width, p.height);
        g.setFont(HEADER_SMALL);
        centered(g, "TECLAS", p.y + 40, Palette.UI_TEXT_GOLD);
        List<String> items = menu.getItems();
        List<String> keys = menu.getKeyNames();
        for (int i = 0; i < items.size(); i++) {
            Rectangle row = MenuLayout.optionRow(i);
            boolean selected = i == menu.getSelected();
            button(g, row, selected);
            g.setFont(ITEM);
            FontMetrics fm = g.getFontMetrics();
            int baseline = row.y + (row.height + fm.getAscent()) / 2 - 3;
            HUD.shadowText(g, items.get(i), row.x + 18, baseline, selected ? Palette.UI_TEXT_GOLD : Palette.UI_TEXT);
            if (i < keys.size()) {
                String key = keys.get(i);
                boolean waiting = menu.isCapturingKey() && selected;
                HUD.shadowText(g, key, MenuLayout.VALUE_RIGHT - fm.stringWidth(key), baseline,
                        waiting ? Palette.UI_TEXT_GOLD : Palette.HEAL_TEXT);
            }
        }
        g.setFont(SMALL);
        String feedback = menu.getFeedback();
        centered(g, feedback.isEmpty() ? "ENTER troca a tecla · ESC cancela/volta · setas, ENTER e ESC são fixos"
                : feedback, p.y + p.height - 12, feedback.isEmpty() ? Palette.UI_TEXT_MUTED : Palette.UI_TEXT_GOLD);
    }

    /** Tela do controle (1.4.1): dispositivo em uso, zona morta, sensibilidade e o botão de cada ação (ícone). */
    private void renderPad(Graphics2D g, MenuView menu) {
        Rectangle p = MenuLayout.OPTIONS_PANEL;
        HUD.drawPanel(g, p.x, p.y, p.width, p.height);
        g.setFont(HEADER_SMALL);
        centered(g, "CONTROLE", p.y + 34, Palette.UI_TEXT_GOLD);
        g.setFont(SMALL);
        centered(g, menu.getDeviceLine(), p.y + 52, Palette.UI_TEXT_MUTED);
        List<String> items = menu.getItems();
        List<dungeonzero.systems.gamepad.PadState.Button> buttons = menu.getPadButtons();
        for (int i = 0; i < items.size(); i++) {
            Rectangle row = MenuLayout.optionRow(i);
            boolean selected = i == menu.getSelected();
            button(g, row, selected);
            g.setFont(ITEM);
            FontMetrics fm = g.getFontMetrics();
            int baseline = row.y + (row.height + fm.getAscent()) / 2 - 3;
            HUD.shadowText(g, items.get(i), row.x + 18, baseline, selected ? Palette.UI_TEXT_GOLD : Palette.UI_TEXT);
            if (i == 0) {
                value(g, i, menu.getDeadzoneLabel(), selected);
            } else if (i == 1) {
                value(g, i, menu.getPadSensitivityLabel(), selected);
            } else if (i - 2 < buttons.size()) {
                if (menu.isCapturingPad() && selected) {
                    String wait = "aperte um botão…";
                    HUD.shadowText(g, wait, MenuLayout.VALUE_RIGHT - fm.stringWidth(wait), baseline, Palette.UI_TEXT_GOLD);
                } else {
                    dungeonzero.systems.gamepad.PadState.Button b = buttons.get(i - 2);
                    ButtonGlyphs.draw(g, b, MenuLayout.VALUE_RIGHT - ButtonGlyphs.width(b), baseline);
                }
            }
        }
        g.setFont(SMALL);
        String feedback = menu.getFeedback();
        centered(g, feedback.isEmpty() ? "◄ ► ajustam · ENTER/A troca · ESC/Start volta · direcional e Start fixos"
                : feedback, p.y + p.height - 12, feedback.isEmpty() ? Palette.UI_TEXT_MUTED : Palette.UI_TEXT_GOLD);
    }

    private void volume(Graphics2D g, int row, int value, boolean selected) {
        arrows(g, row, selected);
        Rectangle dec = MenuLayout.decrease(row);
        int x = MenuLayout.VALUE_LEFT;
        int w = MenuLayout.VALUE_RIGHT - MenuLayout.VALUE_LEFT - 56;
        int y = dec.y + dec.height / 2 - 5;
        g.setColor(BAR_BACK);
        g.fillRect(x, y, w, 10);
        g.setColor(selected ? Palette.UI_TEXT_GOLD : Palette.UI_BORDER_GOLD);
        g.fillRect(x, y, (int) Math.round(w * value / 100.0), 10);
        g.setFont(ITEM);
        HUD.shadowText(g, value + "%", x + w + 8, y + 11, Palette.UI_TEXT);
    }

    private void value(Graphics2D g, int row, String text, boolean selected) {
        arrows(g, row, selected);
        g.setFont(ITEM);
        FontMetrics fm = g.getFontMetrics();
        int center = (MenuLayout.VALUE_LEFT + MenuLayout.VALUE_RIGHT) / 2;
        Rectangle dec = MenuLayout.decrease(row);
        HUD.shadowText(g, text, center - fm.stringWidth(text) / 2, dec.y + dec.height / 2 + 6, Palette.UI_TEXT);
    }

    private void toggle(Graphics2D g, int row, boolean on, boolean selected) {
        arrows(g, row, selected);
        g.setFont(ITEM);
        String text = on ? "Ligadas" : "Desligadas";
        FontMetrics fm = g.getFontMetrics();
        int center = (MenuLayout.VALUE_LEFT + MenuLayout.VALUE_RIGHT) / 2;
        Rectangle dec = MenuLayout.decrease(row);
        HUD.shadowText(g, text, center - fm.stringWidth(text) / 2, dec.y + dec.height / 2 + 6,
                on ? Palette.HEAL_TEXT : Palette.UI_TEXT_MUTED);
    }

    private void arrows(Graphics2D g, int row, boolean selected) {
        g.setFont(ITEM);
        Color color = selected ? Palette.UI_TEXT_GOLD : Palette.UI_TEXT_MUTED;
        Rectangle dec = MenuLayout.decrease(row);
        Rectangle inc = MenuLayout.increase(row);
        HUD.shadowText(g, "◄", dec.x + 10, dec.y + dec.height / 2 + 6, color);
        HUD.shadowText(g, "►", inc.x + 10, inc.y + inc.height / 2 + 6, color);
    }

    private static void button(Graphics2D g, Rectangle r, boolean selected) {
        g.setColor(selected ? ITEM_FILL_SELECTED : ITEM_FILL);
        g.fillRect(r.x, r.y, r.width, r.height);
        Stroke old = g.getStroke();
        g.setStroke(BORDER);
        g.setColor(selected ? Palette.UI_TEXT_GOLD : Palette.UI_BORDER_DARK);
        g.drawRect(r.x, r.y, r.width, r.height);
        g.setStroke(old);
    }

    private static void overlay(Graphics2D g) {
        g.setColor(PAUSE_OVERLAY);
        ScreenBounds.fill(g);
    }

    private static void centered(Graphics2D g, String text, int y, Color color) {
        FontMetrics fm = g.getFontMetrics();
        HUD.shadowText(g, text, (GameConfig.SCREEN_WIDTH - fm.stringWidth(text)) / 2, y, color);
    }
}
