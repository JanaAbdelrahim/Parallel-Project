
package pathfinding;

import java.util.*;

public class Dijkstra implements PathFinder {

    private final int[][] weights;

    public Dijkstra(int[][] weights) {
        this.weights = weights;
    }

    private static class Node {
        Cell cell;
        int cost;

        Node(Cell cell, int cost) {
            this.cell = cell;
            this.cost = cost;
        }
    }

    @Override
    public Path findPath(PathRequest request) {

        Grid grid = request.getGrid();
        Cell start = request.getStart();
        Cell goal = request.getGoal();

        int rows = grid.getRows();
        int cols = grid.getCols();

        if (weights == null || weights.length != rows) {
            throw new IllegalArgumentException("Invalid dimensions");
        }

        for (int i = 0; i < rows; i++) {
            if (weights[i] == null || weights[i].length != cols) {
                throw new IllegalArgumentException("Invalid dimensions");
            }

            for (int j = 0; j < cols; j++) {
                if (weights[i][j] < 0) {
                    throw new IllegalArgumentException("Negative Weights Not Allowed");
                }
            }
        }

        int[][] distance = new int[rows][cols];

        for (int i = 0; i < rows; i++) {
            Arrays.fill(distance[i], Integer.MAX_VALUE);
        }

        Cell[][] parent = new Cell[rows][cols];

        PriorityQueue<Node> pq =
                new PriorityQueue<>(Comparator.comparingInt(n -> n.cost));

        distance[start.getRow()][start.getCol()] = 0;

        pq.add(new Node(start, 0));

        int[]dRow={-1, 1, 0, 0};
        int[]dCol={0, 0, -1, 1};

        while(!pq.isEmpty()){
            Node current =pq.poll();
            Cell curr=current.cell;

            int row=curr.getRow();
            int col=curr.getCol();

            if(current.cost>distance[row][col]){
                continue;
            }
            
            if(curr.equals(goal)){
                return reorderPath(parent, goal);
            }


            for (int i = 0; i < 4; i++) {

                int newRow = row + dRow[i];
                int newCol = col + dCol[i];

                Cell neighbor = new Cell(newRow, newCol);

                if (grid.isValid(neighbor) && grid.isWalkable(neighbor)) {

                    int newCost = current.cost + weights[newRow][newCol];

                    if (newCost < distance[newRow][newCol]) {

                        distance[newRow][newCol] = newCost;

                        parent[newRow][newCol] = curr;

                        pq.add(new Node(neighbor, newCost));
                    }
                }
            }

        }
        return new Path(Collections.emptyList());
    }
    private Path reorderPath(Cell[][] parent, Cell goal) {

        List<Cell> path = new ArrayList<>();

        Cell curr = goal;

        while (curr != null) {
            path.add(curr);
            curr = parent[curr.getRow()][curr.getCol()];
        }

        Collections.reverse(path);

        return new Path(path);
    }
}
