package dungeonzero.audio;

import java.util.Random;

/**
 * Uma composição tocando: sequenciador por semicolcheias + sintetizador simples (cordas graves, cordas, pulso, tema
 * em FM, percussão e textura), tudo calculado amostra a amostra a partir do {@link BiomeMusicProfile}. Determinístico:
 * a mesma trilha produz as mesmas amostras.
 * <p>
 * Camadas (o estado do jogo escolhe o ganho de cada uma): {@link #BASE} (baixo, cordas e textura), {@link #PULSE}
 * (pulsos rítmicos), {@link #PERC} (percussão), {@link #LEAD} (tema) e {@link #PHASE} (reforço de intensidade).
 * Não aloca nada durante a síntese (vozes pré-alocadas), para rodar na linha de áudio sem pausas do coletor.
 */
public final class MusicTrack {

    public static final int BASE = 0;
    public static final int PULSE = 1;
    public static final int PERC = 2;
    public static final int LEAD = 3;
    public static final int PHASE = 4;
    public static final int LAYERS = 5;

    private static final int MAX_VOICES = 40;
    private static final double TWO_PI = Math.PI * 2;

    private enum Kind { BASS, PAD, PULSE, LEAD, KICK, METAL, HAT, TOM, SHIMMER, REED, SNARE }

    /** Voz pré-alocada (reaproveitada). */
    private static final class Voice {
        boolean on;
        Kind kind;
        int layer;
        double freq;
        double phase;
        double phase2;
        double phase3;
        double age;
        double dur;
        double gain;
        double lp;
        double lp2;
        long noise;
        /** Ganhos esquerdo/direito (pan de potência constante) e envio para a reverberação (1.4). */
        double gl = 0.7071;
        double gr = 0.7071;
        double send;
    }

    /** Taxa de referência dos coeficientes dos filtros (a síntese da 1.3 era em 22 050 Hz). */
    private static final double REF_RATE = 22_050.0;

    /** Converte o coeficiente de um filtro de um polo de 22 050 Hz para a taxa atual (mesmo corte em Hz). */
    private double coef(double at22k) {
        return 1 - Math.pow(1 - at22k, REF_RATE / sampleRate);
    }

    /** Correção PolyBLEP da serra (tira o serrilhado das bordas; ouvido acima de 5 kHz). */
    private static double polyBlep(double t, double dt) {
        if (t < dt) {
            double x = t / dt;
            return x + x - x * x - 1;
        }
        if (t > 1 - dt) {
            double x = (t - 1) / dt;
            return x * x + x + x + 1;
        }
        return 0;
    }

    private double saw(double phase, double freq) {
        return phase * 2 - 1 - polyBlep(phase, freq / sampleRate);
    }

    /**
     * Motivo do Dungeon Zero (1.4): a cabeça de quatro notas é a mesma em todas as trilhas (graus da escala de cada
     * bioma, então soa em menor nas Criptas, modal nas Cavernas e mais duro na Fundição); a resposta de quatro notas
     * é composta para cada trilha.
     */
    public static final int[] DZ_HEAD = {4, 3, 4, 6};
    public static final int[] DZ_HEAD_RHYTHM = {2, 1, 1, 2};

    private final BiomeMusicProfile profile;
    private final double sampleRate;
    private final double stepSeconds;
    private final int totalSteps;
    private final int[] sectionStart;
    private final int[] motif = new int[8];
    private final int[] motifRhythm = new int[8];
    private final Voice[] voices = new Voice[MAX_VOICES];
    private final Random random;
    private double stepClock;
    private int step = -1;
    private long samples;
    private boolean finished;
    private double steamLp;
    private long steamNoise = 0x9E3779B97F4A7C15L;

    /** Ganho de mixagem da trilha (1.4.1: exploração e chefes medidos e equilibrados, ver {@link BiomeMusicProfile#mixGain()}). */
    private final double mixGain;
    /** Transposição da seção atual em semitons (1.4.1: o clímax sobe um tom — desenvolvimento ao longo da faixa). */
    private int transpose;
    /** Entrada em combate pedida pelo jogo (thread do jogo escreve, thread de áudio consome). */
    private volatile boolean stingerRequested;
    private int stingerSteps;
    private int stingers;

