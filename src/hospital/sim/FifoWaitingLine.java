package hospital.sim;

import edu.princeton.cs.algs4.Queue;
import hospital.model.Patient;

/** Baseline policy: first come, first served, backed by the algs4 Queue (linked list). */
public class FifoWaitingLine implements WaitingLine {

    private final Queue<Patient> queue = new Queue<>();

    @Override
    public void add(Patient p) {
        queue.enqueue(p);          // O(1)
    }

    @Override
    public Patient next() {
        return queue.dequeue();    // O(1)
    }

    @Override
    public boolean isEmpty() {
        return queue.isEmpty();
    }

    @Override
    public int size() {
        return queue.size();
    }

    @Override
    public String name() {
        return "FIFO queue (algs4 Queue)";
    }
}
