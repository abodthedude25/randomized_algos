package election;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Poison Pill Algorithm (Figure 8.1)
 * 
 * A randomized leader election building block.
 * 
 * Properties (from Claims 8.3-8.7):
 * 1. Not all processes lose
 * 2. At most one process wins
 * 3. If solo, probability ≥ ε of winning
 * 4. Expected survivors ≤ εm + 1/ε - 1
 * 
 * For 2 processes with ε = 0.5:
 * - Probability both survive ≤ 3/4
 * - Expected ~4 rounds until one winner
 */
public class PoisonPill {
    // States: 0=Empty(⊥), 1=Poisoned, 2=Die, 3=Antidote
    private static final int EMPTY = 0;
    private static final int POISONED = 1;
    private static final int DIE = 2;
    private static final int ANTIDOTE = 3;
    
    private final AtomicInteger[] registers;
    private final int n;
    private final double epsilon;

    public PoisonPill(int n, double epsilon) {
        this.n = n;
        this.epsilon = epsilon;
        this.registers = new AtomicInteger[n];
        for (int i = 0; i < n; i++) {
            registers[i] = new AtomicInteger(EMPTY);
        }
    }

    /**
     * Execute the poison pill protocol.
     * 
     * @param pid Process ID (must be in [0, n-1])
     * @return -1 (Lose), 0 (Survive), 1 (Win)
     */
    public int enter(int pid) {
        // Line 1: Take poison
        registers[pid].set(POISONED);

        // Lines 2-3: Check if anyone has antidote
        for (int i = 0; i < n; i++) {
            if (registers[i].get() == ANTIDOTE) {
                return -1; // Lose
            }
        }

        // Lines 4-5: Choose fate randomly
        boolean chooseAntidote = ThreadLocalRandom.current().nextDouble() < epsilon;
        registers[pid].set(chooseAntidote ? ANTIDOTE : DIE);

        // Line 6: Read all registers
        int[] snapshot = new int[n];
        for (int i = 0; i < n; i++) {
            snapshot[i] = registers[i].get();
        }

        // Lines 7-8: If I died and someone else is alive, I lose
        if (!chooseAntidote) {
            for (int i = 0; i < n; i++) {
                if (i != pid && (snapshot[i] == POISONED || snapshot[i] == ANTIDOTE)) {
                    return -1; // Lose
                }
            }
        }

        // Lines 9-10: If I have antidote and no one else started, I win
        if (chooseAntidote) {
            boolean solo = true;
            for (int i = 0; i < n; i++) {
                if (i != pid && snapshot[i] != EMPTY) {
                    solo = false;
                    break;
                }
            }
            if (solo) {
                return 1; // Win!
            }
        }

        // Line 11: Survive (must try again)
        return 0;
    }
    
    /**
     * Reset for reuse (careful with concurrency!)
     */
    public void reset() {
        for (int i = 0; i < n; i++) {
            registers[i].set(EMPTY);
        }
    }
}
