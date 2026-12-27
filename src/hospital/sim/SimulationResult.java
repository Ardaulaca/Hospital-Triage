package hospital.sim;

import hospital.model.Patient;

/**
 * Outcome of one simulated shift: the order in which patients were treated and how long
 * each one waited. The Patient objects themselves are not modified, so the same records
 * can be reused for another policy.
 */
public class SimulationResult {

    private final String policy;
    private final Patient[] order;   // treatment order
    private final int[] waits;       // waits[i] belongs to order[i]
    private final int[] count = new int[Patient.MAX_URGENCY + 1];
    private final long[] totalWait = new long[Patient.MAX_URGENCY + 1];
    private final int[] maxWait = new int[Patient.MAX_URGENCY + 1];
    private final int maxQueueLength;

    public SimulationResult(String policy, Patient[] order, int[] waits, int maxQueueLength) {
        this.policy = policy;
        this.order = order;
        this.waits = waits;
        this.maxQueueLength = maxQueueLength;
        for (int i = 0; i < order.length; i++) {
            int u = order[i].getUrgency();
            count[u]++;
            totalWait[u] += waits[i];
            maxWait[u] = Math.max(maxWait[u], waits[i]);
        }
    }

    public String getPolicy() {
        return policy;
    }

    public int size() {
        return order.length;
    }

    public Patient treatedAt(int i) {
        return order[i];
    }

    public int waitAt(int i) {
        return waits[i];
    }

    public int count(int urgency) {
        return count[urgency];
    }

    public double averageWait(int urgency) {
        return count[urgency] == 0 ? 0.0 : (double) totalWait[urgency] / count[urgency];
    }

    public int maxWait(int urgency) {
        return maxWait[urgency];
    }

    public double overallAverageWait() {
        long sum = 0;
        for (int w : waits) {
            sum += w;
        }
        return waits.length == 0 ? 0.0 : (double) sum / waits.length;
    }

    public int maxQueueLength() {
        return maxQueueLength;
    }
}
