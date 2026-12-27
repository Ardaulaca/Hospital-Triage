package hospital.ds;

import java.util.Comparator;

/**
 * OWN IMPLEMENTATION (written from scratch, not taken from algs4).
 *
 * Top-down merge sort with a Comparator, used to order patients for the reports
 * (for example by waiting time) and to show the waiting list in priority order.
 *
 * Time:  O(N log N) in every case.   Space: O(N) for the auxiliary array.
 * Stable: equal keys keep their original order (the left element wins on ties),
 * so two patients with the same waiting time stay in arrival order.
 */
public final class MergeSort {

    private MergeSort() {
    }

    public static <T> void sort(T[] a, Comparator<? super T> comparator) {
        if (a == null || comparator == null) {
            throw new IllegalArgumentException("Array and comparator cannot be null.");
        }
        @SuppressWarnings("unchecked")
        T[] aux = (T[]) new Object[a.length];
        sort(a, aux, 0, a.length - 1, comparator);
    }

    private static <T> void sort(T[] a, T[] aux, int lo, int hi, Comparator<? super T> c) {
        if (hi <= lo) {
            return;
        }
        int mid = lo + (hi - lo) / 2;
        sort(a, aux, lo, mid, c);
        sort(a, aux, mid + 1, hi, c);
        if (c.compare(a[mid + 1], a[mid]) >= 0) {
            return;             // already in order: skip the merge (fast for sorted input)
        }
        merge(a, aux, lo, mid, hi, c);
    }

    private static <T> void merge(T[] a, T[] aux, int lo, int mid, int hi, Comparator<? super T> c) {
        for (int k = lo; k <= hi; k++) {
            aux[k] = a[k];
        }
        int i = lo;
        int j = mid + 1;
        for (int k = lo; k <= hi; k++) {
            if (i > mid) {
                a[k] = aux[j++];
            } else if (j > hi) {
                a[k] = aux[i++];
            } else if (c.compare(aux[j], aux[i]) < 0) {
                a[k] = aux[j++];   // right is strictly smaller
            } else {
                a[k] = aux[i++];   // ties take the left element -> stable
            }
        }
    }

    public static <T> boolean isSorted(T[] a, Comparator<? super T> c) {
        for (int i = 1; i < a.length; i++) {
            if (c.compare(a[i], a[i - 1]) < 0) {
                return false;
            }
        }
        return true;
    }
}
