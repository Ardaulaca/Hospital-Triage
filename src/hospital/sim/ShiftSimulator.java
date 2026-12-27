package hospital.sim;

import hospital.core.PatientComparators;
import hospital.ds.MergeSort;
import hospital.model.Patient;

/**
 * Discrete-event simulation of an emergency department with a fixed number of doctors.
 *
 * Rules:
 *   - patients arrive at their arrival minute and join the waiting line;
 *   - whenever a doctor becomes free, the waiting line decides who is treated next;
 *   - a treatment occupies the doctor for treatmentMinutes; waiting = start - arrival.
 *
 * The same patient array is given to different WaitingLine policies, so the only
 * difference between two runs is the policy - exactly what the comparison needs.
 *
 * Cost: sorting arrivals O(N log N) + N adds and N removals on the waiting line
 *       -> O(N log N) with a priority queue, O(N) queue work with FIFO.
 */
public class ShiftSimulator {

    private final int doctors;

    public ShiftSimulator(int doctors) {
        if (doctors <= 0) {
            throw new IllegalArgumentException("At least one doctor is needed.");
        }
        this.doctors = doctors;
    }

    public SimulationResult run(Patient[] patients, WaitingLine line) {
        Patient[] arrivals = patients.clone();
        MergeSort.sort(arrivals, PatientComparators.ARRIVAL_ORDER);   // own merge sort

        int n = arrivals.length;
        Patient[] order = new Patient[n];
        int[] waits = new int[n];
        int[] freeAt = new int[doctors];   // minute when each doctor is free again
        int nextArrival = 0;
        int treated = 0;
        int maxQueue = 0;
        int clock = 0;                     // simulation time never goes backwards

        while (treated < n) {
            int d = earliestFreeDoctor(freeAt);
            // an idle doctor is available "now", not at the moment he became free in the past
            int now = Math.max(freeAt[d], clock);

            // nobody waiting: the doctor is idle until the next patient arrives
            if (line.isEmpty() && nextArrival < n && arrivals[nextArrival].getArrivalTime() > now) {
                now = arrivals[nextArrival].getArrivalTime();
            }
            // everyone who has arrived by 'now' joins the waiting line
            while (nextArrival < n && arrivals[nextArrival].getArrivalTime() <= now) {
                line.add(arrivals[nextArrival++]);
            }
            maxQueue = Math.max(maxQueue, line.size());

            clock = now;

            Patient p = line.next();            // the POLICY decides here
            order[treated] = p;
            waits[treated] = now - p.getArrivalTime();
            freeAt[d] = now + p.getTreatmentMinutes();
            treated++;
        }
        return new SimulationResult(line.name(), order, waits, maxQueue);
    }

    private static int earliestFreeDoctor(int[] freeAt) {
        int best = 0;
        for (int i = 1; i < freeAt.length; i++) {
            if (freeAt[i] < freeAt[best]) {
                best = i;
            }
        }
        return best;
    }

    public int getDoctors() {
        return doctors;
    }
}
