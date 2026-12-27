package hospital.core;

import hospital.model.Patient;

import java.util.Comparator;

/**
 * java.util.Comparator definitions used throughout the project.
 *
 * TRIAGE_ORDER is the heart of the system: the most urgent patient first
 * (lower urgency number = more urgent); among equal urgency, the one who arrived
 * first; the id breaks the last tie so the order is always fully defined.
 */
public final class PatientComparators {

    private PatientComparators() {
    }

    public static final Comparator<Patient> TRIAGE_ORDER =
            Comparator.comparingInt(Patient::getUrgency)
                      .thenComparingInt(Patient::getArrivalTime)
                      .thenComparingInt(Patient::getId);

    /** Arrival order only - what a FIFO queue produces. */
    public static final Comparator<Patient> ARRIVAL_ORDER =
            Comparator.comparingInt(Patient::getArrivalTime)
                      .thenComparingInt(Patient::getId);

    /** Ascending waiting time of treated patients (MaxPQ uses it to find the longest waits). */
    public static final Comparator<Patient> BY_WAITING_TIME =
            Comparator.comparingInt((Patient p) -> p.waitingTime(0))
                      .thenComparingInt(Patient::getId);
}
