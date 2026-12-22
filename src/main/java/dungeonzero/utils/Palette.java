package dungeonzero.utils;

import java.awt.Color;
import java.util.Map;

/**
 * Paleta de fantasia sombria: roxo profundo, preto, cinza de pedra, vermelho escuro e dourado.
 */
public final class Palette {

    // Interface
    public static final Color UI_PANEL = new Color(16, 11, 22, 235);
    public static final Color UI_BORDER_GOLD = new Color(168, 124, 52);
    public static final Color UI_BORDER_DARK = new Color(40, 28, 50);
    public static final Color UI_TEXT = new Color(232, 224, 240);
    public static final Color UI_TEXT_MUTED = new Color(170, 156, 186);
    public static final Color UI_TEXT_GOLD = new Color(236, 190, 92);
    public static final Color UI_TEXT_DANGER = new Color(240, 96, 96);
    /** Texto de cura e cores de raridade dos itens. */
    public static final Color HEAL_TEXT = new Color(110, 220, 120);
    public static final Color RARITY_COMMON = new Color(196, 192, 206);
    public static final Color RARITY_UNCOMMON = new Color(104, 200, 110);
    public static final Color RARITY_RARE = new Color(92, 160, 255);
    public static final Color RARITY_EPIC = new Color(190, 100, 255);
    public static final Color RARITY_LEGENDARY = new Color(255, 170, 60);
    public static final Color UI_SHADOW = new Color(0, 0, 0, 180);
    public static final Color HP_BACKGROUND = new Color(40, 12, 18);
    public static final Color HP_FILL_TOP = new Color(196, 44, 62);
    public static final Color HP_FILL_BOTTOM = new Color(120, 18, 32);

    // Mundo
    public static final Color VOID = new Color(10, 7, 14);
    public static final Color WALL_RIM = new Color(78, 66, 96);
    /** Barra de vida dos chefes. */
    public static final Color BOSS_HP = new Color(196, 48, 72);
    /** Corrupção cristalina (HUD). */
    public static final Color CORRUPTION_FILL = new Color(170, 90, 240);
    public static final Color CORRUPTION_TEXT = new Color(220, 150, 255);
    public static final Color PURITY_TEXT = new Color(190, 244, 255);
    /** Barra de postura dos inimigos. */
    public static final Color POSTURE_FILL = new Color(240, 196, 80);
    /** Texto de golpe crítico. */
    public static final Color CRITICAL_TEXT = new Color(255, 214, 72);
    /** Experiência (textos e barra). */
    public static final Color XP_TEXT = new Color(150, 196, 255);
    public static final Color XP_FILL = new Color(96, 150, 240);
    public static final Color XP_BACK = new Color(28, 34, 60);
    public static final Color AMBIENT_DARKNESS = new Color(8, 5, 14, 185);
    /** Escuridão ambiente do Santuário (a arte derivada da imagem oficial já tem a luz pintada). */
    public static final Color SANCTUARY_DARKNESS = new Color(8, 5, 14, 60);
    /** Cavernas: escuridão violeta um pouco mais aberta (o cristal ilumina). */
    public static final Color CAVERN_DARKNESS = new Color(14, 6, 22, 158);
    /** Fundição: escuro quente (basalto e ferro), as fornalhas e o metal fundido iluminam. */
    public static final Color FOUNDRY_DARKNESS = new Color(16, 9, 6, 150);
    public static final Color FOUNDRY_GOLD = new Color(255, 176, 70);
    public static final Color FOUNDRY_TEAL = new Color(90, 220, 205);
    public static final Color TORCH_GLOW = new Color(255, 140, 50, 40);
    public static final Color ENTITY_SHADOW = new Color(0, 0, 0, 90);
    public static final Color ENEMY_HP_FILL = new Color(200, 48, 60);
    public static final Color ENEMY_HP_BACK = new Color(30, 10, 16, 220);
    public static final Color DAMAGE_TO_ENEMY = new Color(255, 244, 220);
    public static final Color DAMAGE_TO_PLAYER = new Color(255, 80, 80);
    public static final Color GOLD_TEXT = new Color(255, 214, 92);
    public static final Color SEAL_GLOW = new Color(150, 90, 230, 60);
    public static final Color EXIT_GLOW = new Color(255, 214, 120, 70);

