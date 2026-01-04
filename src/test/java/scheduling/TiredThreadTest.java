package scheduling;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class TiredThreadTest {

    @Test
    void newTask_null_throws() throws Exception {
        TiredThread w = new TiredThread(0, 1.0);
        w.start();

        assertThrows(IllegalArgumentException.class, () -> w.newTask(null));

        w.shutdown();
        w.join(1000);
    }

    @Test
    void shutdown_rejectsNewTasks() throws Exception {
        TiredThread w = new TiredThread(0, 1.0);
        w.start();

        w.shutdown();
        assertThrows(IllegalStateException.class, () -> w.newTask(() -> {}));

        w.join(1000);
    }

    @Test
    void newTask_rejectsWhenHandoffSlotFull() throws Exception {
        // DON'T start the thread yet
        TiredThread w = new TiredThread(0, 1.0);

        // Put first task into the 1-slot queue
        w.newTask(() -> {});

        // Queue is full, second offer must fail -> IllegalStateException
        assertThrows(IllegalStateException.class, () -> w.newTask(() -> {}));
    }

    @Test
    void run_executesTask() throws Exception {
        TiredThread w = new TiredThread(0, 1.0);
        w.start();

        CountDownLatch done = new CountDownLatch(1);
        w.newTask(done::countDown);

        assertTrue(done.await(500, TimeUnit.MILLISECONDS), "task should run");

        w.shutdown();
        w.join(1000);
    }
}
