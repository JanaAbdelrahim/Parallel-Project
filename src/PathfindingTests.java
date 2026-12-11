import pathfinding.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

public class PathfindingTests {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        // Grid
        run("Grid: null grid rejected", PathfindingTests::gridNull);
        run("Grid: empty grid rejected", PathfindingTests::gridEmpty);
        run("Grid: jagged grid rejected", PathfindingTests::gridJagged);
        run("Grid: walkable / blocked / out-of-bounds", PathfindingTests::gridWalkable);
        run("Grid: setStart/setGoal reject walls and out-of-bounds", PathfindingTests::gridStartGoal);
        run("Grid: input array is copied (defensive copy)", PathfindingTests::gridDefensiveCopy);
        // Path / PathRequest
        run("Path: found / not found / length", PathfindingTests::pathBasics);
        run("PathRequest: wall or out-of-bounds start/goal rejected", PathfindingTests::requestValidation);
        // BFS
        run("BFS: known shortest path", PathfindingTests::bfsKnownPath);
        run("BFS: start equals goal", PathfindingTests::bfsStartIsGoal);
        run("BFS: unreachable goal gives empty path", PathfindingTests::bfsUnreachable);
        run("BFS: path is valid on random grids", PathfindingTests::bfsRandomValid);
        // Dijkstra
        run("Dijkstra: prefers cheaper route over shorter route", PathfindingTests::dijkstraWeighted);
        run("Dijkstra: start equals goal", PathfindingTests::dijkstraStartIsGoal);
        run("Dijkstra: unreachable goal gives empty path", PathfindingTests::dijkstraUnreachable);
        run("Dijkstra: invalid weights rejected", PathfindingTests::dijkstraInvalidWeights);
        run("Dijkstra: optimal cost on random grids (vs reference)", PathfindingTests::dijkstraOptimal);
        run("BFS length == Dijkstra length with unit weights", PathfindingTests::bfsEqualsUnitDijkstra);
        // Execution
        run("SequentialPath: results in request order", PathfindingTests::sequentialOrder);
        run("ParallelEngine: invalid thread count / null rejected", PathfindingTests::parallelInvalid);
        run("ParallelEngine: empty batch", PathfindingTests::parallelEmpty);
        run("ParallelEngine: equals sequential (BFS, many thread counts)", () -> parallelEqualsSequential(false));
        run("ParallelEngine: equals sequential (Dijkstra, many thread counts)", () -> parallelEqualsSequential(true));
        run("ParallelEngine: repeated runs are stable (no races)", PathfindingTests::parallelRepeatable);
        run("PathRequestGenerator: valid, distinct, reproducible requests", PathfindingTests::generatorValid);

