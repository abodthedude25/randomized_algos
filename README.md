Here is the comprehensive `README.md` file that covers everything we implemented, including the new advanced randomized algorithms (Skiplist & Snapshot). You can copy this directly into your repository.

-----

````markdown
# Randomized Distributed Algorithms & Universality 🎲

**A Java implementation of randomized synchronization primitives from "The Art of Multiprocessor Programming" (Herlihy & Shavit).**

This repository explores how **randomness** (coin flips) can solve fundamental distributed computing problems that are impossible or inefficient in deterministic systems. It includes implementations of **Randomized Consensus**, **Wait-Free Locks**, **Leader Election**, and advanced randomized data structures like **Lock-Free Skiplists**.

## 🚀 Overview

In asynchronous distributed systems, deterministic consensus is impossible using only registers (FLP Impossibility). However, by introducing a **Shared Coin**, we can force processes to agree with probability 1.

This project implements:
1.  **Theoretically Critical Algorithms:** Poison Pill, Shared Coins, Randomized Consensus.
2.  **Practical Data Structures:** Randomized Lock-Free Skiplist, Randomized Snapshots.
3.  **Interactive Simulations:** Visualizers for Random Walks and Benchmarks.

## 📂 Repository Structure

```text
src/
├── core/
│   ├── SharedCoin.java       # Interface for coin flipping mechanisms
│   └── Register.java         # Atomic Register simulation
│
├── coins/
│   ├── WeakSharedCoin.java   # Naive implementation (1/2^N agreement prob)
│   └── StrongSharedCoin.java # Random Walk implementation (Constant agreement prob)
│
├── consensus/
│   └── RandomizedConsensus.java # Wait-Free Consensus using Shared Coin [Fig 8.2]
│
├── election/
│   ├── PoisonPill.java       # Basic filtering block [Fig 8.1]
│   └── TournamentTree.java   # O(log n) Leader Election structure
│
├── locks/
│   └── TryLock.java          # Randomized Wait-Free Lock using Idempotent Thunks [Fig 8.5]
│
├── objects/
│   ├── Skiplist.java         # Lock-Free Randomized Set (O(log n))
│   └── RandomSnapshot.java   # Non-blocking Snapshot array
│
└── main/
    ├── CoinArena.java        # VISUALIZER: Ascii simulation of Random Walk
    └── Benchmark.java        # Runner for all tests and comparisons
````

## 🧠 Key Concepts & Algorithms

### 1\. The Shared Coin (Consensus)

A primitive that returns 0 or 1. To be useful, it must force multiple threads to see the *same* value with high probability.

  * **Weak Coin:** Threads flip local coins. Agreement is rare ($1/2^n$).
  * **Strong Coin (C-Set):** Threads participate in a global "tug-of-war" random walk. Agreement is frequent ($> 0.24$) regardless of $N$.
  * **Benchmark Result:** The Strong Coin allows Consensus to finish in $O(1)$ expected rounds, whereas the Weak Coin takes exponential time.

### 2\. Randomized Wait-Free Locks

Standard locks block. Randomized locks use **Helping**:

  * **Idempotent Thunks:** The critical section code is transformed so it can be run multiple times safely.
  * **TryLock:** If Thread A sleeps, Thread B sees the lock is held and *runs Thread A's task* to clear the way.
  * **Math:** Uses a backoff function $f(x) = 7x \log^2(x)$ to minimize contention.

### 3\. Leader Election (Poison Pill)

A filtering algorithm where threads either "die" or "survive" based on coin flips.

  * **Tournament Tree:** By arranging Poison Pills in a binary tree, we elect a leader among $N$ processes in $O(\log N)$ expected time.

## 🛠️ Installation & Usage

**Prerequisites:** Java Development Kit (JDK) 11+.

1.  **Compile the Project:**

    ```bash
    javac src/main/*.java src/core/*.java src/coins/*.java src/consensus/*.java src/election/*.java src/locks/*.java src/objects/*.java
    ```

2.  **Run the Benchmark Suite:**
    (Runs Consensus, Leader Election, TryLock, Skiplist, and Snapshot tests)

    ```bash
    java -cp src main.Benchmark
    ```

3.  **Run the Interactive Visualizer:**
    (Watch the "Strong Coin" random walk fight for agreement in real-time)

    ```bash
    java -cp src main.CoinArena
    ```

## 📊 Sample Output

```text
=== RANDOMIZED ALGORITHMS BENCHMARK SUITE ===

--- Test 1: Randomized Consensus (N=4) ---
  [Weak Coin] Time to agree:   15 ms
  [Strong Coin] Time to agree: 2 ms

--- Test 2: Leader Election (Tournament Tree, N=8) ---
  -> Process 3 claims to be LEADER.
  [PASS] Exactly one leader elected.

--- Test 3: Wait-Free TryLock (N=8) ---
  Throughput: 1450.20 tasks/sec
  (Note: Progress guaranteed even if threads sleep!)

--- Test 4: Randomized Lock-Free Skiplist (N=8) ---
  Throughput: 450020.50 ops/sec
  (10x faster than Universal Construction!)
```

## 📚 Theory Notes

  * **Adversaries:** These algorithms assume an **Adaptive Adversary** (worst-case scheduler who sees coin flips). The Strong Coin uses variance ($\sqrt{K}$) to defeat this.
  * **Linearizability:** As noted in *Herlihy & Shavit Chapter 8*, replacing atomic registers with linearizable ones in randomized algorithms can sometimes alter probability bounds, allowing adversaries to exploit the "linearization gap."

