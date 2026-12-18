package dungeonzero.ui;

import dungeonzero.utils.GameConfig;

import java.awt.Rectangle;

/**
 * Geometria do menu inicial, a mesma de tools/art/title_ref.py: retângulos em pixels da imagem oficial
 * (1672x941), convertidos para a tela com escala 960/1672 e 50 px de faixa no alto. Usada pelo desenho e pelo
 * mouse.
 */
public final class TitleLayout {

    public static final double SCALE = GameConfig.SCREEN_WIDTH / 1672.0;
    public static final int OFFSET_Y = 50;

    /** Itens na ordem do menu: chave do PNG, ícone (null = usa a seta) e rótulo. */
    public static final String[] KEYS = {"new_game", "continue", "options", "statistics", "credits", "quit"};
    private static final int[][] ICONS = {
            null,
            {130, 481, 184, 527},
            {130, 543, 184, 593},
            {132, 606, 180, 654},
            {130, 668, 184, 716},
            {132, 732, 184, 782},
    };
    private static final int[][] LABELS = {
            {198, 408, 390, 462},
            {198, 481, 376, 527},
            {198, 543, 334, 595},
            {198, 602, 400, 652},
            {198, 664, 350, 714},
            {198, 733, 278, 779},
    };
    private static final int[] FRAME = {62, 390, 530, 476};
    private static final int[] ARROW = {140, 414, 176, 451};
    private static final int[] RUNES = {1410, 685, 1550, 895};

    private TitleLayout() {
    }

    public static int count() {
        return KEYS.length;
    }

    public static Rectangle label(int item) {
        return toScreen(LABELS[item]);
    }

    /** Ícone do item, ou null para "Novo Jogo" (que mostra a seta). */
    public static Rectangle icon(int item) {
        return ICONS[item] == null ? null : toScreen(ICONS[item]);
    }

    /** Seta ▶ na posição do item (na imagem, ao lado de "Novo Jogo"). */
    public static Rectangle arrow(int item) {
        Rectangle r = toScreen(ARROW);
        r.translate(0, rowOffset(item));
        return r;
    }

    /** Moldura de seleção centralizada na linha do item. */
    public static Rectangle frame(int item) {
        Rectangle r = toScreen(FRAME);
        r.translate(0, rowOffset(item));
        return r;
    }

    public static Rectangle runes() {
        return toScreen(RUNES);
    }

    /** Área clicável da linha (a largura da moldura, a altura de uma linha). */
    public static Rectangle row(int item) {
        Rectangle f = toScreen(FRAME);
        int center = rowCenter(item);
        return new Rectangle(f.x, center - 18, f.width, 36);
    }

    private static int rowCenter(int item) {
        int[] l = LABELS[item];
        return (int) Math.round((l[1] + l[3]) / 2.0 * SCALE) + OFFSET_Y;
    }

    private static int rowOffset(int item) {
        return rowCenter(item) - rowCenter(0);
    }

    /** Mesma conversão do gerador: floor no início, ceil no fim. */
    static Rectangle toScreen(int[] r) {
        int x0 = (int) Math.floor(r[0] * SCALE);
        int y0 = (int) Math.floor(r[1] * SCALE) + OFFSET_Y;
        int x1 = (int) Math.ceil(r[2] * SCALE);
        int y1 = (int) Math.ceil(r[3] * SCALE) + OFFSET_Y;
        return new Rectangle(x0, y0, x1 - x0, y1 - y0);
    }
}
