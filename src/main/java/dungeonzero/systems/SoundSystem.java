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
        KOMODO
    }

    public static final float SAMPLE_RATE = 22_050f;
    private static final AudioFormat FORMAT = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);

    private final Map<Sound, byte[]> samples = new EnumMap<>(Sound.class);
    private boolean enabled;
    private int requested;
    private int played;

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
        if (!enabled) {
            return false;
        }
        byte[] data = samples.get(sound);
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
        };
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