    public MusicTrack(BiomeMusicProfile profile, double sampleRate) {
        this.profile = profile;
        this.mixGain = profile.mixGain();
        this.sampleRate = sampleRate;
        this.stepSeconds = 60.0 / profile.bpm() / 4.0;
        int bars = 0;
        sectionStart = new int[profile.sections().size()];
        for (int i = 0; i < profile.sections().size(); i++) {
            sectionStart[i] = bars * 16;
            bars += profile.sections().get(i).bars();
        }
        totalSteps = bars * 16;
        random = new Random(profile.seed());
        composeMotif();
        bassK = coef(0.08);
        padK = coef(0.02 + profile.padBright() * 0.08);
        hatK = coef(0.5);
        droneK = coef(0.01);
        steamK = coef(0.12);
        int[] combs = {1116, 1188, 1277, 1356};
        double scale = sampleRate / 44_100.0;
        for (int c = 0; c < 4; c++) {
            combL[c] = new float[(int) (combs[c] * scale)];
            combR[c] = new float[(int) ((combs[c] + 23) * scale)];
        }
        for (int i = 0; i < MAX_VOICES; i++) {
            voices[i] = new Voice();
        }
    }

    private final double bassK;
    private final double padK;
    private final double hatK;
    private final double droneK;
    private final double steamK;
    private double steamLpR;
    private long steamNoiseR = 0x2545F4914F6CDD1DL;
    // reverberação da trilha (quatro pentes por canal, à la Freeverb; buffers alocados uma vez)
    private final float[][] combL = new float[4][];
    private final float[][] combR = new float[4][];
    private final int[] combPosL = new int[4];
    private final int[] combPosR = new int[4];
    private final double[] combLpL = new double[4];
    private final double[] combLpR = new double[4];
    public static final double REVERB_FEEDBACK = 0.80;
    public static final double REVERB_DAMP = 0.25;
    public static final double REVERB_WET = 0.28;

    /** Motivo de oito notas: cabeça do Dungeon Zero + resposta própria da trilha (contorno em arco). */
    private void composeMotif() {
        int degree = 4 + random.nextInt(3);
        for (int i = 0; i < motif.length; i++) {
            int move = i < 4 ? random.nextInt(3) - (i == 0 ? 0 : 1) : -(random.nextInt(3)) + 1;
            if (random.nextInt(4) == 0) {
                move = random.nextBoolean() ? 2 : -2;
            }
            degree = Math.max(0, Math.min(9, degree + move));
            motif[i] = degree;
            motifRhythm[i] = random.nextInt(3) == 0 ? 1 : 2; // em colcheias: 1 = curta, 2 = longa
        }
        motif[7] = motif[0] > 4 ? 4 : 0; // resolve
        for (int i = 0; i < DZ_HEAD.length; i++) {
            motif[i] = DZ_HEAD[i];
            motifRhythm[i] = DZ_HEAD_RHYTHM[i];
        }
    }

    public BiomeMusicProfile getProfile() {
        return profile;
    }

    /** A vinheta terminou (trilhas que não repetem). */
    public boolean isFinished() {
        return finished;
    }

    /** Segundos tocados desde o começo. */
    public double getPosition() {
        return samples / sampleRate;
    }

    /** Seção atual (para testes e telemetria). */
    public String getSectionName() {
        return profile.sections().get(sectionAt(Math.max(0, step) % totalSteps)).name();
    }

    private int sectionAt(int s) {
        int idx = 0;
        for (int i = 0; i < sectionStart.length; i++) {
            if (s >= sectionStart[i]) {
                idx = i;
            }
        }
        return idx;
    }

