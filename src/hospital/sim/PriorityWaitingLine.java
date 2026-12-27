package hospital.sim;

import hospital.core.PatientComparators;
import hospital.ds.BinaryHeapPQ;
import hospital.model.Patient;

/** Triage policy backed by our OWN binary heap: most urgent, then earliest arrival. */
public class PriorityWaitingLine implements WaitingLine {

    private final BinaryHeapPQ<Patient> pq = new BinaryHeapPQ<>(PatientComparators.TRIAGE_ORDER);

    @Override
    public void add(Patient p) {
        pq.insert(p);          // O(log N)
    }

    @Override
    public Patient next() {
        return pq.delMin();    // O(log N)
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
        return "Priority queue (own heap)";
    }
}
