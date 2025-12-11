package coins;

import core.SharedCoin;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.ThreadLocalRandom;

public class StrongSharedCoin implements SharedCoin {
    private final AtomicInteger[] count;
    private final AtomicInteger[] sum;
    private final int n;
    private final int threshold;

    public StrongSharedCoin(int n) {
        this.n = n;
        // In the slides, threshold is 50*n^2. 
        // We use a smaller multiplier for demo speed, or pass it in.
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
        int myCount = 0;
        int mySum = 0;

        // 1. The Random Walk Voting Phase
        while (getTotalCount() < threshold) {
            int vote = ThreadLocalRandom.current().nextBoolean() ? 1 : -1;
            
            // Update local register simulation
            count[processId].incrementAndGet();
            sum[processId].addAndGet(vote);
            
            // (In a real system, reading everyone else here is O(N))
        }

        // 2. The Decision Phase
        int totalSum = getTotalSum();
        
        // If total drift is positive, return 1. Else 0.
        // The theory says this forces agreement with constant probability.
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