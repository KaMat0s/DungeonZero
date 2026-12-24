package dungeonzero.systems;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Mixer dos efeitos sonoros (1.4): uma única saída estéreo de 44,1 kHz e uma única thread de áudio para todos os
 * efeitos (antes, cada som abria uma linha própria). Faz a soma das vozes, o limitador suave no fim (nada passa de
 * ±1: sem estalo de saturação) e a prioridade: com as vozes ocupadas, um aviso (fase de chefe, aprendizado da
 * masmorra, quebra de postura) toma o lugar do som menos importante mais antigo; um golpe comum nunca toma o lugar
 * de um aviso.
 * <p>
 * O laço do jogo só põe pedidos numa fila sem bloqueio ({@link #submit}); a thread de áudio é quem copia, mistura e
 * escreve. Sem saída de áudio, {@link #start()} devolve falso e nada é aberto.
 */
public final class SfxMixer {

    public static final float RATE = 44_100f;
    public static final int MAX_VOICES = 12;
    private static final int BLOCK = 512;

    /** Prioridades: 1 golpes e acertos; 2 defesa (bloqueio, esquiva perfeita) e interface; 3 avisos. */
    public static final int LOW = 1;
    public static final int MID = 2;
    public static final int HIGH = 3;

    private record Request(float[] data, double gain, double pan, double pitch, int priority) {
    }

    private static final class Voice {
        float[] data;
        double pos;
        double step;
        double gl;
        double gr;
        int priority;
        long started;
    }

    private final ConcurrentLinkedQueue<Request> queue = new ConcurrentLinkedQueue<>();
    private final Voice[] voices = new Voice[MAX_VOICES];
    private volatile boolean running;
    private SourceDataLine line;
    private long clock;
    private volatile int active;
    private volatile int stolen;
    private volatile int dropped;
    private volatile float peak;

    public SfxMixer() {
        for (int i = 0; i < MAX_VOICES; i++) {
            voices[i] = new Voice();
        }
    }

    /** Abre a saída (uma vez). @return falso sem saída de áudio */
    public synchronized boolean start() {
        if (running) {
            return true;
        }
        try {
            AudioFormat format = new AudioFormat(RATE, 16, 2, true, false);
            line = AudioSystem.getSourceDataLine(format);
            line.open(format, BLOCK * 4 * 6);
            line.start();
        } catch (LineUnavailableException | IllegalArgumentException | SecurityException e) {
            line = null;
            return false;
        }
        running = true;
        Thread t = new Thread(this::loop, "dz-sfx");
        t.setDaemon(true);
        t.setPriority(Thread.NORM_PRIORITY + 1);
        t.start();
        return true;
    }

    public boolean isRunning() {
        return running;
    }

    /**
     * Pede um som (não bloqueia).
     *
     * @param data     amostras mono em 44,1 kHz (−1 a 1)
     * @param gain     ganho linear
     * @param pan      −1 (esquerda) a 1 (direita)
     * @param pitch    velocidade de leitura (1 = original; variação sutil dos golpes)
     * @param priority {@link #LOW}, {@link #MID} ou {@link #HIGH}
     */
    public void submit(float[] data, double gain, double pan, double pitch, int priority) {
        queue.add(new Request(data, gain, Math.max(-1, Math.min(1, pan)), pitch, priority));
    }

    /** Mistura {@code n} quadros estéreo em {@code left}/{@code right} (a thread de áudio e os testes). */
    void mix(float[] left, float[] right, int n) {
        Request r;
        while ((r = queue.poll()) != null) {
            assign(r);
        }
        java.util.Arrays.fill(left, 0, n, 0f);
        java.util.Arrays.fill(right, 0, n, 0f);
        int count = 0;
        for (Voice v : voices) {
            if (v.data == null) {
                continue;
            }
            count++;
            float[] d = v.data;
            for (int i = 0; i < n; i++) {
                int idx = (int) v.pos;
                if (idx + 1 >= d.length) {
                    v.data = null;
                    break;
                }
                double frac = v.pos - idx;
                double s = d[idx] + (d[idx + 1] - d[idx]) * frac;
                left[i] += (float) (s * v.gl);
                right[i] += (float) (s * v.gr);
                v.pos += v.step;
            }
        }
        active = count;
        float p = peak;
        for (int i = 0; i < n; i++) {
            left[i] = soft(left[i]);
            right[i] = soft(right[i]);
            p = Math.max(p, Math.max(Math.abs(left[i]), Math.abs(right[i])));
        }
        peak = p;
        clock += n;
    }

    /** Limitador suave: linear até 0,7; acima, curva que nunca chega a 1. */
    static float soft(float x) {
        float a = Math.abs(x);
        if (a <= 0.7f) {
            return x;
        }
        float over = (a - 0.7f) / 0.3f;
        float y = 0.7f + 0.3f * (float) Math.tanh(over);
        return Math.copySign(Math.min(0.999f, y), x);
    }

    private void assign(Request r) {
        Voice slot = null;
        for (Voice v : voices) {
            if (v.data == null) {
                slot = v;
                break;
            }
        }
        if (slot == null) {
            // tudo ocupado: rouba a voz de menor prioridade (a mais antiga) se ela não for mais importante
            for (Voice v : voices) {
                if (v.priority <= r.priority() && (slot == null || v.priority < slot.priority
                        || v.priority == slot.priority && v.started < slot.started)) {
                    slot = v;
                }
            }
            if (slot == null) {
                dropped++;
                return;
            }
            stolen++;
        }
        double a = (r.pan() + 1) * Math.PI / 4;
        slot.data = r.data();
        slot.pos = 0;
        slot.step = r.pitch();
        slot.gl = Math.cos(a) * r.gain() * Math.sqrt(2);
        slot.gr = Math.sin(a) * r.gain() * Math.sqrt(2);
        slot.priority = r.priority();
        slot.started = clock;
    }

    private void loop() {
        float[] l = new float[BLOCK];
        float[] r = new float[BLOCK];
        byte[] pcm = new byte[BLOCK * 4];
        try {
            while (running) {
                mix(l, r, BLOCK);
                for (int i = 0; i < BLOCK; i++) {
                    int a = Math.round(l[i] * 32000);
                    int b = Math.round(r[i] * 32000);
                    pcm[i * 4] = (byte) a;
                    pcm[i * 4 + 1] = (byte) (a >> 8);
                    pcm[i * 4 + 2] = (byte) b;
                    pcm[i * 4 + 3] = (byte) (b >> 8);
                }
                line.write(pcm, 0, pcm.length);
            }
        } catch (RuntimeException e) {
            running = false;
        }
    }

    public int getActive() {
        return active;
    }

    public int getStolen() {
        return stolen;
    }

    public int getDropped() {
        return dropped;
    }

    public float getPeak() {
        return peak;
    }

    public synchronized void stop() {
        running = false;
        if (line != null) {
            line.stop();
            line.close();
            line = null;
        }
    }
}