    /**
     * Soma {@code n} amostras da trilha em {@code out} a partir de {@code offset}, com o ganho de cada camada.
     */
    public void render(float[] out, int offset, int n, double[] layerGain, double trackGain) {
        // mono (testes e a prévia antiga): média dos dois canais
        if (monoL.length < n) {
            monoL = new float[n];
            monoR = new float[n];
        }
        java.util.Arrays.fill(monoL, 0, n, 0f);
        java.util.Arrays.fill(monoR, 0, n, 0f);
        render(monoL, monoR, 0, n, layerGain, trackGain, 1.0);
        for (int i = 0; i < n; i++) {
            out[offset + i] += (monoL[i] + monoR[i]) * 0.5f;
        }
    }

    private float[] monoL = new float[0];
    private float[] monoR = new float[0];

    /**
     * Estéreo (1.4): soma {@code n} amostras em {@code left}/{@code right}. Cada voz tem posição no panorama (baixo e
     * bumbo no centro, cordas abertas, pulso à esquerda, tema à direita, chimbal e metais espalhados) e um envio para
     * a reverberação da trilha; a textura do bioma (vento, vapor) é a camada de ambiente, com volume próprio.
     */
    public void render(float[] left, float[] right, int offset, int n, double[] layerGain, double trackGain,
                       double ambienceGain) {
        double dt = 1.0 / sampleRate;
        for (int i = 0; i < n; i++) {
            if (finished) {
                return;
            }
            stepClock -= dt;
            if (stepClock <= 0) {
                stepClock += stepSeconds;
                advanceStep();
                if (finished) {
                    return;
                }
            }
            double amb = ambienceGain * layerGain[BASE];
            double l = texture(dt, false) * amb;
            double r = texture(dt, true) * amb;
            double send = 0;
            for (Voice v : voices) {
                if (v.on) {
                    double x = voice(v, dt) * layerGain[v.layer];
                    l += x * v.gl;
                    r += x * v.gr;
                    send += x * v.send;
                }
            }
            double[] wet = reverb(send);
            left[offset + i] += (float) ((l + wet[0]) * trackGain * mixGain);
            right[offset + i] += (float) ((r + wet[1]) * trackGain * mixGain);
            samples++;
        }
    }

    private final double[] wetOut = new double[2];

    private double[] reverb(double in) {
        double l = 0;
        double r = 0;
        for (int c = 0; c < 4; c++) {
            float[] bl = combL[c];
            float[] br = combR[c];
            double yl = bl[combPosL[c]];
            double yr = br[combPosR[c]];
            combLpL[c] = yl * (1 - REVERB_DAMP) + combLpL[c] * REVERB_DAMP;
            combLpR[c] = yr * (1 - REVERB_DAMP) + combLpR[c] * REVERB_DAMP;
            bl[combPosL[c]] = (float) (in + combLpL[c] * REVERB_FEEDBACK);
            br[combPosR[c]] = (float) (in + combLpR[c] * REVERB_FEEDBACK);
            combPosL[c] = (combPosL[c] + 1) % bl.length;
            combPosR[c] = (combPosR[c] + 1) % br.length;
            l += yl;
            r += yr;
        }
        wetOut[0] = l * REVERB_WET * 0.25;
        wetOut[1] = r * REVERB_WET * 0.25;
        return wetOut;
    }

