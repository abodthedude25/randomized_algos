package election;

import java.util.concurrent.atomic.AtomicInteger;

public class TournamentTree {
    private final PoisonPill[] matches;
    private final int n;
    private final int leaves;

    public TournamentTree(int n) {
        this.n = n;
        // Calculate tree size. For N processes, we need ~N matches.
        // We simulate a perfect binary tree for simplicity.
        this.leaves = Integer.highestOneBit(n) * 2; 
        this.matches = new PoisonPill[leaves * 2];
        
        // Initialize all nodes with 2-process Poison Pill objects
        // Epsilon = 0.5 is good for 2-process matches
        for (int i = 0; i < matches.length; i++) {
            matches[i] = new PoisonPill(2, 0.5); 
        }
    }

    // Returns true if this process is elected the global leader
    public boolean elect(int pid) {
        int node = leaves + pid; // Start at leaf
        
        while (node > 1) {
            int parent = node / 2;
            int side = node % 2; // 0 (Left) or 1 (Right)
            
            // Play the match at the parent node
            // The argument 'side' acts as the local PID (0 or 1) for that match
            int result = matches[parent].enter(side);
            
            if (result == 1) {
                // WON: Advance to next level
                node = parent;
            } else if (result == -1) {
                // LOST: Drop out immediately
                return false;
            } else {
                // SURVIVE: In Poison Pill, 'Survive' means try again.
                // For this simplistic tree, we treat survive as a retry loop 
                // or just fail. To be robust, we'd loop here.
                // Let's loop for robustness:
                try { Thread.sleep(10); } catch (Exception e) {}
            }
        }
        
        // If we reached node 1 and won, we are the leader
        return true;
    }
}