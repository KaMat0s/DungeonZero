package dungeonzero.core;

import dungeonzero.utils.GameConfig;

import java.util.function.Consumer;
import java.util.function.DoubleConsumer;

/**
 * Loop principal em uma única thread: atualiza com delta time e depois renderiza,
 * mirando {@link GameConfig#TARGET_FPS}. Centraliza toda a atualização (sem Timer por entidade).
 */
public final class GameLoop implements Runnable {

    private static final long NANOS_PER_SECOND = 1_000_000_000L;
    private static final long SLEEP_THRESHOLD_NANOS = 2_000_000L;

    private final DoubleConsumer update;
    private final Runnable render;
    private final Consumer<Throwable> errorHandler;
    private final long frameNanos;

    private volatile boolean running;
    private volatile int fps;
    /** Observador opcional de cada quadro (1.4.3): só a medição das builds de desenvolvimento; null no jogo. */
    private volatile FrameObserver observer;

    /** Recebe o intervalo desde o quadro anterior e o tempo gasto em atualizar + desenhar o quadro (ns). */
    public interface FrameObserver {
        void onFrame(long intervalNanos, long workNanos);
    }
    private Thread thread;

    public GameLoop(DoubleConsumer update, Runnable render, Consumer<Throwable> errorHandler) {
        this.update = update;
        this.render = render;
        this.errorHandler = errorHandler;
        this.frameNanos = NANOS_PER_SECOND / GameConfig.TARGET_FPS;
    }

    public synchronized void start() {
        if (running) {
            return;
        }
        running = true;
        thread = new Thread(this, "GameLoop");
        thread.start();
    }

    /** Interrompe o loop e aguarda a thread terminar (sem bloquear se chamado da própria thread). */
    public void stop() {
        Thread current;
        synchronized (this) {
            running = false;
            current = thread;
        }
        if (current != null && current != Thread.currentThread()) {
            try {
                current.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public boolean isRunning() {
        return running;
    }

    public int getFps() {
        return fps;
    }

    /** Liga a medição de quadros (null desliga). Não cria thread nem timer: roda dentro do próprio loop. */
    public void setFrameObserver(FrameObserver observer) {
        this.observer = observer;
    }

    /** Converte nanossegundos decorridos em segundos, limitado a [0, MAX_DELTA_SECONDS]. */
    public static double clampDelta(long elapsedNanos) {
        if (elapsedNanos <= 0) {
            return 0;
        }
        double seconds = elapsedNanos / (double) NANOS_PER_SECOND;
        return Math.min(seconds, GameConfig.MAX_DELTA_SECONDS);
    }

    @Override
    public void run() {
        long last = System.nanoTime();
        long fpsWindowStart = last;
        long previousStart = last;
        int frames = 0;
        while (running) {
            long frameStart = System.nanoTime();
            double delta = clampDelta(frameStart - last);
            last = frameStart;
            try {
                update.accept(delta);
                render.run();
            } catch (RuntimeException e) {
                running = false;
                errorHandler.accept(e);
                return;
            }
            FrameObserver o = observer;
            if (o != null) {
                o.onFrame(frameStart - previousStart, System.nanoTime() - frameStart);
            }
            previousStart = frameStart;
            frames++;
            if (frameStart - fpsWindowStart >= NANOS_PER_SECOND) {
                fps = frames;
                frames = 0;
                fpsWindowStart = frameStart;
            }
            waitForNextFrame(frameStart + frameNanos);
        }
    }

    private void waitForNextFrame(long deadline) {
        long remaining;
        while (running && (remaining = deadline - System.nanoTime()) > 0) {
            if (remaining > SLEEP_THRESHOLD_NANOS) {
                try {
                    Thread.sleep(1);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    running = false;
                }
            } else {
                Thread.onSpinWait();
            }
        }
    }
}
