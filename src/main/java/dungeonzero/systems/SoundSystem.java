package dungeonzero.systems;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineUnavailableException;
import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

/**
 * Efeitos sonoros originais, sintetizados no próprio jogo (nenhum arquivo de áudio externo).
 * Se o sistema não tiver saída de áudio, o jogo continua normalmente em silêncio.
 */
public final class SoundSystem {

    /** Sons disponíveis. */
    public enum Sound {
        /** Mudança de fase do Guardião: estrondo grave, tom descendente e eco metálico. */
        KEEPER_PHASE,
        /** Aviso discreto de aprendizado da masmorra: duas notas suaves. */
        AI_NOTICE,
        /** Entrada no Santuário: tema calmo curto (acorde suave com arpejo), cerca de 6 s. */
        SANCTUARY_THEME,
        /** Forja da Chloe: duas marteladas na bigorna. */
        FORGE,
        /** Caldeirão do Luke: borbulhas e o tilintar de frascos. */
        CAULDRON,
        /** Ateliê da Chrys: cristais e páginas. */
        CRYSTALS,
        /** Compra concluída: moedas. */
        COINS,
        /** Dragão-de-komodo: sopro grave e curto. */
        KOMODO,
        /** Subida de nível: arpejo ascendente brilhante. */
        LEVEL_UP,
        /** Quebra de postura: estalo seco e grave com rachadura. */
        POSTURE_BREAK,
        // 1.3 — combate, por material da arma
        /** Lâmina leve cortando o ar (espada, sabre, adaga, lâminas duplas). */
        SWING_BLADE,
        /** Estocada curta e aguda (lança, rapier). */
        SWING_THRUST,
        /** Arma pesada: sopro grave e lento (martelo, machado, espadão, alabarda, foice). */
        SWING_HEAVY,
        /** Corrente do mangual chacoalhando. */
        SWING_CHAIN,
        /** Soco das manoplas: baque curto. */
        SWING_FIST,
        /** Disparo da besta: corda estalando. */
        CROSSBOW_SHOT,
        /** Acerto em carne/osso: baque abafado. */
        HIT_FLESH,
        /** Acerto em metal: clangor curto. */
        HIT_METAL,
        /** Bloqueio do jogador: metal contra metal. */
        BLOCK,
        /** Bloqueio perfeito: anel brilhante. */
        PERFECT_BLOCK,
        /** Esquiva perfeita: sino suave subindo. */
        PERFECT_DODGE
    }

    /** Intervalo mínimo entre dois toques do mesmo som (evita metralhar em acertos múltiplos). */
    public static final long REPEAT_NANOS = 55_000_000L;
    /** Sons de combate tocando ao mesmo tempo, no máximo. */
    public static final int MAX_VOICES = 6;

    public static final float SAMPLE_RATE = 22_050f;

    private final Map<Sound, Long> lastPlayed = new EnumMap<>(Sound.class);
    private final java.util.concurrent.atomic.AtomicInteger voices = new java.util.concurrent.atomic.AtomicInteger();
    private int throttled;
    private static java.util.concurrent.ExecutorService worker;

