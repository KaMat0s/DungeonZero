package dungeonzero.dungeon;

import dungeonzero.dungeon.Decoration.Layer;
import dungeonzero.dungeon.Decoration.Light;
import dungeonzero.entities.npc.Merchant;
import dungeonzero.entities.pets.KomodoDragon;
import dungeonzero.shop.MerchantId;
import dungeonzero.utils.GameConfig;

import java.awt.geom.Rectangle2D;
import java.util.Random;

/**
 * Composição do Santuário do Abismo reproduzindo a imagem oficial: A Forja da Chloe à esquerda, O Caldeirão do
 * Luke no centro e O Ateliê da Chrys à direita; tapete central com símbolo arcano entre dois braseiros; escadaria de
 * entrada embaixo.
 * <p>
 * A arte vem de camadas independentes recortadas da imagem oficial (tools/art/sanctuary_ref.py): piso e paredes,
 * fundo de cada loja, placas, trepadeiras, sobreposições animadas, balcões, tapetes e objetos, cada uma um PNG
 * próprio na mesma posição da imagem. As posições abaixo são as do gerador multiplicadas por 2 (1 pixel de arte =
 * 2 pixels de tela). A colisão vem só do layout ('b' = mobília sólida), então os PNGs podem ser trocados sem mudar
 * a jogabilidade.
 */
public final class SanctuaryLayout {

    private static final int T = GameConfig.TILE_SIZE;

    /**
     * Linhas 0–13: parede do fundo, lojas e balcões (inacessíveis). Linhas 14–17: salão, com barris, plantas,
     * braseiros e estandartes sólidos. Linha 18: patamar da escadaria. Linha 19: parede com a única porta (embaixo).
     */
    public static final String[] LAYOUT = {
            "##############################",
            "##############################",
            "##############################",
            "#bbbbbbbbbbbbbbbbbbbbbbbbbbbb#",
            "#bbbbbbbbbbbbbbbbbbbbbbbbbbbb#",
            "#bbbbbbbbbbbbbbbbbbbbbbbbbbbb#",
            "#bbbbbbbbbbbbbbbbbbbbbbbbbbbb#",
            "#bbbbbbbbbbbbbbbbbbbbbbbbbbbb#",
            "#bbbbbbbbbbbbbbbbbbbbbbbbbbbb#",
            "#bbbbbbbbbbbbbbbbbbbbbbbbbbbb#",
            "#bbbbbbbbbbbbbbbbbbbbbbbbbbbb#",
            "#bbbbbbbbbbbbbbbbbbbbbbbbbbbb#",
            "#bbbbbbbbbbbbbbbbbbbbbbbbbbbb#",
            "#bbbbbbbbbbbbbbbbbbbbbbbbbbbb#",
            "#bb.........................b#",
            "#bbb.......................bb#",
            "#bbb......bb......bb.......bb#",
            "#bbbbbbb..bb......bb..bbbb.bb#",
            "#############..P.#############",
            "##############################"
    };

    /** Texto exato das placas (reescrito no PNG pelo gerador; a imagem original dizia "de"). */
    public static final String SIGN_CHLOE = "A Forja da Chloe";
    public static final String SIGN_LUKE = "O Caldeirão do Luke";
    public static final String SIGN_CHRYS = "O Ateliê da Chrys";

    /** Centro horizontal de cada mercador (px), igual ao da imagem oficial. */
    public static final double CHLOE_X = 215;
    public static final double LUKE_X = 469;
    public static final double CHRYS_X = 761;
    /** Base dos sprites dos mercadores (atrás dos balcões). */
    public static final double CHLOE_BASE = 366;
    public static final double LUKE_BASE = 366;
    public static final double CHRYS_BASE = 372;
    /** Linha de atendimento: centro da linha 14, logo à frente dos balcões. */
    public static final double SERVICE_Y = 14 * T + T / 2.0;
    /** Mercadores são desenhados antes dos balcões (as mãos que ficam sobre o balcão são recortadas no balcão). */
    public static final double MERCHANT_SORT = 420;
    /** Área do dragão-de-komodo: o tapete do Ateliê e o piso logo abaixo (linha 14). */
    public static final Rectangle2D.Double KOMODO_AREA = new Rectangle2D.Double(700, 448, 204, 32);
    /** Posição de descanso: a mesma da imagem oficial (canto da caixa de colisão). */
    public static final double KOMODO_HOME_X = 818;
    public static final double KOMODO_HOME_Y = 460;

    private static final int WARM = 0xFFB060;
    private static final int FORGE = 0xFF7A30;
    private static final int ARCANE = 0xB070FF;

    private SanctuaryLayout() {
    }

    /** Cria a sala com cenário, mercadores e o dragão-de-komodo. */
    public static Room create(Random random) {
        Room room = Room.fromLayout(RoomType.SAFE_ZONE, LAYOUT);
        addFloorLayer(room);
        addWallLayer(room);
        addObjects(room);
        room.addMerchant(new Merchant(MerchantId.CHLOE, CHLOE_X, CHLOE_BASE, CHLOE_X, SERVICE_Y, MERCHANT_SORT,
                random.nextLong()));
        room.addMerchant(new Merchant(MerchantId.LUKE, LUKE_X, LUKE_BASE, LUKE_X, SERVICE_Y, MERCHANT_SORT,
                random.nextLong()));
        room.addMerchant(new Merchant(MerchantId.CHRYS, CHRYS_X, CHRYS_BASE, CHRYS_X, SERVICE_Y, MERCHANT_SORT,
                random.nextLong()));
        room.setPet(new KomodoDragon(KOMODO_AREA, KOMODO_HOME_X, KOMODO_HOME_Y, random.nextLong()));
        return room;
    }

