package hospital.sim;

import hospital.model.Patient;

/**
 * A waiting-room policy: how the next patient is chosen.
 * The simulator only talks to this interface, so the SAME patient stream can be
 * processed with a priority queue or with a plain FIFO queue.
 */
public interface WaitingLine {

    void add(Patient p);

    /** Removes and returns the patient who is treated next. */
    Patient next();

    boolean isEmpty();

    int size();

    String name();
}
