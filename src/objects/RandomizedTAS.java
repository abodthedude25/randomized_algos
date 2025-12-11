package objects;

import election.PoisonPill;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Randomized Test-And-Set Implementation (Theorem 8.9)
 * 
 * From Chapter 8.3: "There is a randomized n-process test-and-set algorithm,
 * where each process performs at most O(log n) shared memory steps in expectation."
 * 
 * Uses a Tournament Tree of 2-process Poison Pill objects.
 * The first process to win the root becomes the TAS winner.
 */
public class RandomizedTAS {
    
    // Tournament tree of 2-process leader election matches
    private final TwoProcessMatch[] tree;
    private final int numLeaves;
    private final AtomicBoolean decided = new AtomicBoolean(false);
    private volatile int winner = -1;
    
    public RandomizedTAS(int n) {
        // Build complete binary tree with n leaves
        this.numLeaves = Integer.highestOneBit(n - 1) << 1;
        if (this.numLeaves < n) throw new IllegalArgumentException();
        
        // Tree has (2 * numLeaves - 1) nodes, indexed 1 to 2*numLeaves-1
        // Internal nodes: 1 to numLeaves-1
        // Leaves: numLeaves to 2*numLeaves-1
        this.tree = new TwoProcessMatch[2 * numLeaves];
        for (int i = 1; i < tree.length; i++) {
            tree[i] = new TwoProcessMatch();
        }
    }
    
    /**
     * Test-And-Set operation.
     * Returns true for exactly ONE process (the winner).
     * All others return false.
     * Expected O(log n) steps per process.
     */
    public boolean tas(int processId) {
        // Quick check: if someone already won globally
        if (decided.get()) return false;
        
        int leaf = numLeaves + (processId % numLeaves);
        return climbTree(leaf, processId);
    }
    
    private boolean climbTree(int node, int pid) {
        if (node == 1) {
            // Reached the root - try to claim victory
            if (decided.compareAndSet(false, true)) {
                winner = pid;
                return true;
            }
            return false;
        }
        
        // Already decided? Exit early.
        if (decided.get()) return false;
        
        int parent = node / 2;
        int side = node % 2; // 0 = left child, 1 = right child
        
        // Play the 2-process match at parent node
        int result = tree[parent].compete(side);
        
        if (result == 1) {
            // WON this match - advance up the tree
            return climbTree(parent, pid);
        } else if (result == -1) {
            // LOST - eliminated from tournament
            return false;
        } else {
            // SURVIVED (rare) - retry this level
            // In expectation, takes O(1) retries (Theorem 8.8)
            return climbTree(node, pid);
        }
    }
    
    public int getWinner() { return winner; }
    
    /**
     * 2-Process Leader Election using Poison Pill
     * From Theorem 8.8: O(1) expected steps for 2 processes.
     * With ε = 1/2, probability both survive is ≤ 3/4.
     * Expected ~6 rounds until one wins.
     */
    private static class TwoProcessMatch {
        private static final int EMPTY = 0;
        private static final int POISONED = 1;
        private static final int DIE = 2;
        private static final int ANTIDOTE = 3;
        
        private final java.util.concurrent.atomic.AtomicIntegerArray R 
            = new java.util.concurrent.atomic.AtomicIntegerArray(2);
        
        // Round counter for fresh state each attempt
        private final AtomicBoolean matchDecided = new AtomicBoolean(false);
        
        /**
         * Returns: 1 = WIN, -1 = LOSE, 0 = SURVIVE (must retry)
         */
        int compete(int side) {
            // Reset for new round if needed (simplified)
            if (matchDecided.get()) return -1;
            
            double epsilon = 0.5; // Optimal for 2 processes
            
            // Step 1: Take poison pill
            R.set(side, POISONED);
            
            // Step 2: Check if opponent took antidote
            if (R.get(1 - side) == ANTIDOTE) {
                return -1; // LOSE
            }
            
            // Step 3: Randomly choose die or antidote
            boolean takeAntidote = Math.random() < epsilon;
            R.set(side, takeAntidote ? ANTIDOTE : DIE);
            
            // Step 4: Check opponent's state
            int opponentState = R.get(1 - side);
            
            if (!takeAntidote && (opponentState == POISONED || opponentState == ANTIDOTE)) {
                return -1; // LOSE - opponent still alive
            }
            
            if (takeAntidote && opponentState == EMPTY) {
                // WIN - solo with antidote
                if (matchDecided.compareAndSet(false, true)) {
                    return 1;
                }
                return -1;
            }
            
            if (takeAntidote && opponentState == DIE) {
                // WIN - opponent died
                if (matchDecided.compareAndSet(false, true)) {
                    return 1;
                }
                return -1;
            }
            
            // SURVIVE - both took antidote or race condition
            return 0;
        }
    }
}