    /** Piso e paredes (com o vazio acima da parede do fundo) e os três tapetes. */
    private static void addFloorLayer(Room room) {
        room.addDecoration(Decoration.still("sanctuary_floor", 0, 0, Layer.FLOOR, 0));
        room.addDecoration(Decoration.still("rug_chloe", 144, 424, Layer.FLOOR, 0));
        room.addDecoration(Decoration.still("rug_chrys", 640, 420, Layer.FLOOR, 0));
        room.addDecoration(Decoration.still("rug_central", 360, 448, Layer.FLOOR, 0));
    }

    /**
     * Fundo de cada loja, trepadeiras, placas e as partes animadas presas ao fundo: fornalha, lanternas, velas,
     * caldeirão com fumaça, fios de Ressonância, cristais e astrolábio.
     */
    private static void addWallLayer(Room room) {
        room.addDecoration(Decoration.still("booth_chloe", 28, 132, Layer.WALL, 0));
        room.addDecoration(Decoration.still("booth_luke", 332, 132, Layer.WALL, 0));
        room.addDecoration(Decoration.still("booth_chrys", 624, 132, Layer.WALL, 0));
        room.addDecoration(Decoration.still("vine_left", 256, 100, Layer.WALL, 0));
        room.addDecoration(Decoration.still("vine_right", 608, 100, Layer.WALL, 0));
        room.addDecoration(Decoration.still("sign_chloe", 124, 136, Layer.WALL, 0));
        room.addDecoration(Decoration.still("sign_luke", 388, 136, Layer.WALL, 0));
        room.addDecoration(Decoration.still("sign_chrys", 688, 136, Layer.WALL, 0));
        room.addDecoration(new Decoration("forge", 4, 8, 36, 276, Layer.WALL, 0,
                new Light(38, 40, 150, 0.85, FORGE)));
        room.addDecoration(new Decoration("lantern_left", 3, 5, 340, 208, Layer.WALL, 0,
                new Light(18, 28, 140, 0.8, WARM)));
        room.addDecoration(new Decoration("lantern_right", 3, 5, 588, 208, Layer.WALL, 0,
                new Light(18, 28, 140, 0.8, WARM)));
        room.addDecoration(new Decoration("candles_luke", 3, 6, 376, 312, Layer.WALL, 0,
                new Light(20, 12, 70, 0.6, WARM)));
        room.addDecoration(new Decoration("cauldron", 4, 6, 520, 264, Layer.WALL, 0,
                new Light(32, 56, 110, 0.6, ARCANE)));
        room.addDecoration(new Decoration("threads", 4, 5, 700, 232, Layer.WALL, 0,
                new Light(74, 24, 100, 0.5, ARCANE)));
        room.addDecoration(new Decoration("crystals", 3, 4, 800, 292, Layer.WALL, 0,
                new Light(26, 28, 80, 0.55, ARCANE)));
        room.addDecoration(new Decoration("astrolabe", 4, 3, 828, 236, Layer.WALL, 0, null));
        room.addDecoration(new Decoration("candle_chrys", 3, 6, 648, 320, Layer.WALL, 0,
                new Light(12, 16, 60, 0.55, WARM)));
        room.addDecoration(new Decoration("candle_chrys_right", 3, 6, 896, 248, Layer.WALL, 0,
                new Light(14, 20, 60, 0.55, WARM)));
    }

    /** Balcões e objetos do salão, ordenados pela base junto com as entidades. */
    private static void addObjects(Room room) {
        room.addDecoration(Decoration.still("counter_chloe", 28, 352, Layer.OBJECT, 436));
        room.addDecoration(Decoration.still("counter_luke", 332, 352, Layer.OBJECT, 444));
        room.addDecoration(Decoration.still("counter_chrys", 624, 352, Layer.OBJECT, 436));
        room.addDecoration(Decoration.still("plant_side_left", 4, 420, Layer.OBJECT, 488));
        room.addDecoration(Decoration.still("plant_side_right", 892, 424, Layer.OBJECT, 496));
        room.addDecoration(Decoration.still("barrels_left", 24, 476, Layer.OBJECT, 564));
        room.addDecoration(Decoration.still("barrels_right", 836, 476, Layer.OBJECT, 564));
        room.addDecoration(new Decoration("brazier_left", 3, 8, 308, 476, Layer.OBJECT, 616,
                new Light(32, 24, 180, 0.9, WARM)));
        room.addDecoration(new Decoration("brazier_right", 3, 8, 588, 476, Layer.OBJECT, 616,
                new Light(32, 24, 180, 0.9, WARM)));
        room.addDecoration(Decoration.still("banner_left", 112, 512, Layer.OBJECT, 620));
        room.addDecoration(Decoration.still("banner_right", 776, 512, Layer.OBJECT, 620));
        room.addDecoration(Decoration.still("plant_left", 180, 516, Layer.OBJECT, 600));
        room.addDecoration(Decoration.still("plant_right", 712, 516, Layer.OBJECT, 600));
    }
}
