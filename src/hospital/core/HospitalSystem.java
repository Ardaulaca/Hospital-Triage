package hospital.core;

import edu.princeton.cs.algs4.Queue;
import edu.princeton.cs.algs4.SeparateChainingHashST;
import hospital.ds.BinaryHeapPQ;
import hospital.ds.MergeSort;
import hospital.model.Patient;
import hospital.model.PatientStatus;

/**
 * The interactive triage desk.
 *
 * Data structures and their roles:
 *   registry  SeparateChainingHashST<Integer, Patient>  (algs4 "HashST")
 *             every patient ever registered, looked up by id in O(1) on average
 *   waiting   BinaryHeapPQ<Patient>                       (OWN implementation)
 *             waiting room ordered by TRIAGE_ORDER; treatNext() takes the root
 *   treated   Queue<Patient>                              (algs4)
 *             FIFO log of treated patients in the order they were treated
 *
 * The clock counts minutes since the start of the shift.
 */
public class HospitalSystem {

    private final SeparateChainingHashST<Integer, Patient> registry = new SeparateChainingHashST<>();
    private final BinaryHeapPQ<Patient> waiting = new BinaryHeapPQ<>(PatientComparators.TRIAGE_ORDER);
    private final Queue<Patient> treated = new Queue<>();

    private int clock;        // current minute of the shift
    private int nextId = 1;   // next free id for newly registered patients

    // ------------------------------------------------------------------
    // registration
    // ------------------------------------------------------------------

    /** Registers a walk-in patient who arrives now. Returns the new patient. */
    public Patient register(String name, int urgency, int treatmentMinutes) {
        if (!Patient.isValidUrgency(urgency)) {
            throw new IllegalArgumentException("Urgency must be between 1 (critical) and 5 (non-urgent).");
        }
        Patient p = new Patient(nextId, name, urgency, clock, treatmentMinutes);
        add(p);
        return p;
    }

    /**
     * Adds an existing record (for example from a data file).
     * Duplicate ids are rejected so the registry stays consistent.
     */
    public void add(Patient p) {
        if (p == null) {
            throw new IllegalArgumentException("Patient cannot be null.");
        }
        if (registry.contains(p.getId())) {
            throw new IllegalArgumentException("Duplicate patient id: " + p.getId());
        }
        registry.put(p.getId(), p);
        if (p.getStatus() == PatientStatus.WAITING) {
            waiting.insert(p);
        }
        nextId = Math.max(nextId, p.getId() + 1);
        clock = Math.max(clock, p.getArrivalTime());   // the clock never runs backwards
    }

    // ------------------------------------------------------------------
    // treatment
    // ------------------------------------------------------------------

    /**
     * Treats the most urgent, earliest-arrived patient. Returns null if nobody is waiting.
     * O(log N) for the heap removal.
     */
    public Patient treatNext() {
        if (waiting.isEmpty()) {
            return null;
        }
        Patient next = waiting.delMin();
        next.markTreated(clock);
        treated.enqueue(next);
        return next;
    }

    public void advanceClock(int minutes) {
        if (minutes < 0) {
            throw new IllegalArgumentException("Minutes cannot be negative.");
        }
        clock += minutes;
    }

    // ------------------------------------------------------------------
    // queries
    // ------------------------------------------------------------------

    /** Returns the patient with this id, or null. */
    public Patient find(int id) {
        return registry.get(id);
    }

    /**
     * Waiting list in priority order. The heap itself is not modified:
     * we copy its array and sort the copy with our own merge sort, O(N log N).
     */
    public Patient[] waitingListInPriorityOrder() {
        Object[] raw = waiting.toArray();
        Patient[] list = new Patient[raw.length];
        for (int i = 0; i < raw.length; i++) {
            list[i] = (Patient) raw[i];
        }
        MergeSort.sort(list, PatientComparators.TRIAGE_ORDER);
        return list;
    }

    /** Position (1 = next) of a waiting patient in the queue, or -1 if not waiting. O(N log N). */
    public int queuePosition(int id) {
        Patient[] list = waitingListInPriorityOrder();
        for (int i = 0; i < list.length; i++) {
            if (list[i].getId() == id) {
                return i + 1;
            }
        }
        return -1;
    }

    public Iterable<Patient> treatedPatients() {
        return treated;
    }

    public int waitingCount() {
        return waiting.size();
    }

    public int treatedCount() {
        return treated.size();
    }

    public int registeredCount() {
        return registry.size();
    }

    public int getClock() {
        return clock;
    }
}
