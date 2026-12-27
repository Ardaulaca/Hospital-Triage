package hospital.ds;

import java.util.Comparator;
import java.util.NoSuchElementException;

/**
 * OWN IMPLEMENTATION (written from scratch, not taken from algs4).
 *
 * A generic minimum priority queue stored as a binary heap in a resizing array.
 * The "smallest" key according to the Comparator is always at the root (index 1).
 *
 *   heap[1]           = minimum
 *   children of k     = 2k and 2k + 1
 *   parent of k       = k / 2
 *
 * Costs (N = number of keys):
 *   insert   O(log N)  - add at the end, then swim up
 *   delMin   O(log N)  - move the last key to the root, then sink down
 *   min      O(1)
 *   size     O(1)
 * Space: O(N) for the array.
 *
 * Index 0 is not used, which keeps the parent/child arithmetic simple.
 */
public class BinaryHeapPQ<Key> {

    private static final int INITIAL_CAPACITY = 8;

    private Key[] heap;          // heap[1..n]
    private int n;               // number of keys in the queue
    private final Comparator<Key> comparator;

    @SuppressWarnings("unchecked")
    public BinaryHeapPQ(Comparator<Key> comparator) {
        if (comparator == null) {
            throw new IllegalArgumentException("Comparator cannot be null.");
        }
        this.comparator = comparator;
        this.heap = (Key[]) new Object[INITIAL_CAPACITY + 1];
        this.n = 0;
    }

    public boolean isEmpty() {
        return n == 0;
    }

    public int size() {
        return n;
    }

    /** Returns (without removing) the smallest key. */
    public Key min() {
        if (isEmpty()) {
            throw new NoSuchElementException("Priority queue is empty.");
        }
        return heap[1];
    }

    /** Adds a key. Amortized O(log N) because of the occasional array doubling. */
    public void insert(Key key) {
        if (key == null) {
            throw new IllegalArgumentException("Cannot insert null.");
        }
        if (n == heap.length - 1) {
            resize(2 * heap.length);
        }
        heap[++n] = key;   // put it at the bottom ...
        swim(n);           // ... and let it rise to its correct level
    }

    /** Removes and returns the smallest key. */
    public Key delMin() {
        if (isEmpty()) {
            throw new NoSuchElementException("Priority queue is empty.");
        }
        Key min = heap[1];
        exchange(1, n--);  // move the last key to the root
        sink(1);           // restore heap order
        heap[n + 1] = null; // avoid loitering (let the garbage collector free it)
        if (n > 0 && n == (heap.length - 1) / 4) {
            resize(heap.length / 2);   // shrink when only a quarter is used
        }
        return min;
    }

    /**
     * Returns a copy of the keys in heap (array) order, NOT in sorted order.
     * Used to display the waiting list without destroying the queue.
     */
    @SuppressWarnings("unchecked")
    public Key[] toArray() {
        Key[] copy = (Key[]) new Object[n];
        System.arraycopy(heap, 1, copy, 0, n);
        return copy;
    }

    // ------------------------------------------------------------------
    // heap helpers
    // ------------------------------------------------------------------

    /** Moves the key at position k up while it is smaller than its parent. */
    private void swim(int k) {
        while (k > 1 && less(k, k / 2)) {
            exchange(k, k / 2);
            k = k / 2;
        }
    }

    /** Moves the key at position k down while it is larger than its smaller child. */
    private void sink(int k) {
        while (2 * k <= n) {
            int child = 2 * k;
            if (child < n && less(child + 1, child)) {
                child++;                 // pick the smaller of the two children
            }
            if (!less(child, k)) {
                break;                   // heap order is restored
            }
            exchange(k, child);
            k = child;
        }
    }

    private boolean less(int i, int j) {
        return comparator.compare(heap[i], heap[j]) < 0;
    }

    private void exchange(int i, int j) {
        Key tmp = heap[i];
        heap[i] = heap[j];
        heap[j] = tmp;
    }

    @SuppressWarnings("unchecked")
    private void resize(int capacity) {
        Key[] bigger = (Key[]) new Object[capacity];
        System.arraycopy(heap, 1, bigger, 1, n);
        heap = bigger;
    }

    /** Checks the heap-order invariant; used by the tests. O(N). */
    public boolean isHeapOrdered() {
        for (int k = 2; k <= n; k++) {
            if (less(k, k / 2)) {
                return false;
            }
        }
        return true;
    }
}
