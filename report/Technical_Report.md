---
title: "Hospital Patient Priority Management System"
subtitle: "Data Structures – Individual Term Project 2026/2027 · Project 5 · Technical Report"
author: "Arda Ulaca · Student ID 1008298 · GitHub: https://github.com/<your-username>/hospital-triage"
---

# 1. Introduction and project objectives

In an emergency department patients are not treated in order of arrival: a patient with chest pain is seen before a patient with a sprained ankle, even if the latter arrived earlier. Among patients with the same urgency, the one who arrived first is treated first. This is a classic application of a **priority queue**.

The objectives of the project are:

* to build a working Java triage application that registers patients, keeps the waiting room ordered by urgency and arrival time, treats the next patient, looks up any patient by id and produces end-of-shift reports;
* to implement the core data structure – a **binary-heap priority queue** – independently, and to use the Princeton *algs4* library for the supporting structures;
* to simulate the same patient stream with an **ordinary FIFO queue** and compare the waiting times per urgency level (the required comparison);
* to measure the cost of the operations for growing input sizes and relate the measurements to the theoretical complexities.

# 2. Problem definition

A patient has an id, a name, an **urgency level** from 1 (critical) to 5 (non-urgent), an **arrival time** and a treatment duration. Time is measured in minutes since the start of the shift, which makes every simulation reproducible.

The waiting room must always give the patient that is (1) most urgent and, among equally urgent patients, (2) the earliest arrived. Formally, patients are ordered by the key *(urgency, arrivalTime, id)* and the system repeatedly removes the minimum – exactly the *delete-minimum* operation of a priority queue. The id is the final tie-breaker so that the order is always fully defined.

With a FIFO queue the order is simply arrival time. The question the comparison answers is: *how much do critical patients gain from triage, and what does it cost the other patients?*

# 3. Functional requirements

| # | Requirement | Where it is implemented |
|---|---|---|
| F1 | Register new patients | `HospitalSystem.register()`, menu 1 |
| F2 | Assign a priority (urgency 1–5) to each patient, with validation | `Patient` constructor, `InputHelper.readInt(…,1,5)` |
| F3 | Organize patients by urgency (then arrival time) | `PatientComparators.TRIAGE_ORDER`, `BinaryHeapPQ` |
| F4 | Process patients according to priority ("treat next") | `HospitalSystem.treatNext()`, menu 2 |
| F5 | Maintain a waiting list and show it in priority order | `waitingListInPriorityOrder()`, menu 3 |
| F6 | Display patient information and waiting status by id | `HospitalSystem.find()`, `queuePosition()`, menu 4 |
| F7 | Reports about treated patients and waiting times | `ShiftReport`, menu 7 |
| F8 | Compare the priority policy with a FIFO policy | `ShiftSimulator`, `PolicyComparison`, menu 8 |
| F9 | Load patient data from a file, skipping bad lines | `PatientLoader`, menu 6 |

# 4. System design and UML class diagram

The code is organized in eight packages (Figure 1):

* **model** – `Patient` and `PatientStatus`.
* **ds** – the student's own data structures: `BinaryHeapPQ<Key>` and `MergeSort`.
* **core** – `HospitalSystem` (the interactive triage desk), `ShiftReport` and `PatientComparators`.
* **sim** – the shift simulator. `WaitingLine` is an interface with three implementations (own heap, algs4 MinPQ, algs4 FIFO Queue). Because `ShiftSimulator` only talks to the interface, the *same* patient array can be processed with every policy, and the only difference between two runs is the policy.
* **data** – `PatientGenerator` (simulated dataset with a fixed seed) and `PatientLoader` (CSV reader built on algs4 `In`).
* **app / bench / test** – the menu, the benchmark and the test runner.

`HospitalSystem` *owns* (composition) its three structures: a hash symbol table `registry` for lookup by id, the heap `waiting` for the waiting room, and a `Queue` `treated` that logs patients in treatment order. The diagram is shown on the next page (rotated).

\newpage

![Figure 1 – UML class diagram (full size and editable source in report/uml/)](img/class_diagram_rot.png){height=21cm}

# 5. Selected algorithms and data structures

