package hospital.model;

/**
 * One patient record.
 *
 * Urgency follows a five-level triage scale: 1 = critical (resuscitation) ... 5 = non-urgent.
 * Times are minutes since the start of the shift, so the simulation does not depend on the
 * real clock and every run is reproducible.
 */
public class Patient {

    public static final int MIN_URGENCY = 1;
    public static final int MAX_URGENCY = 5;

    private static final String[] URGENCY_LABELS = {
        "", "Critical", "Emergent", "Urgent", "Less urgent", "Non-urgent"
    };

    private final int id;
    private final String name;
    private final int urgency;
    private final int arrivalTime;        // minute of the shift when the patient arrived
    private final int treatmentMinutes;   // how long the treatment takes (used by the simulator)

    private PatientStatus status = PatientStatus.WAITING;
    private int treatmentStartTime = -1;  // -1 while still waiting

    public Patient(int id, String name, int urgency, int arrivalTime, int treatmentMinutes) {
        if (id <= 0) {
            throw new IllegalArgumentException("Patient id must be positive: " + id);
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Patient name cannot be empty.");
        }
        if (!isValidUrgency(urgency)) {
            throw new IllegalArgumentException("Urgency must be between " + MIN_URGENCY
                    + " and " + MAX_URGENCY + ", got " + urgency);
        }
        if (arrivalTime < 0) {
            throw new IllegalArgumentException("Arrival time cannot be negative: " + arrivalTime);
        }
        if (treatmentMinutes <= 0) {
            throw new IllegalArgumentException("Treatment time must be positive: " + treatmentMinutes);
        }
        this.id = id;
        this.name = name.trim();
        this.urgency = urgency;
        this.arrivalTime = arrivalTime;
        this.treatmentMinutes = treatmentMinutes;
    }

    public static boolean isValidUrgency(int urgency) {
        return urgency >= MIN_URGENCY && urgency <= MAX_URGENCY;
    }

    public static String urgencyLabel(int urgency) {
        return isValidUrgency(urgency) ? URGENCY_LABELS[urgency] : "?";
    }

    /** Marks the patient as treated at the given minute. */
    public void markTreated(int startTime) {
        if (status == PatientStatus.TREATED) {
            throw new IllegalStateException("Patient " + id + " was already treated.");
        }
        if (startTime < arrivalTime) {
            throw new IllegalArgumentException("Treatment cannot start before arrival.");
        }
        this.treatmentStartTime = startTime;
        this.status = PatientStatus.TREATED;
    }

    /** Waiting time in minutes: until treatment for treated patients, until 'now' for waiting ones. */
    public int waitingTime(int now) {
        if (status == PatientStatus.TREATED) {
            return treatmentStartTime - arrivalTime;
        }
        return Math.max(0, now - arrivalTime);
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getUrgency() {
        return urgency;
    }

    public int getArrivalTime() {
        return arrivalTime;
    }

    public int getTreatmentMinutes() {
        return treatmentMinutes;
    }

    public PatientStatus getStatus() {
        return status;
    }

    public int getTreatmentStartTime() {
        return treatmentStartTime;
    }

    /** Formats a minute of the shift as hh:mm (the shift starts at 00:00). */
    public static String clock(int minute) {
        return String.format("%02d:%02d", minute / 60, minute % 60);
    }

    @Override
    public String toString() {
        return String.format("#%-5d %-22s U%d %-11s arrived %s  %s",
                id, name, urgency, "(" + urgencyLabel(urgency) + ")", clock(arrivalTime), status);
    }
}
