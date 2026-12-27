package hospital.app;

import hospital.bench.Benchmark;
import hospital.core.HospitalSystem;
import hospital.core.ShiftReport;
import hospital.data.PatientLoader;
import hospital.model.Patient;
import hospital.model.PatientStatus;
import hospital.sim.PolicyComparison;

/**
 * Menu-driven console application for the Hospital Patient Priority Management System.
 *
 * Run:  java -cp out:lib/algs4.jar hospital.app.HospitalApp        (Linux / macOS)
 *       java -cp "out;lib/algs4.jar" hospital.app.HospitalApp      (Windows)
 */
public class HospitalApp {

    private static final String DEFAULT_DATASET = "data/patients_100.csv";

    private HospitalSystem system = new HospitalSystem();

    public static void main(String[] args) {
        new HospitalApp().run();
    }

    private void run() {
        System.out.println("=== Hospital Patient Priority Management System ===");
        System.out.println("Urgency scale: 1 Critical, 2 Emergent, 3 Urgent, 4 Less urgent, 5 Non-urgent");
        boolean running = true;
        while (running) {
            printMenu();
            int choice = InputHelper.readInt("Choice: ", 0, 10);
            System.out.println();
            switch (choice) {
                case 1 -> registerPatient();
                case 2 -> treatNext();
                case 3 -> showWaitingList();
                case 4 -> findPatient();
                case 5 -> advanceClock();
                case 6 -> loadDataset();
                case 7 -> showReport();
                case 8 -> comparePolicies();
                case 9 -> Benchmark.runQuick();
                case 10 -> resetShift();
                case 0 -> running = false;
                default -> System.out.println("Unknown option.");
            }
            System.out.println();
        }
        System.out.println("Goodbye!");
    }

    private void printMenu() {
        System.out.printf("[Shift clock %s | waiting %d | treated %d]%n",
                Patient.clock(system.getClock()), system.waitingCount(), system.treatedCount());
        System.out.println(" 1) Register patient          2) Treat next patient");
        System.out.println(" 3) Waiting list (priority)   4) Find patient by ID");
        System.out.println(" 5) Advance clock             6) Load dataset file");
        System.out.println(" 7) End-of-shift report       8) Compare priority vs FIFO");
        System.out.println(" 9) Quick benchmark          10) Start a new shift");
        System.out.println(" 0) Exit");
    }

    private void registerPatient() {
        String name = InputHelper.readLine("Name: ");
        int urgency = InputHelper.readInt("Urgency (1 = critical ... 5 = non-urgent): ", 1, 5);
        int minutes = InputHelper.readInt("Expected treatment time (minutes): ", 1, 600);
        try {
            Patient p = system.register(name, urgency, minutes);
            System.out.println("Registered: " + p);
            System.out.println("Position in queue: " + system.queuePosition(p.getId()));
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void treatNext() {
        Patient p = system.treatNext();
        if (p == null) {
            System.out.println("Nobody is waiting.");
            return;
        }
        System.out.printf("Now treating: %s%nWaited %d min.%n", p, p.waitingTime(0));
    }

    private void showWaitingList() {
        Patient[] list = system.waitingListInPriorityOrder();
        if (list.length == 0) {
            System.out.println("The waiting room is empty.");
            return;
        }
        int now = system.getClock();
        System.out.printf("%-4s %-60s %s%n", "Pos", "Patient", "Waiting");
        for (int i = 0; i < list.length; i++) {
            System.out.printf("%-4d %-60s %d min%n", i + 1, list[i], list[i].waitingTime(now));
        }
    }

    private void findPatient() {
        int id = InputHelper.readInt("Patient ID: ");
        Patient p = system.find(id);
        if (p == null) {
            System.out.println("No patient with ID " + id + ".");
            return;
        }
        System.out.println(p);
        System.out.println("Treatment time: " + p.getTreatmentMinutes() + " min");
        if (p.getStatus() == PatientStatus.WAITING) {
            System.out.printf("Waiting for %d min, position %d in the queue.%n",
                    p.waitingTime(system.getClock()), system.queuePosition(id));
        } else {
            System.out.printf("Treated at %s after waiting %d min.%n",
                    Patient.clock(p.getTreatmentStartTime()), p.waitingTime(0));
        }
    }

    private void advanceClock() {
        int minutes = InputHelper.readInt("Minutes to advance: ", 0, 24 * 60);
        system.advanceClock(minutes);
        System.out.println("Clock is now " + Patient.clock(system.getClock()));
    }

    private void loadDataset() {
        String file = InputHelper.readLine("File [Enter '-' for " + DEFAULT_DATASET + "]: ");
        if (file.equals("-")) {
            file = DEFAULT_DATASET;
        }
        try {
            PatientLoader.Result r = PatientLoader.load(file);
            int added = 0;
            int rejected = 0;
            for (Patient p : r.patients()) {
                try {
                    system.add(p);
                    added++;
                } catch (IllegalArgumentException e) {
                    rejected++;   // id already used in this shift
                }
            }
            System.out.printf("Loaded %d patients (%d bad lines, %d duplicate ids). Clock set to %s.%n",
                    added, r.errorCount(), rejected, Patient.clock(system.getClock()));
            for (String err : r.errors()) {
                System.out.println("  skipped " + err);
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void showReport() {
        ShiftReport report = new ShiftReport(system.treatedPatients());
        if (report.totalTreated() == 0) {
            System.out.println("No patients treated yet.");
            return;
        }
        System.out.print(report.format(5));
    }

    private void comparePolicies() {
        String file = InputHelper.readLine("Dataset [Enter '-' for " + DEFAULT_DATASET + "]: ");
        if (file.equals("-")) {
            file = DEFAULT_DATASET;
        }
        int doctors = InputHelper.readInt("Number of doctors (1-20): ", 1, 20);
        try {
            Patient[] patients = PatientLoader.load(file).patients();
            if (patients.length == 0) {
                System.out.println("The dataset is empty.");
                return;
            }
            System.out.print(PolicyComparison.compare(patients, doctors));
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void resetShift() {
        system = new HospitalSystem();
        System.out.println("New shift started. All data cleared.");
    }
}