| Structure | Source | Role in the project | Why this choice |
|---|---|---|---|
| **BinaryHeapPQ** | **own** | Waiting room ordered by `TRIAGE_ORDER` | O(log N) insert and delete-min; a sorted array would need O(N) per insert |
| **MergeSort** | **own** | Waiting list in priority order, reports sorted by waiting time, arrival order in the simulator | O(N log N) guaranteed and **stable**: equal waits keep arrival order |
| MinPQ | algs4 | Reference policy; correctness check and speed comparison for the own heap | Same algorithm as ours, so results must be identical |
| MaxPQ | algs4 | "Longest waits" report (top-K by waiting time) | Delete-maximum gives the K largest values in O(N log N + K log N) |
| Queue | algs4 | FIFO baseline policy; log of treated patients | O(1) enqueue/dequeue, keeps insertion order |
| SeparateChainingHashST | algs4 (the book's "HashST") | Registry: patient id → record; duplicate-id detection in the loader | O(1) average lookup; ids have no useful order, so a BST is not needed |
| Comparator | java.util | `TRIAGE_ORDER`, `ARRIVAL_ORDER`, `BY_WAITING_TIME` | One structure, several orders, no change to `Patient` |
| In | algs4 | Reading the CSV files | Simple line-based input |

**Library code vs. own code.** Everything in `edu.princeton.cs.algs4` (file `lib/algs4.jar`) is library code. `hospital.ds.BinaryHeapPQ` and `hospital.ds.MergeSort` were written from scratch; all other classes in the `hospital` packages are also the student's own application code.

# 6. Implementation details

**Own binary heap.** The keys are stored in a resizing array `heap[1..n]`; index 0 is unused so that the children of `k` are `2k` and `2k+1` and the parent is `k/2`. `insert` puts the key at position `n+1` and **swims** it up while it is smaller than its parent. `delMin` saves the root, moves the last key to the root and **sinks** it down, always swapping with the smaller child. The array doubles when full and halves when only a quarter is used, so the space stays O(N). The ordering is supplied by a `Comparator`, which makes the class generic (it is also tested with `Integer`). `isHeapOrdered()` checks the invariant *parent ≤ children* and is used by the tests.

```java
private void sink(int k) {
    while (2 * k <= n) {
        int child = 2 * k;
        if (child < n && less(child + 1, child)) child++;   // smaller child
        if (!less(child, k)) break;                          // order restored
        exchange(k, child);
        k = child;
    }
}
```

**Triage order.** `TRIAGE_ORDER = comparingInt(urgency).thenComparingInt(arrivalTime).thenComparingInt(id)`. A heap is not a stable structure, so the arrival time must be *part of the key*; otherwise two U2 patients could come out in the wrong order.

**Waiting list without destroying the heap.** The heap array is copied (`toArray`) and the copy is sorted with the own merge sort – O(N log N), and the waiting room stays intact.

**Simulator.** A discrete-event loop: the earliest-free doctor is chosen; if nobody waits, the doctor stays idle until the next arrival; every patient who has arrived by that moment joins the `WaitingLine`; the policy chooses the next patient; the doctor is busy for the treatment time. A global clock that never runs backwards was added after a test (T16) exposed negative waiting times when an idle doctor's "free since" time lay in the past.

**Input validation and error handling.** `Patient` rejects urgency outside 1–5, empty names, negative times and non-positive treatment times; `HospitalSystem.add` rejects duplicate ids; the loader skips and reports malformed lines (wrong field count, non-numeric values, invalid urgency, duplicate id); `InputHelper` re-asks on non-numeric or out-of-range input; an empty queue returns "Nobody is waiting" instead of crashing.

**Dataset.** `PatientGenerator` (seed 42) creates the files `patients_100/1000/10000.csv`. Urgency mix 5/15/30/30/20 %; treatment times 30–60, 20–40, 15–30, 10–20 and 5–15 minutes for U1…U5 (about 20 minutes on average); one arrival every 7.2 minutes. With **3 doctors** the load is therefore about 20 / (3 × 7.2) ≈ **93 %** for every N – busy enough that a waiting line builds up.

# 7. Algorithm comparison and complexity analysis

## 7.1 Complexity

| Operation | Own heap / MinPQ | FIFO Queue | Notes |
|---|---|---|---|
| insert / enqueue | O(log N) | O(1) | heap: swim over at most log₂N levels |
| delete-min / dequeue | O(log N) | O(1) | heap: sink over at most log₂N levels |
| peek | O(1) | O(1) | |
| space | O(N) | O(N) | array (heap) vs. linked nodes (queue) |
| registry lookup by id | – | – | SeparateChainingHashST: O(1) average |
| waiting list in order | O(N log N) | – | copy + merge sort, O(N) extra space |
| longest K waits | O(N log N + K log N) | – | algs4 MaxPQ |
| whole simulation | O(N log N) | O(N log N) | both sort arrivals first; queue work O(N log Q) vs. O(N), Q = queue length |

## 7.2 Waiting times: priority queue vs. FIFO

The same patient stream was processed with both policies (3 doctors). Average and maximum waits in minutes:

**N = 100 (one 12-hour shift)**

| U | Level | N | PQ avg | PQ max | FIFO avg | FIFO max |
|---|---|---|---|---|---|---|
| 1 | Critical | 4 | **3.0** | **6** | 15.3 | 23 |
| 2 | Emergent | 8 | **3.3** | **8** | 19.3 | 59 |
| 3 | Urgent | 32 | **9.6** | 50 | 21.6 | 55 |
| 4 | Less urgent | 28 | 16.6 | 94 | 15.9 | 52 |
| 5 | Non-urgent | 28 | 71.9 | 288 | 15.9 | 55 |
| | All patients | 100 | 28.2 | | 18.0 | |

**N = 10,000**

| U | Level | N | PQ avg | PQ max | FIFO avg | FIFO max |
|---|---|---|---|---|---|---|
| 1 | Critical | 485 | **3.9** | **19** | 35.1 | 198 |
| 2 | Emergent | 1512 | **5.3** | **43** | 37.2 | 206 |
| 3 | Urgent | 2964 | **10.6** | **118** | 37.2 | 207 |
| 4 | Less urgent | 2948 | 41.8 | 320 | 37.3 | 210 |
| 5 | Non-urgent | 2091 | 211.7 | 1341 | 38.2 | 208 |
| | All patients | 10,000 | 60.7 | | 37.3 | |

(N = 1,000 shows the same pattern; see `results/comparison_1000.txt`.)

![Figure 2 – Average waiting time per urgency level, N = 10,000](img/chart_waits.png)

**Interpretation.** With FIFO every urgency level waits about the same (≈ 37 min at N = 10,000), because the queue ignores urgency. With the priority queue critical patients wait **3.9 min instead of 35.1 (−89 %)** and their worst case drops from 198 to 19 minutes – the medical goal of triage. The price is paid by the non-urgent patients: 211.7 instead of 38.2 minutes on average. The **overall** average also rises (60.7 vs. 37.3) because urgent patients have the *longest* treatments; serving long jobs first makes more people wait behind them (the opposite of the "shortest job first" rule that minimizes the mean wait). The priority queue therefore does not minimize the average – it minimizes the waits of the patients for whom waiting is dangerous, which is the correct objective in an emergency department. A real system would add *aging* (raising the priority of patients who have waited too long) to bound the U5 waits.

# 8. Testing methodology and results

`hospital.test.TestRunner` runs 16 tests without an external framework; each prints PASS/FAIL and the program exits with code 1 on failure. They cover normal operation, edge cases, a reference comparison with the library and different dataset sizes.

| # | Test | Type | Result |
|---|---|---|---|
| T01 | Most urgent patient is treated first | normal | PASS |
| T02 | Same urgency → earlier arrival first | tie-break | PASS |
| T03 | Own heap = algs4 MinPQ order on 10,000 shuffled patients | reference | PASS |
| T04 | Heap invariant after 100,000 random insert/delete operations (resizing) | stress | PASS |
| T05 | Empty queue: treatNext → null; delMin/min throw | edge | PASS |
| T06 | Urgency 0, 6, −1 and empty name rejected | validation | PASS |
| T07 | Unknown id → null, no queue position | edge | PASS |
| T08 | Duplicate id rejected | edge | PASS |
| T09 | FIFO line keeps arrival order | normal | PASS |
| T10 | MergeSort correct and stable; empty array | normal/edge | PASS |
| T11 | Loader skips 4 bad lines (bad urgency, missing field, not a number, duplicate id) | validation | PASS |
| T12 | Empty file → 0 patients; missing file → clear error | edge | PASS |
| T13 | PQ lowers critical avg/max waits vs. FIFO (N = 100) | comparison | PASS |
| T14 | Simulation with own heap = with algs4 MinPQ (N = 2,000) | reference | PASS |
| T15 | Report averages and longest waits are correct | normal | PASS |
| T16 | No negative waits for N = 100, 1,000, 10,000 and 1–300 doctors | sizes/regression | PASS |

Result: **16 passed, 0 failed** (`results/test_output.txt`). T16 was written after a bug was found (Section 6) and now guards against it. Evidence of the running application (loading, priority list, lookup, invalid input, report) is in `results/app_session.txt`; an excerpt:

```
Loaded 100 patients (0 bad lines, 0 duplicate ids). Clock set to 11:47.
Patient ID: No patient with ID 9999.
Now treating: #8  Ali Stojanov  U1 (Critical) arrived 01:43  TREATED
Urgency (1 = critical ... 5 = non-urgent):   Please enter a number between 1 and 5.
Registered: #101  Test Patient  U1 (Critical) arrived 12:02  WAITING
Position in queue: 3
```

# 9. Performance evaluation

**Setup.** `hospital.bench.Benchmark`; Java 21 (OpenJDK), Intel Xeon 2.3 GHz, 2 cores. Each value is the **median of 5 runs after one warm-up run**, measured with `System.nanoTime()`. Raw data: `results/benchmark.csv`.

**A) N inserts followed by N removals (ms)**

