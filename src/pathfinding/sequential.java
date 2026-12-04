package pathfinding;

import java.util.List;

public class Sequential {

    public static void main(String[] args) {
        boolean[][] map = {
                {true,  true,  true,  false, true},
                {false, false, true,  false, true},
                {true,  true,  true,  true,  true},
                {true,  false, false, false, true},
                {true,  true,  true,  true,  true}
        };
        Grid grid = new Grid(map);

        PathRequest single = new PathRequest(grid, new Cell(0, 0), new Cell(4, 4));
        Path p = new BFS().findPath(single);
        System.out.println("Single request: " + single);
        System.out.println("Found: " + p.isFound() + " | Length: " + p.getLength());
        System.out.println("Path: " + p.getCells());

        List<PathRequest> requests = PathRequestGenerator.generateRandomRequests(grid, 10, 42L);
        SequentialPath engine = new SequentialPath(new BFS());
        List<Path> results = engine.runAll(requests);

        System.out.println("\nBatch of " + requests.size() + " requests:");
        for (int i = 0; i < requests.size(); i++) {
            System.out.println(requests.get(i) + " -> found=" + results.get(i).isFound()
                    + ", length=" + results.get(i).getLength());
        }
        System.out.printf("Sequential total time: %.3f ms%n", engine.getLastRunTimeMillis());
    }
}