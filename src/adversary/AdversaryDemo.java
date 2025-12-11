package adversary;

import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/**
 * Adversary Demonstration (Section 8.6)
 * 
 * This demonstrates a PROFOUND result from the chapter:
 * 
 * "If we replace atomic objects with linearizable ones in a randomized algorithm,
 *  the adversary may become MORE POWERFUL."
 * 
 * The example shows that with an ATOMIC snapshot, the adversary can achieve
 * expected value 2, but with a LINEARIZABLE snapshot, it can achieve expected
 * value 3 (or higher).
 * 
 * This is a key insight for distributed systems design!
 */
public class AdversaryDemo {

    /**
     * The scenario from Section 8.6:
     * 
     * Process p1: scan()
     * Process p2: update(-4), coin_flip (choose c ∈ {-8, 8}), update(c)
     * Process p3: update(-2)
     * 
     * Initially all slots = 0.
     * S = sum of values returned by p1's scan().
     * 
     * Adversary goal: MAXIMIZE expected value of S.
     */
    
    // =====================================================================
    // ATOMIC SNAPSHOT SIMULATION
    // =====================================================================
    
    /**
     * With atomic operations, the adversary's best strategy achieves E[S] = 2.
     * 
     * Strategy:
     * 1. p2: update(-4)
     * 2. p2: coin flip → c
     * 3. If c = -8: schedule p1's scan immediately → S = -4
     *    If c = +8: p2: update(8), then p1: scan → S = 8
     * 
     * E[S] = 0.5 * (-4) + 0.5 * (8) = 2
     */
    public static double atomicAdversaryExpectation() {
        // Simulate many runs
        int trials = 100000;
        long totalSum = 0;
        
        for (int t = 0; t < trials; t++) {
            // Atomic state: instant visibility
            int slot1 = 0, slot2 = 0, slot3 = 0;
            
            // Step 1: p2 updates
            slot2 = -4;
            
            // Step 2: Coin flip
            int c = ThreadLocalRandom.current().nextBoolean() ? 8 : -8;
            
            // Step 3: Adversary chooses schedule based on c
            int S;
            if (c == -8) {
                // Scan BEFORE p2 commits the bad value
                S = slot1 + slot2 + slot3; // = -4
            } else {
                // Let p2 commit the good value first
                slot2 = c; // = 8
                S = slot1 + slot2 + slot3; // = 8
            }
            
            totalSum += S;
        }
        
        return (double) totalSum / trials;
    }
    
    // =====================================================================
    // LINEARIZABLE (but non-atomic) SNAPSHOT SIMULATION
    // =====================================================================
    
    /**
     * With a linearizable (obstruction-free) snapshot, the adversary achieves E[S] ≈ 3.
     * 
     * The snapshot implementation:
     * - scan() repeatedly calls collect() until two consecutive views match.
     * - This creates a GAP the adversary can exploit!
     * 
     * Strategy:
     * 1. p1: invoke scan(), first collect() returns (0,0,0)
     * 2. p1: start second collect(), reads R[1]=0, R[2]=0
     * 3. p2: update(-4)
     * 4. p2: coin flip → c
     * 5. If c = -8: p1 finishes collect (reads R[3]=0), gets (0,0,0), returns S=0
     *    If c = +8: p2: update(8), p3: update(-2), 
     *               p1 reads R[3]=-2, collect returns (0,0,-2) ≠ (0,0,0)
     *               p1 does third collect: (0,8,-2), fourth: (0,8,-2)
     *               p1 returns S = 6
     * 
     * E[S] = 0.5 * 0 + 0.5 * 6 = 3
     */
    public static double linearizableAdversaryExpectation() {
        int trials = 100000;
        long totalSum = 0;
        
        for (int t = 0; t < trials; t++) {
            // Simulate the linearizable snapshot with adversarial scheduling
            LinearizableSnapshot snapshot = new LinearizableSnapshot(3);
            
            // Adversary interleaves operations optimally
            int S = adversarialExecution(snapshot);
            totalSum += S;
        }
        
        return (double) totalSum / trials;
    }
    
