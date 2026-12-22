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

    private enum Kind { BASS, PAD, PULSE, LEAD, KICK, METAL, HAT, TOM, SHIMMER }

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
    }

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

    public MusicTrack(BiomeMusicProfile profile, double sampleRate) {
        this.profile = profile;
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
        for (int i = 0; i < MAX_VOICES; i++) {
            voices[i] = new Voice();
        }
    }

    /** Motivo de oito notas (graus da escala) com contorno em arco e ritmo próprio da trilha. */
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
            double mix = texture(dt) * layerGain[BASE];
            for (Voice v : voices) {
                if (v.on) {
                    mix += voice(v, dt) * layerGain[v.layer];
                }
            }
            out[offset + i] += (float) (mix * trackGain);
            samples++;
        }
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
        // Percussão
        percussion(sec, beatStep, lastBarOfSection && beatStep >= 12);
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

    private void percussion(BiomeMusicProfile.Section sec, int beatStep, boolean fill) {
        double p = sec.perc();
        if (p <= 0) {
            return;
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
        int midi = profile.rootMidi() - 24 + (octave - 1) * 12 + oct * 12 + scale[idx];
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
                double saw = v.phase * 2 - 1;
                v.lp += (saw - v.lp) * 0.08;
                out = v.lp * e;
                if (v.age > v.dur + 0.25) {
                    v.on = false;
                }
            }
            case PAD -> { // cordas: duas serras desafinadas, ataque lento, filtro pelo brilho da região
                double e = env(v.age, 0.9, v.dur, 1.2);
                v.phase = (v.phase + v.freq * dt) % 1;
                v.phase2 = (v.phase2 + v.freq * 1.006 * dt) % 1;
                double s = (v.phase * 2 - 1) + (v.phase2 * 2 - 1);
                double cut = 0.02 + profile.padBright() * 0.08;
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
                v.lp += (nz - v.lp) * 0.5;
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
            default -> out = 0;
        }
        return out * v.gain;
    }

    /** Textura contínua: vento grave (Criptas), vapor (Fundição). Os cristais são vozes ({@link Kind#SHIMMER}). */
    private double texture(double dt) {
        BiomeMusicProfile.Texture t = profile.texture();
        if (t == BiomeMusicProfile.Texture.NONE || t == BiomeMusicProfile.Texture.CRYSTAL) {
            return 0;
        }
        steamNoise ^= steamNoise << 13;
        steamNoise ^= steamNoise >>> 7;
        steamNoise ^= steamNoise << 17;
        double nz = (steamNoise >>> 11) * 0x1.0p-53 * 2 - 1;
        double swell = 0.5 + 0.5 * Math.sin(TWO_PI * samples / sampleRate / (t == BiomeMusicProfile.Texture.DRONE
                ? 11.0 : 3.7));
        double k = t == BiomeMusicProfile.Texture.DRONE ? 0.01 : 0.12;
        steamLp += (nz - steamLp) * k;
        double sig = t == BiomeMusicProfile.Texture.DRONE ? steamLp * 3 : (nz - steamLp);
        return sig * (t == BiomeMusicProfile.Texture.DRONE ? 0.03 : 0.008) * swell;
    }
}
