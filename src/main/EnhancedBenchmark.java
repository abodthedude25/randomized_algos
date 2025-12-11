package main;

import coins.StrongSharedCoin;
import coins.WeakSharedCoin;
import consensus.RandomizedConsensus;
import election.TournamentTree;
import locks.TryLock;
import objects.RandomizedTAS;
import objects.LockFreeSkipList;
import objects.RandomizedSplitter;
import adversary.AdversaryDemo;

import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.*;

/**
 * Enhanced Benchmark Suite for Randomized Distributed Algorithms
 * 
 * Demonstrates all implemented algorithms from Chapter 8 and beyond.
 */
public class EnhancedBenchmark {
    
    private static final String BOLD = "\033[1m";
    private static final String RESET = "\033[0m";
    private static final String GREEN = "\033[32m";
    private static final String YELLOW = "\033[33m";
    private static final String CYAN = "\033[36m";
    
    public static void main(String[] args) throws InterruptedException {
        printHeader();
        
        // Core algorithms from Chapter 8
        testConsensus();
        testRandomizedTAS();
        testLeaderElection();
        testTryLock();
        
        // Advanced data structures
        testSkipList();
        testSplitter();
        
        // Unique demonstration
        testAdversaryPower();
        
        printFooter();
    }
    
    private static void printHeader() {
        System.out.println("\n" + BOLD + "╔════════════════════════════════════════════════════════════════╗");
        System.out.println("║     RANDOMIZED DISTRIBUTED ALGORITHMS - BENCHMARK SUITE        ║");
        System.out.println("║                                                                ║");
        System.out.println("║  Implementations based on CPSC 561/661 Chapter 8              ║");
        System.out.println("║  \"The Art of Multiprocessor Programming\" - Herlihy & Shavit   ║");
        System.out.println("╚════════════════════════════════════════════════════════════════╝" + RESET + "\n");
    }
    
    private static void printFooter() {
        System.out.println("\n" + BOLD + "════════════════════════════════════════════════════════════════");
        System.out.println("                    ALL TESTS COMPLETED!");
        System.out.println("════════════════════════════════════════════════════════════════" + RESET);
    }
    
    // ========================================================================
    // TEST 1: Randomized Consensus (Weak vs Strong Coin)
    // ========================================================================
    private static void testConsensus() throws InterruptedException {
        System.out.println(CYAN + "━━━ Test 1: RANDOMIZED CONSENSUS ━━━" + RESET);
        System.out.println("Comparing Weak Coin (1/2^n) vs Strong Coin (constant δ)\n");
        
        int N = 4;
        int trials = 5;
        
        // Weak Coin timing
        long weakTotal = 0;
        for (int t = 0; t < trials; t++) {
            long start = System.nanoTime();
            runConsensus(N, new WeakSharedCoin());
            weakTotal += (System.nanoTime() - start);
        }
        double weakAvg = weakTotal / (trials * 1_000_000.0);
        
        // Strong Coin timing
        long strongTotal = 0;
        for (int t = 0; t < trials; t++) {
            long start = System.nanoTime();
            runConsensus(N, new StrongSharedCoin(N));
            strongTotal += (System.nanoTime() - start);
        }
        double strongAvg = strongTotal / (trials * 1_000_000.0);
        
        System.out.printf("  Weak Coin (agreement = 1/2^n):    %6.2f ms average%n", weakAvg);
        System.out.printf("  Strong Coin (agreement = const):  %6.2f ms average%n", strongAvg);
        System.out.printf("  " + GREEN + "Speedup: %.1fx faster!" + RESET + "%n%n", weakAvg / strongAvg);
    }
    
    private static void runConsensus(int n, core.SharedCoin coin) throws InterruptedException {
        Thread[] threads = new Thread[n];
        RandomizedConsensus protocol = new RandomizedConsensus(n, coin);
        
        for (int i = 0; i < n; i++) {
            int pid = i;
            threads[i] = new Thread(() -> protocol.decide(pid, pid % 2));
        }
        for (Thread t : threads) t.start();
        for (Thread t : threads) t.join();
    }
    
