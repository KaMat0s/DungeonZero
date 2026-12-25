package dungeonzero.ui;

import dungeonzero.dungeon.Floor;
import dungeonzero.dungeon.Room;
import dungeonzero.entities.Enemy;
import dungeonzero.entities.DungeonKeeper;
import dungeonzero.entities.caverns.CavernBoss;
import dungeonzero.entities.caverns.Malakar;
import dungeonzero.entities.Player;
import dungeonzero.entities.PlayerCorruption;
import dungeonzero.systems.MessageSystem;
import dungeonzero.utils.AssetManager;
import dungeonzero.utils.GameConfig;
import dungeonzero.utils.Palette;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Composite;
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
    /** 1.4.4: margem direita do número da vida dentro do painel e largura mínima da barra. */
    static final int HP_TEXT_PAD = 8;
    static final int MIN_BAR_WIDTH = 110;
    /** Última disposição da vida (barra x, largura, texto x, largura) — testes de legibilidade. */
    int[] lastHpLayout;

    /** Largura do painel de vida (testes). */
    static int leftPanelWidth() {
        return LEFT_PANEL_WIDTH;
    }
    private static final int BAR_HEIGHT = 12;

    private final AssetManager assets;
    private final Minimap minimap = new Minimap();
    private final BossIntro bossIntro = new BossIntro();

    public HUD(AssetManager assets) {
        this.assets = assets;
    }

    /** Dicas com os botões do controle (1.4). */
    private boolean pad;

    public void render(Graphics2D g, GameView view) {
        pad = view.isPadActive();
        // Regiões reservadas nos cantos. Cada grupo fica quase transparente quando o personagem passa por baixo e
        // deixa de ser desenhado se esconder um aviso de ataque (preparação, área anunciada, chefe).
        int leftH = PANEL_HEIGHT;
        if (!HudFrame.hidesTelegraph(MARGIN, MARGIN - 2, LEFT_PANEL_WIDTH + 210, leftH)) {
            Composite old = HudFrame.fade(g, MARGIN, MARGIN - 2, LEFT_PANEL_WIDTH + 210, leftH);
            drawStatusPanel(g, view.getPlayer());
            drawExperience(g, view.getPlayer(), view.getXpToNext());
            drawCorruption(g, view.getPlayer(), view.getFloorNumber());
            g.setComposite(old);
        }
        if (!HudFrame.hidesTelegraph(MARGIN, HudFrame.height() - MARGIN - 26, LEFT_PANEL_WIDTH, 26)) {
            Composite old = HudFrame.fade(g, MARGIN, HudFrame.height() - MARGIN - 26, LEFT_PANEL_WIDTH, 26);
            hints = view.getTutorial() == null || view.getTutorial().showsHints(view.getFloorNumber());
            drawPotionPanel(g, view.getPlayer());
            g.setComposite(old);
        }
        if (view.getPlayer().getWeapon() != null && !HudFrame.hidesTelegraph(MARGIN,
                HudFrame.height() - MARGIN - 58, LEFT_PANEL_WIDTH, 28)) {
            Composite old = HudFrame.fade(g, MARGIN, HudFrame.height() - MARGIN - 58, LEFT_PANEL_WIDTH, 28);
            drawAbilityPanel(g, view.getPlayer());
            g.setComposite(old);
        }
        int buffs = view.getPlayer().getBuffs().getActive().size();
        if (!HudFrame.isCompact() && !HudFrame.hidesTelegraph(MARGIN, MARGIN + PANEL_HEIGHT + 4, BUFF_PANEL_WIDTH,
                buffs * 34)) {
            Composite old = HudFrame.fade(g, MARGIN, MARGIN + PANEL_HEIGHT + 4, BUFF_PANEL_WIDTH, buffs * 34);
            drawBuffs(g, view.getPlayer());
            g.setComposite(old);
        }
        int rightX = HudFrame.width() - RIGHT_PANEL_WIDTH - MARGIN;
        boolean map = HudFrame.showSecondary();
        int rightH = PANEL_HEIGHT + (map ? 6 + Minimap.HEIGHT : 0);
        if (!HudFrame.hidesTelegraph(rightX, MARGIN - 2, RIGHT_PANEL_WIDTH, PANEL_HEIGHT)) {
            Composite old = HudFrame.fade(g, rightX, MARGIN - 2, RIGHT_PANEL_WIDTH, rightH);
            drawFloorPanel(g, view.getFloor(), view.getPlayTimeSeconds(), view.getPlayer().getGold());
            if (view.hasFloorCheckpoint()) {
                // checkpoint do andar: losango dourado ao lado do tempo (contextual, sem texto fixo)
                int cx = HudFrame.width() - MARGIN - 70;
                int cy = MARGIN + 11;
                g.setColor(Palette.UI_TEXT_GOLD);
                g.fillPolygon(new int[]{cx, cx + 5, cx, cx - 5}, new int[]{cy - 6, cy, cy + 6, cy}, 4);
            }
            if (map && !HudFrame.hidesTelegraph(HudFrame.width() - MARGIN - Minimap.WIDTH, MARGIN + PANEL_HEIGHT + 4,
                    Minimap.WIDTH, Minimap.HEIGHT)) {
                minimap.render(g, view.getFloor(), view.getCurrentRoom(), HudFrame.width() - MARGIN - Minimap.WIDTH,
                        MARGIN + PANEL_HEIGHT + 4);
            }
            g.setComposite(old);
        }
        // A barra do chefe fica no topo, fora da arena; sai se cobrir um aviso. 1.4.2: a fase e a tática do chefe
        // aparecem numa linha da própria barra (antes eram uma faixa grande no meio da arena).
        int bossH = view.getMessages().getBossNote() != null ? BOSS_BAR_HEIGHT + BOSS_NOTE_HEIGHT : BOSS_BAR_HEIGHT;
        if (!HudFrame.hidesTelegraph((HudFrame.width() - BOSS_BAR_WIDTH) / 2 - 10, BOSS_BAR_Y - 20,
                BOSS_BAR_WIDTH + 20, bossH)) {
            Composite old = HudFrame.fade(g, (HudFrame.width() - BOSS_BAR_WIDTH) / 2 - 10, BOSS_BAR_Y - 20,
                    BOSS_BAR_WIDTH + 20, bossH);
            drawBossBar(g, view.getCurrentRoom(), view.getMessages(), view.getPlayTimeSeconds());
            g.setComposite(old);
        }
        drawEventStatus(g, view.getEventStatus(), 62);
        drawEventStatus(g, view.getCircuitStatus(), view.getEventStatus() == null ? 62 : 86);
        drawSaveIndicator(g, view.getSaveIndicator());
        if (view.isSavePending()) {
            // 1.4: falha de gravação fica visível até a nova tentativa dar certo (a partida segue)
            g.setFont(VisualComfort.font(FONT_SMALL));
            shadowText(g, "\u26A0 Salvamento pendente — tentando de novo", MARGIN + 4,
                    HudFrame.height() - MARGIN - 80, Palette.UI_TEXT_DANGER);
        }
        drawInteractionHint(g, view.getPlayer(), view.getInteractionHint());
        drawCaptions(g, view.getSoundCaptions());
        drawMessage(g, view.getMessages());
    }

    /** Cartão de apresentação do chefe (1.4.1): desenhado por último, acima dos outros painéis do HUD. */
    public void renderBossIntro(Graphics2D g, GameView view) {
        Enemy boss = roomBoss(view.getCurrentRoom());
        double intro = bossIntro.update(boss, view.getPlayTimeSeconds());
        bossIntroShowing = intro >= 0;
        if (intro >= 0) {
            bossIntro.render(g, boss, view.getFloorNumber(), intro);
        }
    }

    /** Chefe vivo na sala atual (ou {@code null}): o cartão aparece na entrada da arena. */
    private static Enemy roomBoss(Room room) {
        if (room == null) {
            return null;
        }
        for (Enemy e : room.getEnemies()) {
            if (e.isBoss() && e.isAlive()) {
                return e;
            }
        }
        return null;
    }

    private void drawStatusPanel(Graphics2D g, Player player) {
        int x = MARGIN;
        int y = MARGIN - 2;
        drawPanel(g, x, y, LEFT_PANEL_WIDTH, PANEL_HEIGHT);

        g.drawImage(assets.get("icon_heart"), x + 10, y + 8, null);
        int barX = x + 30;
        int barY = y + 8;
        // 1.4.4 (§9): o número da vida cabe sempre no painel — antes "195/195" passava da borda (e o texto grande
        // da acessibilidade piorava); a barra encolhe o necessário e o número fica alinhado à direita
        g.setFont(VisualComfort.font(FONT_SMALL));
        String hpText = player.getHp() + "/" + player.getMaxHp();
        int textW = g.getFontMetrics().stringWidth(hpText);
        int textX = x + LEFT_PANEL_WIDTH - HP_TEXT_PAD - textW;
        int barW = Math.max(MIN_BAR_WIDTH, Math.min(BAR_WIDTH, textX - 8 - barX));
        lastHpLayout = new int[]{barX, barW, textX, textW};
        g.setColor(Palette.UI_BORDER_DARK);
        g.fillRect(barX - 2, barY - 2, barW + 4, BAR_HEIGHT + 4);
        g.setColor(Palette.HP_BACKGROUND);
        g.fillRect(barX, barY, barW, BAR_HEIGHT);
        int fill = (int) Math.round(barW * (player.getHp() / (double) player.getMaxHp()));
        if (fill > 0) {
            g.setPaint(new GradientPaint(0, barY, Palette.HP_FILL_TOP, 0, barY + BAR_HEIGHT, Palette.HP_FILL_BOTTOM));
            g.fillRect(barX, barY, fill, BAR_HEIGHT);
        }
        shadowText(g, hpText, textX, barY + 10, Palette.UI_TEXT);

        int statsY = y + 26;
        g.drawImage(assets.get("icon_sword"), x + 10, statsY, null);
        shadowText(g, "ATK " + player.getAttack(), x + 30, statsY + 12, Palette.UI_TEXT);
        g.drawImage(assets.get("icon_shield"), x + 92, statsY, null);
        shadowText(g, "DEF " + player.getDefense(), x + 110, statsY + 12, Palette.UI_TEXT);
    }

    /** Nível e barra de experiência, colados embaixo do painel de vida. */
    private void drawExperience(Graphics2D g, Player player, int xpToNext) {
        int x = MARGIN + 4;
        int y = MARGIN - 2 + PANEL_HEIGHT - 6;
        int w = LEFT_PANEL_WIDTH - 8;
        g.setColor(Palette.XP_BACK);
        g.fillRect(x, y, w, 3);
        double fraction = xpToNext <= 0 ? 1 : Math.min(1, player.getProgress().getXp() / (double) xpToNext);
        g.setColor(Palette.XP_FILL);
        g.fillRect(x, y, (int) Math.round(w * fraction), 3);
        // Selo do nível colado à direita do painel de vida.
        g.setFont(VisualComfort.font(FONT_SMALL));
        String level = "Nv " + player.getProgress().getLevel();
        FontMetrics fm = g.getFontMetrics();
        int bx = MARGIN + LEFT_PANEL_WIDTH + 4;
        int bw = fm.stringWidth(level) + 14;
        drawPanel(g, bx, MARGIN - 2, bw, 22);
        shadowText(g, level, bx + 7, MARGIN + 13, Palette.XP_TEXT);
    }

    /**
     * Medidor de corrupção (Cavernas): barra violeta à direita do selo de nível. Pisca perto do limite; mostra o
     * tempo restante do efeito "Corrompido" ou da imunidade da Poção de Purificação.
     */
    private void drawCorruption(Graphics2D g, Player player, int floor) {
        PlayerCorruption c = player.getCorruption();
        if (floor < 6 && c.getValue() <= 0 && !c.isCorrupted()) {
            return;
        }
        g.setFont(VisualComfort.font(FONT_SMALL));
        FontMetrics fm = g.getFontMetrics();
        int bx = MARGIN + LEFT_PANEL_WIDTH + 4 + fm.stringWidth("Nv " + player.getProgress().getLevel()) + 14 + 4;
        int y = MARGIN - 2;
        int w = 132;
        drawPanel(g, bx, y, w, 22);
        String label;
        Color color;
        if (c.isCorrupted()) {
            label = "CORROMPIDO " + (int) Math.ceil(c.getCorruptedRemaining()) + "s";
            color = Palette.CORRUPTION_TEXT;
        } else if (c.isImmune()) {
            label = "Pureza " + (int) Math.ceil(c.getImmunityRemaining()) + "s";
            color = Palette.PURITY_TEXT;
        } else {
            label = "Corrupção";
            color = c.isWarning() ? Palette.CORRUPTION_TEXT : Palette.UI_TEXT_MUTED;
        }
        shadowText(g, label, bx + 6, y + 15, color);
        int barX = bx + 6;
        int barY = y + 17;
        int barW = w - 12;
        g.setColor(Palette.XP_BACK);
        g.fillRect(barX, barY, barW, 3);
        boolean blink = c.isWarning() && !c.isCorrupted() && (System.nanoTime() / 150_000_000L) % 2 == 0;
        g.setColor(blink ? Palette.CORRUPTION_TEXT : Palette.CORRUPTION_FILL);
        g.fillRect(barX, barY, (int) Math.round(barW * Math.min(1, c.getFraction())), 3);
    }

    private static final Font FONT_BOSS = new Font(Font.SERIF, Font.BOLD, 15);
    private static final int BOSS_BAR_WIDTH = 420;
    private static final int BOSS_BAR_Y = 92;

    /**
     * Barra do chefe no topo central: nome, vida com marcas das fases, fase atual, postura e estados especiais
     * (núcleo exposto, fortalecido por cristais).
     */
    /** Altura do painel da barra do chefe e da linha da nota de fase/tática (1.4.2). */
    static final int BOSS_BAR_HEIGHT = 50;
    static final int BOSS_NOTE_HEIGHT = 16;

    /** Nome, fase e tática/estado do chefe: {nome, fase (ou null), estado (ou null)}. */
    static String[] bossTitle(Enemy boss) {
        String phase = null;
        String state = null;
        if (boss instanceof CavernBoss cb) {
            phase = cb.getPhaseName(cb.getPhase());
            state = cb.getStatusLabel();
        } else if (boss instanceof DungeonKeeper k) {
            phase = k.getPhase() == 1 ? "O Guardião" : "A Fúria do Guardião";
            int plates = DungeonKeeper.PLATES - k.getPlatesLost();
            state = k.isOpen() ? "BRECHA!" : "Carapaça " + plates + "/" + DungeonKeeper.PLATES;
        }
        return new String[]{boss.getName(), phase, state};
    }

    /** Chefe aberto a dano extra agora (núcleo exposto, postura quebrada/aberta, brecha do Keeper) — 1.4.3. */
    public static boolean isVulnerable(Enemy boss) {
        if (boss instanceof Malakar m) {
            return m.isCoreExposed();
        }
        if (boss instanceof DungeonKeeper k && k.isOpen()) {
            return true;
        }
        return boss.isPostureBroken() || boss.isPostureExposed();
    }

    /** Janela de vulnerabilidade, no canto direito da linha de estado (null se não houver). */
    static String vulnerability(Enemy boss) {
        if (boss instanceof Malakar m) {
            if (m.isCoreExposed()) {
                return "NÚCLEO EXPOSTO";
            }
            return m.getEmpoweringCrystals() > 0 ? "Fortalecido por " + m.getEmpoweringCrystals() + " cristais" : null;
        }
        if (boss.isPostureBroken()) {
            return "POSTURA QUEBRADA";
        }
        return boss.isPostureExposed() ? "GUARDA ABERTA" : null; // 1.4.1: toda janela de vulnerabilidade sinalizada
    }

    private static final Font FONT_BOSS_SMALL = new Font(Font.SERIF, Font.BOLD, 13);

    /** Título "nome — fase" na largura da barra: fonte menor se preciso; por fim só o nome com a fase abreviada. */
    private void drawFitted(Graphics2D g, String name, String phase, int x, int y, int w) {
        String full = phase == null ? name : name + " — " + phase;
        for (Font f : new Font[]{FONT_BOSS, FONT_BOSS_SMALL}) {
            g.setFont(VisualComfort.font(f));
            if (g.getFontMetrics().stringWidth(full) <= w) {
                shadowText(g, full, x, y, Palette.UI_TEXT_GOLD);
                return;
            }
        }
        shadowText(g, ellipsize(full, g.getFontMetrics(), w), x, y, Palette.UI_TEXT_GOLD);
    }

    static String ellipsize(String text, FontMetrics fm, int width) {
        if (fm.stringWidth(text) <= width) {
            return text;
        }
        String t = text;
        while (t.length() > 1 && fm.stringWidth(t + "…") > width) {
            t = t.substring(0, t.length() - 1);
        }
        return t.stripTrailing() + "…";
    }

    private void drawBossBar(Graphics2D g, Room room, MessageSystem messages, double time) {
        if (room == null) {
            return;
        }
        Enemy boss = null;
        for (Enemy e : room.getEnemies()) {
            if (e.isBoss() && e.isAlive()) {
                boss = e;
                break;
            }
        }
        if (boss == null || !boss.isAggro()) {
            return;
        }
        int w = BOSS_BAR_WIDTH;
        int x = (HudFrame.width() - w) / 2;
        int y = BOSS_BAR_Y;
        String note = messages == null ? null : messages.getBossNote();
        drawPanel(g, x - 10, y - 20, w + 20, note != null ? BOSS_BAR_HEIGHT + BOSS_NOTE_HEIGHT : BOSS_BAR_HEIGHT);
        if (note != null) {
            // realce curto da barra quando o chefe muda de fase ou de tática (o som de aviso acompanha)
            double p = messages.getBossNoteProgress();
            if (p < 0.18) {
                int a = (int) Math.round(230 * (1 - p / 0.18));
                g.setColor(new Color(240, 200, 110, a));
                g.drawRect(x - 10, y - 20, w + 19, BOSS_BAR_HEIGHT + BOSS_NOTE_HEIGHT - 1);
                g.drawRect(x - 9, y - 19, w + 17, BOSS_BAR_HEIGHT + BOSS_NOTE_HEIGHT - 3);
            }
            g.setFont(VisualComfort.font(FONT_SMALL));
            Color c = Palette.AI_VIOLET;
            int a = (int) Math.round(255 * messages.getBossNoteAlpha());
            g.setColor(new Color(0, 0, 0, a));
            g.drawString(note, x + 1, y + 43);
            g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), a));
            g.drawString(note, x, y + 42);
        }
        String[] lines = bossTitle(boss);
        drawFitted(g, lines[0], lines[1], x, y - 4, w);
        g.setColor(Palette.ENEMY_HP_BACK);
        g.fillRect(x, y, w, 10);
        g.setColor(Palette.BOSS_HP);
        g.fillRect(x, y, (int) Math.round(w * boss.getHpRatio()), 10);
        if (isVulnerable(boss)) {
            // 1.4.3: janela de vulnerabilidade — borda dourada pulsando em volta da vida (lida de relance)
            int a = (int) (110 + 120 * VisualComfort.blink(time, 6));
            g.setColor(new Color(255, 214, 92, a));
            g.drawRect(x - 2, y - 2, w + 3, 13);
        }
        g.setColor(Palette.UI_BORDER_GOLD);
        double[] marks = boss instanceof CavernBoss cb2 ? cb2.getThresholds() : new double[]{0.50}; // 1.4.3: as reais
        for (double m : marks) {
            int mx = x + (int) Math.round(w * m);
            g.fillRect(mx, y - 2, 2, 14);
        }
        if (boss.hasPosture()) {
            g.setColor(Palette.ENEMY_HP_BACK);
            g.fillRect(x, y + 12, w, 3);
            g.setColor(boss.isPostureImmune() ? Palette.UI_TEXT_MUTED : Palette.POSTURE_FILL);
            g.fillRect(x, y + 12, (int) Math.round(w * boss.getPosture() / boss.getMaxPosture()), 3);
        }
        // linha de estado abaixo das barras (1.4.2): tática à esquerda, janela de vulnerabilidade à direita; o título
        // fica só com nome e fase, e nada se sobrepõe mesmo nos nomes longos
        String state = lines[2];
        String status = vulnerability(boss);
        g.setFont(VisualComfort.font(FONT_SMALL));
        FontMetrics fm = g.getFontMetrics();
        int right = status == null ? 0 : fm.stringWidth(status);
        if (state != null) {
            shadowText(g, ellipsize(state, fm, w - right - (right > 0 ? 12 : 0)), x, y + 28, Palette.UI_TEXT);
        }
        if (status != null) {
            shadowText(g, status, x + w - right, y + 28, Palette.CORRUPTION_TEXT);
        }
    }

    /** Indicador de poções (quantidade e tecla de uso rápido) e atalho do inventário. */
    /** Habilidade da arma (F) com a recarga e, na besta, os virotes da carga (1.3). */
    private void drawAbilityPanel(Graphics2D g, Player player) {
        int x = MARGIN;
        int y = HudFrame.height() - MARGIN - 58;
        int w = LEFT_PANEL_WIDTH;
        int h = 26;
        drawPanel(g, x, y, w, h);
        dungeonzero.items.WeaponAbility ability = dungeonzero.items.WeaponAbility.of(player.getWeaponCategory());
        double cd = player.getAbilityCooldown();
        g.setFont(VisualComfort.font(FONT_SMALL));
        boolean ready = cd <= 0 && !player.isUsingAbility();
        PromptText.draw(g, ControlPrompts.tokens("[F] ", pad) + ability.getDisplayName(), x + 8, y + 17, ready ? Palette.UI_TEXT_GOLD
                : Palette.UI_TEXT_MUTED);
        FontMetrics fm = g.getFontMetrics();
        String right;
        if (player.getWeaponCategory().isRanged()) {
            right = player.isReloading() ? "recarregando" : "virotes " + player.getBolts() + "/" + player.getMagazine();
        } else {
            right = ready ? "pronta" : String.format(java.util.Locale.ROOT, "%.1f s", Math.max(0, cd));
        }
        shadowText(g, right, x + w - 10 - fm.stringWidth(right), y + 17, Palette.UI_TEXT_MUTED);
        if (!ready && ability.getCooldown() > 0) {
            double frac = 1 - Math.min(1, cd / ability.getCooldown());
            g.setColor(new Color(214, 162, 58, 160));
            g.fillRect(x + 6, y + h - 5, (int) Math.round((w - 12) * frac), 2);
        }
    }

    /** Lembretes de tecla nos painéis (1.4.2): só nos primeiros andares e com as dicas ligadas. */
    private boolean hints = true;

    private void drawPotionPanel(Graphics2D g, Player player) {
        int x = MARGIN;
        int y = HudFrame.height() - MARGIN - 26;
        int w = LEFT_PANEL_WIDTH;
        int h = 26;
        drawPanel(g, x, y, w, h);
        int potions = player.getInventory().countPotions();
        g.drawImage(assets.get("potion_small"), x + 4, y - 3, 24, 24, null);
        g.setFont(VisualComfort.font(FONT_SMALL));
        shadowText(g, "x" + potions, x + 30, y + 17, potions > 0 ? Palette.UI_TEXT : Palette.UI_TEXT_MUTED);
        if (hints) {
            PromptText.draw(g, ControlPrompts.tokens("[R] beber", pad), x + 58, y + 17, Palette.UI_TEXT_MUTED);
        }
        String bag = (hints ? ControlPrompts.tokens("[I]", pad) + " " : "") + "itens "
                + player.getInventory().usedSlots() + "/12";
        PromptText.draw(g, bag, x + w - 10 - PromptText.width(g, bag), y + 17,
                player.getInventory().freeSlots() == 0 ? Palette.DAMAGE_TO_PLAYER : Palette.UI_TEXT_MUTED);
    }

    /**
     * Efeitos temporários ativos: ícone, nome, tempo restante e descrição curta. Empilhados de cima para baixo,
     * logo abaixo do painel de vida (canto superior esquerdo, como pede o documento da expansão).
     */
    private void drawBuffs(Graphics2D g, Player player) {
        int x = MARGIN;
        int w = BUFF_PANEL_WIDTH;
        int h = 30;
        int y = MARGIN + PANEL_HEIGHT + 4;
        g.setFont(VisualComfort.font(FONT_SMALL));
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
            y += h + 2;
        }
    }

    private static final int BUFF_PANEL_WIDTH = 196;

    /** Ícone de cada efeito: o frasco da poção correspondente. */
    private static final java.util.Map<dungeonzero.items.BuffType, String> BUFF_ICONS = java.util.Map.ofEntries(
            java.util.Map.entry(dungeonzero.items.BuffType.FURY, dungeonzero.items.ItemCatalog.POTION_FURY),
            java.util.Map.entry(dungeonzero.items.BuffType.FORTITUDE, dungeonzero.items.ItemCatalog.POTION_FORTITUDE),
            java.util.Map.entry(dungeonzero.items.BuffType.AGILITY, dungeonzero.items.ItemCatalog.POTION_AGILITY),
            java.util.Map.entry(dungeonzero.items.BuffType.REFLEX, dungeonzero.items.ItemCatalog.POTION_REFLEX),
            java.util.Map.entry(dungeonzero.items.BuffType.REGENERATION,
                    dungeonzero.items.ItemCatalog.POTION_REGENERATION),
            java.util.Map.entry(dungeonzero.items.BuffType.RESONANCE, dungeonzero.items.ItemCatalog.ELIXIR_RESONANCE),
            java.util.Map.entry(dungeonzero.items.BuffType.ABYSS, dungeonzero.items.ItemCatalog.ELIXIR_ABYSS),
            java.util.Map.entry(dungeonzero.items.BuffType.PURITY, dungeonzero.items.ItemCatalog.POTION_PURITY),
            java.util.Map.entry(dungeonzero.items.BuffType.RESISTANCE, dungeonzero.items.ItemCatalog.POTION_RESISTANCE),
            java.util.Map.entry(dungeonzero.items.BuffType.IMPULSE, dungeonzero.items.ItemCatalog.POTION_IMPULSE),
            java.util.Map.entry(dungeonzero.items.BuffType.STABILITY, dungeonzero.items.ItemCatalog.POTION_STABILITY),
            java.util.Map.entry(dungeonzero.items.BuffType.POSTURE, dungeonzero.items.ItemCatalog.POTION_POSTURE),
            java.util.Map.entry(dungeonzero.items.BuffType.CONDUCTION,
                    dungeonzero.items.ItemCatalog.POTION_CONDUCTION));

    /** "Jogo salvo" discreto acima do painel de poções, sumindo aos poucos depois de cada gravação. */
    /** Prova, risco ou efeito de evento em andamento (Fundição): só aparece quando existe. */
    private void drawEventStatus(Graphics2D g, String status, int fromBottom) {
        if (status == null) {
            return;
        }
        g.setFont(VisualComfort.font(FONT_SMALL));
        int w = g.getFontMetrics().stringWidth(status) + 16;
        int y = HudFrame.height() - MARGIN - fromBottom;
        if (HudFrame.hidesTelegraph(MARGIN, y, w, 20)) {
            return;
        }
        Composite old = HudFrame.fade(g, MARGIN, y, w, 20);
        drawPanel(g, MARGIN, y, w, 20);
        shadowText(g, status, MARGIN + 8, y + 14, Palette.UI_TEXT_GOLD);
        g.setComposite(old);
    }

    private void drawSaveIndicator(Graphics2D g, double seconds) {
        if (seconds <= 0) {
            return;
        }
        float alpha = (float) Math.min(1.0, seconds / 0.6);
        Composite old = g.getComposite();
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, alpha));
        g.setFont(VisualComfort.font(FONT_SMALL));
        shadowText(g, "\u2713 Jogo salvo", MARGIN + 4, HudFrame.height() - MARGIN - 64, Palette.HEAL_TEXT); // acima do painel da habilidade
        g.setComposite(old);
    }

    /** Legendas de sons (1.4): canto inferior esquerdo, acima do painel da habilidade; nunca no centro. */
    private void drawCaptions(Graphics2D g, java.util.List<dungeonzero.systems.SoundCaptions.Caption> list) {
        if (list.isEmpty()) {
            return;
        }
        g.setFont(VisualComfort.font(FONT_SMALL));
        int y = HudFrame.height() - MARGIN - 100;
        for (int i = list.size() - 1; i >= 0; i--) {
            dungeonzero.systems.SoundCaptions.Caption c = list.get(i);
            String text = "\u266A " + c.text();
            int w = g.getFontMetrics().stringWidth(text) + 14;
            if (!HudFrame.hidesTelegraph(MARGIN, y - 15, w, 20)) {
                float a = (float) Math.min(1, c.remaining() / 0.4);
                Composite old = g.getComposite();
                g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, a));
                drawPanel(g, MARGIN, y - 15, w, 20);
                shadowText(g, text, MARGIN + 7, y - 1, Palette.UI_TEXT);
                g.setComposite(old);
            }
            y -= 24;
        }
    }

    /** Dica curta acima do jogador quando há algo para interagir ao alcance. */
    private void drawInteractionHint(Graphics2D g, Player player, String hint) {
        if (hint == null) {
            return;
        }
        g.setFont(VisualComfort.font(FONT_SMALL));
        String text = ControlPrompts.tokens(hint, pad); // 1.4.1: com o controle, ícone do botão
        int w = PromptText.width(g, text) + 14;
        int x = (int) Math.round(HudFrame.toHudX(player.getCenterX()) - w / 2.0);
        x = Math.max(4, Math.min(HudFrame.width() - w - 4, x));
        int y = (int) Math.round(HudFrame.toHudY(player.getY())) - 46;
        g.setColor(new Color(16, 11, 22, 200));
        g.fillRect(x, y, w, 18);
        g.setColor(Palette.UI_BORDER_GOLD);
        g.drawRect(x, y, w - 1, 17);
        PromptText.draw(g, text, x + 7, y + 13, Palette.UI_TEXT_GOLD);
    }

    private void drawFloorPanel(Graphics2D g, Floor floor, double playTimeSeconds, int gold) {
        int x = HudFrame.width() - RIGHT_PANEL_WIDTH - MARGIN;
        int y = MARGIN - 2;
        drawPanel(g, x, y, RIGHT_PANEL_WIDTH, PANEL_HEIGHT);

        g.setFont(VisualComfort.font(FONT));
        String floorLabel = "ANDAR " + floor.getNumber() + "/" + GameConfig.FINAL_FLOOR;
        shadowText(g, floorLabel, x + 12, y + 19, Palette.UI_TEXT_GOLD);
        // Ouro: no painel do andar (canto superior direito), entre o andar e o tempo.
        int gx = x + 22 + g.getFontMetrics(FONT).stringWidth(floorLabel);
        g.drawImage(assets.get("coin_0"), gx, y + 6, 14, 14, null);
        g.setFont(VisualComfort.font(FONT_SMALL));
        shadowText(g, String.valueOf(gold), gx + 17, y + 17, Palette.UI_TEXT_GOLD);
        g.setFont(VisualComfort.font(FONT));
        String time = formatTime(playTimeSeconds);
        FontMetrics fm = g.getFontMetrics(FONT);
        shadowText(g, time, x + RIGHT_PANEL_WIDTH - 12 - fm.stringWidth(time), y + 19, Palette.UI_TEXT);

        g.setFont(VisualComfort.font(FONT_SMALL));
        String rooms = "SALAS " + floor.getClearedCombatRoomCount() + "/" + floor.getCombatRoomCount();
        FontMetrics small = g.getFontMetrics(FONT_SMALL);
        // Nomes longos (ex.: "Galerias de Engrenagens") encolhem para não encostar em "SALAS x/y".
        String name = GameConfig.floorName(floor.getNumber()).toUpperCase();
        int room = RIGHT_PANEL_WIDTH - 24 - small.stringWidth(rooms) - 10;
        Font nameFont = FONT_SMALL;
        while (g.getFontMetrics(nameFont).stringWidth(name) > room && nameFont.getSize2D() > 9f) {
            nameFont = nameFont.deriveFont(nameFont.getSize2D() - 0.5f);
        }
        g.setFont(nameFont);
        shadowText(g, name, x + 12, y + 36, Palette.UI_TEXT_MUTED);
        g.setFont(VisualComfort.font(FONT_SMALL));
        Color roomsColor = floor.isCleared() ? Palette.UI_TEXT_GOLD : Palette.UI_TEXT_MUTED;
        shadowText(g, rooms, x + RIGHT_PANEL_WIDTH - 12 - small.stringWidth(rooms), y + 36, roomsColor);
    }

    /** O cartão do chefe está na tela (o aviso de baixo espera: os dois usariam a mesma faixa). */
    private boolean bossIntroShowing;

    private void drawMessage(Graphics2D g, MessageSystem messages) {
        String text = messages.getText();
        if (text == null || bossIntroShowing) {
            return;
        }
        int alpha = (int) Math.round(255 * messages.getAlpha());
        // 1.4.2: aviso discreto — letra menor, faixa baixa e encostada nos painéis de baixo; fica quase
        // transparente se cobrir o herói, um inimigo, um projétil ou uma área de ataque.
        g.setFont(VisualComfort.font(FONT_SMALL));
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(text) + 24;
        int h = fm.getHeight() + 8;
        int x = (HudFrame.width() - w) / 2;
        int y = HudFrame.height() - MARGIN - h;
        Composite old = HudFrame.fade(g, x, y, w, h);
        g.setColor(new Color(16, 11, 22, Math.min(alpha, 180)));
        g.fillRect(x, y, w, h);
        Color gold = Palette.UI_BORDER_GOLD;
        g.setColor(new Color(gold.getRed(), gold.getGreen(), gold.getBlue(), alpha / 2));
        g.drawLine(x, y, x + w - 1, y);
        int base = y + (h + fm.getAscent() - fm.getDescent()) / 2;
        g.setColor(new Color(0, 0, 0, alpha));
        g.drawString(text, x + 13, base + 1);
        Color textColor = Palette.UI_TEXT;
        g.setColor(new Color(textColor.getRed(), textColor.getGreen(), textColor.getBlue(), alpha));
        g.drawString(text, x + 12, base);
        g.setComposite(old);
    }

    /** Formata segundos como mm:ss. */
    public static String formatTime(double seconds) {
        int total = (int) Math.max(0, Math.floor(seconds));
        return String.format("%02d:%02d", total / 60, total % 60);
    }

    /** Painéis desenhados uma vez por tamanho e reaproveitados (o preenchimento translúcido alocava por quadro). */
    private static final java.util.Map<Long, java.awt.image.BufferedImage> PANELS = new java.util.HashMap<>();

    static void drawPanel(Graphics2D g, int x, int y, int w, int h) {
        if (w <= 0 || h <= 0) {
            return;
        }
        long key = ((long) w << 32) | h;
        java.awt.image.BufferedImage img = PANELS.get(key);
        if (img == null) {
            if (PANELS.size() > 256) {
                PANELS.clear();
            }
            img = new java.awt.image.BufferedImage(w + 2, h + 2, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            Graphics2D pg = img.createGraphics();
            pg.translate(1, 1);
            paintPanel(pg, 0, 0, w, h);
            pg.dispose();
            PANELS.put(key, img);
        }
        g.drawImage(img, x - 1, y - 1, null);
    }

    private static void paintPanel(Graphics2D g, int x, int y, int w, int h) {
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