        System.out.println();
        System.out.println("Passed: " + passed + "   Failed: " + failed);
        System.exit(failed == 0 ? 0 : 1);
    }

    

    private interface Test { void run() throws Exception; }

    private static void run(String name, Test t) {
        try {
            t.run();
            passed++;
            System.out.println("PASS  " + name);
        } catch (Throwable e) {
            failed++;
            System.out.println("FAIL  " + name + "  ->  " + e);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void expectThrows(Runnable r, String message) {
        try {
            r.run();
        } catch (RuntimeException expected) {
            return;
        }
        throw new AssertionError("Expected exception: " + message);
    }



    private static boolean[][] randomMap(int n, double wallProbability, long seed) {
        Random random = new Random(seed);
        boolean[][] map = new boolean[n][n];
        for (int r = 0; r < n; r++)
            for (int c = 0; c < n; c++)
                map[r][c] = random.nextDouble() >= wallProbability;
        return map;
    }

    private static int[][] randomWeights(int n, long seed) {
        Random random = new Random(seed);
        int[][] w = new int[n][n];
        for (int r = 0; r < n; r++)
            for (int c = 0; c < n; c++)
                w[r][c] = 1 + random.nextInt(9);
        return w;
    }

    private static int[][] unitWeights(int n) {
        int[][] w = new int[n][n];
        for (int[] row : w) Arrays.fill(row, 1);
        return w;
    }

    private static boolean isValidPath(Grid grid, Path path, Cell start, Cell goal) {
        List<Cell> cells = path.getCells();
        if (cells.isEmpty()) return false;
        if (!cells.get(0).equals(start) || !cells.get(cells.size() - 1).equals(goal)) return false;
        for (int i = 0; i < cells.size(); i++) {
            if (!grid.isWalkable(cells.get(i))) return false;
            if (i > 0) {
                int d = Math.abs(cells.get(i).getRow() - cells.get(i - 1).getRow())
                        + Math.abs(cells.get(i).getCol() - cells.get(i - 1).getCol());
                if (d != 1) return false;
            }
        }
        return true;
    }

    private static int pathCost(Path path, int[][] w) {
        int total = 0;
        List<Cell> cells = path.getCells();
        for (int i = 1; i < cells.size(); i++) total += w[cells.get(i).getRow()][cells.get(i).getCol()];
        return total;
    }

    private static int referenceCost(boolean[][] map, int[][] w, Cell s, Cell t) {
        int n = map.length, inf = Integer.MAX_VALUE / 2;
        int[][] d = new int[n][n];
        for (int[] row : d) Arrays.fill(row, inf);
        d[s.getRow()][s.getCol()] = 0;
        int[] dr = {-1, 1, 0, 0}, dc = {0, 0, -1, 1};
        boolean changed = true;
        while (changed) {
            changed = false;
            for (int r = 0; r < n; r++)
                for (int c = 0; c < n; c++) {
                    if (d[r][c] >= inf) continue;
                    for (int k = 0; k < 4; k++) {
                        int a = r + dr[k], b = c + dc[k];
                        if (a >= 0 && b >= 0 && a < n && b < n && map[a][b] && d[r][c] + w[a][b] < d[a][b]) {
                            d[a][b] = d[r][c] + w[a][b];
                            changed = true;
                        }
                    }
                }
        }
        int result = d[t.getRow()][t.getCol()];
        return result >= inf ? -1 : result;
    }

    private static List<Cell> walkableCells(boolean[][] map) {
        List<Cell> list = new ArrayList<>();
        for (int r = 0; r < map.length; r++)
            for (int c = 0; c < map[r].length; c++)
                if (map[r][c]) list.add(new Cell(r, c));
        return list;
    }

    // ---------- Grid ----------

    private static void gridNull() {
        expectThrows(() -> new Grid(null), "null grid");
    }

    private static void gridEmpty() {
        expectThrows(() -> new Grid(new boolean[0][0]), "0 rows");
        expectThrows(() -> new Grid(new boolean[][]{{}}), "0 columns");
    }

    private static void gridJagged() {
        expectThrows(() -> new Grid(new boolean[][]{{true, true}, {true}}), "jagged grid");
    }

    private static void gridWalkable() {
        Grid g = new Grid(new boolean[][]{{true, false}, {true, true}});
        check(g.getRows() == 2 && g.getCols() == 2, "dimensions");
        check(g.isWalkable(new Cell(0, 0)), "(0,0) walkable");
        check(!g.isWalkable(new Cell(0, 1)), "(0,1) is a wall");
        check(!g.isWalkable(new Cell(-1, 0)), "negative row");
        check(!g.isWalkable(new Cell(0, 2)), "column out of range");
        check(!g.isValid(new Cell(2, 0)), "row out of range");
    }

    private static void gridStartGoal() {
        Grid g = new Grid(new boolean[][]{{true, false}, {true, true}});
        g.setStart(new Cell(0, 0));
        g.setGoal(new Cell(1, 1));
        check(g.getStart().equals(new Cell(0, 0)), "start stored");
        check(g.getGoal().equals(new Cell(1, 1)), "goal stored");
        expectThrows(() -> g.setStart(new Cell(0, 1)), "start on wall");
        expectThrows(() -> g.setGoal(new Cell(5, 5)), "goal out of bounds");
    }

    private static void gridDefensiveCopy() {
        boolean[][] map = {{true, true}, {true, true}};
        Grid g = new Grid(map);
        map[0][0] = false;
        check(g.isWalkable(new Cell(0, 0)), "Grid must not change when the source array changes");
    }

    // ---------- Path / PathRequest ----------

    private static void pathBasics() {
        Path empty = new Path(new ArrayList<>());
        check(!empty.isFound() && empty.getLength() == 0, "empty path");
        Path p = new Path(Arrays.asList(new Cell(0, 0), new Cell(0, 1)));
        check(p.isFound() && p.getLength() == 2, "non-empty path");
    }

    private static void requestValidation() {
        Grid g = new Grid(new boolean[][]{{true, false}, {true, true}});
        expectThrows(() -> new PathRequest(g, new Cell(0, 1), new Cell(1, 1)), "start on wall");
        expectThrows(() -> new PathRequest(g, new Cell(0, 0), new Cell(0, 1)), "goal on wall");
        expectThrows(() -> new PathRequest(g, new Cell(0, 0), new Cell(9, 9)), "goal out of bounds");
        PathRequest ok = new PathRequest(g, new Cell(0, 0), new Cell(1, 1));
        check(ok.getStart().equals(new Cell(0, 0)) && ok.getGoal().equals(new Cell(1, 1)), "getters");
    }

    // ---------- BFS ----------

    private static void bfsKnownPath() {
        // . . .
        // # # .
        // . . .      shortest (0,0)->(2,0) must go around: 7 cells
        Grid g = new Grid(new boolean[][]{
                {true, true, true}, {false, false, true}, {true, true, true}});
        Path p = new BFS().findPath(new PathRequest(g, new Cell(0, 0), new Cell(2, 0)));
        check(p.isFound(), "path exists");
        check(p.getLength() == 7, "expected 7 cells but got " + p.getLength());
        check(isValidPath(g, p, new Cell(0, 0), new Cell(2, 0)), "path must be valid");
    }

    private static void bfsStartIsGoal() {
        Grid g = new Grid(new boolean[][]{{true, true}, {true, true}});
        Path p = new BFS().findPath(new PathRequest(g, new Cell(1, 1), new Cell(1, 1)));
        check(p.getLength() == 1 && p.getCells().get(0).equals(new Cell(1, 1)), "single-cell path");
    }

    private static void bfsUnreachable() {
        Grid g = new Grid(new boolean[][]{
                {true, false, true}, {true, false, true}, {true, false, true}});
        Path p = new BFS().findPath(new PathRequest(g, new Cell(0, 0), new Cell(0, 2)));
        check(!p.isFound(), "wall column separates start and goal");
    }

    private static void bfsRandomValid() {
        for (long seed = 1; seed <= 40; seed++) {
            boolean[][] map = randomMap(15, 0.25, seed);
            Grid g = new Grid(map);
            List<Cell> w = walkableCells(map);
            Random rnd = new Random(seed);
            for (int q = 0; q < 5; q++) {
                Cell s = w.get(rnd.nextInt(w.size())), t = w.get(rnd.nextInt(w.size()));
                Path p = new BFS().findPath(new PathRequest(g, s, t));
                if (p.isFound())
                    check(isValidPath(g, p, s, t), "invalid BFS path, seed " + seed);
            }
        }
    }

    // ---------- Dijkstra ----------

    private static void dijkstraWeighted() {
      
        Grid open = new Grid(new boolean[][]{{true, true, true}, {true, true, true}, {true, true, true}});
        int[][] w2 = {
                {1, 1, 1},
                {9, 9, 9},
                {1, 1, 1}};
        Path p = new Dijkstra(w2).findPath(new PathRequest(open, new Cell(0, 0), new Cell(2, 0)));
       
        check(pathCost(p, w2) == 10, "expected min cost 10 but got " + pathCost(p, w2));
        
        Path bfs = new BFS().findPath(new PathRequest(open, new Cell(0, 0), new Cell(2, 0)));
        check(pathCost(p, w2) <= pathCost(bfs, w2), "Dijkstra cost must be <= BFS cost");
    }

    private static void dijkstraStartIsGoal() {
        Grid g = new Grid(new boolean[][]{{true, true}, {true, true}});
        Path p = new Dijkstra(unitWeights(2)).findPath(new PathRequest(g, new Cell(0, 0), new Cell(0, 0)));
        check(p.getLength() == 1, "single-cell path");
    }

    private static void dijkstraUnreachable() {
        Grid g = new Grid(new boolean[][]{
                {true, false, true}, {true, false, true}, {true, false, true}});
        Path p = new Dijkstra(unitWeights(3)).findPath(new PathRequest(g, new Cell(0, 0), new Cell(0, 2)));
        check(!p.isFound(), "no route exists");
    }

    private static void dijkstraInvalidWeights() {
        Grid g = new Grid(new boolean[][]{{true, true}, {true, true}});
        PathRequest req = new PathRequest(g, new Cell(0, 0), new Cell(1, 1));
        expectThrows(() -> new Dijkstra(new int[][]{{1}}).findPath(req), "wrong dimensions");
        expectThrows(() -> new Dijkstra(null).findPath(req), "null weights");
        expectThrows(() -> new Dijkstra(new int[][]{{1, -1}, {1, 1}}).findPath(req), "negative weight");
    }

    private static void dijkstraOptimal() {
        int checked = 0;
        for (long seed = 1; seed <= 60; seed++) {
            int n = 12 + (int) (seed % 8);
            boolean[][] map = randomMap(n, 0.2, seed);
            int[][] w = randomWeights(n, seed);
            Grid g = new Grid(map);
            List<Cell> cells = walkableCells(map);
            Random rnd = new Random(seed * 31);
            for (int q = 0; q < 5; q++) {
                Cell s = cells.get(rnd.nextInt(cells.size())), t = cells.get(rnd.nextInt(cells.size()));
                Path p = new Dijkstra(w).findPath(new PathRequest(g, s, t));
                int ref = referenceCost(map, w, s, t);
                check(p.isFound() == (ref >= 0), "reachability mismatch, seed " + seed);
                if (p.isFound()) {
                    check(isValidPath(g, p, s, t), "invalid Dijkstra path, seed " + seed);
                    check(pathCost(p, w) == ref, "non-optimal cost, seed " + seed
                            + ": got " + pathCost(p, w) + " expected " + ref);
                    checked++;
                }
            }
        }
        check(checked > 100, "too few reachable cases were tested: " + checked);
    }

    private static void bfsEqualsUnitDijkstra() {
        for (long seed = 1; seed <= 40; seed++) {
            int n = 14;
            boolean[][] map = randomMap(n, 0.25, seed);
            Grid g = new Grid(map);
            List<Cell> cells = walkableCells(map);
            Random rnd = new Random(seed);
            for (int q = 0; q < 5; q++) {
                PathRequest req = new PathRequest(g, cells.get(rnd.nextInt(cells.size())),
                        cells.get(rnd.nextInt(cells.size())));
                Path a = new BFS().findPath(req);
                Path b = new Dijkstra(unitWeights(n)).findPath(req);
                check(a.isFound() == b.isFound(), "reachability differs, seed " + seed);
                check(a.getLength() == b.getLength(), "length differs, seed " + seed);
            }
        }
    }

    // ---------- Sequential / Parallel ----------

    private static List<PathRequest> requests(int n, int count, double walls, long seed) {
        Grid g = new Grid(randomMap(n, walls, seed));
        return PathRequestGenerator.generateRandomRequests(g, count, seed + 1);
    }

    private static boolean samePaths(List<Path> a, List<Path> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++)
            if (!a.get(i).getCells().equals(b.get(i).getCells())) return false;
        return true;
    }

    private static void sequentialOrder() {
        List<PathRequest> reqs = requests(30, 25, 0.2, 5);
        List<Path> results = new SequentialPath(new BFS()).runAll(reqs);
        check(results.size() == reqs.size(), "one result per request");
        for (int i = 0; i < reqs.size(); i++) {
            Path p = results.get(i);
            if (p.isFound())
                check(isValidPath(reqs.get(i).getGrid(), p, reqs.get(i).getStart(), reqs.get(i).getGoal()),
                        "result " + i + " does not belong to request " + i);
        }
        expectThrows(() -> new SequentialPath(null), "null finder");
        expectThrows(() -> new SequentialPath(new BFS()).runAll(null), "null request list");
    }

    private static void parallelInvalid() {
        expectThrows(() -> new ParallelPathfindingEngine(new BFS(), 0), "0 threads");
        expectThrows(() -> new ParallelPathfindingEngine(new BFS(), -3), "negative threads");
        expectThrows(() -> new ParallelPathfindingEngine(null, 2), "null finder");
        expectThrows(() -> new ParallelPathfindingEngine(new BFS(), 2).runAll(null), "null request list");
    }

    private static void parallelEmpty() {
        check(new ParallelPathfindingEngine(new BFS(), 4).runAll(new ArrayList<>()).isEmpty(),
                "empty batch gives empty result");
    }

    private static void parallelEqualsSequential(boolean dijkstra) {
        int n = 60;
        List<PathRequest> reqs = requests(n, 120, 0.25, 9);
        PathFinder finder = dijkstra ? new Dijkstra(randomWeights(n, 3)) : new BFS();
        List<Path> expected = new SequentialPath(finder).runAll(reqs);
        for (int threads : new int[]{1, 2, 3, 4, 8, 16}) {
            List<Path> actual = new ParallelPathfindingEngine(finder, threads).runAll(reqs);
            check(samePaths(expected, actual), "parallel differs from sequential with " + threads + " threads");
        }
    }

    private static void parallelRepeatable() {
        List<PathRequest> reqs = requests(50, 80, 0.3, 21);
        PathFinder finder = new BFS();
        List<Path> expected = new SequentialPath(finder).runAll(reqs);
        for (int i = 0; i < 25; i++)
            check(samePaths(expected, new ParallelPathfindingEngine(finder, 8).runAll(reqs)), "run " + i + " differs");
    }

    // ---------- Generator ----------

    private static void generatorValid() {
        Grid g = new Grid(randomMap(40, 0.3, 4));
        List<PathRequest> a = PathRequestGenerator.generateRandomRequests(g, 50, 123L);
        List<PathRequest> b = PathRequestGenerator.generateRandomRequests(g, 50, 123L);
        check(a.size() == 50, "requested count");
        for (int i = 0; i < a.size(); i++) {
            check(g.isWalkable(a.get(i).getStart()) && g.isWalkable(a.get(i).getGoal()), "walkable endpoints");
            check(!a.get(i).getStart().equals(a.get(i).getGoal()), "start != goal");
            check(a.get(i).getStart().equals(b.get(i).getStart())
                    && a.get(i).getGoal().equals(b.get(i).getGoal()), "same seed gives same requests");
        }
    }
}