    private void advanceStep() {
        step++;
        if (step >= totalSteps) {
            if (!profile.loops()) {
                finished = true;
                return;
            }
            step = 0;
        }
        int sIdx = sectionAt(step);
        BiomeMusicProfile.Section sec = profile.sections().get(sIdx);
        int local = step - sectionStart[sIdx];
        int bar = local / 16;
        int beatStep = local % 16;
        int[] prog = profile.progressions().get(sec.progression() % profile.progressions().size());
        int chordDegree = prog[bar % prog.length];
        boolean lastBarOfSection = bar == sec.bars() - 1;
        transpose = isLift(sec) ? 2 : 0;
        if (stingerRequested) {
            stingerRequested = false;
            stingerSteps = 8;
            stingers++;
        }
        if (stingerSteps > 0) {
            // entrada em combate: rufo curto de tambores subindo, na camada base (sempre audível)
            int k = 8 - stingerSteps;
            if (k % 2 == 0) {
                trigger(Kind.TOM, BASE, 70 + k * 9, 0.3, 0.32);
            }
            if (k == 6) {
                trigger(Kind.METAL, BASE, 210, 0.7, 0.16);
            }
            stingerSteps--;
        }
        // Baixo: no tempo 1 e no 3 (e em semicolcheias na percussão de guerra)
        if (beatStep == 0 || beatStep == 8 || profile.percussion() == BiomeMusicProfile.Percussion.WAR
                && beatStep % 4 == 2 && sec.perc() > 0.6) {
            trigger(Kind.BASS, BASE, noteFreq(chordDegree, 2), stepSeconds * 6.5, 0.17);
        }
        // Cordas: acorde a cada compasso, com ataque lento
        if (beatStep == 0) {
            for (int k = 0; k < 3; k++) {
                trigger(Kind.PAD, BASE, noteFreq(chordDegree + k * 2, 3 + (k == 2 ? 1 : 0)), stepSeconds * 16 * 1.1,
                        0.06);
            }
        }
        // Pulso rítmico: colcheias (semicolcheias com mais energia) no acorde
        double pulse = sec.pulse();
        if (pulse > 0) {
            boolean dense = pulse > 0.65;
            if (dense || beatStep % 2 == 0) {
                double chance = 0.35 + pulse * 0.65;
                if (random.nextDouble() < chance) {
                    int tone = chordDegree + (beatStep / 2 % 3) * 2;
                    trigger(Kind.PULSE, PULSE, noteFreq(tone, 4), stepSeconds * (dense ? 0.9 : 1.6), 0.16 + pulse * 0.08);
                }
            }
        }
        // Tema: motivo nas seções com tema, com a variação da seção
        if (sec.lead() > 0 && sec.variation() != 3) {
            leadStep(sec, local, chordDegree);
        }
        // Contracanto (1.4.1): nas seções de retorno e clímax, uma segunda voz (palheta) responde ao tema em cânone
        if (hasCounter(sec)) {
            counterStep(sec, local);
        }
        // Percussão (1.4.1: o padrão muda de seção para seção — síncopes, meio-tempo e dobras)
        percussion(sec, beatStep, lastBarOfSection && beatStep >= 12, sIdx % 3);
        // Reforço de fase (só soa com a camada PHASE ativa): metais graves e pulsos agudos
        if (beatStep % 4 == 0) {
            trigger(Kind.METAL, PHASE, 90 + chordDegree * 7, 0.35, 0.22);
            trigger(Kind.PULSE, PHASE, noteFreq(chordDegree + 4, 5), stepSeconds * 0.8, 0.1);
        }
        if (profile.texture() == BiomeMusicProfile.Texture.CRYSTAL && random.nextInt(24) == 0) {
            trigger(Kind.SHIMMER, BASE, noteFreq(chordDegree + 2 * random.nextInt(4), 6), 1.8, 0.035);
        }
    }

    private void leadStep(BiomeMusicProfile.Section sec, int local, int chordDegree) {
        int phraseSteps = 0;
        for (int r : motifRhythm) {
            phraseSteps += r * 2;
        }
        int variation = sec.variation();
        int stretch = variation == 2 ? 2 : 1; // aumentado
        int cycle = phraseSteps * stretch * 2; // frase + resposta (silêncio)
        int pos = local % cycle;
        if (variation == 4 && (local / cycle) % 2 == 1) {
            return; // fragmentado: frase sim, frase não
        }
        int acc = 0;
        for (int i = 0; i < motif.length; i++) {
            if (pos == acc) {
                int degree = variation == 1 ? 8 - motif[i] : motif[i];
                if (variation == 4 && i >= 4) {
                    return;
                }
                double len = motifRhythm[i] * 2 * stretch * stepSeconds;
                trigger(Kind.LEAD, LEAD, noteFreq(degree, 4), len * 1.3, 0.22 * sec.lead());
                return;
            }
            acc += motifRhythm[i] * 2 * stretch;
        }
    }

