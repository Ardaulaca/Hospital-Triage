package hospital.bench;

import edu.princeton.cs.algs4.MinPQ;
import edu.princeton.cs.algs4.Queue;
import hospital.core.PatientComparators;
import hospital.data.PatientGenerator;
import hospital.ds.BinaryHeapPQ;
import hospital.ds.MergeSort;
import hospital.model.Patient;
import hospital.sim.FifoWaitingLine;
import hospital.sim.PriorityWaitingLine;
import hospital.sim.ShiftSimulator;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * PERFORMANCE MEASUREMENTS for different input sizes.
 *
 *   A) N inserts followed by N removals:
 *        own BinaryHeapPQ  vs  algs4 MinPQ  vs  algs4 Queue (FIFO)
 *      theory: heap O(N log N) total (O(log N) per operation), FIFO O(N) total (O(1) per operation)
 *   B) a full simulated shift with the priority policy vs. the FIFO policy
 *   C) our own MergeSort on N patients, theory O(N log N)
 *
 * Every measurement: 1 warm-up run (lets the JIT compile the code), then 5 timed runs,
 * the MEDIAN is reported. Times come from System.nanoTime().
 *
 * Run:  java -Xmx2g -cp out:lib/algs4.jar hospital.bench.Benchmark   -> also writes results/benchmark.csv
 */
public final class Benchmark {

    private static final int RUNS = 5;
    private static final long SEED = 2026;
    private static final int DOCTORS = 3;   // shift length grows with N, so 3 doctors keep the load at ~93%

    private static long sink;   // consumed results, so the JIT cannot remove the work

    private Benchmark() {
    }

    public static void main(String[] args) throws IOException {
        int[] sizes = {1_000, 10_000, 100_000, 1_000_000};
        String csv = run(sizes, true);
        Path out = Path.of("results", "benchmark.csv");
        Files.createDirectories(out.getParent());
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(out))) {
            w.print(csv);
        }
        System.out.println("\nSaved " + out);
    }

    /** Small version for the menu (a few seconds). */
    public static void runQuick() {
        run(new int[] {1_000, 10_000, 100_000}, true);
    }

    private static String run(int[] sizes, boolean print) {
        StringBuilder csv = new StringBuilder("experiment,structure,n,median_ms,ns_per_op\n");
        if (print) {
            System.out.println("A) N inserts + N removals (median of " + RUNS + " runs)");
            System.out.printf("%10s %16s %16s %16s%n", "N", "own heap (ms)", "algs4 MinPQ (ms)", "algs4 Queue (ms)");
        }
        for (int n : sizes) {
            Patient[] data = PatientGenerator.generate(n, SEED);
            double heap = median(() -> ownHeap(data));
            double minpq = median(() -> algs4MinPQ(data));
            double fifo = median(() -> algs4Queue(data));
            if (print) {
                System.out.printf("%,10d %16.2f %16.2f %16.2f%n", n, heap, minpq, fifo);
            }
            row(csv, "insert+remove", "own BinaryHeapPQ", n, heap, 2L * n);
            row(csv, "insert+remove", "algs4 MinPQ", n, minpq, 2L * n);
            row(csv, "insert+remove", "algs4 Queue", n, fifo, 2L * n);
        }

        if (print) {
            System.out.println("\nB) Full shift simulation (median of " + RUNS + " runs)");
            System.out.printf("%10s %8s %18s %18s%n", "N", "doctors", "priority (ms)", "FIFO (ms)");
        }
        for (int n : sizes) {
            Patient[] data = PatientGenerator.generate(n, SEED);
            ShiftSimulator sim = new ShiftSimulator(DOCTORS);
            double pq = median(() -> sink += sim.run(data, new PriorityWaitingLine()).size());
            double fifo = median(() -> sink += sim.run(data, new FifoWaitingLine()).size());
            if (print) {
                System.out.printf("%,10d %8d %18.2f %18.2f%n", n, sim.getDoctors(), pq, fifo);
            }
            row(csv, "simulation", "priority policy", n, pq, n);
            row(csv, "simulation", "FIFO policy", n, fifo, n);
        }

        if (print) {
            System.out.println("\nC) Own MergeSort of N patients by triage order (median of " + RUNS + " runs)");
            System.out.printf("%10s %14s %20s%n", "N", "time (ms)", "ns / (N log2 N)");
        }
        for (int n : sizes) {
            Patient[] data = PatientGenerator.generate(n, SEED);
            double ms = median(() -> {
                Patient[] copy = data.clone();
                MergeSort.sort(copy, PatientComparators.TRIAGE_ORDER);
                sink += copy[0].getId();
            });
            double perNLogN = ms * 1e6 / (n * (Math.log(n) / Math.log(2)));
            if (print) {
                System.out.printf("%,10d %14.2f %20.2f%n", n, ms, perNLogN);
            }
            row(csv, "sort", "own MergeSort", n, ms, n);
        }
        return csv.toString();
    }

    // ------------------------------------------------------------------
    // workloads
    // ------------------------------------------------------------------

    private static void ownHeap(Patient[] data) {
        BinaryHeapPQ<Patient> pq = new BinaryHeapPQ<>(PatientComparators.TRIAGE_ORDER);
        for (Patient p : data) {
            pq.insert(p);
        }
        while (!pq.isEmpty()) {
            sink += pq.delMin().getId();
        }
    }

    private static void algs4MinPQ(Patient[] data) {
        MinPQ<Patient> pq = new MinPQ<>(PatientComparators.TRIAGE_ORDER);
        for (Patient p : data) {
            pq.insert(p);
        }
        while (!pq.isEmpty()) {
            sink += pq.delMin().getId();
        }
    }

    private static void algs4Queue(Patient[] data) {
        Queue<Patient> q = new Queue<>();
        for (Patient p : data) {
            q.enqueue(p);
        }
        while (!q.isEmpty()) {
            sink += q.dequeue().getId();
        }
    }

    // ------------------------------------------------------------------
    // timing helpers
    // ------------------------------------------------------------------

    /** Median wall-clock time in milliseconds of RUNS runs, after one warm-up run. */
    private static double median(Runnable task) {
        task.run();   // warm-up
        double[] t = new double[RUNS];
        for (int i = 0; i < RUNS; i++) {
            long start = System.nanoTime();
            task.run();
            t[i] = (System.nanoTime() - start) / 1e6;
        }
        Arrays.sort(t);
        return t[RUNS / 2];
    }

    private static void row(StringBuilder csv, String exp, String structure, int n, double ms, long ops) {
        csv.append(String.format(java.util.Locale.ROOT, "%s,%s,%d,%.3f,%.1f%n",
                exp, structure, n, ms, ms * 1e6 / ops));
    }
}