    /**
     * Simulates the adversary's optimal schedule from Section 8.6.
     */
    private static int adversarialExecution(LinearizableSnapshot snap) {
        // Phase 1: p1 starts scan, does first collect
        int[] collect1 = {0, 0, 0}; // First collect sees initial state
        
        // Phase 2: p1 starts second collect, reads R[0] and R[1]
        int read0 = 0;  // p1 reads R[0] = 0
        int read1 = 0;  // p1 reads R[1] = 0
        
        // Phase 3: p2 updates slot 2 (index 1) to -4
        snap.update(1, -4);
        
        // Phase 4: p2 flips coin
        int c = ThreadLocalRandom.current().nextBoolean() ? 8 : -8;
        
        if (c == -8) {
            // Adversary lets p1 finish quickly - reads old value
            int read2 = 0; // p1 reads R[2] = 0 (p3 hasn't moved)
            int[] collect2 = {read0, read1, read2}; // = (0, 0, 0)
            
            // collect2 == collect1, so p1 returns!
            return read0 + read1 + read2; // S = 0
            
        } else {
            // c = +8: Adversary maximizes S
            
            // p2 updates slot 2 to 8
            snap.update(1, c);
            
            // p3 updates slot 3 (index 2) to -2
            snap.update(2, -2);
            
            // NOW p1 reads R[2]
            int read2 = -2;
            int[] collect2 = {read0, read1, read2}; // = (0, 0, -2)
            
            // collect2 ≠ collect1, so p1 must retry!
            
            // p1 does third and fourth collects, both see (0, 8, -2)
            // (stable now that all writes are done)
            return 0 + 8 + (-2); // S = 6
        }
    }
    
    /**
     * Simple linearizable snapshot for demonstration.
     */
    private static class LinearizableSnapshot {
        private final AtomicIntegerArray slots;
        
        LinearizableSnapshot(int n) {
            this.slots = new AtomicIntegerArray(n);
        }
        
        void update(int i, int value) {
            slots.set(i, value);
        }
        
        int[] scan() {
            int[] prev = collect();
            while (true) {
                int[] curr = collect();
                if (java.util.Arrays.equals(prev, curr)) {
                    return curr;
                }
                prev = curr;
            }
        }
        
        private int[] collect() {
            int[] result = new int[slots.length()];
            for (int i = 0; i < slots.length(); i++) {
                result[i] = slots.get(i);
            }
            return result;
        }
    }
    
    // =====================================================================
    // DEMONSTRATION
    // =====================================================================
    
    public static void runDemo() {
        System.out.println("═══════════════════════════════════════════════════════════════");
        System.out.println("   ADVERSARY POWER DEMONSTRATION (Section 8.6)");
        System.out.println("═══════════════════════════════════════════════════════════════");
        System.out.println();
        System.out.println("Scenario: Adversary tries to maximize E[S] where S = sum of scan()");
        System.out.println();
        
        double atomicE = atomicAdversaryExpectation();
        double linearizableE = linearizableAdversaryExpectation();
        
        System.out.println("┌─────────────────────────────────────────────────────────────┐");
        System.out.printf("│  ATOMIC snapshot:        E[S] = %.2f                        │%n", atomicE);
        System.out.printf("│  LINEARIZABLE snapshot:  E[S] = %.2f                        │%n", linearizableE);
        System.out.println("├─────────────────────────────────────────────────────────────┤");
        System.out.printf("│  Adversary advantage: +%.2f (%.0f%% more powerful!)           │%n", 
            linearizableE - atomicE, 
            100 * (linearizableE - atomicE) / atomicE);
        System.out.println("└─────────────────────────────────────────────────────────────┘");
        System.out.println();
        System.out.println("KEY INSIGHT: Linearizability is NOT equivalent to atomicity");
        System.out.println("             for RANDOMIZED algorithms!");
        System.out.println();
        System.out.println("The adversary exploits the 'gap' between when a linearizable");
        System.out.println("snapshot reads registers vs when it returns.");
    }
    
    public static void main(String[] args) {
        runDemo();
    }
}
