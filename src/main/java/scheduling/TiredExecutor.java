package scheduling;

import java.util.Random;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;

public class TiredExecutor {

    private final TiredThread[] workers;
    private final PriorityBlockingQueue<TiredThread> idleMinHeap = new PriorityBlockingQueue<>();
    private final AtomicInteger inFlight = new AtomicInteger(0);

    public TiredExecutor(int numThreads) {
        // TODO
        workers = new TiredThread[numThreads];
        Random rand = new Random();
        for (int i = 0; i < numThreads; i++) {
            double fatigueFactor = 0.5 + rand.nextDouble(); // Random fatigue factor between 0.5 and 1.5
            TiredThread worker = new TiredThread(i, fatigueFactor);
            workers[i] = worker;
            idleMinHeap.add(worker);
            worker.start();
        }
    }

    public void submit(Runnable task) {
        // TODO
        if (task == null) {
            throw new IllegalArgumentException("Task cannot be null");
        }
        final TiredThread worker;
        try {
            worker = idleMinHeap.take();  // block until an idle worker is available
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Thread interrupted while waiting for an idle worker", e);
        }
        inFlight.incrementAndGet();
        Runnable wrappedTask = () -> { // wrap task to update inFlight and idleMinHeap
            long startTime = System.nanoTime();
            worker.addTimeIdle(startTime - worker.getIdleStartTime());
            try {
                task.run();
            } finally {
                // update worker stats
                long endTime = System.nanoTime();
                worker.addTimeUsed(endTime - startTime);
                worker.setIdleStartTime(endTime);
                worker.setBusy(false);

                idleMinHeap.add(worker);

                synchronized (this) {
                    if (inFlight.decrementAndGet() == 0) {
                        this.notifyAll();
                    }
                }
            }
        };
        try {
            worker.newTask(wrappedTask);
        } catch (RuntimeException e) { // in case worker rejects task
            idleMinHeap.add(worker);

            synchronized (this) {
                if (inFlight.decrementAndGet() == 0) {
                    this.notifyAll();
                }
            }
            throw e;
        }
    }

    public void submitAll(Iterable<Runnable> tasks) {
        // TODO: submit tasks one by one and wait until all finish
        if (tasks == null) {
            throw new IllegalArgumentException("Tasks cannot be null");
        }
        for (Runnable task : tasks) { // submit each task
            submit(task);
        }
        synchronized (this) { // wait for all tasks to finish
            while (inFlight.get() != 0) {
                try {
                    this.wait();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Thread interrupted while waiting for tasks to finish", e);
                }
            }
        }
    }

    public void shutdown() throws InterruptedException {
        // TODO
        synchronized (this) { // wait for all tasks to finish
            while (inFlight.get() != 0) {
                this.wait();
            }
        }
        // signal all workers to shut down
        for (TiredThread worker : workers) {
            worker.shutdown();
        }
        // wait for all workers to terminate
        for (TiredThread worker : workers) {
            worker.join();
        }
    }

    public synchronized String getWorkerReport() {
        // TODO: return readable statistics for each worker
        double sumFatigue = 0.0;
        double[] fatigues = new double[workers.length];

        StringBuilder sb = new StringBuilder();
        for (TiredThread w : workers) {
            double fatigue = w.getFatigue();

            sb.append("Worker ")
                    .append(w.getWorkerId())
                    .append(" [").append(w.getName()).append("]")
                    .append(" busy=").append(w.isBusy())
                    .append(" used(ns)=").append(w.getTimeUsed())
                    .append(" idle(ns)=").append(w.getTimeIdle())
                    .append(" fatigue=").append(fatigue)
                    .append('\n');

            sumFatigue += fatigue;
            fatigues[w.getWorkerId()] = fatigue;
        }
        double avgFatigue = sumFatigue / workers.length;
        double deviationSum = 0.0;
        for (double fatigue : fatigues) {
            double diff = fatigue - avgFatigue;
            deviationSum += diff * diff;
        }
        sb.append("fairness=").append(deviationSum).append('\n');
        return sb.toString();
    }
}

