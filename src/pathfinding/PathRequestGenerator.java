package pathfinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class PathRequestGenerator {

    private PathRequestGenerator() { }

    public static List<PathRequest> generateRandomRequests(Grid grid, int count, long seed) {

        List<Cell> walkable = new ArrayList<>() ;
        for (int r=0; r<grid.getRows(); r++) {
            for (int c=0; c<grid.getCols(); c++) {
                Cell cell = new Cell(r, c) ;
                if (grid.isWalkable(cell)) {
                    walkable.add(cell);
                }
            }
        }

        Random random = new Random(seed);
        List<PathRequest> requests = new ArrayList<>(count);

        for (int i=0; i<count; i++) {
            Cell start = walkable.get(random.nextInt(walkable.size()));
            Cell goal;
            do {
                goal = walkable.get(random.nextInt(walkable.size()));
            } while (goal.equals(start));
            requests.add(new PathRequest(grid, start, goal));
        }
        return requests;
    }
}