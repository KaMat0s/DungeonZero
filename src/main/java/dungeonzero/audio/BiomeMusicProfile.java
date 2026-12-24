package dungeonzero.audio;

import java.util.List;

/**
 * Identidade musical de uma região ou chefe: andamento, tonalidade, timbres, percussão e o plano de seções da
 * composição. Tudo é original e sintetizado na hora a partir destes parâmetros (sem amostras externas).
 *
 * @param name        nome da trilha
 * @param bpm         andamento
 * @param rootMidi    nota fundamental (MIDI)
 * @param scale       intervalos da escala (semitons a partir da fundamental)
 * @param progressions progressões de acordes (graus da escala, um por compasso) que as seções usam
 * @param sections    plano da composição
 * @param percussion  estilo de percussão
 * @param texture     textura de fundo
 * @param padBright   brilho das cordas (0–1)
 * @param leadRatio   razão do FM do tema (timbre de sino/arcano)
 * @param leadIndex   índice do FM do tema
 * @param seed        semente da composição (motivo e variações)
 * @param loops       repete ao terminar (falso nas vinhetas de vitória e derrota)
 */
public record BiomeMusicProfile(String name, double bpm, int rootMidi, int[] scale, List<int[]> progressions,
                                List<Section> sections, Percussion percussion, Texture texture, double padBright,
                                double leadRatio, double leadIndex, long seed, boolean loops) {

    public enum Percussion { NONE, CRYPT, CAVERN, FOUNDRY, WAR, DUEL, SPORE }

    public enum Texture { NONE, DRONE, CRYSTAL, STEAM }

    /**
     * Seção: compassos, progressão, densidade de cada camada (base, pulso, percussão, tema) e variação do tema
     * (0 original, 1 invertido, 2 aumentado, 3 sem tema, 4 fragmentado).
     */
    public record Section(String name, int bars, int progression, double pulse, double perc, double lead,
                          int variation) {
    }

    private static final int[] MINOR = {0, 2, 3, 5, 7, 8, 10};
    private static final int[] DORIAN = {0, 2, 3, 5, 7, 9, 10};
    private static final int[] PHRYGIAN = {0, 1, 3, 5, 7, 8, 10};
    private static final int[] HARMONIC = {0, 2, 3, 5, 7, 8, 11};
    private static final int[] MAJOR = {0, 2, 4, 5, 7, 9, 11};

    /** Duração da composição sem repetir (segundos). */
    public double lengthSeconds() {
        int bars = 0;
        for (Section s : sections) {
            bars += s.bars();
        }
        return bars * 4 * 60.0 / bpm;
    }

    /** Plano longo comum às trilhas de região: intro, A, B, ponte, A', C, respiro, A'', clímax, final. */
    private static List<Section> longForm(double energy) {
        return List.of(
                new Section("Introdução", 8, 0, 0.0, 0.0, 0.0, 3),
                new Section("A", 16, 0, 0.4, 0.35 * energy, 0.7, 0),
                new Section("B", 16, 1, 0.6, 0.5 * energy, 0.6, 2),
                new Section("Ponte", 8, 2, 0.25, 0.15, 0.0, 3),
                new Section("A'", 16, 0, 0.55, 0.55 * energy, 0.8, 1),
                new Section("C", 16, 3, 0.75, 0.7 * energy, 0.6, 4),
                new Section("Respiro", 8, 2, 0.1, 0.0, 0.4, 2),
                new Section("A''", 12, 1, 0.7, 0.65 * energy, 0.9, 0),
                new Section("Clímax", 8, 3, 0.9, 0.9 * energy, 1.0, 1),
                new Section("Final", 4, 0, 0.2, 0.1, 0.3, 3));
    }

    /** Plano de chefe: mais curto por ciclo, mais denso. */
    private static List<Section> bossForm() {
        return List.of(
                new Section("Ameaça", 4, 0, 0.3, 0.5, 0.0, 3),
                new Section("Ataque", 16, 0, 0.9, 0.9, 0.8, 0),
                new Section("Pressão", 16, 1, 1.0, 1.0, 0.7, 4),
                new Section("Respiro", 8, 2, 0.4, 0.4, 0.9, 2),
                new Section("Ataque'", 16, 0, 0.9, 1.0, 1.0, 1),
                new Section("Martelos", 12, 3, 1.0, 1.0, 0.6, 4),
                new Section("Retorno", 8, 1, 0.8, 0.8, 1.0, 0));
    }

    /** Duelo (Cavaleiro, 1.4.1): troca de guarda — densidade sobe e cai de seção em seção (mudanças de ritmo). */
    private static List<Section> duelForm() {
        return List.of(
                new Section("Saudação", 4, 0, 0.2, 0.3, 0.6, 2),
                new Section("Guarda", 8, 0, 0.5, 0.6, 0.8, 0),
                new Section("Estocada", 8, 1, 1.0, 1.0, 0.5, 4),
                new Section("Guarda'", 8, 2, 0.4, 0.5, 0.9, 1),
                new Section("Duelo", 16, 0, 0.9, 0.9, 1.0, 0),
                new Section("Fúria", 8, 3, 1.0, 1.0, 0.7, 4),
                new Section("Retorno", 8, 1, 0.7, 0.7, 1.0, 1));
    }

    /** Infestação (Mantenedor, 1.4.1): crescimento lento, pulsos que se espalham e poucos golpes de percussão. */
    private static List<Section> sporeForm() {
        return List.of(
                new Section("Esporos", 8, 0, 0.3, 0.2, 0.0, 3),
                new Section("Crescimento", 16, 0, 0.6, 0.5, 0.7, 2),
                new Section("Infestação", 16, 1, 0.9, 0.8, 0.6, 4),
                new Section("Respiro", 8, 2, 0.3, 0.2, 0.8, 1),
                new Section("Ataque'", 16, 3, 0.9, 0.9, 1.0, 0),
                new Section("Retorno", 8, 1, 0.6, 0.5, 0.9, 2));
    }

    private static List<int[]> progressions(int[]... p) {
        return List.of(p);
    }

    public static final BiomeMusicProfile CRYPTS = new BiomeMusicProfile("Criptas do Esquecimento", 72, 45, MINOR,
            progressions(new int[]{0, 5, 3, 4}, new int[]{0, 3, 6, 4}, new int[]{5, 6, 0, 0}, new int[]{0, 6, 5, 4}),
            longForm(0.7), Percussion.CRYPT, Texture.DRONE, 0.35, 2.0, 1.2, 0xC2_1A7L, true);

    public static final BiomeMusicProfile CAVERNS = new BiomeMusicProfile("Cavernas da Corrupção", 78, 50, DORIAN,
            progressions(new int[]{0, 2, 3, 0}, new int[]{3, 4, 0, 6}, new int[]{5, 3, 1, 4}, new int[]{0, 4, 5, 6}),
            longForm(0.85), Percussion.CAVERN, Texture.CRYSTAL, 0.55, 3.5, 2.2, 0xCA_7E5L, true);

    public static final BiomeMusicProfile FOUNDRY = new BiomeMusicProfile("Fundição das Frequências", 92, 43,
            PHRYGIAN,
            progressions(new int[]{0, 1, 0, 6}, new int[]{0, 5, 1, 4}, new int[]{3, 1, 6, 0}, new int[]{0, 6, 5, 1}),
            longForm(1.0), Percussion.FOUNDRY, Texture.STEAM, 0.45, 3.5, 3.0, 0xF0_0D1L, true);

    public static final BiomeMusicProfile SANCTUARY = new BiomeMusicProfile("Santuário do Abismo", 66, 52, MAJOR,
            progressions(new int[]{0, 5, 3, 4}, new int[]{0, 3, 5, 4}, new int[]{3, 4, 0, 0}, new int[]{5, 3, 4, 0}),
            List.of(new Section("Calma", 16, 0, 0.15, 0, 0.5, 0), new Section("Lembrança", 16, 1, 0.2, 0, 0.6, 2),
                    new Section("Silêncio", 8, 2, 0.0, 0, 0.0, 3), new Section("Calma'", 16, 3, 0.2, 0, 0.6, 1),
                    new Section("Despedida", 8, 0, 0.1, 0, 0.4, 2)),
            Percussion.NONE, Texture.NONE, 0.5, 2.0, 1.0, 0x5A_FEL, true);

    public static final BiomeMusicProfile MENU = new BiomeMusicProfile("Tema de Dungeon Zero", 70, 45, MINOR,
            progressions(new int[]{0, 6, 5, 4}, new int[]{0, 3, 4, 0}, new int[]{5, 6, 4, 4}, new int[]{0, 5, 6, 4}),
            List.of(new Section("Abertura", 8, 0, 0.0, 0.0, 0.6, 0), new Section("Tema", 16, 1, 0.3, 0.2, 0.9, 0),
                    new Section("Eco", 16, 2, 0.4, 0.3, 0.7, 1), new Section("Fecho", 8, 3, 0.1, 0.0, 0.5, 2)),
            Percussion.CRYPT, Texture.DRONE, 0.4, 2.0, 1.4, 0xE7_00L, true);

    public static final BiomeMusicProfile CRYPT_BOSS = new BiomeMusicProfile("Guardião das Criptas", 112, 45,
            HARMONIC,
            progressions(new int[]{0, 5, 4, 4}, new int[]{0, 1, 4, 0}, new int[]{3, 4, 5, 4}, new int[]{0, 6, 5, 4}),
            bossForm(), Percussion.WAR, Texture.DRONE, 0.5, 2.0, 2.0, 0xB0_55L, true);

    public static final BiomeMusicProfile CAVERN_BOSS = new BiomeMusicProfile("Coração das Cavernas", 116, 50,
            HARMONIC,
            progressions(new int[]{0, 5, 6, 4}, new int[]{0, 2, 4, 0}, new int[]{5, 3, 4, 4}, new int[]{0, 1, 5, 4}),
            bossForm(), Percussion.WAR, Texture.CRYSTAL, 0.6, 3.5, 2.6, 0xB0_56L, true);

    /** Cavaleiro Profanado (1.4.1): duelo — caixa marcial, harmonia menor harmônica, tema de metais (FM grave). */
    public static final BiomeMusicProfile KNIGHT = new BiomeMusicProfile("Cavaleiro Profanado — o Duelo", 120, 48,
            HARMONIC,
            progressions(new int[]{0, 4, 5, 4}, new int[]{0, 6, 4, 0}, new int[]{3, 1, 4, 4}, new int[]{0, 5, 1, 4}),
            duelForm(), Percussion.DUEL, Texture.DRONE, 0.45, 1.0, 2.6, 0xD0E1L, true);

    /** Mantenedor Fúngico (1.4.1): infestação — dórico, tambores abafados e gotas, textura de cristais. */
    public static final BiomeMusicProfile FUNGAL = new BiomeMusicProfile("Mantenedor Fúngico — a Infestação", 96, 50,
            DORIAN,
            progressions(new int[]{0, 3, 0, 6}, new int[]{0, 2, 3, 4}, new int[]{5, 3, 6, 0}, new int[]{0, 4, 2, 6}),
            sporeForm(), Percussion.SPORE, Texture.CRYSTAL, 0.3, 1.5, 1.8, 0xF0B6L, true);

    /** Varkos: marcha pesada de prensas — percussão metálica em compasso firme, cordas graves, metais. */
    public static final BiomeMusicProfile VARKOS = new BiomeMusicProfile("Varkos, Mestre das Prensas", 104, 40,
            PHRYGIAN,
            progressions(new int[]{0, 1, 0, 1}, new int[]{0, 6, 5, 1}, new int[]{3, 1, 0, 0}, new int[]{5, 6, 1, 0}),
            bossForm(), Percussion.FOUNDRY, Texture.STEAM, 0.55, 1.5, 4.0, 0xFA_4C05L, true);

    /** Axioma: motor arcano — pulsos rápidos, sinos FM e harmonia instável. */
    public static final BiomeMusicProfile AXIOMA = new BiomeMusicProfile("Axioma, o Motor de Mil Ecos", 126, 47,
            HARMONIC,
            progressions(new int[]{0, 1, 4, 0}, new int[]{5, 1, 4, 4}, new int[]{3, 6, 1, 0}, new int[]{0, 5, 1, 4}),
            bossForm(), Percussion.FOUNDRY, Texture.CRYSTAL, 0.7, 3.5, 5.0, 0xA2_10AL, true);

    public static final BiomeMusicProfile VICTORY = new BiomeMusicProfile("Vitória", 84, 48, MAJOR,
            progressions(new int[]{0, 3, 4, 0}),
            List.of(new Section("Vitória", 6, 0, 0.5, 0.3, 1.0, 0)), Percussion.CAVERN, Texture.NONE, 0.6, 2.0, 1.5,
            0x71C7L, false);

    public static final BiomeMusicProfile DEFEAT = new BiomeMusicProfile("Derrota", 60, 45, MINOR,
            progressions(new int[]{0, 5, 3, 0}),
            List.of(new Section("Derrota", 4, 0, 0.0, 0.0, 0.8, 2)), Percussion.NONE, Texture.DRONE, 0.3, 2.0, 1.0,
            0xDEFEL, false);

    /** Todas as trilhas (prévias e testes). */
    public static List<BiomeMusicProfile> all() {
        return List.of(MENU, CRYPTS, CAVERNS, FOUNDRY, SANCTUARY, CRYPT_BOSS, KNIGHT, FUNGAL, CAVERN_BOSS, VARKOS,
                AXIOMA, VICTORY, DEFEAT);
    }

    /**
     * Ganho de mixagem (1.4.1). Medido com {@code MusicLoudness}: chefes ficam até ~2 dB acima do combate da região
     * (antes, até ~6 dB). Valores fora da tabela: 1.
     */
    public double mixGain() {
        Double g = MIX.get(name);
        return g == null ? 1.0 : g;
    }

    private static final java.util.Map<String, Double> MIX = java.util.Map.of(
            // regiões em combate ≈ -19,2 dB RMS; minibosses ≈ -16,6 dB (+2,6 dB); chefes principais ≈ -16,0 dB (+3,2 dB)
            "Criptas do Esquecimento", 1.035, "Cavernas da Corrupção", 1.035, "Fundição das Frequências", 0.912,
            "Guardião das Criptas", 0.668, "Cavaleiro Profanado — o Duelo", 0.861,
            "Mantenedor Fúngico — a Infestação", 1.059, "Coração das Cavernas", 0.700,
            "Varkos, Mestre das Prensas", 0.832, "Axioma, o Motor de Mil Ecos", 0.841);
}
