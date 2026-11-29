package pathfinding;

import java.util.*;

public class BFS implements PathFinder {

    @Override

    public Path findPath(PathRequest request) {

        Grid grid = request.getGrid();
        Cell start = request.getStart();
        Cell goal = request.getGoal();

        if (start.equals(goal)) {
            return new Path(Collections.singletonList(start));
        }

        Queue<Cell> queue = new LinkedList<>();
        queue.add(start);

        Set<Cell> visited = new HashSet<>();
        visited.add(start);

        Map<Cell, Cell> parent = new HashMap<>();

        int[] dRow = {-1, 1, 0, 0};
        int[] dCol = {0, 0, -1, 1};

        while (!queue.isEmpty()) {

            Cell curr = queue.poll();

            for (int i = 0; i <=3; i++) {

                int newRow = curr.getRow() + dRow[i];
                int newCol = curr.getCol() + dCol[i];

                Cell nei = new Cell(newRow, newCol);

                if (grid.isValid(nei) &&
                        grid.isWalkable(nei) &&
                        !visited.contains(nei)) {

                    visited.add(nei);
                    parent.put(nei, curr);

                    if (nei.equals(goal)) {
                        return reorderPath(parent, goal);
                    }

                    queue.add(nei);
                }
            }
        }

        return new Path(Collections.emptyList());

    }



    private Path reorderPath(Map<Cell, Cell> parent, Cell goal) {

        List<Cell> path = new ArrayList<>();

        Cell curr = goal;

        while (curr != null) {

            path.add(curr);

            curr = parent.get(curr);
        }
        Collections.reverse(path);

        return new Path(path);

    }

}
