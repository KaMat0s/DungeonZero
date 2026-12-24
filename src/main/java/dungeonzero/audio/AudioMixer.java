package dungeonzero.audio;

/**
 * Mistura da música: a trilha atual, a anterior durante a transição (crossfade), ganhos por camada suavizados (sem
 * estalos) e o volume da música com curva quadrática. Limitador suave (tanh) no fim. Só faz contas: quem escreve na
 * saída de áudio é o {@link MusicManager}.
 * <p>
 * Os alvos são escritos pela linha do jogo e lidos pela de áudio: os campos alvo são {@code volatile}; o restante
 * é usado só dentro de {@link #render}.
 */
public final class AudioMixer {

    /** Segundos de transição entre trilhas e de suavização das camadas. */
    public static final double CROSSFADE_SECONDS = 2.0;
    public static final double LAYER_SECONDS = 0.8;

    private final double sampleRate;
    private volatile MusicTrack pendingTrack;
    private volatile double[] targetLayers = {0, 0, 0, 0, 0};
    private volatile double volume = 0.7;
    /** Volume do ambiente (vento, vapor), separado da música (1.4). */
    private volatile double ambience = 0.49;
    private MusicTrack current;
    private MusicTrack previous;
    private double fade = 1;
    private final double[] layers = new double[MusicTrack.LAYERS];
    private float[] scratch = new float[0];
    private float peak;

    public AudioMixer(double sampleRate) {
        this.sampleRate = sampleRate;
    }

    /** Troca de trilha (com transição). Null = silêncio. */
    /** Trilha atual (ou {@code null}). */
    public MusicTrack getTrack() {
        return current;
    }

    /** A trilha que vai tocar: a pedida e ainda não assumida pela linha de áudio, ou a atual. */
    public MusicTrack getLatestTrack() {
        MusicTrack pending = pendingTrack;
        return pending != null ? pending : current;
    }

    public void setTrack(MusicTrack track) {
        pendingTrack = track;
    }

    public void setLayers(double[] gains) {
        targetLayers = gains.clone();
    }

    /** Volume do ambiente (0–100), curva quadrática. */
    public void setAmbienceVolume(int volume0to100) {
        double v = Math.max(0, Math.min(100, volume0to100)) / 100.0;
        ambience = v * v;
    }

    /** Volume da música (0–100), com curva quadrática como os efeitos. */
    public void setVolume(int volume0to100) {
        double v = Math.max(0, Math.min(100, volume0to100)) / 100.0;
        volume = v * v;
    }

    public MusicTrack getCurrent() {
        return current;
    }

    /** Maior amplitude já produzida (testes: sem saturação). */
    public float getPeak() {
        return peak;
    }

    private float[] monoR = new float[0];

    /** Mono (testes): média dos dois canais. */
    public void render(float[] out, int n) {
        if (monoR.length < n) {
            monoR = new float[n];
        }
        render(out, monoR, n);
        for (int i = 0; i < n; i++) {
            out[i] = (out[i] + monoR[i]) * 0.5f;
        }
    }

    /** Calcula {@code n} amostras estéreo (−1 a 1) em {@code left} e {@code right} (1.4: 44,1 kHz estéreo). */
    public void render(float[] out, float[] right, int n) {
        MusicTrack next = pendingTrack;
        if (next != current && next != previous) {
            previous = current;
            current = next;
            fade = previous == null ? 1 : 0;
        }
        if (scratch.length < n) {
            scratch = new float[n];
        }
        java.util.Arrays.fill(out, 0, n, 0f);
        java.util.Arrays.fill(right, 0, n, 0f);
        double[] target = targetLayers;
        double layerStep = 1.0 / (LAYER_SECONDS * sampleRate);
        double fadeStep = 1.0 / (CROSSFADE_SECONDS * sampleRate);
        double vol = volume;
        // o ambiente sai pelo mesmo limitador da música: o ganho dentro da trilha compensa o volume da música
        double amb = vol > 1e-6 ? Math.min(4, ambience / vol) : 0;
        // Ganhos andam por bloco (blocos curtos: 256 amostras ≈ 12 ms), sem degrau audível.
        int block = 256;
        for (int start = 0; start < n; start += block) {
            int len = Math.min(block, n - start);
            for (int l = 0; l < layers.length; l++) {
                double d = target[l] - layers[l];
                double stepMax = layerStep * len;
                layers[l] += Math.max(-stepMax, Math.min(stepMax, d));
            }
            double fadeBefore = fade;
            fade = Math.min(1, fade + fadeStep * len);
            if (current != null) {
                current.render(out, right, start, len, layers, smooth(0.5 * (fadeBefore + fade)), amb);
            }
            if (previous != null) {
                if (fade >= 1) {
                    previous = null;
                } else {
                    previous.render(out, right, start, len, layers, smooth(1 - 0.5 * (fadeBefore + fade)), amb);
                }
            }
        }
        for (int i = 0; i < n; i++) {
            // limitador suave por canal (tanh): nunca passa de ±1, sem estalo de corte seco
            float a = (float) Math.tanh(out[i] * 1.2 * vol);
            float b = (float) Math.tanh(right[i] * 1.2 * vol);
            out[i] = a;
            right[i] = b;
            peak = Math.max(peak, Math.max(Math.abs(a), Math.abs(b)));
        }
    }

    private static double smooth(double x) {
        double c = Math.max(0, Math.min(1, x));
        return c * c * (3 - 2 * c);
    }
}