    /** Seções que sobem um tom (clímax e "martelos" dos chefes). */
    static boolean isLift(BiomeMusicProfile.Section sec) {
        return sec.name().startsWith("Clímax") || sec.name().startsWith("Martelos") || sec.name().startsWith("Fúria");
    }

    /** Seções com contracanto. */
    static boolean hasCounter(BiomeMusicProfile.Section sec) {
        String n = sec.name();
        return sec.lead() > 0.5 && (n.startsWith("A''") || n.startsWith("Clímax") || n.startsWith("Ataque'")
                || n.startsWith("Retorno") || n.startsWith("Lembrança") || n.startsWith("Eco") || n.startsWith("Duelo"));
    }

    /** Contracanto: o motivo invertido, uma oitava abaixo, entrando meia frase depois do tema (cânone). */
    private void counterStep(BiomeMusicProfile.Section sec, int local) {
        int phraseSteps = 0;
        for (int r : motifRhythm) {
            phraseSteps += r * 2;
        }
        int cycle = phraseSteps * 2;
        int pos = Math.floorMod(local - phraseSteps / 2, cycle);
        int acc = 0;
        for (int i = 0; i < motif.length; i++) {
            if (pos == acc) {
                double len = motifRhythm[i] * 2 * stepSeconds;
                trigger(Kind.REED, LEAD, noteFreq(8 - motif[i] - 2, 3), len * 1.5, 0.12 * sec.lead());
                return;
            }
            acc += motifRhythm[i] * 2;
        }
    }

    public int getStingers() {
        return stingers;
    }

    /** Entrada em combate (1.4.1): pede um rufo curto no próximo passo (chamado pela thread do jogo). */
    public void requestStinger() {
        stingerRequested = true;
    }

    private void percussion(BiomeMusicProfile.Section sec, int beatStep, boolean fill, int variant) {
        double p = sec.perc();
        if (p <= 0) {
            return;
        }
        // Variações por seção, por cima do padrão do estilo: 1 = síncope, 2 = meio-tempo com caixa no 3
        if (variant == 1 && (beatStep == 3 || beatStep == 11) && p > 0.3) {
            trigger(Kind.TOM, PERC, 88 + beatStep, 0.25, 0.3 * p);
        } else if (variant == 2 && beatStep == 8 && p > 0.3) {
            trigger(Kind.SNARE, PERC, 190, 0.18, 0.35 * p);
        }
        switch (profile.percussion()) {
            case CRYPT -> {
                if (beatStep == 0) {
                    trigger(Kind.KICK, PERC, 55, 0.5, 0.7 * p);
                }
                if (beatStep == 10 && p > 0.3) {
                    trigger(Kind.TOM, PERC, 82, 0.4, 0.45 * p);
                }
                if (fill && beatStep % 2 == 0) {
                    trigger(Kind.TOM, PERC, 70 + beatStep * 3, 0.3, 0.4 * p);
                }
            }
            case CAVERN -> {
                if (beatStep == 0 || beatStep == 8) {
                    trigger(Kind.KICK, PERC, 50, 0.45, 0.55 * p);
                }
                if (beatStep % 4 == 2) {
                    trigger(Kind.HAT, PERC, 0, 0.06, 0.1 * p);
                }
                if (beatStep == 12 && p > 0.5) {
                    trigger(Kind.METAL, PERC, 420, 0.9, 0.14 * p);
                }
            }
            case FOUNDRY -> {
                if (beatStep == 0 || beatStep == 6 || beatStep == 8 && p > 0.5) {
                    trigger(Kind.KICK, PERC, 52, 0.45, 0.75 * p);
                }
                if (beatStep == 4 || beatStep == 12) {
                    trigger(Kind.METAL, PERC, 180, 0.55, 0.38 * p); // bigorna
                }
                if (beatStep % 2 == 1 && p > 0.4) {
                    trigger(Kind.HAT, PERC, 0, 0.05, 0.1 * p);
                }
                if (fill) {
                    trigger(Kind.METAL, PERC, 240 + beatStep * 10, 0.3, 0.25 * p);
                }
            }
            case DUEL -> { // duelo (Cavaleiro): caixa marcial, bumbo deslocado e rufos nas viradas
                if (beatStep == 0 || beatStep == 10) {
                    trigger(Kind.KICK, PERC, 54, 0.4, 0.75 * p);
                }
                if (beatStep == 4 || beatStep == 12) {
                    trigger(Kind.SNARE, PERC, 200, 0.2, 0.5 * p);
                }
                if (beatStep % 2 == 1 && p > 0.5) {
                    trigger(Kind.HAT, PERC, 0, 0.04, 0.09 * p);
                }
                if (fill) {
                    trigger(Kind.SNARE, PERC, 210, 0.12, 0.35 * p);
                }
            }
            case SPORE -> { // esporos (Mantenedor): tambores abafados, irregulares, e "gotas" agudas
                if (beatStep == 0 || beatStep == 7) {
                    trigger(Kind.TOM, PERC, 62, 0.45, 0.6 * p);
                }
                if (beatStep == 10 && p > 0.4) {
                    trigger(Kind.KICK, PERC, 48, 0.45, 0.5 * p);
                }
                if ((beatStep == 5 || beatStep == 14) && p > 0.3) {
                    trigger(Kind.SHIMMER, PERC, 1240 + beatStep * 20, 0.25, 0.06 * p);
                }
            }
            case WAR -> {
                if (beatStep % 4 == 0) {
                    trigger(Kind.KICK, PERC, 50, 0.4, 0.8 * p);
                }
                if (beatStep == 4 || beatStep == 12) {
                    trigger(Kind.TOM, PERC, 95, 0.35, 0.55 * p);
                }
                if (beatStep % 2 == 1) {
                    trigger(Kind.HAT, PERC, 0, 0.05, 0.1 * p);
                }
            }
            default -> {
            }
        }
    }

