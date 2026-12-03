package pathfinding;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class ParallelDemo {

    private static final int GRID_SIZE = 300;                      
    private static final double WALL_PROBABILITY = 0.25;          
    private static final int[] REQUEST_COUNTS = {10, 50, 100};
    private static final int[] THREAD_COUNTS = {1, 2, 4, 8};
    private static final int REPEATS = 5;                         

    public static void main(String[] args) {
        Grid grid = buildRandomGrid(GRID_SIZE, GRID_SIZE, WALL_PROBABILITY, 7L);

        List<PathRequest> warm = PathRequestGenerator.generateRandomRequests(grid, 20, 1L);
        for (int i = 0; i < 3; i++) {
            new SequentialPath(new BFS()).runAll(warm);
            new ParallelPathfindingEngine(new BFS(), 4).runAll(warm);
        }

        System.out.println("Available processors: " + Runtime.getRuntime().availableProcessors());
        System.out.println("Each time = median of " + REPEATS + " runs");
        System.out.printf("%-9s %-8s %-14s %-14s %-9s %-8s%n",
                "Requests", "Threads", "Sequential(ms)", "Parallel(ms)", "Speedup", "Correct");

        for (int count : REQUEST_COUNTS) {
            List<PathRequest> requests = PathRequestGenerator.generateRandomRequests(grid, count, 42L);

            List<Path> expected = null;
            double[] seqTimes = new double[REPEATS];
            for (int i = 0; i < REPEATS; i++) {
                System.gc();
                SequentialPath sequential = new SequentialPath(new BFS());
                List<Path> result = sequential.runAll(requests);
                seqTimes[i] = sequential.getLastRunTimeMillis();
                if (expected == null) expected = result;
            }
            double seqMs = median(seqTimes);

            for (int threads : THREAD_COUNTS) {
                double[] parTimes = new double[REPEATS];
                boolean allCorrect = true;
                for (int i = 0; i < REPEATS; i++) {
                    System.gc();
                    ParallelPathfindingEngine engine = new ParallelPathfindingEngine(new BFS(), threads);
                    List<Path> actual = engine.runAll(requests);
                    parTimes[i] = engine.getLastRunTimeMillis();
                    allCorrect &= sameResults(expected, actual);
                }
                double parMs = median(parTimes);

                System.out.printf("%-9d %-8d %-14.2f %-14.2f %-9.2f %-8s%n",
                        count, threads, seqMs, parMs, seqMs / parMs, allCorrect);
            }
        }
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

    private static boolean sameResults(List<Path> a, List<Path> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            if (!a.get(i).getCells().equals(b.get(i).getCells())) return false;
        }
        return true;
    }

    private static Grid buildRandomGrid(int rows, int cols, double wallProbability, long seed) {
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