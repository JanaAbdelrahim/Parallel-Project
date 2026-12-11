import pathfinding.*;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;


public class PathfindingExperiment {

    private static final int[] GRID_SIZES = {100, 200};
    private static final double[] WALL_PROBABILITIES = {0.15, 0.25, 0.30};
    private static final int[] REQUEST_COUNTS = {10, 50, 100};
    private static final int[] BASE_THREAD_COUNTS = {1, 2, 4, 8};
    private static final int REPEATS = 5;

    private static final long GRID_SEED = 7L;
    private static final long REQUEST_SEED = 42L;
    private static final long WEIGHT_SEED = 11L;

    private static final java.nio.file.Path RESULTS_DIRECTORY = Paths.get(
            Files.isDirectory(Paths.get("src")) ? "src/results" : "results");
    private static final java.nio.file.Path CSV_FILE = RESULTS_DIRECTORY.resolve("performance_results.csv");

    private static final String CSV_HEADER =
            "RunTime,Algorithm,GridSize,WallProbability,Cores,Requests,Reachable,Threads,"
                    + "Sequential_ms,Parallel_ms,Speedup,Efficiency,"
                    + "Seq_Throughput,Par_Throughput,Correct";

    public static void main(String[] args) throws IOException {

        Files.createDirectories(RESULTS_DIRECTORY);
        String runTime = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        int cores = Runtime.getRuntime().availableProcessors();
        int[] threadCounts = threadCounts(cores);

        System.out.println("Available processors: " + cores);
        System.out.println("Thread counts: " + Arrays.toString(threadCounts));
        System.out.println("Each time = median of " + REPEATS + " runs");
        System.out.println("Throughput = requests completed per second (req/s)");

       
        try (BufferedWriter writer = Files.newBufferedWriter(CSV_FILE, StandardCharsets.UTF_8)) {

            writer.write(CSV_HEADER);
            writer.newLine();
            writer.flush();

            for (int gridSize : GRID_SIZES) {
                for (double wallProbability : WALL_PROBABILITIES) {

                    Grid grid = buildRandomGrid(gridSize, gridSize, wallProbability, GRID_SEED);
                    int[][] weights = buildRandomWeights(gridSize, gridSize, WEIGHT_SEED);

                    String[] names = {"BFS", "Dijkstra"};
                    PathFinder[] finders = {new BFS(), new Dijkstra(weights)};

                    for (int f = 0; f < finders.length; f++) {
                        String name = names[f];
                        PathFinder finder = finders[f];

                        System.out.printf("%n===== %s | Grid %dx%d | walls %.0f%% =====%n",
                                name, gridSize, gridSize, wallProbability * 100);

                        warmUp(grid, finder, threadCounts);

                        System.out.printf("%-9s %-10s %-8s %-14s %-14s %-9s %-11s %-13s %-13s %-8s%n",
                                "Requests", "Reachable", "Threads", "Sequential(ms)", "Parallel(ms)",
                                "Speedup", "Efficiency", "Seq(req/s)", "Par(req/s)", "Correct");

                        for (int count : REQUEST_COUNTS) {

                            List<PathRequest> requests =
                                    PathRequestGenerator.generateRandomRequests(grid, count, REQUEST_SEED);

                            List<Path> expected = null;
                            double[] seqTimes = new double[REPEATS];
                            for (int i = 0; i < REPEATS; i++) {
                                SequentialPath sequential = new SequentialPath(finder);
                                List<Path> result = sequential.runAll(requests);
                                seqTimes[i] = sequential.getLastRunTimeMillis();
                                if (expected == null) {
                                    expected = result;
                                }
                            }
                            double seqMs = median(seqTimes);

                            int reachable = 0;
                            for (Path p : expected) {
                                if (p.isFound()) {
                                    reachable++;
                                }
                            }

                            for (int threads : threadCounts) {
                                double[] parTimes = new double[REPEATS];
                                boolean allCorrect = true;

                                for (int i = 0; i < REPEATS; i++) {
                                    ParallelPathfindingEngine engine =
                                            new ParallelPathfindingEngine(finder, threads);
                                    List<Path> actual = engine.runAll(requests);
                                    parTimes[i] = engine.getLastRunTimeMillis();
                                    allCorrect &= sameResults(expected, actual);
                                }

                                double parMs = median(parTimes);
                                double speedup = parMs > 0 ? seqMs / parMs : 0;
                                double efficiency = speedup / threads;
                                double seqThroughput = throughput(count, seqMs);
                                double parThroughput = throughput(count, parMs);

                                System.out.printf("%-9d %-10d %-8d %-14.2f %-14.2f %-9.2f %-11.2f %-13.1f %-13.1f %-8s%n",
                                        count, reachable, threads, seqMs, parMs, speedup, efficiency,
                                        seqThroughput, parThroughput, allCorrect);

                                writer.write(String.format(Locale.US,
                                        "%s,%s,%d,%.2f,%d,%d,%d,%d,%.4f,%.4f,%.4f,%.4f,%.2f,%.2f,%s",
                                        runTime, name, gridSize, wallProbability, cores, count, reachable,
                                        threads, seqMs, parMs, speedup, efficiency,
                                        seqThroughput, parThroughput, allCorrect));
                                writer.newLine();
                                writer.flush();
                            }
                        }
                    }
                }
            }
        }

        System.out.println("\nExperiment completed!");
        System.out.println("Results saved to: " + CSV_FILE.toAbsolutePath());
    }

   
    static int[] threadCounts(int cores) {
        return java.util.stream.IntStream
                .concat(Arrays.stream(BASE_THREAD_COUNTS), java.util.stream.IntStream.of(cores))
                .distinct().sorted().toArray();
    }

    private static void warmUp(Grid grid, PathFinder finder, int[] threadCounts) {
        List<PathRequest> warm = PathRequestGenerator.generateRandomRequests(grid, 20, 1L);
        System.out.println("Starting warm-up...");
        for (int i = 0; i < 3; i++) {
            new SequentialPath(finder).runAll(warm);
            for (int threads : threadCounts) {
                new ParallelPathfindingEngine(finder, threads).runAll(warm);
            }
        }
        System.out.println("Warm-up completed!");
    }

   
    static double throughput(int requests, double millis) {
        return millis > 0 ? requests * 1000.0 / millis : 0;
    }

    static double median(double[] values) {
        double[] sorted = values.clone();
        Arrays.sort(sorted);
        int mid = sorted.length / 2;
        if (sorted.length % 2 == 1) {
            return sorted[mid];
        }
        return (sorted[mid - 1] + sorted[mid]) / 2.0;
    }

   
    static boolean sameResults(List<Path> a, List<Path> b) {
        if (a == null || b == null) {
            return a == b;
        }
        if (a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            Path first = a.get(i);
            Path second = b.get(i);
            if (first == null || second == null) {
                if (first != second) {
                    return false;
                }
            } else if (!Objects.equals(first.getCells(), second.getCells())) {
                return false;
            }
        }
        return true;
    }

    static Grid buildRandomGrid(int rows, int cols, double wallProbability, long seed) {
        Random random = new Random(seed);
        boolean[][] map = new boolean[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                map[r][c] = random.nextDouble() >= wallProbability;
            }
        }
        return new Grid(map);
    }

   
    static int[][] buildRandomWeights(int rows, int cols, long seed) {
        Random random = new Random(seed);
        int[][] weights = new int[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                weights[r][c] = 1 + random.nextInt(9);
            }
        }
        return weights;
    }
}