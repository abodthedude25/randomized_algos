package core;

public interface SharedCoin {
    // Returns 0 or 1.
    // Ideally, all threads calling this should get the same value.
    int flip(int processId);
}
