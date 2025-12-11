# Randomized Distributed Algorithms 🎲

**A comprehensive Java implementation of randomized synchronization primitives from "The Art of Multiprocessor Programming" (Herlihy & Shavit) and CPSC 561/661 Course Notes.**

This repository demonstrates how **randomness** (coin flips) can solve fundamental distributed computing problems that are impossible or inefficient with deterministic approaches. It includes implementations of **Randomized Consensus**, **Wait-Free Locks**, **Leader Election**, and advanced randomized data structures.

---

## 🌟 Highlights

| Algorithm | Chapter | Complexity | Key Insight |
|-----------|---------|------------|-------------|
| **Strong Shared Coin** | 8.4.2 | O(n²) total work | Random walk forces constant agreement probability |
| **Randomized TAS** | 8.3 (Thm 8.9) | O(log n) expected | Tournament tree + Poison Pill |
| **Randomized Consensus** | 8.4 | O(1/δ) rounds | Shared coin breaks FLP impossibility |
| **Lock-Free Skip List** | Ch. 14 | O(log n) expected | Randomized level selection = no locks needed |
| **Adversary Demo** | 8.6 | N/A | Shows linearizable ≠ atomic for randomized algorithms |

---

## 📂 Repository Structure

```text
src/
├── core/
│   ├── SharedCoin.java          # Interface for shared coin abstraction
│   └── Register.java            # Atomic register simulation
│
├── coins/
│   ├── WeakSharedCoin.java      # Naive: agreement prob = 1/2^n
│   └── StrongSharedCoin.java    # Random Walk: agreement prob ≈ 0.24 (constant!)
│
├── consensus/
│   └── RandomizedConsensus.java # Figure 8.2: Consensus using Shared Coin
│
├── election/
│   ├── PoisonPill.java          # Figure 8.1: Randomized filtering algorithm
│   └── TournamentTree.java      # O(log n) leader election structure
│
├── locks/
│   └── TryLock.java             # Figure 8.5: Wait-free lock via idempotent thunks
│
├── objects/
│   ├── RandomizedTAS.java       # ⭐ Theorem 8.9: O(log n) Test-And-Set
│   ├── LockFreeSkipList.java    # ⭐ Lock-free set with O(log n) operations
│   └── RandomizedSplitter.java  # ⭐ Building block for renaming algorithms
│
├── adversary/
│   └── AdversaryDemo.java       # ⭐ Section 8.6: Linearizable vs Atomic demo
│
└── main/
    ├── EnhancedBenchmark.java   # ⭐ Full test suite for all algorithms
    ├── Benchmark.java           # Original benchmark
    └── CoinArena.java           # ASCII visualizer for random walk
```

---

## 🧠 Key Algorithms Explained

### 1. The Shared Coin Problem (§8.4.2)

A shared coin returns 0 or 1. For consensus to work, all processes must see the **same** value with high probability.

| Implementation | Agreement Probability | Performance |
|---------------|----------------------|-------------|
| **Weak Coin** | 1/2ⁿ (exponentially small) | O(2ⁿ) expected rounds |
| **Strong Coin** | ≥ 0.24 (constant!) | O(1) expected rounds |

**How Strong Coin Works:**
- All processes participate in a "tug-of-war" random walk
- Each process commits random +1/-1 votes to a shared array
- After 50n² total votes, the sum will deviate from 0
- If sum > 0: return 1, else return 0
- **Key insight:** With high probability, sum drifts past ±4n threshold

```
        Random Walk Visualization
        ─────────────────────────
  -4n ◀──────────[████████████]──────────▶ +4n
                      ↑
               Agreement Zone
```

### 2. Randomized Test-And-Set (Theorem 8.9)

**Problem:** Implement TAS where exactly one process wins.

**Solution:** Tournament tree of 2-process Poison Pill matches.

```
         [Winner]
           / \
        [   ] [   ]      ← Round 2 (2 matches)
       / \   / \
      [ ][ ][ ][ ]       ← Round 1 (4 matches)
      p0 p1 p2 p3 ...    ← Processes enter at leaves
```

Each match uses Poison Pill (§8.3.1):
- Processes "poison" themselves (visible to others)
- Randomly choose: die or take antidote
- At most one survives per match
- Expected O(1) steps per 2-process match → O(log n) total

### 3. Adversary Power Demonstration (§8.6)

**Profound Result:** Replacing atomic objects with linearizable ones in randomized algorithms can make the adversary **more powerful**.

The demo simulates:
- 3 processes: p1 (scanner), p2 (updater + coin flipper), p3 (updater)
- Adversary controls scheduling to maximize E[S] where S = sum of scan()

