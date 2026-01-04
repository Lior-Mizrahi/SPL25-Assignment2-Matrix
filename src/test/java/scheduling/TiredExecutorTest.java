package scheduling;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class TiredExecutorTest {

    @Test
    void submit_null_throws() throws Exception {
        TiredExecutor ex = new TiredExecutor(1);

        assertThrows(IllegalArgumentException.class, () -> ex.submit(null));

        ex.shutdown();
    }

    @Test
    void submitAll_runsAllTasks() throws Exception {
        TiredExecutor ex = new TiredExecutor(2);

        AtomicInteger counter = new AtomicInteger(0);
        ex.submitAll(List.of(
                counter::incrementAndGet,
                counter::incrementAndGet,
                counter::incrementAndGet,
                counter::incrementAndGet
        ));

        assertEquals(4, counter.get());

        ex.shutdown();
    }

    @Test
    void shutdown_waitsForRunningTask() throws Exception {
        TiredExecutor ex = new TiredExecutor(1);

        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch finish = new CountDownLatch(1);

        ex.submit(() -> {
            started.countDown();
            try { finish.await(); } catch (InterruptedException ignored) {}
        });

        assertTrue(started.await(500, TimeUnit.MILLISECONDS));

        Thread shutdownThread = new Thread(() -> {
            try {
                ex.shutdown();
            } catch (InterruptedException e) {
                fail("shutdown interrupted");
            }
        });
        shutdownThread.start();

        // small nudge: shutdown should still be waiting
        Thread.sleep(50);
        assertTrue(shutdownThread.isAlive(), "shutdown should wait while task is running");

        finish.countDown();

        shutdownThread.join(2000);
        assertFalse(shutdownThread.isAlive(), "shutdown should finish after task completes");
    }

    @Test
    @Timeout(value = 5, unit = TimeUnit.SECONDS)
    void prefersLessFatiguedWorker_twoThreads() throws Exception {
        TiredExecutor ex = new TiredExecutor(2);

        try {
            // 1) Give worker 0 a big task so it becomes "more fatigued"
            ex.submit(() -> spinMs(200));
            ex.submitAll(List.of()); // wait until finished

            // 2) Next task should run on the other worker (worker 1), since it has ~0 fatigue
            AtomicInteger ranOn = new AtomicInteger(-1);
            CountDownLatch done = new CountDownLatch(1);

            ex.submit(() -> {
                ranOn.set(((TiredThread) Thread.currentThread()).getWorkerId());
                done.countDown();
            });

            assertTrue(done.await(1, TimeUnit.SECONDS), "Task did not finish in time");
            assertEquals(1, ranOn.get(),
                    "Expected task to run on worker 1 (less fatigued).\nReport:\n" + ex.getWorkerReport());
        } finally {
            ex.shutdown();
        }
    }

    private static void spinMs(long ms) {
        long end = System.nanoTime() + ms * 1_000_000L;
        while (System.nanoTime() < end) {
            // spin
        }
    }
}