    // Ressonância (cores sempre acompanhadas de símbolos próprios no HUD)
    public static final Color RES_RED = new Color(226, 52, 52);
    public static final Color RES_BLUE = new Color(84, 170, 255);
    public static final Color RES_GRAY = new Color(196, 202, 214);
    public static final Color RES_COMBO = new Color(236, 190, 92);
    /** Retorno visual da IA adaptativa (mensagens, indicadores e ataques do Guardião). */
    public static final Color AI_VIOLET = new Color(170, 110, 236);
    public static final Color AI_EYE = new Color(214, 186, 255);
    public static final Color VEIL_FILL = new Color(90, 160, 255, 46);
    public static final Color VEIL_RING = new Color(196, 220, 255, 170);

    // Partículas (ARGB)
    public static final int FX_RED = 0xFFE23434;
    public static final int FX_EMBER = 0xFFFF8A3C;
    public static final int FX_BLUE = 0xFF6CC0FF;
    public static final int FX_SILVER = 0xFFD8DCE6;
    public static final int FX_IMPACT = 0xFFFFF0C8;
    public static final int FX_BLOOD = 0xFFB0202E;
    public static final int FX_SMOKE = 0xFF5A4E6A;
    public static final int FX_MIST = 0xB0B8D8FF;
    public static final int FX_DUST = 0xFF6E6280;
    public static final int FX_ARCANE = 0xFFAA6EEC;
    public static final int FX_GOLD = 0xFFFFD25C;
    public static final int FX_HEAL = 0xFF78E080;

    /** Cores indexadas por caractere, usadas pelas grades de {@link SpriteData}. */
    public static final Map<Character, Color> SPRITE_COLORS = Map.ofEntries(
            Map.entry('K', new Color(18, 13, 22)),     // contorno
            Map.entry('H', new Color(59, 42, 38)),     // cabelo
            Map.entry('h', new Color(96, 66, 54)),     // cabelo, brilho
            Map.entry('S', new Color(224, 169, 138)),  // pele
            Map.entry('s', new Color(185, 122, 98)),   // pele, sombra
            Map.entry('E', new Color(26, 20, 32)),     // olhos
            Map.entry('A', new Color(138, 143, 163)),  // armadura
            Map.entry('a', new Color(86, 90, 110)),    // armadura, sombra
            Map.entry('L', new Color(196, 200, 214)),  // armadura, brilho
            Map.entry('R', new Color(142, 27, 42)),    // capa vermelha
            Map.entry('r', new Color(92, 15, 28)),     // capa, sombra
            Map.entry('B', new Color(58, 38, 32)),     // botas / madeira
            Map.entry('G', new Color(214, 162, 58)),   // dourado
            Map.entry('W', new Color(216, 220, 230)),  // aço
            Map.entry('Y', new Color(255, 214, 92)),   // chama amarela
            Map.entry('O', new Color(240, 128, 40)),   // chama laranja
            Map.entry('o', new Color(176, 60, 24)),    // chama, base
            Map.entry('F', new Color(255, 246, 196)),  // núcleo / brilho branco
            Map.entry('M', new Color(70, 62, 82)),     // pedra
            Map.entry('m', new Color(44, 38, 54)),     // pedra, sombra
            Map.entry('n', new Color(100, 90, 116)),   // pedra, brilho
            Map.entry('d', new Color(30, 25, 38)),     // sombra projetada
            Map.entry('g', new Color(88, 168, 92)),    // slime
            Map.entry('v', new Color(44, 104, 60)),    // slime, sombra
            Map.entry('l', new Color(170, 230, 150)),  // slime, brilho
            Map.entry('b', new Color(220, 212, 190)),  // osso
            Map.entry('c', new Color(150, 140, 124)),  // osso, sombra
            Map.entry('e', new Color(255, 60, 60)),    // olho brilhante
            Map.entry('q', new Color(110, 150, 64)),   // pele de goblin
            Map.entry('Q', new Color(66, 96, 40)),     // pele de goblin, sombra
            Map.entry('t', new Color(120, 78, 44)),    // madeira
            Map.entry('T', new Color(78, 48, 28)),     // couro / madeira escura
            Map.entry('i', new Color(120, 124, 140)),  // ferro
            Map.entry('u', new Color(58, 60, 72)),     // ferro escuro
            Map.entry('p', new Color(150, 90, 230)),   // runa roxa
            Map.entry('P', new Color(210, 170, 255)),  // runa roxa, brilho
            Map.entry('x', new Color(12, 8, 16)),      // vazio
            Map.entry('y', new Color(190, 120, 30)),   // ouro escuro
            Map.entry('z', new Color(84, 170, 255)),   // energia azul
            Map.entry('Z', new Color(196, 228, 255)),  // energia azul, brilho
            Map.entry('w', new Color(30, 64, 128)),    // azul profundo
            Map.entry('j', new Color(255, 120, 40))    // brasa
    );

    private Palette() {
    }
}