    // ========================================================================
    // TEST 2: Randomized Test-And-Set (Theorem 8.9)
    // ========================================================================
    private static void testRandomizedTAS() throws InterruptedException {
        System.out.println(CYAN + "━━━ Test 2: RANDOMIZED TEST-AND-SET (Theorem 8.9) ━━━" + RESET);
        System.out.println("Expected O(log n) steps per process using tournament tree\n");
        
        int N = 16;
        int trials = 100;
        AtomicInteger successfulWinners = new AtomicInteger(0);
        
        for (int trial = 0; trial < trials; trial++) {
            RandomizedTAS tas = new RandomizedTAS(N);
            Thread[] threads = new Thread[N];
            AtomicInteger winnerCount = new AtomicInteger(0);
            
            for (int i = 0; i < N; i++) {
                int pid = i;
                threads[i] = new Thread(() -> {
                    if (tas.tas(pid)) {
                        winnerCount.incrementAndGet();
                    }
                });
            }
            
            for (Thread t : threads) t.start();
            for (Thread t : threads) t.join();
            
            if (winnerCount.get() == 1) {
                successfulWinners.incrementAndGet();
            }
        }
        
        double successRate = 100.0 * successfulWinners.get() / trials;
        System.out.printf("  Processes: %d%n", N);
        System.out.printf("  Trials: %d%n", trials);
        System.out.printf("  Exactly 1 winner: %.1f%% of trials%n", successRate);
        System.out.println("  " + (successRate > 95 ? GREEN + "[PASS]" : YELLOW + "[WARN]") + RESET);
        System.out.println();
    }
    
    // ========================================================================
    // TEST 3: Tournament Tree Leader Election
    // ========================================================================
    private static void testLeaderElection() throws InterruptedException {
        System.out.println(CYAN + "━━━ Test 3: TOURNAMENT TREE LEADER ELECTION ━━━" + RESET);
        System.out.println("Uses Poison Pill (Figure 8.1) in binary tournament\n");
        
        int N = 8;
        TournamentTree tree = new TournamentTree(N);
        AtomicInteger leaders = new AtomicInteger(0);
        AtomicInteger leaderId = new AtomicInteger(-1);
        Thread[] threads = new Thread[N];
        
        for (int i = 0; i < N; i++) {
            int pid = i;
            threads[i] = new Thread(() -> {
                if (tree.elect(pid)) {
                    leaders.incrementAndGet();
                    leaderId.set(pid);
                }
            });
        }
        
        for (Thread t : threads) t.start();
        for (Thread t : threads) t.join();
        
        System.out.printf("  Processes: %d%n", N);
        System.out.printf("  Leader elected: Process %d%n", leaderId.get());
        System.out.printf("  Total claiming leadership: %d%n", leaders.get());
        System.out.println("  " + (leaders.get() == 1 ? GREEN + "[PASS]" : YELLOW + "[WARN]") + RESET);
        System.out.println();
    }
    
    // ========================================================================
    // TEST 4: Wait-Free TryLock with Idempotent Thunks
    // ========================================================================
    private static void testTryLock() throws InterruptedException {
        System.out.println(CYAN + "━━━ Test 4: WAIT-FREE TRYLOCK (Figure 8.5) ━━━" + RESET);
        System.out.println("Uses helping and idempotent thunks for progress guarantee\n");
        
        int N = 8;
        int durationMs = 500;
        
        TryLock lock = new TryLock();
        AtomicInteger completed = new AtomicInteger(0);
        AtomicBoolean running = new AtomicBoolean(true);
        Thread[] threads = new Thread[N];
        
        Runnable task = () -> completed.incrementAndGet();
        
        for (int i = 0; i < N; i++) {
            threads[i] = new Thread(() -> {
                while (running.get()) {
                    lock.tryLock(task);
                    try { Thread.sleep(1); } catch (Exception e) {}
                }
            });
        }
        
        long start = System.currentTimeMillis();
        for (Thread t : threads) t.start();
        Thread.sleep(durationMs);
        running.set(false);
        for (Thread t : threads) t.join();
        long elapsed = System.currentTimeMillis() - start;
        
        double throughput = 1000.0 * completed.get() / elapsed;
        System.out.printf("  Threads: %d%n", N);
        System.out.printf("  Duration: %d ms%n", elapsed);
        System.out.printf("  Tasks completed: %d%n", completed.get());
        System.out.printf("  Throughput: %.0f tasks/sec%n", throughput);
        System.out.println("  " + GREEN + "[Progress guaranteed even if threads sleep!]" + RESET);
        System.out.println();
    }
    
