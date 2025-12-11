package coins;

import core.SharedCoin;
import java.util.concurrent.ThreadLocalRandom;

public class WeakSharedCoin implements SharedCoin {
    @Override
    public int flip(int processId) {
        // Purely local random choice. 
        // Agreement only happens if everyone coincidentally picks the same.
        return ThreadLocalRandom.current().nextInt(2);
    }
}
