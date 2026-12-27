package hospital.data;

import edu.princeton.cs.algs4.In;
import edu.princeton.cs.algs4.Queue;
import edu.princeton.cs.algs4.SeparateChainingHashST;
import hospital.model.Patient;

/**
 * Reads patients from a CSV file with the algs4 In class.
 *
 * Format (first line is the header):
 *   id,name,urgency,arrivalMinute,treatmentMinutes
 *   1,Ana Petrovski,3,4,22
 *
 * Bad lines (wrong number of fields, not a number, urgency outside 1..5, duplicate id ...)
 * are skipped and reported instead of stopping the program.
 */
public final class PatientLoader {

    public static final String HEADER = "id,name,urgency,arrivalMinute,treatmentMinutes";

    private PatientLoader() {
    }

    /** Result of loading a file: the valid patients plus a message for every skipped line. */
    public static final class Result {
        private final Patient[] patients;
        private final Queue<String> errors;

        Result(Patient[] patients, Queue<String> errors) {
            this.patients = patients;
            this.errors = errors;
        }

        public Patient[] patients() {
            return patients;
        }

        public Iterable<String> errors() {
            return errors;
        }

        public int errorCount() {
            return errors.size();
        }
    }

    public static Result load(String file) {
        In in;
        try {
            in = new In(file);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Cannot open file: " + file);
        }
        Queue<Patient> valid = new Queue<>();
        Queue<String> errors = new Queue<>();
        SeparateChainingHashST<Integer, Boolean> seenIds = new SeparateChainingHashST<>();

        int lineNo = 0;
        while (in.hasNextLine()) {
            String line = in.readLine();
            lineNo++;
            if (line == null || line.isBlank()) {
                continue;
            }
            if (lineNo == 1 && line.trim().startsWith("id,")) {
                continue;   // header
            }
            String[] f = line.split(",");
            if (f.length != 5) {
                errors.enqueue("line " + lineNo + ": expected 5 fields, found " + f.length);
                continue;
            }
            try {
                int id = Integer.parseInt(f[0].trim());
                int urgency = Integer.parseInt(f[2].trim());
                int arrival = Integer.parseInt(f[3].trim());
                int treatment = Integer.parseInt(f[4].trim());
                if (seenIds.contains(id)) {
                    errors.enqueue("line " + lineNo + ": duplicate id " + id);
                    continue;
                }
                Patient p = new Patient(id, f[1], urgency, arrival, treatment);   // validates
                seenIds.put(id, Boolean.TRUE);
                valid.enqueue(p);
            } catch (NumberFormatException e) {
                errors.enqueue("line " + lineNo + ": not a number");
            } catch (IllegalArgumentException e) {
                errors.enqueue("line " + lineNo + ": " + e.getMessage());
            }
        }
        in.close();

        Patient[] patients = new Patient[valid.size()];
        int i = 0;
        for (Patient p : valid) {
            patients[i++] = p;
        }
        return new Result(patients, errors);
    }
}
