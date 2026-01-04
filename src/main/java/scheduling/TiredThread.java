package scheduling;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

public class TiredThread extends Thread implements Comparable<TiredThread> {

    private static final Runnable POISON_PILL = () -> {}; // Special task to signal shutdown

    private final int id; // Worker index assigned by the executor
    private final double fatigueFactor; // Multiplier for fatigue calculation

    private final AtomicBoolean alive = new AtomicBoolean(true); // Indicates if the worker should keep running

    // Single-slot handoff queue; executor will put tasks here
    private final BlockingQueue<Runnable> handoff = new ArrayBlockingQueue<>(1);

    private final AtomicBoolean busy = new AtomicBoolean(false); // Indicates if the worker is currently executing a task

    private final AtomicLong timeUsed = new AtomicLong(0); // Total time spent executing tasks
    private final AtomicLong timeIdle = new AtomicLong(0); // Total time spent idle
    private final AtomicLong idleStartTime = new AtomicLong(0); // Timestamp when the worker became idle

    public TiredThread(int id, double fatigueFactor) {
        this.id = id;
        this.fatigueFactor = fatigueFactor;
        this.idleStartTime.set(System.nanoTime());
        setName(String.format("FF=%.2f", fatigueFactor));
    }

    public int getWorkerId() {
        return id;
    }

    public double getFatigue() {
        return fatigueFactor * timeUsed.get();
    }

    public boolean isBusy() {
        return busy.get();
    }

    public long getTimeUsed() {
        return timeUsed.get();
    }

    public void addTimeUsed(long delta) {
        timeUsed.addAndGet(delta);
    }

    public long getTimeIdle() {
        return timeIdle.get();
    }

    public long getIdleStartTime() {
        return idleStartTime.get();
    }

    public void addTimeIdle(long delta) {
        timeIdle.addAndGet(delta);
    }

    public void setIdleStartTime(long timestamp) {
        idleStartTime.set(timestamp);
    }

    public void setBusy(boolean status) {
        busy.set(status);
    }


    /**
     * Assign a task to this worker.
     * This method is non-blocking: if the worker is not ready to accept a task,
     * it throws IllegalStateException.
     */
    public void newTask(Runnable task) {
        // TODO
        if (task == null) {
            throw new IllegalArgumentException("Task cannot be null");
        }
        if (!alive.get()) {
            throw new IllegalStateException("Worker is shutting down and cannot accept new tasks");
        }
        if (!busy.compareAndSet(false, true)) {
            throw new IllegalStateException("Worker is already busy");
        }
        if (!handoff.offer(task)) {
            busy.set(false); // revert busy status if task cannot be handed off
            throw new IllegalStateException("Worker is not ready to accept a new task");
        }
    }

    /**
     * Request this worker to stop after finishing current task.
     * Inserts a poison pill so the worker wakes up and exits.
     */
    public void shutdown() {
        // TODO
        alive.set(false);
        try {
            handoff.put(POISON_PILL);  // blocking until the worker takes it
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void run() {
        // TODO
        while (true) {
            Runnable task;

            try {
                // Wait for a task
                task = handoff.take();
            } catch (InterruptedException e) {
                if (!alive.get()) {
                    break; // Exit if shutdown was requested
                } else {
                    continue; // Otherwise, keep waiting for tasks
                }
            }

            if (task == POISON_PILL) {
                break; // Exit on poison pill
            }

            // Execute the task
            task.run();  //should not throw exceptions, as they are handled by the executor

        }
    }

    @Override
    public int compareTo(TiredThread o) {
        // TODO
        int cmp = Double.compare(this.getFatigue(), o.getFatigue());
        if (cmp != 0) {
            return cmp;
        }
        return Integer.compare(this.id, o.id); // Tie-breaker by worker ID
    }
}