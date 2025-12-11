package coins;

import core.SharedCoin;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Strong Shared Coin Implementation (Figure 8.3)
 * 
 * Uses a random walk to achieve constant agreement parameter δ > 0.24
 * regardless of the number of processes.
 * 
 * Key insight: If 50n² random ±1 votes are cast, the sum will deviate
 * past ±4n with probability > 0.24 (by Lemma 8.18).
 */
public class StrongSharedCoin implements SharedCoin {
    private final AtomicInteger[] count;
    private final AtomicInteger[] sum;
    private final int n;
    private final int threshold;

    public StrongSharedCoin(int n) {
        this.n = n;
        // From the analysis: threshold is 50*n^2 for δ > 0.24
        this.threshold = 50 * n * n; 
        
        this.count = new AtomicInteger[n];
        this.sum = new AtomicInteger[n];
        for (int i = 0; i < n; i++) {
            count[i] = new AtomicInteger(0);
            sum[i] = new AtomicInteger(0);
        }
    }

    @Override
    public int flip(int processId) {
        // 1. The Random Walk Voting Phase
        // Each process commits random +1/-1 votes until total count reaches threshold
        while (getTotalCount() < threshold) {
            int vote = ThreadLocalRandom.current().nextBoolean() ? 1 : -1;
            
            // Commit vote to my register
            count[processId].incrementAndGet();
            sum[processId].addAndGet(vote);
        }

        // 2. The Decision Phase
        // If total drift is positive, return 1. Else 0.
        // With probability > 0.24, ALL processes see the same sign!
        int totalSum = getTotalSum();
        return totalSum >= 0 ? 1 : 0;
    }

    private int getTotalCount() {
        int c = 0;
        for (AtomicInteger ai : count) c += ai.get();
        return c;
    }

    private int getTotalSum() {
        int s = 0;
        for (AtomicInteger ai : sum) s += ai.get();
        return s;
    }
}
