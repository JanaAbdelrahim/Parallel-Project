# Parallel Pathfinding on a Grid (Multiple Shortest Paths)

CS471 – Parallel Processing, Fall 2026 – **Project 6**

A Java application that finds shortest paths on a 2D grid with obstacles (BFS for unweighted grids, Dijkstra for weighted grids) and processes **many independent path requests** either sequentially or in parallel using `ExecutorService` + `Callable<Path>` + `Future`. It includes a benchmark runner, a Swing GUI, performance plots, and unit tests.

- **Team number:** `<TEAM NUMBER>`
- **Team members:** `<NAME 1>`, `<NAME 2>`, `<NAME 3>`, `<NAME 4>`, `<NAME 5>`
- **GUI framework / IDE:** Java Swing / `<IntelliJ IDEA or VS Code>`

---

## 1. Requirements

| Tool | Version |
|------|---------|
| JDK | 11 or newer (developed with a recent JDK; no external libraries) |
| Python 3 (optional, only to regenerate the plots) | pandas, seaborn, matplotlib, jupyter |

No Maven/Gradle and no third-party Java libraries are needed.

## 2. Project structure

```
src/
├── Main.java                          Entry point: opens the GUI
├── PathfindingExperiment.java         Benchmark: times, speedup, efficiency, throughput, correctness
├── PathfindingTests.java              Unit tests (plain Java, no libraries)
├── pathfinding/
│   ├── Cell.java                      A (row, col) position
│   ├── Grid.java                      2D map of walkable / blocked cells (validates its input)
│   ├── Path.java                      Ordered list of cells; empty = no path
│   ├── PathRequest.java               Grid + start + goal (validates start/goal)
│   ├── PathFinder.java                interface: Path findPath(PathRequest)
│   ├── BFS.java                       Shortest path on an unweighted grid
│   ├── Dijkstra.java                  Cheapest path on a weighted grid (cell weights)
│   ├── SequentialPath.java            Runs a batch of requests one after another
│   ├── ParallelPathfindingEngine.java Runs a batch with a fixed thread pool (Callable<Path> + Future)
│   ├── PathRequestGenerator.java      Random (reproducible) batches of requests
│   ├── GridPanel.java / PathfindingGUI.java   Swing GUI
│   └── performance_analysis.ipynb     Notebook that builds the summary table and plots
└── results/                           performance_results.csv, summary_table.csv and PNG plots
```

## 3. Build

All commands are run from the `src` folder:

```bash
cd src
javac Main.java PathfindingExperiment.java PathfindingTests.java
```

(`javac` automatically compiles the classes in the `pathfinding` package that they use.)

## 4. Run

### 4.1 GUI application

```bash
java Main
```

### 4.2 Benchmark (experiment)

```bash
java PathfindingExperiment
```

Prints a table to the console (roughly 1–3 minutes depending on the machine) and **overwrites** `results/performance_results.csv`.

### 4.3 Unit tests

```bash
java PathfindingTests
```

Expected last line: `Passed: 25   Failed: 0`.

### 4.4 Regenerate the plots (optional)

```bash
cd pathfinding
jupyter notebook performance_analysis.ipynb
```

Run all cells. It reads `../results/performance_results.csv` and writes `summary_table.csv` and the PNG plots into `results/`.

## 5. Using the GUI

1. **Set Start / Set Goal / Draw Walls** – choose a mode, then click (or drag for walls) on the grid.
2. **Clear Walls / Random Walls** – reset the maze or generate a random one (25 % walls).
3. Choose the **algorithm** (BFS or Dijkstra), the number of **requests** and the number of **threads**.
4. **Run Sequential**, **Run Parallel**, or **Compare Both**.
5. The first request (Start → Goal) is drawn on the grid; the bottom panel shows time, found paths, and, for *Compare Both*, the speedup and whether the sequential and parallel results match.
6. **Clear Path** removes the drawn path.

Dijkstra uses random cell weights (1–9) and reports the total path cost.

## 6. Design

- **Separation of concerns:** data model (`Grid`, `Cell`, `Path`, `PathRequest`), algorithms (`PathFinder` → `BFS`, `Dijkstra`), orchestration (`SequentialPath`, `ParallelPathfindingEngine`), experiments (`PathfindingExperiment`, `PathRequestGenerator`), and presentation (`GridPanel`, `PathfindingGUI`).
- **Parallelism:** the requests are independent, so each request becomes one `Callable<Path>` submitted to a fixed-size `ThreadPoolExecutor`; results are collected from the `Future`s **in request order**. Grids, requests and finders are read-only during a run and each `findPath` call uses only local data structures, so there is no shared mutable state and no locking.
- **Timing:** the pool's threads are pre-started before the timer begins, so thread creation is not counted; each benchmark point is the **median of 5 runs** after a warm-up.
- **Correctness check:** every parallel run is compared with the sequential result (same paths, same order) and reported in the `Correct` column.

## 7. Experiments

Configurations: grids 100×100 and 200×200; wall probability 15 %, 25 %, 30 %; 10 / 50 / 100 requests; threads 1, 2, 4, 8 and the number of CPU cores; BFS and Dijkstra.

Outputs in `src/results/`:

- `performance_results.csv` – raw measurements
- `summary_table.csv` – averaged table
- `speedup_*.png`, `efficiency_*.png`, `time_*.png`, `throughput_*.png` (one per algorithm)

Highlights (12-core machine): all parallel results were identical to the sequential ones; the best case (Dijkstra, 200×200, 30 % walls, 100 requests, 12 threads) went from 252.94 ms to 29.38 ms (**8.61× speedup**). BFS levels off after 4–8 threads. See the report for the full analysis.

## 8. Bonus features

- Interactive Swing GUI: draw walls, set start/goal, random maze, run sequential / parallel / compare, path drawn on the grid.
- Weighted cells with Dijkstra (with total path cost).
- Extra analysis: efficiency, throughput and per-thread-count plots.

## 9. Notes

- Results of the benchmark depend on the machine (cores, load); re-running overwrites `performance_results.csv`.
- A blocked start/goal or an invalid grid/weight matrix throws an exception with a clear message; an unreachable goal returns an empty `Path` (`isFound() == false`).
