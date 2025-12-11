package locks;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Randomized Wait-Free TryLock (Figure 8.5)
 * 
 * Key idea: Processes HELP each other complete tasks.
 * If thread A holds the lock and sleeps, thread B will
 * run A's task to make progress.
 * 
 * Uses:
 * - FADD object F for contention tracking
 * - Register W for task announcement  
 * - CAS object C for current task + sequence number
 * 
 * Backoff function f(x) = 7x log²(x+1) minimizes
 * the probability of W overwrites (Claim 8.27).
 */
public class TryLock {
    // FADD object - tracks number of active processes
    private final AtomicInteger F = new AtomicInteger(1);
    
    // Register W - holds the "announced" task
    private final AtomicReference<Runnable> W = new AtomicReference<>(null);
    
    // CAS object C - holds (current_task, sequence_number)
    private final AtomicReference<LockState> C;

    // Dummy empty task
    private final Runnable T0 = () -> {};

    private static class LockState {
        final Runnable task;
        final int seq;
        
        LockState(Runnable t, int s) {
            this.task = t;
            this.seq = s;
        }
    }

    public TryLock() {
        this.C = new AtomicReference<>(new LockState(T0, 0));
    }

    /**
     * Backoff probability function.
     * f(x) = 7x log²(x+1)
     * 
     * Returns probability = 1/f(x)
     * Sum_{i=1}^∞ 1/f(i) < 1/2 (Claim 8.27)
     */
    private double backoffProbability(int x) {
        if (x <= 0) return 1.0;
        double logTerm = Math.log(x + 1) / Math.log(2); // log base 2
        return 1.0 / (7.0 * x * logTerm * logTerm);
    }

    /**
     * Try to execute a task.
     * 
     * Either:
     * - Your task runs (you or a helper executes it)
     * - You help someone else's task run
     * 
     * Progress is guaranteed even if threads sleep!
     * 
     * @param myTask The task (idempotent thunk) to execute
     * @return true if myTask was likely executed
     */
    public boolean tryLock(Runnable myTask) {
        // Line 1: x ← F.FADD(1)
        int x = F.getAndIncrement();

        // Line 2: With probability 1/f(x): W.write(T)
        if (ThreadLocalRandom.current().nextDouble() < backoffProbability(x)) {
            W.set(myTask);
        }

        // Lines 3-7: Execute 3 iterations of helping loop
        for (int k = 0; k < 3; k++) {
            // Line 4: (τ, seq) ← C.read()
            LockState currentC = C.get();
            
            // Line 5: Execute thunk τ (HELP the current task!)
            if (currentC.task != null) {
                try {
                    currentC.task.run();
                } catch (Exception e) {
                    // Ignore - idempotent tasks should handle this
                }
            }

            // Line 6: w ← W.read()
            Runnable w = W.get();
            if (w == null) w = T0;

            // Line 7: C.CAS((τ, seq), (w, seq + 1))
            // Try to install the announced task
            C.compareAndSet(currentC, new LockState(w, currentC.seq + 1));
        }

        // Line 8: F.FADD(-1)
        F.getAndDecrement();

        // Check if our task is currently in C
        return C.get().task == myTask;
    }
}
