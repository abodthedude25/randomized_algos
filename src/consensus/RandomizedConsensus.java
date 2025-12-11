package consensus;

import core.SharedCoin;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Randomized Consensus Implementation (Figure 8.2)
 * 
 * From Theorem 8.15: If shared coins have agreement parameter δ,
 * this algorithm terminates in expected O(1/δ) rounds.
 * 
 * With the Strong Coin (δ ≈ 0.24), we get O(1) expected rounds!
 */
public class RandomizedConsensus {
    private final int n;
    private final SharedCoin coin;
    
    // Simulating the infinite 2D array M[round][value]
    // Key: "round_value" -> Value: Boolean
    private final ConcurrentHashMap<String, Boolean> M = new ConcurrentHashMap<>();

    public RandomizedConsensus(int n, SharedCoin coin) {
        this.n = n;
        this.coin = coin;
        // Initial state: M[0,0] = M[0,1] = True (sentinel values)
        M.put("0_0", true);
        M.put("0_1", true);
    }

    /**
     * Decide on a value.
     * 
     * @param processId The calling process's ID
     * @param myValue   The proposed value (0 or 1)
     * @return The decided value (same for all processes)
     */
    public int decide(int processId, int myValue) {
        int round = 1;
        int opinion = myValue;

        while (true) {
            // Step 1: Announce my opinion at this round
            M.put(round + "_" + opinion, true);

            // Step 2: Check relative position to opponents
            
            // Am I BEHIND? (Opponent already in next round)
            if (M.getOrDefault((round + 1) + "_" + (1 - opinion), false)) {
                opinion = 1 - opinion; // Switch to their opinion
            }
            // Am I TIED? (Opponent at same round)
            else if (M.getOrDefault(round + "_" + (1 - opinion), false)) {
                // Flip coin to break tie!
                opinion = coin.flip(processId);
            }
            // Am I ONE AHEAD? (Opponent at previous round)
            else if (M.getOrDefault((round - 1) + "_" + (1 - opinion), false)) {
                // Keep my opinion, but can't decide yet
            }
            // Am I TWO+ AHEAD? (No opponent visible nearby)
            else {
                // Safe to decide!
                return opinion; 
            }
            
            round++;
            
            // Safety bound (shouldn't be needed with good coin)
            if (round > 1000) {
                throw new RuntimeException("Consensus did not converge - check coin implementation");
            }
        }
    }
}
