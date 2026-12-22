package dungeonzero.utils;

/**
 * Constantes globais de configuração do jogo.
 */
public final class GameConfig {

    public static final String TITLE = "Dungeon Zero";
    /** Versão do JAR (manifesto); "dev" ao rodar pela IDE. */
    public static final String VERSION = resolveVersion();

    /** Tamanho de um tile na tela, em pixels. */
    public static final int TILE_SIZE = 32;
    /** Sprites são desenhados em 16x16 e ampliados por este fator (pixel art nítida). */
    public static final int PIXEL_SCALE = 2;

    public static final int ROOM_COLS = 30;
    public static final int ROOM_ROWS = 20;
    public static final int SCREEN_WIDTH = TILE_SIZE * ROOM_COLS;   // 960
    public static final int SCREEN_HEIGHT = TILE_SIZE * ROOM_ROWS;  // 640

    public static final int TARGET_FPS = 60;
    /** Limite do delta time para evitar saltos após travamentos ou arrasto da janela. */
    public static final double MAX_DELTA_SECONDS = 0.05;

    /** 3 px por quadro a 60 FPS, convertido para pixels por segundo. */
    public static final double PLAYER_SPEED = Balance.get().attribute("moveSpeed").base();
    public static final int PLAYER_MAX_HP = (int) Balance.get().attribute("maxHp").base();
    public static final int PLAYER_BASE_ATTACK = (int) Balance.get().attribute("attack").base();
    public static final int PLAYER_BASE_DEFENSE = (int) Balance.get().attribute("defense").base();
    /** Intervalo mínimo entre ataques do jogador. */
    public static final double PLAYER_ATTACK_COOLDOWN = 0.40;
    /** Janela em que o golpe pode acertar. */
    public static final double PLAYER_ATTACK_DURATION = 0.15;
    /** Alcance do golpe à frente do corpo e largura da área atingida. */
    public static final int PLAYER_ATTACK_RANGE = 30;
    public static final int PLAYER_ATTACK_WIDTH = 40;
    /** Invulnerabilidade após sofrer dano (evita dano múltiplo no mesmo instante). */
    public static final double PLAYER_INVULNERABILITY = 0.6;
    /** Empurrão aplicado ao inimigo atingido. */
    public static final double ENEMY_KNOCKBACK = 12;

    // ---------- Esquiva ----------
    /** Duração total da esquiva. */
    public static final double DODGE_DURATION = 0.22;
    /** Invulnerabilidade no início da esquiva. */
    public static final double DODGE_INVULNERABILITY = 0.15;
    public static final double DODGE_COOLDOWN = Balance.get().attribute("dodgeRecovery").base();
    /** Multiplicador da velocidade normal durante a esquiva. */
    public static final double DODGE_SPEED_MULTIPLIER = 2.5;

    // ---------- Bloqueio ----------
    /** Fração do dano removida por um bloqueio bem-sucedido. */
    public static final double BLOCK_DAMAGE_REDUCTION = Balance.get().attribute("blockEfficiency").base();
    /** Fração da velocidade perdida enquanto bloqueia. */
    public static final double BLOCK_SPEED_PENALTY = 0.40;
    /** Abertura total do arco frontal protegido, em graus. */
    public static final double BLOCK_ARC_DEGREES = 120;
    /** Recuo do jogador ao bloquear um golpe. */
    public static final double BLOCK_PUSHBACK = 6;

    public static final int MIN_ROOMS_PER_FLOOR = 5;
    public static final int MAX_ROOMS_PER_FLOOR = 7;
    /** Último andar jogável desta versão (balance.properties, campaign.floors). */
    public static final int FINAL_FLOOR = Balance.get().getCampaignFloors();
    public static final double ROOM_TRANSITION_SECONDS = 0.25;

    /** Nomes dos andares: 1–5 Criptas do Esquecimento; 6–20 Cavernas da Corrupção. */
    public static final String[] FLOOR_NAMES = {
            "Catacumbas",
            "Prisão Abandonada",
            "Cavernas Profundas",
            "Templo Corrompido",
            "Santuário do Abismo",
            "Minas Esquecidas",
            "Galerias de Cristal",
            "Bosque de Esporos",
            "Pontes Suspensas",
            "Fortaleza Profanada",
            "Cachoeiras do Vazio",
            "Veios Violeta",
            "Trilhos Abandonados",
            "Ninhos Cristalinos",
            "Jardim Fúngico",
            "Fendas Sussurrantes",
            "Ruínas Submersas",
            "Catedral de Cristal",
            "Limiar do Núcleo",
            "Coração Corrompido",
            "Portões de Bronze",
            "Salão das Fornalhas",
            "Galerias de Engrenagens",
            "Câmara dos Relés",
            "Pátio das Prensas",
            "Dutos de Escória",
            "Forja Silenciosa",
            "Corredores de Correntes",
            "Antecâmara dos Ecos",
            "Motor de Mil Ecos"
    };

    private GameConfig() {
    }

    /** Nome temático do andar (1 a 30). */
    public static String floorName(int floorNumber) {
        if (floorNumber < 1 || floorNumber > FLOOR_NAMES.length) {
            throw new IllegalArgumentException("Andar inválido: " + floorNumber);
        }
        return FLOOR_NAMES[floorNumber - 1];
    }

    private static String resolveVersion() {
        Package pkg = GameConfig.class.getPackage();
        String version = pkg == null ? null : pkg.getImplementationVersion();
        return version == null || version.isBlank() ? "dev" : version;
    }
}