    /** Uma única thread de áudio para o jogo inteiro (criada na primeira vez que um som de combate toca). */
    private static synchronized java.util.concurrent.ExecutorService audioWorker() {
        if (worker == null) {
            worker = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "dz-audio");
                t.setDaemon(true);
                return t;
            });
        }
        return worker;
    }

    /** Abre e toca as amostras; devolve falso se não há saída de áudio. */
    private boolean open(byte[] data, boolean voice) {
        try {
            Clip clip = AudioSystem.getClip();
            clip.open(FORMAT, data, 0, data.length);
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    clip.close();
                    if (voice) {
                        voices.decrementAndGet();
                    }
                }
            });
            clip.start();
            return true;
        } catch (LineUnavailableException | IllegalArgumentException | SecurityException e) {
            enabled = false;
            return false;
        }
    }

    public static boolean isCombat(Sound sound) {
        return sound.ordinal() >= Sound.SWING_BLADE.ordinal();
    }

    /** Pedidos de som de combate descartados pelo limite de repetição ou de vozes. */
    public int getThrottled() {
        return throttled;
    }

    /** Som do golpe pelo material da arma. */
    public static Sound swingFor(dungeonzero.items.WeaponCategory category) {
        if (category == null) {
            return Sound.SWING_FIST;
        }
        return switch (category) {
            case SWORD, SABER, DAGGER, DUAL_BLADES -> Sound.SWING_BLADE;
            case SPEAR, RAPIER -> Sound.SWING_THRUST;
            case HAMMER, AXE, GREATSWORD, HALBERD, SCYTHE -> Sound.SWING_HEAVY;
            case FLAIL -> Sound.SWING_CHAIN;
            case GAUNTLETS -> Sound.SWING_FIST;
            case CROSSBOW -> Sound.CROSSBOW_SHOT;
        };
    }
    private static final AudioFormat FORMAT = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);

    private final Map<Sound, byte[]> samples = new EnumMap<>(Sound.class);
    private boolean enabled;
    private int requested;
    private int played;
    private int musicVolume = GameOptions.DEFAULT_MUSIC;
    private int effectsVolume = GameOptions.DEFAULT_EFFECTS;

    /**
     * @param enabled falso para nunca tocar (testes e ambientes sem áudio); os pedidos continuam contados
     */
    public SoundSystem(boolean enabled) {
        this.enabled = enabled;
        for (Sound sound : Sound.values()) {
            samples.put(sound, synthesize(sound));
        }
    }

    /**
     * Toca o som em segundo plano (a reprodução não bloqueia o laço do jogo).
     *
     * @return verdadeiro se o som foi enviado à saída de áudio
     */
    public boolean play(Sound sound) {
        requested++;
        int volume = volumeFor(sound);
        if (!enabled || volume <= 0) {
            return false;
        }
        if (isCombat(sound)) {
            long now = System.nanoTime();
            Long last = lastPlayed.get(sound);
            if (last != null && now - last < REPEAT_NANOS) {
                throttled++;
                return false;
            }
            lastPlayed.put(sound, now);
            if (voices.get() >= MAX_VOICES) {
                throttled++;
                return false;
            }
            // abrir uma linha de áudio pode levar alguns milissegundos: fora do laço do jogo, numa única thread
            byte[] data = scale(samples.get(sound), volume);
            voices.incrementAndGet();
            played++;
            audioWorker().execute(() -> {
                if (!open(data, true)) {
                    voices.decrementAndGet();
                }
            });
            return true;
        }
        byte[] data = scale(samples.get(sound), volume);
        try {
            Clip clip = AudioSystem.getClip();
            clip.open(FORMAT, data, 0, data.length);
            clip.addLineListener(event -> {
                if (event.getType() == LineEvent.Type.STOP) {
                    clip.close();
                }
            });
            clip.start();
            played++;
            return true;
        } catch (LineUnavailableException | IllegalArgumentException | SecurityException e) {
            enabled = false; // sem saída de áudio: desativa para não tentar a cada evento
            return false;
        }
    }

    /** Aplica as opções de volume (0–100). */
    public void setVolumes(int music, int effects) {
        musicVolume = GameOptions.clamp(music);
        effectsVolume = GameOptions.clamp(effects);
    }

    /** Volume (0–100) que vale para o som: o tema do Santuário é música; o resto, efeito. */
    public int volumeFor(Sound sound) {
        return sound == Sound.SANCTUARY_THEME ? musicVolume : effectsVolume;
    }

    /**
     * Cópia das amostras com o volume aplicado. Curva quadrática (o ouvido percebe volume de forma logarítmica,
     * então 50% soa como "metade"); 100 devolve as amostras originais.
     */
    public static byte[] scale(byte[] pcm, int volume) {
        if (volume >= GameOptions.MAX_VOLUME) {
            return pcm;
        }
        double gain = Math.pow(Math.max(0, volume) / (double) GameOptions.MAX_VOLUME, 2);
        byte[] out = new byte[pcm.length];
        for (int i = 0; i + 1 < pcm.length; i += 2) {
            int sample = (short) ((pcm[i] & 0xFF) | (pcm[i + 1] << 8));
            int scaled = (int) Math.round(sample * gain);
            out[i] = (byte) scaled;
            out[i + 1] = (byte) (scaled >> 8);
        }
        return out;
    }

    /** Amostras PCM 16 bits mono (little-endian) do som. */
    public static byte[] synthesize(Sound sound) {
        return switch (sound) {
            case KEEPER_PHASE -> keeperPhase();
            case AI_NOTICE -> notice();
            case SANCTUARY_THEME -> sanctuaryTheme();
            case FORGE -> forge();
            case CAULDRON -> cauldron();
            case CRYSTALS -> crystals();
            case COINS -> coins();
            case KOMODO -> komodo();
            case LEVEL_UP -> levelUp();
            case POSTURE_BREAK -> postureBreak();
            case SWING_BLADE -> whoosh(0.16, 2600, 900, 0.35, 11);
            case SWING_THRUST -> whoosh(0.10, 3400, 1800, 0.3, 13);
            case SWING_HEAVY -> whoosh(0.34, 700, 220, 0.5, 17);
            case SWING_CHAIN -> chain();
            case SWING_FIST -> thud(0.12, 140, 0.5, 19);
            case CROSSBOW_SHOT -> crossbow();
            case HIT_FLESH -> thud(0.14, 95, 0.55, 23);
            case HIT_METAL -> metal(0.22, new double[]{1180, 1730, 2650}, 0.4);
            case BLOCK -> metal(0.28, new double[]{880, 1320, 2210}, 0.45);
            case PERFECT_BLOCK -> metal(0.6, new double[]{1568, 2349, 3136}, 0.4);
            case PERFECT_DODGE -> rising();
        };
    }

    /** Ar cortado: ruído com filtro que varre do agudo ao grave. */
    private static byte[] whoosh(double seconds, double fromHz, double toHz, double volume, long seed) {
        int n = (int) (SAMPLE_RATE * seconds);
        double[] wave = new double[n];
        Random noise = new Random(seed);
        double lp = 0;
        double hp = 0;
        for (int i = 0; i < n; i++) {
            double t = i / (double) n;
            double cutoff = fromHz + (toHz - fromHz) * t;
            double a = Math.min(1, 2 * Math.PI * cutoff / SAMPLE_RATE);
            double x = noise.nextDouble() * 2 - 1;
            lp += (x - lp) * a;
            hp = lp - hp * 0.2;
            wave[i] = hp * Math.sin(Math.PI * Math.pow(t, 0.6));
        }
        return toPcm(wave, volume);
    }

    /** Baque abafado: seno grave caindo e um toque de ruído. */
    private static byte[] thud(double seconds, double hz, double volume, long seed) {
        int n = (int) (SAMPLE_RATE * seconds);
        double[] wave = new double[n];
        Random noise = new Random(seed);
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            phase += 2 * Math.PI * hz * (1 - 0.5 * t / seconds) / SAMPLE_RATE;
            wave[i] = Math.sin(phase) * Math.exp(-t * 26) + (noise.nextDouble() * 2 - 1) * Math.exp(-t * 90) * 0.4;
        }
        return toPcm(wave, volume);
    }

    /** Clangor: parciais inarmônicas com decaimento rápido. */
    private static byte[] metal(double seconds, double[] partials, double volume) {
        int n = (int) (SAMPLE_RATE * seconds);
        double[] wave = new double[n];
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double v = 0;
            for (int k = 0; k < partials.length; k++) {
                v += Math.sin(2 * Math.PI * partials[k] * t) * Math.exp(-t * (9 + k * 6)) / (k + 1);
            }
            wave[i] = v * Math.min(1, t * 400);
        }
        return toPcm(wave, volume);
    }

    private static byte[] chain() {
        int n = (int) (SAMPLE_RATE * 0.3);
        double[] wave = new double[n];
        Random random = new Random(29);
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double v = 0;
            for (int k = 0; k < 6; k++) {
                double ct = t - k * 0.045;
                if (ct > 0) {
                    v += Math.sin(2 * Math.PI * (2200 + k * 170) * ct) * Math.exp(-ct * 60) * 0.5;
                }
            }
            wave[i] = v + (random.nextDouble() * 2 - 1) * 0.08 * Math.sin(Math.PI * t / 0.3);
        }
        return toPcm(wave, 0.35);
    }

    private static byte[] crossbow() {
        int n = (int) (SAMPLE_RATE * 0.25);
        double[] wave = new double[n];
        Random noise = new Random(41);
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double twang = Math.sin(2 * Math.PI * (330 - 120 * t) * t) * Math.exp(-t * 14);
            double snap = (noise.nextDouble() * 2 - 1) * Math.exp(-t * 120);
            wave[i] = twang * 0.7 + snap * 0.5;
        }
        return toPcm(wave, 0.45);
    }

    private static byte[] rising() {
        int n = (int) (SAMPLE_RATE * 0.35);
        double[] wave = new double[n];
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            phase += 2 * Math.PI * (880 + 900 * t) / SAMPLE_RATE;
            wave[i] = Math.sin(phase) * Math.exp(-t * 7) * Math.min(1, t * 200);
        }
        return toPcm(wave, 0.3);
    }

    private static byte[] keeperPhase() {
        int n = (int) (SAMPLE_RATE * 1.2);
        double[] wave = new double[n];
        Random noise = new Random(7);
        double rumblePhase = 0;
        double tonePhase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double rumbleEnv = Math.exp(-t * 3.0) * Math.min(1, t * 40);
            rumblePhase += 2 * Math.PI * (52 - 12 * t) / SAMPLE_RATE;
            double rumble = (Math.sin(rumblePhase) + 0.35 * Math.sin(rumblePhase * 2.01)) * 0.55
                    + (noise.nextDouble() * 2 - 1) * 0.12;
            double toneFreq = 240 * Math.pow(0.5, t / 0.9) * (1 + 0.012 * Math.sin(t * 2 * Math.PI * 6));
            tonePhase += 2 * Math.PI * toneFreq / SAMPLE_RATE;
            double toneEnv = Math.exp(-t * 2.2) * Math.min(1, t * 20);
            double tone = Math.signum(Math.sin(tonePhase)) * 0.12 + Math.sin(tonePhase) * 0.25;
            double chimeEnv = t > 0.05 ? Math.exp(-(t - 0.05) * 4.5) : 0;
            double chime = (Math.sin(2 * Math.PI * 659 * t) + 0.6 * Math.sin(2 * Math.PI * 987 * t)) * 0.14;
            wave[i] = rumble * rumbleEnv + tone * toneEnv + chime * chimeEnv;
        }
        return toPcm(wave, 0.8);
    }

    private static byte[] postureBreak() {
        int n = (int) (SAMPLE_RATE * 0.45);
        double[] wave = new double[n];
        Random noise = new Random(31);
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double crack = noise.nextDouble() * 2 - 1;
            double thump = Math.sin(2 * Math.PI * (110 - 60 * t) * t);
            wave[i] = (crack * Math.exp(-t * 30) * 0.7 + thump * Math.exp(-t * 7)) * 0.6;
        }
        return toPcm(wave, 0.7);
    }

    private static byte[] levelUp() {
        int n = (int) (SAMPLE_RATE * 0.7);
        double[] wave = new double[n];
        double[] notes = {523.25, 659.25, 783.99, 1046.50};
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double v = 0;
            for (int k = 0; k < notes.length; k++) {
                double tk = t - k * 0.09;
                if (tk > 0) {
                    v += Math.sin(2 * Math.PI * notes[k] * tk) * Math.exp(-tk * 5) * Math.min(1, tk * 120);
                }
            }
            wave[i] = v * 0.35;
        }
        return toPcm(wave, 0.45);
    }

    private static byte[] notice() {
        int n = (int) (SAMPLE_RATE * 0.42);
        double[] wave = new double[n];
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double first = t < 0.16 ? Math.sin(2 * Math.PI * 523.25 * t) * Math.exp(-t * 14) : 0;
            double t2 = t - 0.14;
            double second = t2 > 0 ? Math.sin(2 * Math.PI * 783.99 * t2) * Math.exp(-t2 * 9) * Math.min(1, t2 * 80) : 0;
            wave[i] = (first + second) * 0.5;
        }
        return toPcm(wave, 0.45);
    }

    private static byte[] sanctuaryTheme() {
        int n = (int) (SAMPLE_RATE * 6.0);
        double[] wave = new double[n];
        double[] pad = {220.00, 261.63, 329.63};          // Lá menor
        double[] arp = {440.00, 523.25, 659.25, 587.33, 523.25, 493.88, 440.00};
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double env = Math.min(1, t / 1.5) * Math.min(1, (6.0 - t) / 2.0);
            double v = 0;
            for (double f : pad) {
                v += Math.sin(2 * Math.PI * f * t) * 0.22 + Math.sin(2 * Math.PI * f * 2.003 * t) * 0.04;
            }
            int note = (int) (t / 0.6);
            if (note < arp.length) {
                double nt = t - note * 0.6;
                v += Math.sin(2 * Math.PI * arp[note] * t) * Math.exp(-nt * 3.5) * 0.35;
            }
            wave[i] = v * env;
        }
        return toPcm(wave, 0.35);
    }

    private static byte[] forge() {
        int n = (int) (SAMPLE_RATE * 0.9);
        double[] wave = new double[n];
        double[] partials = {820, 1340, 2110, 2950};
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double v = 0;
            for (double hit : new double[]{0, 0.38}) {
                double ht = t - hit;
                if (ht < 0) {
                    continue;
                }
                for (int k = 0; k < partials.length; k++) {
                    v += Math.sin(2 * Math.PI * partials[k] * ht) * Math.exp(-ht * (6 + k * 3)) / (k + 1);
                }
            }
            wave[i] = v;
        }
        return toPcm(wave, 0.45);
    }

    private static byte[] cauldron() {
        int n = (int) (SAMPLE_RATE * 0.9);
        double[] wave = new double[n];
        Random random = new Random(3);
        double[] starts = new double[7];
        double[] freqs = new double[7];
        for (int k = 0; k < starts.length; k++) {
            starts[k] = random.nextDouble() * 0.6;
            freqs[k] = 180 + random.nextDouble() * 220;
        }
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double v = 0;
            for (int k = 0; k < starts.length; k++) {
                double bt = t - starts[k];
                if (bt > 0 && bt < 0.09) {
                    v += Math.sin(2 * Math.PI * freqs[k] * (1 + bt * 9) * bt) * Math.sin(Math.PI * bt / 0.09);
                }
            }
            double clink = t > 0.62 ? Math.sin(2 * Math.PI * 2637 * t) * Math.exp(-(t - 0.62) * 18) * 0.5 : 0;
            wave[i] = v * 0.6 + clink;
        }
        return toPcm(wave, 0.4);
    }

    private static byte[] crystals() {
        int n = (int) (SAMPLE_RATE * 1.1);
        double[] wave = new double[n];
        double[] notes = {1318.5, 1567.98, 1975.53};
        Random random = new Random(11);
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double v = 0;
            for (int k = 0; k < notes.length; k++) {
                double nt = t - k * 0.11;
                if (nt > 0) {
                    v += Math.sin(2 * Math.PI * notes[k] * nt) * Math.exp(-nt * 4) * 0.4;
                }
            }
            double page = t > 0.5 && t < 0.75 ? (random.nextDouble() * 2 - 1) * 0.12 * Math.sin(Math.PI * (t - 0.5) / 0.25)
                    : 0;
            wave[i] = v + page;
        }
        return toPcm(wave, 0.35);
    }

    private static byte[] coins() {
        int n = (int) (SAMPLE_RATE * 0.45);
        double[] wave = new double[n];
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            double v = 0;
            for (double[] c : new double[][]{{0, 2093}, {0.07, 2637}, {0.15, 3136}}) {
                double ct = t - c[0];
                if (ct > 0) {
                    v += Math.sin(2 * Math.PI * c[1] * ct) * Math.exp(-ct * 22);
                }
            }
            wave[i] = v;
        }
        return toPcm(wave, 0.35);
    }

    private static byte[] komodo() {
        int n = (int) (SAMPLE_RATE * 0.6);
        double[] wave = new double[n];
        Random random = new Random(5);
        double low = 0;
        for (int i = 0; i < n; i++) {
            double t = i / SAMPLE_RATE;
            low += ((random.nextDouble() * 2 - 1) - low) * 0.08; // ruído filtrado: sopro grave
            wave[i] = low * Math.sin(Math.PI * t / 0.6) + Math.sin(2 * Math.PI * 70 * t) * 0.05 * Math.sin(Math.PI * t / 0.6);
        }
        return toPcm(wave, 0.3);
    }

    /** Normaliza para o volume pedido, com entrada e saída suaves (sem estalos). */
    private static byte[] toPcm(double[] wave, double volume) {
        double peak = 1e-9;
        for (double v : wave) {
            peak = Math.max(peak, Math.abs(v));
        }
        int fade = (int) (SAMPLE_RATE * 0.01);
        byte[] out = new byte[wave.length * 2];
        for (int i = 0; i < wave.length; i++) {
            double edge = Math.min(1, Math.min(i, wave.length - 1 - i) / (double) fade);
            int value = (int) Math.round(wave[i] / peak * volume * edge * Short.MAX_VALUE);
            out[i * 2] = (byte) value;
            out[i * 2 + 1] = (byte) (value >> 8);
        }
        return out;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public int getRequested() {
        return requested;
    }

    public int getPlayed() {
        return played;
    }
}
