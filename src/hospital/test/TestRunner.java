package hospital.test;

import edu.princeton.cs.algs4.MinPQ;
import hospital.core.HospitalSystem;
import hospital.core.PatientComparators;
import hospital.core.ShiftReport;
import hospital.data.PatientGenerator;
import hospital.data.PatientLoader;
import hospital.ds.BinaryHeapPQ;
import hospital.ds.MergeSort;
import hospital.model.Patient;
import hospital.sim.Algs4PriorityWaitingLine;
import hospital.sim.FifoWaitingLine;
import hospital.sim.PriorityWaitingLine;
import hospital.sim.ShiftSimulator;
import hospital.sim.SimulationResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.NoSuchElementException;

/**
 * Test cases (normal operations and edge cases) without any external test framework.
 *
 * Run:  java -cp out:lib/algs4.jar hospital.test.TestRunner
 * Every test prints PASS or FAIL; the program exits with code 1 if any test fails.
 */
public final class TestRunner {

    private static int passed;
    private static int failed;

    private TestRunner() {
    }

    public static void main(String[] args) throws Exception {
        run("T01 Most urgent patient is treated first", TestRunner::mostUrgentFirst);
        run("T02 Same urgency -> earlier arrival first (tie-break)", TestRunner::tieBreakByArrival);
        run("T03 Own heap gives the same order as algs4 MinPQ (10,000 patients)", TestRunner::heapMatchesAlgs4);
        run("T04 Heap stays ordered through 100,000 mixed operations (resizing)", TestRunner::heapInvariantUnderLoad);
        run("T05 Empty queue: treatNext returns null, delMin throws", TestRunner::emptyQueue);
        run("T06 Invalid urgency (0, 6, -1) is rejected", TestRunner::invalidUrgency);
        run("T07 Unknown patient id returns null", TestRunner::unknownId);
        run("T08 Duplicate patient id is rejected", TestRunner::duplicateId);
        run("T09 FIFO line keeps arrival order", TestRunner::fifoOrder);
        run("T10 MergeSort sorts correctly and is stable", TestRunner::mergeSortStable);
        run("T11 Loader skips bad lines and duplicate ids, keeps good ones", TestRunner::loaderBadLines);
        run("T12 Empty data file loads 0 patients without crashing", TestRunner::loaderEmptyFile);
        run("T13 Simulation: priority lowers critical waits vs FIFO (100 patients)", TestRunner::priorityHelpsCritical);
        run("T14 Simulation: own heap and algs4 MinPQ give identical waits", TestRunner::simulationSameAsAlgs4);
        run("T15 Report: averages and longest waits are correct", TestRunner::reportValues);
        run("T16 Simulation: no negative waits, nobody starts before arrival (1-300 doctors)", TestRunner::noNegativeWaits);

        System.out.printf("%n%d passed, %d failed%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ------------------------------------------------------------------
    // tests
    // ------------------------------------------------------------------

    private static void mostUrgentFirst() {
        HospitalSystem s = new HospitalSystem();
        s.register("Sprained ankle", 5, 10);
        s.register("Chest pain", 1, 45);
        s.register("Broken arm", 3, 20);
        check(s.treatNext().getName().equals("Chest pain"), "U1 should be first");
        check(s.treatNext().getName().equals("Broken arm"), "U3 should be second");
        check(s.treatNext().getName().equals("Sprained ankle"), "U5 should be last");
    }

    private static void tieBreakByArrival() {
        HospitalSystem s = new HospitalSystem();
        s.register("First", 2, 10);
        s.advanceClock(5);
        s.register("Second", 2, 10);
        s.advanceClock(5);
        s.register("Critical late", 1, 10);
        check(s.treatNext().getName().equals("Critical late"), "U1 beats earlier U2");
        check(s.treatNext().getName().equals("First"), "earlier arrival wins among U2");
        check(s.treatNext().getName().equals("Second"), "later arrival last");
    }

    private static void heapMatchesAlgs4() {
        Patient[] data = shuffled(PatientGenerator.generate(10_000, 7));
        BinaryHeapPQ<Patient> own = new BinaryHeapPQ<>(PatientComparators.TRIAGE_ORDER);
        MinPQ<Patient> ref = new MinPQ<>(PatientComparators.TRIAGE_ORDER);
        for (Patient p : data) {
            own.insert(p);
            ref.insert(p);
        }
        while (!ref.isEmpty()) {
            check(own.delMin() == ref.delMin(), "orders differ");
        }
        check(own.isEmpty(), "own heap should be empty");
    }

    private static void heapInvariantUnderLoad() {
        BinaryHeapPQ<Integer> pq = new BinaryHeapPQ<>(Integer::compare);
        java.util.Random r = new java.util.Random(1);
        int size = 0;
        for (int i = 0; i < 100_000; i++) {
            if (size == 0 || r.nextInt(3) > 0) {
                pq.insert(r.nextInt(1000));
                size++;
            } else {
                int min = pq.min();
                check(pq.delMin() == min, "delMin must return min()");
                size--;
            }
        }
        check(pq.size() == size, "size mismatch");
        check(pq.isHeapOrdered(), "heap order violated");
        int last = Integer.MIN_VALUE;
        while (!pq.isEmpty()) {
            int x = pq.delMin();
            check(x >= last, "not ascending");
            last = x;
        }
    }

    private static void emptyQueue() {
        HospitalSystem s = new HospitalSystem();
        check(s.treatNext() == null, "treatNext on empty system should return null");
        check(s.waitingListInPriorityOrder().length == 0, "waiting list should be empty");
        BinaryHeapPQ<Integer> pq = new BinaryHeapPQ<>(Integer::compare);
        expectThrows(NoSuchElementException.class, pq::delMin);
        expectThrows(NoSuchElementException.class, pq::min);
    }

    private static void invalidUrgency() {
        HospitalSystem s = new HospitalSystem();
        expectThrows(IllegalArgumentException.class, () -> s.register("X", 0, 10));
        expectThrows(IllegalArgumentException.class, () -> s.register("X", 6, 10));
        expectThrows(IllegalArgumentException.class, () -> s.register("X", -1, 10));
        expectThrows(IllegalArgumentException.class, () -> s.register("  ", 3, 10));
        check(s.registeredCount() == 0, "nothing should be registered");
    }

    private static void unknownId() {
        HospitalSystem s = new HospitalSystem();
        s.register("Ana", 3, 10);
        check(s.find(1) != null, "id 1 exists");
        check(s.find(999) == null, "id 999 does not exist");
        check(s.queuePosition(999) == -1, "unknown id has no queue position");
    }

    private static void duplicateId() {
        HospitalSystem s = new HospitalSystem();
        s.add(new Patient(5, "Ana", 3, 0, 10));
        expectThrows(IllegalArgumentException.class, () -> s.add(new Patient(5, "Other", 1, 0, 10)));
        check(s.registeredCount() == 1 && s.waitingCount() == 1, "duplicate must not be added");
    }

    private static void fifoOrder() {
        FifoWaitingLine line = new FifoWaitingLine();
        Patient a = new Patient(1, "A", 5, 0, 10);
        Patient b = new Patient(2, "B", 1, 1, 10);
        Patient c = new Patient(3, "C", 3, 2, 10);
        line.add(a);
        line.add(b);
        line.add(c);
        check(line.next() == a && line.next() == b && line.next() == c, "FIFO must ignore urgency");
    }

    private static void mergeSortStable() {
        Patient[] data = shuffled(PatientGenerator.generate(5_000, 3));
        Patient[] copy = data.clone();
        MergeSort.sort(copy, PatientComparators.TRIAGE_ORDER);
        check(MergeSort.isSorted(copy, PatientComparators.TRIAGE_ORDER), "not sorted");
        // stability: sort by urgency only; equal urgencies must keep their previous (id) order
        Patient[] byId = data.clone();
        MergeSort.sort(byId, java.util.Comparator.comparingInt(Patient::getId));
        MergeSort.sort(byId, java.util.Comparator.comparingInt(Patient::getUrgency));
        for (int i = 1; i < byId.length; i++) {
            if (byId[i].getUrgency() == byId[i - 1].getUrgency()) {
                check(byId[i].getId() > byId[i - 1].getId(), "stability broken at " + i);
            }
        }
        Patient[] empty = new Patient[0];
        MergeSort.sort(empty, PatientComparators.TRIAGE_ORDER);   // must not crash
    }

    private static void loaderBadLines() throws IOException {
        Path f = Files.createTempFile("patients", ".csv");
        Files.writeString(f, String.join("\n",
                PatientLoader.HEADER,
                "1,Ana Good,3,0,20",
                "2,Bad Urgency,9,5,20",
                "3,Missing field,2,7",
                "abc,Not a number,2,7,10",
                "1,Duplicate Id,4,8,10",
                "",
                "4,Bob Good,1,9,30"));
        PatientLoader.Result r = PatientLoader.load(f.toString());
        check(r.patients().length == 2, "2 valid patients expected, got " + r.patients().length);
        check(r.errorCount() == 4, "4 bad lines expected, got " + r.errorCount());
        Files.delete(f);
    }

    private static void loaderEmptyFile() throws IOException {
        Path f = Files.createTempFile("empty", ".csv");
        PatientLoader.Result r = PatientLoader.load(f.toString());
        check(r.patients().length == 0 && r.errorCount() == 0, "empty file should give nothing");
        Files.delete(f);
        expectThrows(IllegalArgumentException.class, () -> PatientLoader.load("no/such/file.csv"));
    }

    private static void priorityHelpsCritical() {
        Patient[] data = PatientGenerator.generate(100, 42);
        ShiftSimulator sim = new ShiftSimulator(3);
        SimulationResult pq = sim.run(data, new PriorityWaitingLine());
        SimulationResult fifo = sim.run(data, new FifoWaitingLine());
        check(pq.size() == 100 && fifo.size() == 100, "everyone must be treated");
        check(pq.averageWait(1) < fifo.averageWait(1), "critical avg wait should be lower with PQ");
        check(pq.maxWait(1) <= fifo.maxWait(1), "critical max wait should not be higher with PQ");
    }

    private static void simulationSameAsAlgs4() {
        Patient[] data = PatientGenerator.generate(2_000, 11);
        ShiftSimulator sim = new ShiftSimulator(60);
        SimulationResult own = sim.run(data, new PriorityWaitingLine());
        SimulationResult lib = sim.run(data, new Algs4PriorityWaitingLine());
        for (int i = 0; i < own.size(); i++) {
            check(own.treatedAt(i) == lib.treatedAt(i) && own.waitAt(i) == lib.waitAt(i),
                    "difference at position " + i);
        }
    }

    private static void reportValues() {
        HospitalSystem s = new HospitalSystem();
        s.register("A", 2, 10);          // arrives 0
        s.register("B", 2, 10);          // arrives 0
        s.advanceClock(10);
        s.treatNext();                   // A waited 10
        s.advanceClock(20);
        s.treatNext();                   // B waited 30
        ShiftReport r = new ShiftReport(s.treatedPatients());
        check(r.totalTreated() == 2, "2 treated");
        check(Math.abs(r.averageWait(2) - 20.0) < 1e-9, "avg should be 20");
        check(r.maxWait(2) == 30, "max should be 30");
        Patient[] top = r.longestWaits(5);
        check(top.length == 2 && top[0].getName().equals("B"), "B waited longest");
    }

    private static void noNegativeWaits() {
        int[] sizes = {100, 1_000, 10_000};
        for (int n : sizes) {
            Patient[] data = PatientGenerator.generate(n, 42);
            for (int doctors : new int[] {1, n * 3 / 100, 300}) {
                ShiftSimulator sim = new ShiftSimulator(doctors);
                for (SimulationResult r : new SimulationResult[] {
                        sim.run(data, new PriorityWaitingLine()), sim.run(data, new FifoWaitingLine())}) {
                    check(r.size() == n, "everyone must be treated");
                    for (int i = 0; i < r.size(); i++) {
                        check(r.waitAt(i) >= 0, "negative wait for n=" + n + ", doctors=" + doctors);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // helpers
    // ------------------------------------------------------------------

    private interface TestBody {
        void run() throws Exception;
    }

    private static void run(String name, TestBody body) {
        try {
            body.run();
            passed++;
            System.out.println("PASS  " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("FAIL  " + name + "  ->  " + t.getMessage());
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void expectThrows(Class<? extends Throwable> type, TestBody body) {
        try {
            body.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) {
                return;
            }
            throw new AssertionError("expected " + type.getSimpleName() + " but got " + t);
        }
        throw new AssertionError("expected " + type.getSimpleName() + " but nothing was thrown");
    }

    private static Patient[] shuffled(Patient[] a) {
        Patient[] b = a.clone();
        java.util.Random r = new java.util.Random(99);
        for (int i = b.length - 1; i > 0; i--) {
            int j = r.nextInt(i + 1);
            Patient t = b[i];
            b[i] = b[j];
            b[j] = t;
        }
        return b;
    }
}
