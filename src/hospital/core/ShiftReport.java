package hospital.core;

import edu.princeton.cs.algs4.MaxPQ;
import hospital.ds.MergeSort;
import hospital.model.Patient;

/**
 * End-of-shift statistics for the treated patients.
 *
 *   - patients treated and average / maximum waiting time per urgency level
 *   - the K longest waits, found with an algs4 MaxPQ   O(N log N) to build, O(K log N) to read
 *   - all treated patients sorted by waiting time with our own MergeSort   O(N log N)
 */
public class ShiftReport {

    private final int[] count = new int[Patient.MAX_URGENCY + 1];
    private final long[] totalWait = new long[Patient.MAX_URGENCY + 1];
    private final int[] maxWait = new int[Patient.MAX_URGENCY + 1];
    private final Patient[] treated;

    public ShiftReport(Iterable<Patient> treatedPatients) {
        int n = 0;
        for (Patient p : treatedPatients) {
            n++;
        }
        treated = new Patient[n];
        int i = 0;
        for (Patient p : treatedPatients) {
            treated[i++] = p;
            int u = p.getUrgency();
            int w = p.waitingTime(0);
            count[u]++;
            totalWait[u] += w;
            maxWait[u] = Math.max(maxWait[u], w);
        }
    }

    public int totalTreated() {
        return treated.length;
    }

    public int count(int urgency) {
        return count[urgency];
    }

    public double averageWait(int urgency) {
        return count[urgency] == 0 ? 0.0 : (double) totalWait[urgency] / count[urgency];
    }

    public int maxWait(int urgency) {
        return maxWait[urgency];
    }

    /** The k patients who waited longest, longest first. Uses algs4 MaxPQ with a Comparator. */
    public Patient[] longestWaits(int k) {
        MaxPQ<Patient> pq = new MaxPQ<>(PatientComparators.BY_WAITING_TIME);
        for (Patient p : treated) {
            pq.insert(p);
        }
        int m = Math.min(k, pq.size());
        Patient[] top = new Patient[m];
        for (int i = 0; i < m; i++) {
            top[i] = pq.delMax();
        }
        return top;
    }

    /** All treated patients sorted by waiting time (shortest first). Uses our own MergeSort. */
    public Patient[] sortedByWaitingTime() {
        Patient[] copy = treated.clone();
        MergeSort.sort(copy, PatientComparators.BY_WAITING_TIME);
        return copy;
    }

    public String format(int topK) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Patients treated: %d%n%n", treated.length));
        sb.append(String.format("%-8s %-12s %8s %14s %12s%n", "Urgency", "Level", "Treated", "Avg wait (min)", "Max wait"));
        for (int u = Patient.MIN_URGENCY; u <= Patient.MAX_URGENCY; u++) {
            sb.append(String.format("%-8d %-12s %8d %14.1f %12d%n",
                    u, Patient.urgencyLabel(u), count[u], averageWait(u), maxWait[u]));
        }
        Patient[] top = longestWaits(topK);
        if (top.length > 0) {
            sb.append(String.format("%nLongest waits:%n"));
            for (Patient p : top) {
                sb.append(String.format("  %4d min  %s%n", p.waitingTime(0), p));
            }
        }
        return sb.toString();
    }
}