    private double noteFreq(int degree, int octave) {
        int[] scale = profile.scale();
        int oct = Math.floorDiv(degree, scale.length);
        int idx = Math.floorMod(degree, scale.length);
        int midi = profile.rootMidi() - 24 + (octave - 1) * 12 + oct * 12 + scale[idx] + transpose;
        return 440.0 * Math.pow(2, (midi - 69) / 12.0);
    }

    private void trigger(Kind kind, int layer, double freq, double dur, double gain) {
        Voice slot = null;
        double oldest = -1;
        for (Voice v : voices) {
            if (!v.on) {
                slot = v;
                break;
            }
            if (v.age > oldest) {
                oldest = v.age;
                slot = v;
            }
        }
        slot.on = true;
        slot.kind = kind;
        slot.layer = layer;
        slot.freq = freq;
        slot.phase = 0;
        slot.phase2 = 0.25;
        slot.phase3 = 0.6;
        slot.age = 0;
        slot.dur = Math.max(0.03, dur);
        slot.gain = gain;
        slot.lp = 0;
        slot.lp2 = 0;
        double pan = switch (kind) {
            case BASS, KICK -> 0;
            case PAD -> ((step + (int) freq) % 2 == 0 ? -0.45 : 0.45);
            case PULSE -> layer == PHASE ? 0.3 : -0.28;
            case LEAD -> 0.18;
            case REED -> -0.32;
            case SNARE -> 0.12;
            case TOM -> freq < 85 ? -0.3 : 0.3;
            case METAL -> 0.35;
            case HAT -> 0.5;
            case SHIMMER -> (freq % 2 < 1 ? -0.7 : 0.7);
        };
        slot.gl = Math.cos((pan + 1) * Math.PI / 4);
        slot.gr = Math.sin((pan + 1) * Math.PI / 4);
        slot.send = switch (kind) {
            case PAD -> 0.35;
            case LEAD -> 0.4;
            case REED -> 0.35;
            case SNARE -> 0.2;
            case SHIMMER -> 0.6;
            case PULSE -> 0.15;
            case METAL, TOM -> 0.22;
            default -> 0.05;
        };
        slot.noise = Double.doubleToLongBits(freq * 7.0 + step) * 0x5DEECE66DL + 11;
    }

