package hospital.data;

import hospital.core.PatientComparators;
import hospital.ds.MergeSort;
import hospital.model.Patient;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/**
 * DATA GENERATOR (required because the dataset is simulated).
 *
 * Creates N patients for one shift with a fixed random seed, so the same command always
 * produces the same file.
 *
 *   Urgency mix (typical emergency department):  U1 5%, U2 15%, U3 30%, U4 30%, U5 20%
 *   Treatment time by urgency (minutes):         U1 30-60, U2 20-40, U3 15-30, U4 10-20, U5 5-15
 *   Time span = N x 7.2 minutes (100 patients -> one 12-hour shift; larger N = a longer period
 *   of the same department), arrivals uniform.
 *
 * With 3 doctors the average load is about 93% for EVERY N (average treatment ~20 min,
 * one arrival every 7.2 min, 3 doctors), so a waiting line builds up and the choice of
 * policy (priority vs. FIFO) clearly matters. Keep the number of doctors at 3 for all sizes.
 *
 * Run:  java -cp out:lib/algs4.jar hospital.data.PatientGenerator 100 42 data/patients_100.csv
 */
public final class PatientGenerator {

    public static final double MINUTES_PER_PATIENT = 7.2;

    private static final int[] URGENCY_PERCENT = {0, 5, 15, 30, 30, 20};
    private static final int[] MIN_TREATMENT = {0, 30, 20, 15, 10, 5};
    private static final int[] MAX_TREATMENT = {0, 60, 40, 30, 20, 15};

    private static final String[] FIRST = {
        "Ana", "Marko", "Elena", "Ali", "Ivana", "Stefan", "Mila", "Arben", "Sara", "Nikola",
        "Ema", "Luka", "Teodora", "Bojan", "Lea", "Filip", "Ajla", "David", "Jana", "Emir",
        "Maja", "Kristijan", "Zeynep", "Petar", "Hana", "Viktor", "Dora", "Mehmet", "Iva", "Damjan"
    };
    private static final String[] LAST = {
        "Petrovski", "Nikolova", "Yilmaz", "Stojanov", "Krasniqi", "Ilievska", "Demir", "Jovanov",
        "Ristova", "Hoxha", "Trajkov", "Popovska", "Kaya", "Angelov", "Dimitrova", "Berisha",
        "Todorov", "Mitreva", "Celik", "Georgiev"
    };

    private PatientGenerator() {
    }

    public static Patient[] generate(int n, long seed) {
        if (n < 0) {
            throw new IllegalArgumentException("n cannot be negative.");
        }
        Random rnd = new Random(seed);
        int shiftMinutes = Math.max(1, (int) Math.round(n * MINUTES_PER_PATIENT));
        Patient[] patients = new Patient[n];
        for (int i = 0; i < n; i++) {
            int urgency = randomUrgency(rnd);
            int arrival = rnd.nextInt(shiftMinutes);
            int treatment = MIN_TREATMENT[urgency]
                    + rnd.nextInt(MAX_TREATMENT[urgency] - MIN_TREATMENT[urgency] + 1);
            String name = FIRST[rnd.nextInt(FIRST.length)] + " " + LAST[rnd.nextInt(LAST.length)];
            patients[i] = new Patient(i + 1, name, urgency, arrival, treatment);
        }
        // ids follow arrival order, as a real registration desk would number them
        MergeSort.sort(patients, PatientComparators.ARRIVAL_ORDER);
        Patient[] renumbered = new Patient[n];
        for (int i = 0; i < n; i++) {
            Patient p = patients[i];
            renumbered[i] = new Patient(i + 1, p.getName(), p.getUrgency(),
                    p.getArrivalTime(), p.getTreatmentMinutes());
        }
        return renumbered;
    }

    private static int randomUrgency(Random rnd) {
        int r = rnd.nextInt(100);
        int cumulative = 0;
        for (int u = Patient.MIN_URGENCY; u <= Patient.MAX_URGENCY; u++) {
            cumulative += URGENCY_PERCENT[u];
            if (r < cumulative) {
                return u;
            }
        }
        return Patient.MAX_URGENCY;
    }

    public static void write(Patient[] patients, String file) throws IOException {
        Path path = Path.of(file);
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(path, StandardCharsets.UTF_8))) {
            out.println(PatientLoader.HEADER);
            for (Patient p : patients) {
                out.printf("%d,%s,%d,%d,%d%n", p.getId(), p.getName(), p.getUrgency(),
                        p.getArrivalTime(), p.getTreatmentMinutes());
            }
        }
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 3) {
            System.out.println("Usage: PatientGenerator <count> <seed> <output.csv>");
            return;
        }
        int n = Integer.parseInt(args[0]);
        long seed = Long.parseLong(args[1]);
        Patient[] patients = generate(n, seed);
        write(patients, args[2]);
        System.out.println("Wrote " + n + " patients to " + args[2] + " (seed " + seed + ")");
    }
}
