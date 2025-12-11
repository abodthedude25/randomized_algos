package election;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Tournament Tree Leader Election
 * 
 * From Theorem 8.8: Using 2-process Poison Pill with ε = 0.5,
 * each match completes in O(1) expected steps.
 * 
 * With O(log n) rounds in the tournament, total expected
 * step complexity is O(log n) per process.
 */
public class TournamentTree {
    private final PoisonPill[] matches;
    private final int numLeaves;
    private final AtomicBoolean[] matchDecided;

    public TournamentTree(int n) {
        // Build complete binary tree
        this.numLeaves = Integer.highestOneBit(n - 1) << 1;
        int treeSize = 2 * numLeaves;
        
        // One PoisonPill per internal node
        this.matches = new PoisonPill[treeSize];
        this.matchDecided = new AtomicBoolean[treeSize];
        
        for (int i = 1; i < treeSize; i++) {
            // Each match is 2-process with ε = 0.5 (optimal for 2 players)
            matches[i] = new PoisonPill(2, 0.5);
            matchDecided[i] = new AtomicBoolean(false);
        }
    }

    /**
     * Try to become the leader.
     * 
     * @param pid Process ID
     * @return true if this process is elected leader
     */
    public boolean elect(int pid) {
        // Start at leaf position
        int node = numLeaves + (pid % numLeaves);
        
        while (node > 1) {
            int parent = node / 2;
            int side = node % 2; // 0 = left child, 1 = right child
            
            // Play the 2-process match
            int result = playMatch(parent, side);
            
            if (result == 1) {
                // Won this match - advance to parent
                node = parent;
            } else if (result == -1) {
                // Lost - eliminated
                return false;
            } else {
                // Survived (both took antidote) - retry
                // Reset and try again
                matches[parent].reset();
                try { Thread.sleep(1); } catch (Exception e) {}
            }
        }
        
        // Reached root and won all matches!
        return true;
    }
    
    private int playMatch(int matchId, int side) {
        // Retry loop for Poison Pill
        int maxRetries = 100;
        for (int retry = 0; retry < maxRetries; retry++) {
            if (matchDecided[matchId].get()) {
                return -1; // Someone else won this match
            }
            
            int result = matches[matchId].enter(side);
            
            if (result == 1) {
                // I won!
                matchDecided[matchId].set(true);
                return 1;
            } else if (result == -1) {
                return -1;
            }
            
            // Survived - small delay and retry
            matches[matchId].reset();
            try { Thread.sleep(1); } catch (Exception e) {}
        }
        
        return -1; // Timeout, treat as loss
    }
}