    private static double env(double age, double attack, double dur, double release) {
        if (age < attack) {
            return age / attack;
        }
        if (age < dur) {
            return 1;
        }
        return Math.max(0, 1 - (age - dur) / release);
    }

    private double noise(Voice v) {
        v.noise ^= v.noise << 13;
        v.noise ^= v.noise >>> 7;
        v.noise ^= v.noise << 17;
        return (v.noise >>> 11) * 0x1.0p-53 * 2 - 1;
    }

    private double voice(Voice v, double dt) {
        v.age += dt;
        double out;
        switch (v.kind) {
            case BASS -> { // cordas graves: dente de serra filtrado
                double e = env(v.age, 0.02, v.dur, 0.25);
                v.phase = (v.phase + v.freq * dt) % 1;
                double saw = saw(v.phase, v.freq);
                v.lp += (saw - v.lp) * bassK;
                out = v.lp * e;
                if (v.age > v.dur + 0.25) {
                    v.on = false;
                }
            }
            case PAD -> { // cordas: duas serras desafinadas, ataque lento, filtro pelo brilho da região
                double e = env(v.age, 0.9, v.dur, 1.2);
                v.phase = (v.phase + v.freq * dt) % 1;
                v.phase2 = (v.phase2 + v.freq * 1.006 * dt) % 1;
                double s = saw(v.phase, v.freq) + saw(v.phase2, v.freq * 1.006);
                double cut = padK;
                v.lp += (s - v.lp) * cut;
                v.lp2 += (v.lp - v.lp2) * cut;
                out = v.lp2 * 0.5 * e;
                if (v.age > v.dur + 1.2) {
                    v.on = false;
                }
            }
            case PULSE -> { // pulso: triângulo curto
                double e = env(v.age, 0.005, v.dur, 0.08);
                v.phase = (v.phase + v.freq * dt) % 1;
                double tri = 1 - 4 * Math.abs(v.phase - 0.5);
                out = tri * e;
                if (v.age > v.dur + 0.08) {
                    v.on = false;
                }
            }
            case LEAD -> { // tema: FM de sino arcano
                double e = env(v.age, 0.01, v.dur * 0.4, v.dur * 0.9);
                double index = profile.leadIndex() * Math.exp(-v.age * 3);
                v.phase2 = (v.phase2 + v.freq * profile.leadRatio() * dt) % 1;
                double mod = Math.sin(TWO_PI * v.phase2) * index;
                v.phase = (v.phase + v.freq * dt) % 1;
                out = Math.sin(TWO_PI * v.phase + mod) * e;
                if (v.age > v.dur * 1.3 + 0.05) {
                    v.on = false;
                }
            }
            case KICK -> { // bumbo: seno com queda de afinação
                double f = v.freq * (1 + 2.5 * Math.exp(-v.age * 28));
                v.phase = (v.phase + f * dt) % 1;
                out = Math.sin(TWO_PI * v.phase) * Math.exp(-v.age * 9) * Math.min(1, v.age * 400);
                if (v.age > v.dur) {
                    v.on = false;
                }
            }
            case TOM -> {
                double f = v.freq * (1 + 0.6 * Math.exp(-v.age * 18));
                v.phase = (v.phase + f * dt) % 1;
                out = Math.sin(TWO_PI * v.phase) * Math.exp(-v.age * 11) * Math.min(1, v.age * 400);
                if (v.age > v.dur) {
                    v.on = false;
                }
            }
            case METAL -> { // bigorna/metal: parciais inarmônicos + ruído no ataque
                v.phase = (v.phase + v.freq * dt) % 1;
                v.phase2 = (v.phase2 + v.freq * 2.76 * dt) % 1;
                v.phase3 = (v.phase3 + v.freq * 5.40 * dt) % 1;
                double ring = Math.sin(TWO_PI * v.phase) * 0.5 + Math.sin(TWO_PI * v.phase2) * 0.35
                        + Math.sin(TWO_PI * v.phase3) * 0.2;
                double hit = noise(v) * Math.exp(-v.age * 60);
                out = (ring * Math.exp(-v.age * 5) + hit * 0.6) * Math.min(1, v.age * 600);
                if (v.age > v.dur + 0.3) {
                    v.on = false;
                }
            }
            case HAT -> {
                double nz = noise(v);
                v.lp += (nz - v.lp) * hatK;
                out = (nz - v.lp) * Math.exp(-v.age * 60);
                if (v.age > v.dur + 0.05) {
                    v.on = false;
                }
            }
            case SHIMMER -> { // cristais: seno agudo com batimento
                double e = env(v.age, 0.02, 0.1, v.dur);
                v.phase = (v.phase + v.freq * dt) % 1;
                v.phase2 = (v.phase2 + v.freq * 1.5 * dt) % 1;
                out = (Math.sin(TWO_PI * v.phase) + 0.4 * Math.sin(TWO_PI * v.phase2)) * e;
                if (v.age > v.dur + 0.15) {
                    v.on = false;
                }
            }
            case REED -> { // contracanto (1.4.1): palheta suave — triângulo + seno, ataque lento e vibrato crescente
                double e = env(v.age, 0.08, v.dur * 0.6, v.dur * 0.6);
                double vib = 1 + 0.006 * Math.min(1, v.age * 2) * Math.sin(TWO_PI * 5.5 * v.age);
                v.phase = (v.phase + v.freq * vib * dt) % 1;
                double tri = 1 - 4 * Math.abs(v.phase - 0.5);
                double x = tri * 0.6 + Math.sin(TWO_PI * v.phase * 2) * 0.15;
                v.lp += (x - v.lp) * padK * 4;
                out = v.lp * e;
                if (v.age > v.dur * 1.2 + 0.05) {
                    v.on = false;
                }
            }
            case SNARE -> { // caixa (1.4.1): ruído com corpo tonal curto
                double nz = noise(v);
                v.lp += (nz - v.lp) * hatK * 0.6;
                v.phase = (v.phase + v.freq * dt) % 1;
                out = ((nz - v.lp) * 0.8 * Math.exp(-v.age * 22) + Math.sin(TWO_PI * v.phase) * 0.5 * Math.exp(-v.age * 30))
                        * Math.min(1, v.age * 800);
                if (v.age > v.dur + 0.05) {
                    v.on = false;
                }
            }
            default -> out = 0;
        }
        return out * v.gain;
    }

