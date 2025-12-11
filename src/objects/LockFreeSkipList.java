package objects;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicMarkableReference;

/**
 * Lock-Free Skip List (Randomized Set)
 * 
 * A probabilistic data structure that provides O(log n) expected time
 * for add, remove, and contains operations WITHOUT locks.
 * 
 * Key insight: Randomness in level selection + CAS for modifications
 * = High concurrency + Good performance
 * 
 * Based on "A Pragmatic Implementation of Non-Blocking Linked-Lists"
 * by Timothy Harris, and Chapter 14 of Herlihy & Shavit.
 */
public class LockFreeSkipList<T extends Comparable<T>> {
    
    private static final int MAX_LEVEL = 16;
    
    private final Node<T> head;
    private final Node<T> tail;
    
    public LockFreeSkipList() {
        // Sentinel nodes with extreme values
        head = new Node<>(Integer.MIN_VALUE);
        tail = new Node<>(Integer.MAX_VALUE);
        
        // Initialize all head's next pointers to tail
        for (int i = 0; i < MAX_LEVEL; i++) {
            head.next[i] = new AtomicMarkableReference<>(tail, false);
        }
    }
    
    /**
     * Add element to the set.
     * Returns true if element was not already present.
     * Expected O(log n) time.
     */
    public boolean add(T value) {
        int topLevel = randomLevel();
        Node<T>[] preds = (Node<T>[]) new Node[MAX_LEVEL];
        Node<T>[] succs = (Node<T>[]) new Node[MAX_LEVEL];
        
        while (true) {
            boolean found = find(value, preds, succs);
            if (found) {
                return false; // Already present
            }
            
            Node<T> newNode = new Node<>(value, topLevel);
            
            // Link bottom-up (important for correctness!)
            for (int level = 0; level < topLevel; level++) {
                Node<T> succ = succs[level];
                newNode.next[level] = new AtomicMarkableReference<>(succ, false);
            }
            
            // Try to link at bottom level first
            Node<T> pred = preds[0];
            Node<T> succ = succs[0];
            
            if (!pred.next[0].compareAndSet(succ, newNode, false, false)) {
                continue; // Retry - concurrent modification
            }
            
            // Successfully linked at level 0! Now link higher levels
            for (int level = 1; level < topLevel; level++) {
                while (true) {
                    pred = preds[level];
                    succ = succs[level];
                    
                    if (pred.next[level].compareAndSet(succ, newNode, false, false)) {
                        break;
                    }
                    
                    // Failed - re-find and retry
                    find(value, preds, succs);
                }
            }
            
            return true;
        }
    }
    
    /**
     * Remove element from the set.
     * Returns true if element was present and removed.
     * Expected O(log n) time.
     */
    public boolean remove(T value) {
        Node<T>[] preds = (Node<T>[]) new Node[MAX_LEVEL];
        Node<T>[] succs = (Node<T>[]) new Node[MAX_LEVEL];
        Node<T> succ;
        
        while (true) {
            boolean found = find(value, preds, succs);
            if (!found) {
                return false; // Not present
            }
            
            Node<T> nodeToRemove = succs[0];
            
            // Mark all levels top-down (logical deletion)
            for (int level = nodeToRemove.topLevel - 1; level > 0; level--) {
                boolean[] marked = {false};
                succ = nodeToRemove.next[level].get(marked);
                
                while (!marked[0]) {
                    // Try to mark this level
                    nodeToRemove.next[level].attemptMark(succ, true);
                    succ = nodeToRemove.next[level].get(marked);
                }
            }
            
            // Mark bottom level
            boolean[] marked = {false};
            succ = nodeToRemove.next[0].get(marked);
            
            while (true) {
                boolean iMarkedIt = nodeToRemove.next[0].compareAndSet(succ, succ, false, true);
                succ = succs[0].next[0].get(marked);
                
                if (iMarkedIt) {
                    // Successfully marked - now physically remove
                    find(value, preds, succs);
                    return true;
                } else if (marked[0]) {
                    return false; // Someone else removed it
                }
                // Else CAS failed, retry
            }
        }
    }
    
