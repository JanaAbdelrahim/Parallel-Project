package pathfinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadPoolExecutor;


public class ParallelPathfindingEngine {

    private final PathFinder pathFinder;
    private final int threadCount;
    private long lastRunTimeNanos;

    public ParallelPathfindingEngine(PathFinder pathFinder, int threadCount) {
        this.pathFinder = Objects.requireNonNull(pathFinder, "PathFinder cannot be null");
        if (threadCount <= 0) {
            throw new IllegalArgumentException("Thread count must be at least 1");
        }
        this.threadCount = threadCount;
    }

    public List<Path> runAll(List<PathRequest> requests) {
        Objects.requireNonNull(requests, "Requests cannot be null");

        List<Callable<Path>> tasks = new ArrayList<>(requests.size());
        for (PathRequest request : requests) {
            tasks.add(() -> pathFinder.findPath(request));
        }

        ThreadPoolExecutor executor = (ThreadPoolExecutor) Executors.newFixedThreadPool(threadCount);
        try {

            executor.prestartAllCoreThreads();

            long startTime = System.nanoTime();

            List<Future<Path>> futures = new ArrayList<>(tasks.size());
            for (Callable<Path> task : tasks) {
                futures.add(executor.submit(task));
            }

            List<Path> results = new ArrayList<>(futures.size());
            for (Future<Path> future : futures) {
                results.add(future.get());
            }

            lastRunTimeNanos = System.nanoTime() - startTime;
            return results;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); 
            throw new RuntimeException("Parallel pathfinding was interrupted", e);
        } catch (ExecutionException e) {
            throw new RuntimeException("A pathfinding task failed", e.getCause());
        } finally {
            executor.shutdownNow();
        }
    }

    public int getThreadCount() {
        return threadCount;
    }

    public long getLastRunTimeNanos() {
        return lastRunTimeNanos;
    }

    public double getLastRunTimeMillis() {
        return lastRunTimeNanos / 1_000_000.0;
    }
}
