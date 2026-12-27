# Hospital Patient Priority Management System

Data Structures – Individual Term Project 2026/2027 (Project 5)
Student: **Arda Ulaca** (ID 1008298)
GitHub repository: `https://github.com/<your-username>/hospital-triage`  ← replace with your link

An emergency-department triage simulator in Java. Patients are treated by **urgency first
(1 = critical … 5 = non-urgent), then by arrival time**. The same patient stream can also be
processed with an ordinary **FIFO queue** to show why a priority queue is needed.

## Requirements
- Java **17** or newer (`java -version`)
- Princeton **algs4** library – included as `lib/algs4.jar`
  (built from the official source, https://github.com/kevin-wayne/algs4; the same classes as
  https://algs4.cs.princeton.edu/code/)

## Project structure
```
src/hospital/
  model/   Patient, PatientStatus                     – domain objects
  ds/      BinaryHeapPQ, MergeSort                    – OWN implementations (written from scratch)
  core/    HospitalSystem, ShiftReport, PatientComparators
  sim/     ShiftSimulator, WaitingLine (+3 policies), SimulationResult, PolicyComparison
  data/    PatientGenerator (dataset generator), PatientLoader (CSV via algs4 In)
  bench/   Benchmark                                  – timings for different N
  test/    TestRunner                                 – 16 test cases
  app/     HospitalApp (menu), InputHelper
data/      patients_100.csv, patients_1000.csv, patients_10000.csv
results/   benchmark.csv, comparison_*.txt, test_output.txt, ...
report/    Technical report (PDF), UML diagram and charts
```

## Compile
Linux / macOS:
```
javac -cp lib/algs4.jar -d out $(find src -name "*.java")
```
Windows (PowerShell or cmd) – or simply run `build.bat`:
```
dir /s /b src\*.java > sources.txt
javac -cp lib\algs4.jar -d out @sources.txt
```
IntelliJ IDEA: open the folder, *File → Project Structure → Libraries → + → Java* and add
`lib/algs4.jar`, mark `src` as *Sources Root*, then run `hospital.app.HospitalApp`.

## Run
| What | Linux / macOS | Windows |
|---|---|---|
| Application (menu) | `java -cp out:lib/algs4.jar hospital.app.HospitalApp` | `java -cp "out;lib\algs4.jar" hospital.app.HospitalApp` |
| Tests | `java -cp out:lib/algs4.jar hospital.test.TestRunner` | `java -cp "out;lib\algs4.jar" hospital.test.TestRunner` |
| Priority vs FIFO | `java -cp out:lib/algs4.jar hospital.sim.PolicyComparison data/patients_100.csv 3` | same with `;` |
| Benchmark | `java -Xmx3g -cp out:lib/algs4.jar hospital.bench.Benchmark` | same with `;` |
| Generate data | `java -cp out:lib/algs4.jar hospital.data.PatientGenerator 100 42 data/patients_100.csv` | same with `;` |

Windows shortcuts: `build.bat`, `run.bat`, `test.bat`, `benchmark.bat`.

## Menu
```
 1) Register patient          2) Treat next patient
 3) Waiting list (priority)   4) Find patient by ID
 5) Advance clock             6) Load dataset file
 7) End-of-shift report       8) Compare priority vs FIFO
 9) Quick benchmark          10) Start a new shift
```
The shift clock counts minutes from 00:00. A registered patient arrives at the current clock
time; "Treat next" always takes the most urgent, earliest-arrived patient. Loading a dataset
puts all of its patients into the waiting room at once (a stress scenario) and moves the clock
to the last arrival.

## Dataset
`data/*.csv` are **simulated** by `hospital.data.PatientGenerator` (seed 42), format:
```
id,name,urgency,arrivalMinute,treatmentMinutes
1,Bojan Krasniqi,3,12,17
```
Urgency mix 5/15/30/30/20 %, treatment time depends on urgency, one arrival every 7.2 min on
average → about 93 % load with 3 doctors. Bad lines in a file are skipped and reported.

## Tests
`TestRunner` contains 16 tests (normal cases and edge cases: empty queue, invalid urgency,
unknown id, duplicate id, malformed and empty files, tie-breaking, 100 000 random heap
operations, comparison with algs4 MinPQ). Expected output ends with `16 passed, 0 failed`.

## Library code vs. own code
- **algs4 (library):** `MinPQ`, `MaxPQ`, `Queue`, `SeparateChainingHashST` (the book's hash
  symbol table, "HashST"), `In`.
- **Own implementation:** `hospital.ds.BinaryHeapPQ` (binary-heap priority queue – the core
  algorithm) and `hospital.ds.MergeSort` (stable merge sort with a Comparator).
