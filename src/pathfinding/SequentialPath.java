package pathfinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class SequentialPath {

    private final PathFinder pathFinder;
    private long lastRunTimeNanos;

    public SequentialPath(PathFinder pathFinder) {
        this.pathFinder = Objects.requireNonNull(pathFinder, "PathFinder cannot be null");
    }

    public List<Path> runAll(List<PathRequest> requests) {
        Objects.requireNonNull(requests, "Requests cannot be null");

        List<Path> results = new ArrayList<>(requests.size());

        long startTime = System.nanoTime();
        for (PathRequest request : requests) {
            results.add(pathFinder.findPath(request));
        }
        lastRunTimeNanos = System.nanoTime() - startTime;

        return results;
    }

    public long getLastRunTimeNanos() {
        return lastRunTimeNanos;
    }

    public double getLastRunTimeMillis() {
        return lastRunTimeNanos / 1_000_000.0;
    }
}