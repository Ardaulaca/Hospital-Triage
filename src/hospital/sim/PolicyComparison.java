package hospital.sim;

import hospital.data.PatientLoader;
import hospital.model.Patient;

/**
 * REQUIRED COMPARISON: priority queue vs. ordinary FIFO queue.
 *
 * Processes the same simulated patient stream with both policies and prints the
 * average and maximum waiting time for each urgency level.
 *
 * Run:  java -cp out:lib/algs4.jar hospital.sim.PolicyComparison data/patients_100.csv 3
 */
public class PolicyComparison {

    public static String compare(Patient[] patients, int doctors) {
        ShiftSimulator sim = new ShiftSimulator(doctors);
        SimulationResult pq = sim.run(patients, new PriorityWaitingLine());
        SimulationResult fifo = sim.run(patients, new FifoWaitingLine());
        return format(pq, fifo, doctors);
    }

    public static String format(SimulationResult pq, SimulationResult fifo, int doctors) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Patients: %d   Doctors: %d%n%n", pq.size(), doctors));
        sb.append(String.format("%-3s %-12s %5s | %18s | %18s%n", "U", "Level", "N",
                "Priority queue", "FIFO queue"));
        sb.append(String.format("%-3s %-12s %5s | %8s %9s | %8s %9s%n", "", "", "",
                "avg", "max", "avg", "max"));
        sb.append("-".repeat(64)).append(String.format("%n"));
        for (int u = Patient.MIN_URGENCY; u <= Patient.MAX_URGENCY; u++) {
            sb.append(String.format("%-3d %-12s %5d | %8.1f %9d | %8.1f %9d%n",
                    u, Patient.urgencyLabel(u), pq.count(u),
                    pq.averageWait(u), pq.maxWait(u), fifo.averageWait(u), fifo.maxWait(u)));
        }
        sb.append("-".repeat(64)).append(String.format("%n"));
        sb.append(String.format("%-22s | %8.1f %9s | %8.1f %9s%n", "All patients (avg wait)",
                pq.overallAverageWait(), "", fifo.overallAverageWait(), ""));
        sb.append(String.format("%-22s | %8d %9s | %8d %9s%n", "Longest waiting line",
                pq.maxQueueLength(), "", fifo.maxQueueLength(), ""));
        return sb.toString();
    }

    public static void main(String[] args) {
        String file = args.length > 0 ? args[0] : "data/patients_100.csv";
        int doctors = args.length > 1 ? Integer.parseInt(args[1]) : 3;
        Patient[] patients = PatientLoader.load(file).patients();
        System.out.println("Dataset: " + file);
        System.out.print(compare(patients, doctors));
    }
}
