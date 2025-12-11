package main;

import coins.StrongSharedCoin;
import coins.WeakSharedCoin;
import consensus.RandomizedConsensus;
import election.TournamentTree;
import locks.TryLock;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicBoolean;

public class Benchmark {
    public static void main(String[] args) throws InterruptedException {
        System.out.println("=============================================");
        System.out.println("   RANDOMIZED ALGORITHMS BENCHMARK SUITE");
        System.out.println("=============================================\n");

        // TEST 1: Randomized Consensus
        testConsensus();

        // TEST 2: Tournament Tree Leader Election
        testLeaderElection();

        // TEST 3: Randomized Wait-Free TryLock
        testTryLock();
    }

    // ----------------------------------------------------------------
    // TEST 1: Consensus (Weak vs Strong Coin)
    // ----------------------------------------------------------------
    private static void testConsensus() {
        int N = 4; // Processes
        System.out.println("--- Test 1: Randomized Consensus (N=" + N + ") ---");

        // A. Weak Coin
        long start = System.currentTimeMillis();
        runConsensusProtocol(N, new WeakSharedCoin());
        long end = System.currentTimeMillis();
        System.out.println("  [Weak Coin] Time to agree:   " + (end - start) + " ms");

        // B. Strong Coin
        start = System.currentTimeMillis();
        runConsensusProtocol(N, new StrongSharedCoin(N));
        end = System.currentTimeMillis();
        System.out.println("  [Strong Coin] Time to agree: " + (end - start) + " ms");
        System.out.println();
    }

    private static void runConsensusProtocol(int n, core.SharedCoin coin) {
        Thread[] threads = new Thread[n];
        RandomizedConsensus protocol = new RandomizedConsensus(n, coin);
        
        for (int i = 0; i < n; i++) {
            int pid = i;
            threads[i] = new Thread(() -> {
                // Force initial disagreement (Evens vs Odds)
                protocol.decide(pid, pid % 2); 
            });
        }
        
        for (Thread t : threads) t.start();
        for (Thread t : threads) {
            try { t.join(); } catch (Exception e) {}
        }
    }

    // ----------------------------------------------------------------
    // TEST 2: Leader Election (Tournament Tree)
    // ----------------------------------------------------------------
    private static void testLeaderElection() throws InterruptedException {
        int N = 8;
        System.out.println("--- Test 2: Leader Election (Tournament Tree, N=" + N + ") ---");
        
        TournamentTree tree = new TournamentTree(N);
        AtomicInteger leaderCount = new AtomicInteger(0);
        Thread[] threads = new Thread[N];

        for (int i = 0; i < N; i++) {
            int pid = i;
            threads[i] = new Thread(() -> {
                // Try to become leader
                boolean amILeader = tree.elect(pid);
                if (amILeader) {
                    leaderCount.incrementAndGet();
                    System.out.println("  -> Process " + pid + " claims to be LEADER.");
                }
            });
        }

        for (Thread t : threads) t.start();
        for (Thread t : threads) t.join();

        if (leaderCount.get() == 1) {
            System.out.println("  [PASS] Exactly one leader elected.");
        } else {
            System.err.println("  [FAIL] Elected " + leaderCount.get() + " leaders (Expected 1).");
        }
        System.out.println();
    }

    // ----------------------------------------------------------------
    // TEST 3: TryLock (Task Throughput)
    // ----------------------------------------------------------------
    private static void testTryLock() throws InterruptedException {
        int N = 8;
        System.out.println("--- Test 3: Wait-Free TryLock (N=" + N + ") ---");
        
        TryLock lock = new TryLock();
        AtomicInteger taskCounter = new AtomicInteger(0);
        AtomicBoolean running = new AtomicBoolean(true);
        Thread[] threads = new Thread[N];

        // The Task: Just increment a counter
        Runnable task = () -> {
            taskCounter.incrementAndGet();
        };

        for (int i = 0; i < N; i++) {
            threads[i] = new Thread(() -> {
                while (running.get()) {
                    // Try to execute the task (either I win, or I help someone else)
                    lock.tryLock(task);
                    // Slow down slightly to simulate real work
                    try { Thread.sleep(1); } catch (Exception e) {}
                }
            });
        }

        long start = System.currentTimeMillis();
        for (Thread t : threads) t.start();
        
        Thread.sleep(1000); // Run for 1 second
        running.set(false);
        
        for (Thread t : threads) t.join();
        long end = System.currentTimeMillis();

        System.out.println("  Total Tasks Completed: " + taskCounter.get());
        System.out.println("  Throughput: " + (taskCounter.get() / ((end - start)/1000.0)) + " tasks/sec");
        System.out.println("  (Note: Wait-free locks maximize progress, not raw speed)");
        System.out.println();
    }
}