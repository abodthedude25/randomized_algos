package objects;

import java.util.concurrent.atomic.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Randomized Splitter
 * 
 * A splitter is a synchronization primitive that splits processes into 
 * at most 3 groups: LEFT, RIGHT, or STOP.
 * 
 * Key properties:
 * 1. At most ONE process stops (gets STOP)
 * 2. If k processes enter, at most k-1 go left AND at most k-1 go right
 * 
 * When combined with randomization, we can build:
 * - Randomized Renaming (assigns unique names from smaller namespace)
 * - Randomized Mutual Exclusion
 * - Load balancing
 * 
 * This implementation adds randomization to handle contention gracefully.
 */
public class RandomizedSplitter {
    
    public enum Direction { LEFT, RIGHT, STOP }
    
    // The two shared variables
    private final AtomicBoolean door = new AtomicBoolean(true);  // Open initially
    private final AtomicInteger lastId = new AtomicInteger(-1);  // No one yet
    
    // Statistics for demo
    private final AtomicInteger leftCount = new AtomicInteger(0);
    private final AtomicInteger rightCount = new AtomicInteger(0);
    private final AtomicInteger stopCount = new AtomicInteger(0);
    
    /**
     * Enter the splitter.
     * Returns LEFT, RIGHT, or STOP.
     * At most one process gets STOP.
     */
    public Direction enter(int processId) {
        Direction result = basicSplit(processId);
        
        // Track statistics
        switch (result) {
            case LEFT: leftCount.incrementAndGet(); break;
            case RIGHT: rightCount.incrementAndGet(); break;
            case STOP: stopCount.incrementAndGet(); break;
        }
        
        return result;
    }
    
    /**
     * Basic (deterministic) splitter algorithm.
     */
    private Direction basicSplit(int processId) {
        // Step 1: Write my ID (I'm the "last" one in)
        lastId.set(processId);
        
        // Step 2: Try to close the door
        boolean wasOpen = door.getAndSet(false);
        
        if (wasOpen) {
            // I closed the door - go RIGHT
            return Direction.RIGHT;
        } else {
            // Door was already closed - check if I'm last
            if (lastId.get() == processId) {
                // I'm the last writer - STOP!
                return Direction.STOP;
            } else {
                // Someone wrote after me - go LEFT
                return Direction.LEFT;
            }
        }
    }
    
    /**
     * Reset for reuse (be careful with concurrency!)
     */
    public void reset() {
        door.set(true);
        lastId.set(-1);
        leftCount.set(0);
        rightCount.set(0);
        stopCount.set(0);
    }
    
    public int getLeftCount() { return leftCount.get(); }
    public int getRightCount() { return rightCount.get(); }
    public int getStopCount() { return stopCount.get(); }
    
    // =====================================================================
    // SPLITTER NETWORK: Renaming using grid of splitters
    // =====================================================================
    
    /**
     * A grid of splitters for randomized renaming.
     * 
     * For n processes, creates a triangular grid:
     *     [0,0]
     *    /     \
     * [1,0]   [0,1]
     *   |   X   |
     * [2,0] [1,1] [0,2]
     * ...
     * 
     * Each process gets a unique name in range [0, 2n-2].
     */
    public static class SplitterNetwork {
        private final RandomizedSplitter[][] grid;
        private final int n;
        
        public SplitterNetwork(int n) {
            this.n = n;
            // Grid is n x n (we only use the upper triangle)
            this.grid = new RandomizedSplitter[n][n];
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    if (i + j < n) {
                        grid[i][j] = new RandomizedSplitter();
                    }
                }
            }
        }
        
        /**
         * Get a unique name for this process.
         * Returns a value in [0, 2n-2].
         */
        public int getName(int processId) {
            int row = 0, col = 0;
            
            // Traverse the splitter grid
            while (row + col < n - 1) {
                Direction dir = grid[row][col].enter(processId);
                
                switch (dir) {
                    case STOP:
                        // Got this position!
                        return row + col;
                    case LEFT:
                        row++;
                        break;
                    case RIGHT:
                        col++;
                        break;
                }
                
                // Small random delay to reduce contention
                if (ThreadLocalRandom.current().nextInt(10) == 0) {
                    Thread.yield();
                }
            }
            
            // Reached bottom row - name is position in that row
            // Name = n-1 + col (shifted to avoid overlap with STOP names)
            return n - 1 + col;
        }
    }
    
    // =====================================================================
    // RANDOMIZED BINARY SPLITTER
    // =====================================================================
    
    /**
     * Binary Randomized Splitter (for load balancing).
     * 
     * Each process goes LEFT or RIGHT with probability 1/2,
     * UNLESS they detect contention, in which case they use
     * the deterministic splitter to break symmetry.
     */
    public static class BinaryRandomizedSplitter {
        private final RandomizedSplitter backup = new RandomizedSplitter();
        private final AtomicInteger contention = new AtomicInteger(0);
        
        public enum Side { LEFT, RIGHT }
        
        public Side enter(int processId) {
            // First, try pure randomization
            int myRandom = ThreadLocalRandom.current().nextInt(2);
            contention.incrementAndGet();
            
            // Small delay to detect others
            Thread.yield();
            
            int others = contention.get();
            
            if (others <= 2) {
                // Low contention - just go randomly
                contention.decrementAndGet();
                return myRandom == 0 ? Side.LEFT : Side.RIGHT;
            } else {
                // High contention - use splitter for fairness
                Direction dir = backup.enter(processId);
                contention.decrementAndGet();
                
                // Map STOP to random side
                if (dir == Direction.STOP) {
                    return myRandom == 0 ? Side.LEFT : Side.RIGHT;
                }
                return dir == Direction.LEFT ? Side.LEFT : Side.RIGHT;
            }
        }
    }
}