    /**
     * Check if element is in the set.
     * Wait-free - never blocks!
     * Expected O(log n) time.
     */
    public boolean contains(T value) {
        int key = value.hashCode();
        boolean[] marked = {false};
        Node<T> pred = head;
        Node<T> curr = null;
        Node<T> succ = null;
        
        // Start from top level, go down
        for (int level = MAX_LEVEL - 1; level >= 0; level--) {
            curr = pred.next[level].getReference();
            
            while (true) {
                succ = curr.next[level].get(marked);
                
                // Skip marked (logically deleted) nodes
                while (marked[0]) {
                    curr = succ;
                    succ = curr.next[level].get(marked);
                }
                
                if (curr.key < key) {
                    pred = curr;
                    curr = succ;
                } else {
                    break;
                }
            }
        }
        
        return curr.key == key;
    }
    
    /**
     * Find predecessors and successors at each level.
     * Also physically removes marked nodes encountered.
     */
    private boolean find(T value, Node<T>[] preds, Node<T>[] succs) {
        int key = value.hashCode();
        boolean[] marked = {false};
        boolean snip;
        Node<T> pred = null, curr = null, succ = null;
        
        retry:
        while (true) {
            pred = head;
            
            for (int level = MAX_LEVEL - 1; level >= 0; level--) {
                curr = pred.next[level].getReference();
                
                while (true) {
                    succ = curr.next[level].get(marked);
                    
                    // Physical deletion of marked nodes
                    while (marked[0]) {
                        snip = pred.next[level].compareAndSet(curr, succ, false, false);
                        if (!snip) continue retry;
                        
                        curr = succ;
                        succ = curr.next[level].get(marked);
                    }
                    
                    if (curr.key < key) {
                        pred = curr;
                        curr = succ;
                    } else {
                        break;
                    }
                }
                
                preds[level] = pred;
                succs[level] = curr;
            }
            
            return curr.key == key;
        }
    }
    
    /**
     * Randomly choose a level with geometric distribution.
     * P(level ≥ k) = 1/2^k
     * Expected level = 2
     */
    private int randomLevel() {
        int level = 1;
        while (ThreadLocalRandom.current().nextBoolean() && level < MAX_LEVEL) {
            level++;
        }
        return level;
    }
    
    /**
     * Skip List Node
     */
    private static class Node<T> {
        final int key;
        final T value;
        final AtomicMarkableReference<Node<T>>[] next;
        final int topLevel;
        
        // Sentinel constructor
        Node(int key) {
            this.key = key;
            this.value = null;
            this.topLevel = MAX_LEVEL;
            this.next = (AtomicMarkableReference<Node<T>>[]) new AtomicMarkableReference[MAX_LEVEL];
            for (int i = 0; i < MAX_LEVEL; i++) {
                next[i] = new AtomicMarkableReference<>(null, false);
            }
        }
        
        // Regular node constructor
        Node(T value, int height) {
            this.key = value.hashCode();
            this.value = value;
            this.topLevel = height;
            this.next = (AtomicMarkableReference<Node<T>>[]) new AtomicMarkableReference[height];
            for (int i = 0; i < height; i++) {
                next[i] = new AtomicMarkableReference<>(null, false);
            }
        }
    }
    
    // ============ STATISTICS ============
    
    public int countLevels() {
        int maxLevel = 0;
        Node<T> curr = head.next[0].getReference();
        while (curr != tail) {
            maxLevel = Math.max(maxLevel, curr.topLevel);
            curr = curr.next[0].getReference();
        }
        return maxLevel;
    }
    
    public int size() {
        int count = 0;
        Node<T> curr = head.next[0].getReference();
        while (curr != tail) {
            boolean[] marked = {false};
            curr.next[0].get(marked);
            if (!marked[0]) count++;
            curr = curr.next[0].getReference();
        }
        return count;
    }
}
