package consensus;

import core.SharedCoin;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public class RandomizedConsensus {
    private final int n;
    private final SharedCoin coin;
    
    // Simulating the infinite array M[round][value]
    // Key: "round_value" (e.g. "1_0" or "5_1") -> Value: True/False
    private final ConcurrentHashMap<String, Boolean> M = new ConcurrentHashMap<>();

    public RandomizedConsensus(int n, SharedCoin coin) {
        this.n = n;
        this.coin = coin;
        // Initial state: M[0,0] = True, M[0,1] = True [cite: 1049]
        M.put("0_0", true);
        M.put("0_1", true);
    }

    public int decide(int processId, int myValue) {
        int i = 1; // Round number
        int opinion = myValue;

        while (true) {
            // 1. Write opinion
            M.put(i + "_" + opinion, true);

            // 2. Check if I am "Behind" (Opposite opinion in NEXT round?)
            if (M.getOrDefault((i + 1) + "_" + (1 - opinion), false)) {
                opinion = 1 - opinion; // Switch opinion
            }
            // 3. Check if I am "Tied" (Opposite opinion in CURRENT round?)
            else if (M.getOrDefault(i + "_" + (1 - opinion), false)) {
                // Flip the coin to decide new opinion
                opinion = coin.flip(processId);
            }
            // 4. Check if I am "Ahead" (Opposite opinion in PREV round?)
            else if (M.getOrDefault((i - 1) + "_" + (1 - opinion), false)) {
                // Someone else was recently valid, so I keep my opinion
            }
            else {
                // I am strictly ahead. I can decide!
                // (In a real implementation, we might return here, but
                // randomized algorithms usually require helping others converge)
                return opinion; 
            }
            
            // Move to next round
            i++;
            
            // Failsafe for simulation loop
            if (i > 1000) throw new RuntimeException("Did not converge (Coin too weak?)");
        }
    }
}