package dungeonzero.core;

import dungeonzero.utils.GameConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameLoopTest {

    @Test
    @DisplayName("Delta time é convertido para segundos e limitado")
    void clampDelta() {
        assertEquals(0, GameLoop.clampDelta(0), 1e-12);
        assertEquals(0, GameLoop.clampDelta(-5), 1e-12);
        assertEquals(1 / 60.0, GameLoop.clampDelta(16_666_667L), 1e-6);
        assertEquals(GameConfig.MAX_DELTA_SECONDS, GameLoop.clampDelta(2_000_000_000L), 1e-12);
    }

    @Test
    @DisplayName("Loop executa update e render e para corretamente")
    void startsAndStops() throws InterruptedException {
        AtomicInteger updates = new AtomicInteger();
        AtomicInteger renders = new AtomicInteger();
        GameLoop loop = new GameLoop(dt -> updates.incrementAndGet(), renders::incrementAndGet, e -> { });
        loop.start();
        Thread.sleep(300);
        loop.stop();
        assertFalse(loop.isRunning());
        int afterStop = updates.get();
        assertTrue(afterStop >= 5, "Poucas atualizações: " + afterStop);
        assertEquals(afterStop, renders.get());
        Thread.sleep(100);
        assertEquals(afterStop, updates.get(), "Loop continuou após stop()");
    }

    @Test
    @DisplayName("Exceção no update interrompe o loop e é reportada")
    void errorStopsLoop() throws InterruptedException {
        AtomicReference<Throwable> reported = new AtomicReference<>();
        GameLoop loop = new GameLoop(dt -> {
            throw new IllegalStateException("falha simulada");
        }, () -> { }, reported::set);
        loop.start();
        Thread.sleep(150);
        assertNotNull(reported.get());
        assertFalse(loop.isRunning());
        loop.stop();
    }
}