| Object Type | Best E[S] for Adversary |
|-------------|-------------------------|
| **Atomic** snapshot | 2 |
| **Linearizable** snapshot | 3 |

**Why?** The adversary exploits the "gap" between when a linearizable snapshot reads registers vs. when it returns. This 50% increase in adversary power demonstrates that **linearizability ≠ atomicity** for randomized algorithms!

### 4. Lock-Free Skip List

A randomized data structure providing:
- **add(x):** O(log n) expected
- **remove(x):** O(log n) expected  
- **contains(x):** O(log n) expected, **wait-free!**

```
Level 3: HEAD ─────────────────────────────────────── TAIL
Level 2: HEAD ───────────── 25 ──────────────────── TAIL
Level 1: HEAD ───── 12 ──── 25 ─────── 47 ───────── TAIL
Level 0: HEAD → 7 → 12 → 19 → 25 → 33 → 47 → 58 → TAIL
```

**Key insight:** Random level selection (geometric distribution) ensures balanced structure without rebalancing locks!

### 5. Randomized Splitter Network

For **renaming**: assigning unique names from range [0, 2n-2] to n processes.

```
             [0,0] → STOP gets name 0
            /     \
         LEFT    RIGHT
          ↓        ↓
       [1,0]     [0,1] → STOP gets name 1
         :          :
```

Properties:
- At most 1 process STOPs at each splitter
- Guarantees unique names for all n processes
- Building block for many randomized algorithms

---

## 🛠️ Installation & Usage

**Prerequisites:** Java 11+

### Compile
```bash
# From repository root
javac -d out $(find src -name "*.java")
```

### Run Enhanced Benchmark
```bash
java -cp out main.EnhancedBenchmark
```

### Run Visualizer
```bash
java -cp out main.CoinArena
```

---

## 📊 Sample Output

```
╔════════════════════════════════════════════════════════════════╗
║     RANDOMIZED DISTRIBUTED ALGORITHMS - BENCHMARK SUITE        ║
╚════════════════════════════════════════════════════════════════╝

━━━ Test 1: RANDOMIZED CONSENSUS ━━━
  Weak Coin (agreement = 1/2^n):     12.45 ms average
  Strong Coin (agreement = const):    1.23 ms average
  Speedup: 10.1x faster!

━━━ Test 2: RANDOMIZED TEST-AND-SET (Theorem 8.9) ━━━
  Processes: 16
  Exactly 1 winner: 98.0% of trials
  [PASS]

━━━ Test 5: LOCK-FREE SKIP LIST ━━━
  Throughput: 523,847 ops/sec

━━━ Test 7: ADVERSARY POWER (Section 8.6) ━━━
┌─────────────────────────────────────────────────────────────┐
│  ATOMIC snapshot:        E[S] = 2.00                        │
│  LINEARIZABLE snapshot:  E[S] = 3.00                        │
├─────────────────────────────────────────────────────────────┤
│  Adversary advantage: +1.00 (50% more powerful!)            │
└─────────────────────────────────────────────────────────────┘
```

---

## 📚 Theoretical Background

### FLP Impossibility
Deterministic consensus is **impossible** in asynchronous systems with even one crash failure (Fischer, Lynch, Paterson 1985).

### How Randomization Helps
By introducing randomness, we break the deterministic adversary's ability to construct "bad" schedules:
- Adversary cannot predict coin flips
- Random walk ensures eventual progress with probability 1
- Expected time bounds replace worst-case impossibility

### Adversary Models

| Model | Power | Use Case |
|-------|-------|----------|
| **Oblivious** | Must fix schedule before execution | Best performance bounds |
| **Adaptive** | Sees coin flips, chooses next step | Our algorithms handle this! |
| **Strong Adaptive** | Controls even coin flip results | Too powerful (not realistic) |

---

## 🔗 References

1. **Herlihy & Shavit** - "The Art of Multiprocessor Programming" (Chapters 8, 14, 17)
2. **CPSC 561/661 Course Notes** - Chapter 8: Randomization
3. **Aspnes & Herlihy** - "Fast Randomized Consensus Using Shared Memory" (1990)
4. **Harris** - "A Pragmatic Implementation of Non-Blocking Linked-Lists" (2001)

---

## 📝 License

MIT License - Educational use encouraged!

---

## 🚀 Future Work

- [ ] Randomized wait-free queue
- [ ] Contention management with randomized backoff
- [ ] Monte Carlo vs Las Vegas algorithm comparison
- [ ] Distributed consensus (not just shared memory)