    /**
     * Textura contínua (ambiente): vento grave (Criptas), vapor (Fundição). Os cristais são vozes
     * ({@link Kind#SHIMMER}). Cada canal tem o próprio ruído (o vento é largo, não fica no meio).
     */
    private double texture(double dt, boolean rightChannel) {
        BiomeMusicProfile.Texture t = profile.texture();
        if (t == BiomeMusicProfile.Texture.NONE || t == BiomeMusicProfile.Texture.CRYSTAL) {
            return 0;
        }
        long state = rightChannel ? steamNoiseR : steamNoise;
        state ^= state << 13;
        state ^= state >>> 7;
        state ^= state << 17;
        double nz = (state >>> 11) * 0x1.0p-53 * 2 - 1;
        double swell = 0.5 + 0.5 * Math.sin(TWO_PI * samples / sampleRate / (t == BiomeMusicProfile.Texture.DRONE
                ? 11.0 : 3.7) + (rightChannel ? 1.3 : 0));
        double k = t == BiomeMusicProfile.Texture.DRONE ? droneK : steamK;
        double lp = rightChannel ? steamLpR : steamLp;
        lp += (nz - lp) * k;
        if (rightChannel) {
            steamNoiseR = state;
            steamLpR = lp;
        } else {
            steamNoise = state;
            steamLp = lp;
        }
        double sig = t == BiomeMusicProfile.Texture.DRONE ? lp * 3 : (nz - lp);
        return sig * (t == BiomeMusicProfile.Texture.DRONE ? 0.03 : 0.008) * swell;
    }
}
