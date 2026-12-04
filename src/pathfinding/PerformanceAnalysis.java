package pathfinding;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;

public class PerformanceAnalysis {

    private static final int[] GRID_SIZES = {100, 200};
    private static final double[] WALL_PROBABILITIES = {0.15, 0.25, 0.30};

    private static final int[] REQUEST_COUNTS = {10, 50, 100};
    private static final int[] THREAD_COUNTS = {1, 2, 4, 8};

    private static final int REPEATS = 5;

    private static final Path RESULTS_DIRECTORY = Paths.get("results");

    private static final Path CSV_FILE =
            RESULTS_DIRECTORY.resolve("performance_results.csv");

    private static final String CSV_HEADER =
            "RunTime,GridSize,WallProbability,Cores,"
            + "Requests,Threads,Sequential_ms,"
            + "Parallel_ms,Speedup,Efficiency,Correct";

    public static void main(String[] args) throws IOException {

        Files.createDirectories(RESULTS_DIRECTORY);

        boolean writeHeader =
                !Files.exists(CSV_FILE) || Files.size(CSV_FILE) == 0;

        String runTime = LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        );

        int cores = Runtime.getRuntime().availableProcessors();

        System.out.println("Available processors: " + cores);
        System.out.println("Each time = median of " + REPEATS + " runs");

        try (BufferedWriter writer = Files.newBufferedWriter(
                CSV_FILE,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND
        )) {

            if (writeHeader) {
                writer.write(CSV_HEADER);
                writer.newLine();
                writer.flush();
            }

            for (int gridSize : GRID_SIZES) {
                for (double wallProbability : WALL_PROBABILITIES) {

                    Grid grid = buildRandomGrid(gridSize, gridSize, wallProbability, 7L);

                    System.out.printf("%n===== Grid %dx%d, walls %.0f%% =====%n",
                            gridSize, gridSize, wallProbability * 100);

                   
                    List<PathRequest> warm =
                            PathRequestGenerator.generateRandomRequests(grid, 20, 1L);

                    System.out.println("Starting warm-up...");

                    for (int i = 0; i < 3; i++) {
                        new SequentialPath(new BFS()).runAll(warm);
                        for (int threads : THREAD_COUNTS) {
                            new ParallelPathfindingEngine(new BFS(), threads).runAll(warm);
                        }
                    }

                    System.out.println("Warm-up completed!");
                    System.out.println();

                    System.out.printf(
                            "%-9s %-8s %-14s %-14s %-9s %-11s %-8s%n",
                            "Requests", "Threads", "Sequential(ms)", "Parallel(ms)",
                            "Speedup", "Efficiency", "Correct"
                    );

                    for (int count : REQUEST_COUNTS) {

                        List<PathRequest> requests =
                                PathRequestGenerator.generateRandomRequests(
                                        grid, count, 42L
                                );

                        List<pathfinding.Path> expected = null;

                        double[] seqTimes = new double[REPEATS];

                        for (int i = 0; i < REPEATS; i++) {

                            SequentialPath sequential = new SequentialPath(new BFS());

                            List<pathfinding.Path> result = sequential.runAll(requests);

                            seqTimes[i] = sequential.getLastRunTimeMillis();

                            if (expected == null) {
                                expected = result;
                            }
                        }

                        double seqMs = median(seqTimes);

                        for (int threads : THREAD_COUNTS) {

                            double[] parTimes = new double[REPEATS];

                            boolean allCorrect = true;

                            for (int i = 0; i < REPEATS; i++) {

                                ParallelPathfindingEngine engine =
                                        new ParallelPathfindingEngine(
                                                new BFS(), threads
                                        );

                                List<pathfinding.Path> actual = engine.runAll(requests);

                                parTimes[i] = engine.getLastRunTimeMillis();

                                allCorrect &= sameResults(expected, actual);
                            }

                            double parMs = median(parTimes);

                            double speedup = parMs > 0 ? seqMs / parMs : 0;

                            double efficiency = speedup / threads;

                            System.out.printf(
                                    "%-9d %-8d %-14.2f %-14.2f %-9.2f %-11.2f %-8s%n",
                                    count, threads, seqMs, parMs,
                                    speedup, efficiency, allCorrect
                            );

                            writer.write(String.format(
                                    Locale.US,
                                    "%s,%d,%.2f,%d,%d,%d,%.4f,%.4f,%.4f,%.4f,%s",
                                    runTime, gridSize, wallProbability, cores,
                                    count, threads, seqMs, parMs,
                                    speedup, efficiency, allCorrect
                            ));

                            writer.newLine();

                            writer.flush();
                        }
                    }
                }
            }
        }

        System.out.println("\nBenchmark completed!");
        System.out.println("Results saved to: " + CSV_FILE.toAbsolutePath());
    }

    private static double median(double[] values) {

        double[] sorted = values.clone();

        Arrays.sort(sorted);

        int mid = sorted.length / 2;

        if (sorted.length % 2 == 1) {
            return sorted[mid];
        }

        return (sorted[mid - 1] + sorted[mid]) / 2.0;
    }

    private static boolean sameResults(
            List<pathfinding.Path> a,
            List<pathfinding.Path> b
    ) {

        if (a == null || b == null) {
            return a == b;
        }

        if (a.size() != b.size()) {
            return false;
        }

        for (int i = 0; i < a.size(); i++) {

            pathfinding.Path first = a.get(i);
            pathfinding.Path second = b.get(i);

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

    private static Grid buildRandomGrid(
            int rows,
            int cols,
            double wallProbability,
            long seed
    ) {

        Random random = new Random(seed);

        boolean[][] map = new boolean[rows][cols];

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                map[r][c] = random.nextDouble() >= wallProbability;
            }
        }

        return new Grid(map);
    }
}