| N | own BinaryHeapPQ | algs4 MinPQ | algs4 Queue (FIFO) |
|---|---|---|---|
| 1,000 | 0.36 | 0.44 | 0.17 |
| 10,000 | 3.57 | 3.23 | 0.25 |
| 100,000 | 58.39 | 58.08 | 1.90 |
| 1,000,000 | 1,043.50 | 974.46 | 16.90 |

![Figure 3 – N inserts + N removals (log–log scale)](img/chart_insert_remove.png)

The FIFO queue grows linearly (×10 per decade: 1.9 → 16.9 ms). The heaps grow faster than linearly, as predicted by N log N: from 100,000 to 1,000,000 the time grows ×17.9, while N log₂N grows ×12; the extra factor comes from cache misses – a large heap array of references to objects scattered in memory. **The own heap and algs4 MinPQ perform almost the same** (about 7 % apart at N = 10⁶), which is expected because they implement the same algorithm; and the heap is ~60× slower than the FIFO queue at N = 10⁶ – the O(log N) vs. O(1) difference from Section 7.1.

**B) Full shift simulation, 3 doctors (ms)**

| N | priority policy | FIFO policy |
|---|---|---|
| 1,000 | 0.27 | 0.26 |
| 10,000 | 1.67 | 0.57 |
| 100,000 | 11.61 | 3.78 |
| 1,000,000 | 129.63 | 45.29 |

