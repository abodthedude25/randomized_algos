package election;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.ThreadLocalRandom;

public class PoisonPill {
    // States: 0=Empty, 1=Poisoned, 2=Die, 3=Antidote
    private final AtomicInteger[] registers;
    private final int n;
    private final double epsilon; // Probability of antidote

    public PoisonPill(int n, double epsilon) {
        this.n = n;
        this.epsilon = epsilon;
        this.registers = new AtomicInteger[n];
        for(int i=0; i<n; i++) registers[i] = new AtomicInteger(0);
    }

    // Returns: -1 (Lose), 0 (Survive), 1 (Win)
    public int enter(int pid) {
        // 1. Take Poison
        registers[pid].set(1); 

        // 2. Check for Antidotes
        for (int i = 0; i < n; i++) {
            if (registers[i].get() == 3) return -1; // Lose
        }

        // 3. Choose Fate
        boolean chooseAntidote = ThreadLocalRandom.current().nextDouble() < epsilon;
        registers[pid].set(chooseAntidote ? 3 : 2);

        // 4. Scan Others
        boolean anyoneElseAlive = false;
        for (int i = 0; i < n; i++) {
            if (i == pid) continue;
            int val = registers[i].get();
            if (val == 1 || val == 3) anyoneElseAlive = true;
        }

        if (!chooseAntidote && anyoneElseAlive) return -1; // Lose
        if (chooseAntidote && !anyoneElseAlive) return 1;  // Win!
        
        return 0; // Survive
    }
}