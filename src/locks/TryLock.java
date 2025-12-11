package locks;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.ThreadLocalRandom;

public class TryLock {
    // Shared variables as defined in Figure 8.5
    private final AtomicInteger F = new AtomicInteger(1); // FADD Object
    private final AtomicReference<Runnable> W = new AtomicReference<>(null); // Register W
    private final AtomicReference<LockState> C; // CAS Object C

    // Helper class to store (Task, Seq) pair atomically
    private static class LockState {
        final Runnable task;
        final int seq;
        LockState(Runnable t, int s) { this.task = t; this.seq = s; }
    }

    // Dummy "empty" task
    private final Runnable T0 = () -> {};

    public TryLock() {
        this.C = new AtomicReference<>(new LockState(T0, 0));
    }

    // The Backoff function f(x) = 7x log^2(x+1)
    private double backoffProbability(int x) {
        if (x <= 0) return 1.0;
        return 1.0 / (7.0 * x * Math.pow(Math.log(x + 1), 2));
    }

    public boolean tryLock(Runnable myTask) {
        // Line 1: x <- F.FADD(1)
        int x = F.getAndIncrement();

        // Line 2: With prob 1/f(x): W.write(T)
        if (ThreadLocalRandom.current().nextDouble() < backoffProbability(x)) {
            W.set(myTask);
        }

        // Line 3: for k = 1...3 do
        for (int k = 0; k < 3; k++) {
            // Line 4: (tau, seq) <- C.read()
            LockState currentC = C.get();
            
            // Line 5: Execute thunk tau (Help the current task holder)
            if (currentC.task != null) {
                currentC.task.run();
            }

            // Line 6: w <- W.read()
            Runnable w = W.get();
            if (w == null) w = T0; // Safety if W is null

            // Line 7: C.CAS((tau, seq), (w, seq + 1))
            // We try to install 'w' (the task we just saw in W) as the new lock owner
            C.compareAndSet(currentC, new LockState(w, currentC.seq + 1));
        }

        // Line 8: F.FADD(-1)
        F.getAndDecrement();

        // Check if MY task was the one that finished?
        // In a real TryLock, we'd check if our task ran. 
        // For this demo, we return true if C holds our task (meaning we won or were helped).
        return C.get().task == myTask;
    }
}