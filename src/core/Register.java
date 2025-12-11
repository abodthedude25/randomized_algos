package core;

import java.util.concurrent.atomic.AtomicInteger;

public class Register {
    private final AtomicInteger value;

    public Register(int initialValue) {
        this.value = new AtomicInteger(initialValue);
    }

    public void write(int v) {
        value.set(v);
    }

    public int read() {
        return value.get();
    }
    
    // CAS for TryLock
    public boolean compareAndSet(int expected, int update) {
        return value.compareAndSet(expected, update);
    }
}
