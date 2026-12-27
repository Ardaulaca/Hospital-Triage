package hospital.sim;

import edu.princeton.cs.algs4.MinPQ;
import hospital.core.PatientComparators;
import hospital.model.Patient;

/**
 * Same triage policy, but backed by the algs4 MinPQ (library code).
 * Used as a reference: its results must be identical to our own heap,
 * and its speed is compared with ours in the benchmark.
 */
public class Algs4PriorityWaitingLine implements WaitingLine {

    private final MinPQ<Patient> pq = new MinPQ<>(PatientComparators.TRIAGE_ORDER);

    @Override
    public void add(Patient p) {
        pq.insert(p);
    }

    @Override
    public Patient next() {
        return pq.delMin();
    }

    @Override
    public boolean isEmpty() {
        return pq.isEmpty();
    }

    @Override
    public int size() {
        return pq.size();
    }

    @Override
    public String name() {
        return "Priority queue (algs4 MinPQ)";
    }
}