![Figure 4 – Full simulation time (log–log scale)](img/chart_simulation.png)

In the simulation the heap never holds all N patients – only those currently waiting (at most 55 at N = 10,000). The heap operations therefore cost O(log Q) with a small Q, and 1,000,000 simulated patients take only 130 ms, versus 1,044 ms for inserting a million keys into one heap. The priority policy is about 3× slower than FIFO, which is negligible next to the medical benefit.

**C) Own MergeSort of N patients (ms)**: 0.22, 2.15, 21.19 and 533.4 ms for N = 10³…10⁶. The normalized cost per *N log₂N* stays within 13–27 ns, confirming O(N log N); the jump at 10⁶ is again a memory effect (two arrays of 10⁶ references).

# 10. Conclusion and possible improvements

The application fulfils all functional requirements: patients are registered with validated urgency, the waiting room is kept in triage order by an independently implemented binary heap, the most urgent and earliest patient is always treated next, any patient can be found by id in constant average time, and end-of-shift reports show treated patients, average and maximum waits per level and the longest waits. The comparison shows that a priority queue reduces the waiting time of critical patients by about 89 % compared with FIFO, at the cost of longer waits for non-urgent patients and a higher overall average. The measurements match the theory: O(1) per operation for the FIFO queue, O(log N) for the heap, O(N log N) for merge sort, and identical performance of the own heap and the library heap.

Possible improvements: **aging** to bound the waits of low-urgency patients; an **indexed priority queue** (`IndexMinPQ`) so that a patient's urgency can be changed or a patient can leave the queue in O(log N); several doctors in the interactive mode; saving the shift to a file; and a d-ary heap to reduce cache misses for very large queues.

# 11. References

1. R. Sedgewick and K. Wayne, *Algorithms*, 4th Edition, Addison-Wesley, 2011 – Section 2.4 (Priority Queues), Section 2.2 (Mergesort), Section 3.4 (Hash Tables).
2. algs4 library and documentation: https://algs4.cs.princeton.edu/code/ – source: https://github.com/kevin-wayne/algs4
3. Oracle, *Java SE 21 API – java.util.Comparator*: https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/Comparator.html
4. Data Structures – Individual Term Project, Assignment Brief and Project Catalogue, 2026/2027.