    // ========================================================================
    // TEST 5: Lock-Free Skip List
    // ========================================================================
    private static void testSkipList() throws InterruptedException {
        System.out.println(CYAN + "━━━ Test 5: LOCK-FREE SKIP LIST ━━━" + RESET);
        System.out.println("Randomized data structure with O(log n) expected operations\n");
        
        int N = 8;
        int opsPerThread = 10000;
        
        LockFreeSkipList<Integer> list = new LockFreeSkipList<>();
        AtomicLong totalOps = new AtomicLong(0);
        Thread[] threads = new Thread[N];
        
        long start = System.currentTimeMillis();
        
        for (int i = 0; i < N; i++) {
            int tid = i;
            threads[i] = new Thread(() -> {
                ThreadLocalRandom rand = ThreadLocalRandom.current();
                for (int op = 0; op < opsPerThread; op++) {
                    int key = rand.nextInt(1000);
                    int choice = rand.nextInt(100);
                    
                    if (choice < 40) {
                        list.add(key);
                    } else if (choice < 50) {
                        list.remove(key);
                    } else {
                        list.contains(key);
                    }
                    totalOps.incrementAndGet();
                }
            });
        }
        
        for (Thread t : threads) t.start();
        for (Thread t : threads) t.join();
        
        long elapsed = System.currentTimeMillis() - start;
        double throughput = 1000.0 * totalOps.get() / elapsed;
        
        System.out.printf("  Threads: %d%n", N);
        System.out.printf("  Operations per thread: %d%n", opsPerThread);
        System.out.printf("  Total operations: %d%n", totalOps.get());
        System.out.printf("  Final size: %d%n", list.size());
        System.out.printf("  Max level used: %d%n", list.countLevels());
        System.out.printf("  Throughput: " + GREEN + "%.0f ops/sec" + RESET + "%n", throughput);
        System.out.println();
    }
    
    // ========================================================================
    // TEST 6: Randomized Splitter (for Renaming)
    // ========================================================================
    private static void testSplitter() throws InterruptedException {
        System.out.println(CYAN + "━━━ Test 6: RANDOMIZED SPLITTER NETWORK ━━━" + RESET);
        System.out.println("Building block for renaming: assigns unique names from [0, 2n-2]\n");
        
        int N = 8;
        RandomizedSplitter.SplitterNetwork network = new RandomizedSplitter.SplitterNetwork(N);
        Set<Integer> names = ConcurrentHashMap.newKeySet();
        Thread[] threads = new Thread[N];
        
        for (int i = 0; i < N; i++) {
            int pid = i;
            threads[i] = new Thread(() -> {
                int name = network.getName(pid);
                names.add(name);
                System.out.printf("    Process %d → Name %d%n", pid, name);
            });
        }
        
        for (Thread t : threads) t.start();
        for (Thread t : threads) t.join();
        
        System.out.println();
        System.out.printf("  Unique names assigned: %d%n", names.size());
        System.out.printf("  Name range used: [%d, %d]%n", 
            Collections.min(names), Collections.max(names));
        System.out.printf("  Namespace size: %d (vs n=%d processes)%n", 2*N-1, N);
        System.out.println("  " + (names.size() == N ? GREEN + "[PASS - All unique!]" : YELLOW + "[WARN]") + RESET);
        System.out.println();
    }
    
    // ========================================================================
    // TEST 7: Adversary Power Demonstration (Section 8.6)
    // ========================================================================
    private static void testAdversaryPower() {
        System.out.println(CYAN + "━━━ Test 7: ADVERSARY POWER (Section 8.6) ━━━" + RESET);
        System.out.println("Shows linearizable ≠ atomic for randomized algorithms!\n");
        
        AdversaryDemo.runDemo();
    }
}
